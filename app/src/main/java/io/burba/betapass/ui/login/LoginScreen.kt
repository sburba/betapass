package io.burba.betapass.ui.login

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.burba.betapass.SessionStore
import io.burba.betapass.TouchstoneClient

@Composable
fun LoginScreen(
    touchstoneClient: TouchstoneClient,
    sessionStore: SessionStore,
    modifier: Modifier = Modifier
) {
    val viewModel: LoginViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                LoginViewModel(touchstoneClient, sessionStore)
            }
        }
    )

    val uiState by viewModel.uiState.collectAsState()

    LoginContent(
        uiState = uiState,
        onLogin = viewModel::login,
        onVerify = viewModel::verify,
        onBackToLogin = viewModel::backToLogin,
        modifier = modifier
    )
}

@Composable
fun LoginContent(
    uiState: LoginUiState,
    onLogin: (String) -> Unit,
    onVerify: (String) -> Unit,
    onBackToLogin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var emailInput by remember { mutableStateOf("") }
    var codeInput by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when (val state = uiState) {
            is LoginUiState.AwaitingEmail, is LoginUiState.LoggingIn, is LoginUiState.LoginError -> {
                LaunchedEffect(Unit) { codeInput = "" }

                Text(
                    text = "Log in with Email",
                    style = MaterialTheme.typography.headlineMedium
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = emailInput,
                    onValueChange = { emailInput = it },
                    label = { Text("Email") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = state !is LoginUiState.LoggingIn
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = { onLogin(emailInput) },
                    enabled = emailInput.isNotBlank() && state !is LoginUiState.LoggingIn,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Send Code")
                }

                if (state is LoginUiState.LoginError) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = state.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            is LoginUiState.AwaitingCode, is LoginUiState.Verifying, is LoginUiState.VerificationError -> {
                Text(
                    text = "Enter Verification Code",
                    style = MaterialTheme.typography.headlineMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "We sent a code to $emailInput",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = codeInput,
                    onValueChange = { codeInput = it },
                    label = { Text("Code") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = state !is LoginUiState.Verifying,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = { onVerify(codeInput) },
                    enabled = codeInput.isNotBlank() && state !is LoginUiState.Verifying,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Verify Code")
                }

                Spacer(modifier = Modifier.height(8.dp))

                TextButton(
                    onClick = onBackToLogin,
                    enabled = state !is LoginUiState.Verifying,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Back to Email")
                }

                if (state is LoginUiState.VerificationError) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = state.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}
