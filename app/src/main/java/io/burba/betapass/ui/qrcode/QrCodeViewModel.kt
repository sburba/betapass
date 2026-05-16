package io.burba.betapass.ui.qrcode

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.burba.betapass.NetworkMonitor
import io.burba.betapass.SessionStore
import io.burba.betapass.TouchstoneClient
import io.burba.betapass.UserPresenceMonitor
import io.burba.betapass.UserSession
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

sealed interface QrCodeUiState {
    data object Loading : QrCodeUiState
    data class Success(val qrCodeSvg: String) : QrCodeUiState
    data class Error(val message: String) : QrCodeUiState
    data object AwaitingInternet : QrCodeUiState
}

class QrCodeViewModel(
    private val touchstoneClient: TouchstoneClient,
    private val sessionStore: SessionStore,
    private val networkMonitor: NetworkMonitor,
    private val userPresenceMonitor: UserPresenceMonitor
) : ViewModel() {

    private val _uiState = MutableStateFlow<QrCodeUiState>(QrCodeUiState.Loading)
    val uiState: StateFlow<QrCodeUiState> = _uiState.asStateFlow()

    private var observationJob: Job? = null

    init {
        viewModelScope.launch {
            sessionStore.qrCode.collect { preloaded ->
                if (preloaded != null) {
                    _uiState.value = QrCodeUiState.Success(preloaded)
                }
            }
        }
    }

    fun startRefreshing() {
        if (observationJob?.isActive == true) return

        observationJob = viewModelScope.launch {
            combine(
                networkMonitor.isOnline,
                userPresenceMonitor.isUserPresent,
                sessionStore.userSession.distinctUntilChanged { old, new -> old?.profileId == new?.profileId }
            ) { isOnline, isUserPresent, session -> Triple(isOnline, isUserPresent, session) }
                .collectLatest { (isOnline, isUserPresent, session) ->
                    if (isOnline && isUserPresent && session != null) {
                        refreshLoop()
                    } else if (!isOnline) {
                        _uiState.value = QrCodeUiState.AwaitingInternet
                    }
                }
        }
    }

    fun refresh() {
        observationJob?.cancel()
        startRefreshing()
    }

    private suspend fun refreshLoop() {
        while (true) {
            val session = sessionStore.userSession.first() ?: break
            try {
                if (_uiState.value !is QrCodeUiState.Success) {
                    _uiState.value = QrCodeUiState.Loading
                }
                val result = touchstoneClient.fetchQrCode(session)
                sessionStore.saveQrCode(result.code, result.newSessionId, result.cookies)
                delay(30_000)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                _uiState.value = QrCodeUiState.Error(e.message ?: "Unknown error")
                delay(5000)
            }
        }
    }

    override fun onCleared() {
        observationJob?.cancel()
    }
}
