package com.rohan.bachao.auth

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.jan.supabase.auth.user.UserSession
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SessionStorageTest {
    private val preferences = InstrumentationRegistry.getInstrumentation().targetContext
        .getSharedPreferences("bachao_auth_session_test", Context.MODE_PRIVATE)

    @Test
    fun rememberMeRestoresAcrossInstancesAndSignOutClearsIt() = runBlocking {
        val storage = SessionStorage(preferences)
        try {
            storage.setRememberMe(true)
            storage.saveSession(session)

            val reopened = SessionStorage(preferences)
            assertEquals(session, reopened.loadSession())

            val rotated = session.copy(refreshToken = "rotated-demo-token")
            reopened.saveSession(rotated)
            assertEquals(rotated, SessionStorage(preferences).loadSession())

            reopened.deleteSession()
            assertNull(SessionStorage(preferences).loadSessionOrNull())
        } finally {
            storage.deleteSession()
        }
    }

    @Test
    fun uncheckedRememberMeClearsThePriorSessionAndDoesNotSaveTheNewOne() = runBlocking {
        val storage = SessionStorage(preferences)
        try {
            storage.setRememberMe(true)
            storage.saveSession(session)
            assertEquals(session, SessionStorage(preferences).loadSession())

            storage.setRememberMe(false)
            storage.saveSession(session)
            assertEquals(session, storage.loadSession())
            assertNull(SessionStorage(preferences).loadSessionOrNull())
        } finally {
            storage.deleteSession()
        }
    }

    private val session = UserSession(
        accessToken = "demo-access-token",
        refreshToken = "demo-refresh-token",
        expiresIn = 3600,
        tokenType = "bearer",
    )
}
