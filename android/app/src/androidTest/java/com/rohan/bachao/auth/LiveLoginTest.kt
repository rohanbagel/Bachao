package com.rohan.bachao.auth

import android.util.Base64
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.rohan.bachao.MainActivity
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LiveLoginTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun signInAndRemember() = signIn(remember = true)

    @Test
    fun restoreAndSignOut() {
        requireLiveTest()
        waitFor("Expenses")
        compose.onNode(hasText("Sign out") and hasClickAction()).performClick()
        waitFor("Remember me")
    }

    @Test
    fun signInWithoutRemembering() = signIn(remember = false)

    @Test
    fun returnsToSignIn() {
        requireLiveTest()
        waitFor("Remember me")
    }

    private fun signIn(remember: Boolean) {
        requireLiveTest()
        waitFor("Remember me")
        val rememberMe = compose.onNodeWithText("Remember me")
        rememberMe.assertIsOff()
        if (remember) rememberMe.performClick()

        compose.onNode(hasText("Email") and hasSetTextAction()).performTextInput(argument("email"))
        compose.onNode(hasText("Password") and hasSetTextAction()).performTextInput(argument("password"))
        compose.onNode(hasText("Sign in") and hasClickAction()).performClick()
        waitFor("Expenses")
    }

    private fun requireLiveTest() {
        assumeTrue(InstrumentationRegistry.getArguments().getString("liveAuth") == "true")
    }

    private fun argument(name: String): String {
        val encoded = checkNotNull(InstrumentationRegistry.getArguments().getString(name))
        return Base64.decode(encoded, Base64.DEFAULT).toString(Charsets.UTF_8)
    }

    private fun waitFor(label: String) {
        compose.waitUntil(timeoutMillis = 30_000) {
            compose.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
