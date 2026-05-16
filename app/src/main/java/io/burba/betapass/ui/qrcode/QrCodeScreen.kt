package io.burba.betapass.ui.qrcode

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.SvgDecoder
import io.burba.betapass.NetworkMonitor
import io.burba.betapass.SessionStore
import io.burba.betapass.TouchstoneClient
import io.burba.betapass.UserPresenceMonitor
import io.burba.betapass.UserSession
import io.burba.betapass.ui.MaxBrightnessEffect

@Composable
fun QrCodeScreen(
    session: UserSession,
    touchstoneClient: TouchstoneClient,
    sessionStore: SessionStore,
    networkMonitor: NetworkMonitor,
    userPresenceMonitor: UserPresenceMonitor,
    modifier: Modifier = Modifier
) {
    val viewModel: QrCodeViewModel = viewModel(
        key = session.profileId,
        factory = viewModelFactory {
            initializer {
                QrCodeViewModel(touchstoneClient, sessionStore, networkMonitor, userPresenceMonitor)
            }
        }
    )

    val uiState by viewModel.uiState.collectAsState()
    LaunchedEffect(Unit) {
        viewModel.startRefreshing()
    }

    MaxBrightnessEffect()

    QrCodeContent(
        uiState = uiState,
        onRetry = { viewModel.refresh() },
        modifier = modifier
    )
}

@Composable
fun QrCodeContent(
    uiState: QrCodeUiState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val imageLoader = remember {
        ImageLoader.Builder(context)
            .components {
                add(SvgDecoder.Factory())
            }
            .build()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when (uiState) {
            is QrCodeUiState.Loading -> {
                CircularProgressIndicator()
            }
            is QrCodeUiState.Success -> {
                Surface(
                    color = Color.White,
                    shape = MaterialTheme.shapes.medium,
                ) {
                    AsyncImage(
                        model = uiState.qrCodeSvg.encodeToByteArray(),
                        contentDescription = "QR Code",
                        imageLoader = imageLoader,
                        modifier = Modifier
                            .padding(16.dp)
                            .size(300.dp)
                    )
                }
            }
            is QrCodeUiState.Error -> {
                Text(text = "Error: ${uiState.message}", color = MaterialTheme.colorScheme.error)
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onRetry) {
                    Text("Retry")
                }
            }
            is QrCodeUiState.AwaitingInternet -> {
                Text(text = "Waiting for internet...", color = MaterialTheme.colorScheme.error)
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onRetry) {
                    Text("Retry")
                }
            }
        }
    }
}
