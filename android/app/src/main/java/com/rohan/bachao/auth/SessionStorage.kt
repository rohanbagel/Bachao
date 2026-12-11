package com.rohan.bachao.auth

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.auth.exception.NoSessionFoundException
import io.github.jan.supabase.auth.user.UserSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.IOException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal class SessionStorage(private val preferences: SharedPreferences) : SessionManager {
    constructor(application: Application) : this(
        application.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE),
    )
    private val mutex = Mutex()
    private val json = Json {
        // Preserve the SDK's computed expiry time when restoring the session.
        encodeDefaults = true
        ignoreUnknownKeys = true
    }
    private var rememberSession = false
    private var transientSession: UserSession? = null

    /** Apply the checkbox choice immediately before starting a fresh sign-in. */
    suspend fun setRememberMe(remember: Boolean) = withContext(Dispatchers.IO) {
        mutex.withLock {
            clearSavedSession()
            transientSession = null
            rememberSession = remember
        }
    }

    override suspend fun saveSession(session: UserSession) = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!rememberSession) {
                transientSession = session
                return@withLock
            }

            val key = existingKey() ?: generateKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val nonce = cipher.iv
            check(nonce.size == NONCE_BYTES)
            val plaintext = json.encodeToString(UserSession.serializer(), session)
            val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
            val encoded = Base64.encodeToString(nonce + ciphertext, Base64.NO_WRAP)
            if (!preferences.edit().putString(SESSION_KEY, encoded).commit()) {
                throw IOException("Could not save the remembered session")
            }
        }
    }

    override suspend fun loadSession(): UserSession = withContext(Dispatchers.IO) {
        mutex.withLock {
            // Supabase reloads this storage when Android resumes the process.
            transientSession?.let { return@withLock it }
            val rememberedSession = try {
                preferences.getString(SESSION_KEY, null)?.let(::decryptSession)
            } catch (_: Exception) {
                // An unreadable session cannot sign the user in on this device.
                clearSavedSession()
                null
            }
            rememberSession = rememberedSession != null
            rememberedSession ?: throw NoSessionFoundException()
        }
    }

    override suspend fun deleteSession() = withContext(Dispatchers.IO) {
        mutex.withLock {
            rememberSession = false
            transientSession = null
            clearSavedSession()
        }
    }

    private fun decryptSession(encoded: String): UserSession {
        val encrypted = Base64.decode(encoded, Base64.NO_WRAP)
        require(encrypted.size > NONCE_BYTES + TAG_BITS / Byte.SIZE_BITS)
        val key = existingKey() ?: error("Remembered session key is unavailable")
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, encrypted, 0, NONCE_BYTES))
        val plaintext = cipher.doFinal(encrypted, NONCE_BYTES, encrypted.size - NONCE_BYTES)
        return json.decodeFromString(UserSession.serializer(), plaintext.toString(Charsets.UTF_8))
    }

    private fun clearSavedSession() {
        if (preferences.contains(SESSION_KEY) && !preferences.edit().remove(SESSION_KEY).commit()) {
            throw IOException("Could not clear the remembered session")
        }
    }

    private fun existingKey(): SecretKey? {
        val keyStore = KeyStore.getInstance(KEY_STORE).apply { load(null) }
        return keyStore.getKey(KEY_ALIAS, null) as? SecretKey
    }

    private fun generateKey(): SecretKey {
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEY_STORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }

    private companion object {
        const val PREFERENCES_NAME = "bachao_auth_session"
        const val SESSION_KEY = "session"
        const val KEY_STORE = "AndroidKeyStore"
        const val KEY_ALIAS = "bachao_auth_session_v1"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val NONCE_BYTES = 12
        const val TAG_BITS = 128
    }
}
