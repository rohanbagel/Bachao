package com.rohan.bachao.auth

import android.util.Patterns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.rohan.bachao.BachaoApplication
import io.github.jan.supabase.auth.exception.AuthErrorCode
import io.github.jan.supabase.auth.exception.AuthRestException
import io.github.jan.supabase.auth.status.SessionStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class AuthUiState(
    val email: String = "",
    val password: String = "",
    val rememberMe: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
    val session: SessionStatus = SessionStatus.Initializing,
)

internal class AuthViewModel(private val repository: AuthRepository?) : ViewModel() {
    private val _state = MutableStateFlow(AuthUiState())
    val state = _state.asStateFlow()

    init {
        if (repository == null) {
            _state.update { it.copy(session = SessionStatus.NotAuthenticated()) }
        } else {
            viewModelScope.launch {
                repository.sessionStatus.collect { session ->
                    _state.update { state ->
                        state.copy(
                            session = session,
                            password = if (session is SessionStatus.Authenticated) "" else state.password,
                        )
                    }
                }
            }
        }
    }

    fun setEmail(email: String) = _state.update { it.copy(email = email, error = null) }

    fun setPassword(password: String) = _state.update { it.copy(password = password, error = null) }

    fun setRememberMe(rememberMe: Boolean) = _state.update { it.copy(rememberMe = rememberMe) }

    fun signIn() {
        val form = _state.value
        if (form.isLoading || form.session is SessionStatus.Authenticated) return

        val email = form.email.trim()
        val problem = when {
            repository == null -> "Set up Bachao’s Supabase project URL and publishable key first."
            !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> "Enter a valid email address."
            form.password.isEmpty() -> "Enter your password."
            else -> null
        }
        if (problem != null || repository == null) {
            _state.update { it.copy(error = problem) }
            return
        }

        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            try {
                repository.signIn(email, form.password, form.rememberMe)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: AuthRestException) {
                val message = when (failure.errorCode) {
                    AuthErrorCode.InvalidCredentials -> "Check your email and password and try again."
                    AuthErrorCode.EmailNotConfirmed -> "Confirm your email before signing in."
                    else -> "Supabase couldn’t sign you in. Try again."
                }
                _state.update { it.copy(error = message) }
            } catch (_: Exception) {
                _state.update { it.copy(error = "Couldn’t sign in. Check your connection and try again.") }
            } finally {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }

    fun signOut() {
        val current = _state.value
        if (repository == null || current.isLoading || current.session !is SessionStatus.Authenticated) return

        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            try {
                repository.signOut()
                _state.update {
                    it.copy(email = "", password = "", rememberMe = false)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _state.update { it.copy(error = "Couldn’t sign out. Try again.") }
            } finally {
                _state.update { it.copy(isLoading = false) }
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = this[APPLICATION_KEY] as BachaoApplication
                AuthViewModel(application.authRepository)
            }
        }
    }
}
