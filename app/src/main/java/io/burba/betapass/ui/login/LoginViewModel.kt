package io.burba.betapass.ui.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.burba.betapass.SessionStore
import io.burba.betapass.TouchstoneClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface LoginUiState {
    data object AwaitingEmail : LoginUiState
    data object LoggingIn : LoginUiState
    data class LoginError(val message: String) : LoginUiState

    data class AwaitingCode(val token: String) : LoginUiState
    data class Verifying(val token: String) : LoginUiState
    data class VerificationError(val message: String, val token: String) : LoginUiState
}

class LoginViewModel(
    private val touchstoneClient: TouchstoneClient,
    private val sessionStore: SessionStore
) : ViewModel() {

    private val _uiState = MutableStateFlow<LoginUiState>(LoginUiState.AwaitingEmail)
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun login(email: String) {
        viewModelScope.launch {
            _uiState.value = LoginUiState.LoggingIn
            try {
                val (token, cookies) = touchstoneClient.loginByEmail(email)
                sessionStore.saveCookies(cookies)
                _uiState.value = LoginUiState.AwaitingCode(token)
            } catch (e: Exception) {
                _uiState.value = LoginUiState.LoginError(e.message ?: "Unknown error")
            }
        }
    }

    fun verify(code: String) {
        val token = when (val state = _uiState.value) {
            is LoginUiState.AwaitingCode -> state.token
            is LoginUiState.Verifying -> state.token
            is LoginUiState.VerificationError -> state.token
            else -> null
        } ?: return

        viewModelScope.launch {
            _uiState.value = LoginUiState.Verifying(token)
            try {
                val session = touchstoneClient.verifyCode(token, code)
                sessionStore.save(session)
            } catch (e: Exception) {
                _uiState.value = LoginUiState.VerificationError(e.message ?: "Unknown error", token)
            }
        }
    }

    fun backToLogin() {
        _uiState.value = LoginUiState.AwaitingEmail
    }
}
