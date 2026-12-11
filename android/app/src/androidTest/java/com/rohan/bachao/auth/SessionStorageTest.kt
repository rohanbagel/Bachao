package com.rohan.bachao.auth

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
    @Test
    fun rememberMeRestoresAcrossInstancesAndSignOutClearsIt() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().context
        val storage = SessionStorage(context)
        try {
            storage.setRememberMe(true)
            storage.saveSession(session)

            val reopened = SessionStorage(context)
            assertEquals(session, reopened.loadSession())

            val rotated = session.copy(refreshToken = "rotated-demo-token")
            reopened.saveSession(rotated)
            assertEquals(rotated, SessionStorage(context).loadSession())

            reopened.deleteSession()
            assertNull(SessionStorage(context).loadSessionOrNull())
        } finally {
            storage.deleteSession()
        }
    }

    @Test
    fun uncheckedRememberMeClearsThePriorSessionAndDoesNotSaveTheNewOne() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().context
        val storage = SessionStorage(context)
        try {
            storage.setRememberMe(true)
            storage.saveSession(session)
            assertEquals(session, SessionStorage(context).loadSession())

            storage.setRememberMe(false)
            storage.saveSession(session)
            assertEquals(session, storage.loadSession())
            assertNull(SessionStorage(context).loadSessionOrNull())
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
