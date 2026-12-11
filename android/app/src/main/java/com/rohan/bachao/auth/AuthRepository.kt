package com.rohan.bachao.auth

import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.providers.builtin.Email
import kotlinx.coroutines.CancellationException

internal class AuthRepository(
    private val auth: Auth,
    private val sessionStorage: SessionStorage,
) {
    val sessionStatus = auth.sessionStatus

    suspend fun signIn(emailAddress: String, passphrase: String, rememberMe: Boolean) {
        auth.awaitInitialization()
        auth.clearSession()
        sessionStorage.setRememberMe(rememberMe)
        auth.signInWith(Email) {
            email = emailAddress
            password = passphrase
        }
    }

    suspend fun signOut() {
        try {
            auth.signOut()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // A server or network failure must still sign this device out.
            auth.clearSession()
        }
    }
}
