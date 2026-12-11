package com.rohan.bachao

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rohan.bachao.auth.AuthViewModel
import com.rohan.bachao.auth.LoginScreen
import com.rohan.bachao.expenses.ExpensesScreen
import io.github.jan.supabase.auth.status.SessionStatus

@Composable
internal fun BachaoApp(viewModel: AuthViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Surface(modifier = Modifier.fillMaxSize()) {
        when (val session = state.session) {
            SessionStatus.Initializing -> {
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is SessionStatus.Authenticated -> ExpensesScreen(
                email = session.session.user?.email,
                isSigningOut = state.isLoading,
                error = state.error,
                onSignOut = viewModel::signOut,
            )
            is SessionStatus.NotAuthenticated, is SessionStatus.RefreshFailure -> LoginScreen(
                state = if (session is SessionStatus.RefreshFailure && state.error == null) {
                    state.copy(error = "Couldn’t restore your session. Check your connection or sign in again.")
                } else {
                    state
                },
                onEmailChange = viewModel::setEmail,
                onPasswordChange = viewModel::setPassword,
                onRememberMeChange = viewModel::setRememberMe,
                onSignIn = viewModel::signIn,
            )
        }
    }
}
