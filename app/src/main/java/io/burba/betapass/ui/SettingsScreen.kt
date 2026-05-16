package io.burba.betapass.ui

import android.app.Activity
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import android.annotation.SuppressLint
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import io.burba.betapass.SessionStore
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    sessionStore: SessionStore,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val proximityEnabled by sessionStore.proximityEnabled.collectAsState(initial = false)
    var showBackgroundRationale by remember { mutableStateOf(false) }
    var showForegroundRationale by remember { mutableStateOf(false) }

    val backgroundLocationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Permission result handled by the system dialog/settings
    }

    val foregroundPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val foregroundGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        if (foregroundGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            showBackgroundRationale = true
        }
    }

    fun requestProximityPermissions() {
        val foregroundPermissions = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            foregroundPermissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }

        val foregroundGranted = foregroundPermissions.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }

        if (foregroundGranted) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_BACKGROUND_LOCATION
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                showBackgroundRationale = true
            }
        } else {
            val showRationale = foregroundPermissions.any {
                ActivityCompat.shouldShowRequestPermissionRationale(context as Activity, it)
            }
            if (showRationale) {
                showForegroundRationale = true
            } else {
                foregroundPermissionLauncher.launch(foregroundPermissions.toTypedArray())
            }
        }
    }

    if (showForegroundRationale) {
        AlertDialog(
            onDismissRequest = { showForegroundRationale = false },
            title = { Text("Location Permission Required") },
            text = {
                Text("Betapass needs your location to notify you when you are near a gym. Please grant location access.")
            },
            confirmButton = {
                TextButton(onClick = {
                    showForegroundRationale = false
                    val foregroundPermissions = mutableListOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        foregroundPermissions.add(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    foregroundPermissionLauncher.launch(foregroundPermissions.toTypedArray())
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showForegroundRationale = false }) {
                    Text("Not Now")
                }
            }
        )
    }

    if (showBackgroundRationale) {
        AlertDialog(
            onDismissRequest = { showBackgroundRationale = false },
            title = { Text("Background Location Access") },
            text = {
                Text(
                    "To notify you when you are near a gym and preload your QR code, Betapass needs to access your location even when the app is in the background.\n\n" +
                            "On the next screen, please select 'Allow all the time'."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showBackgroundRationale = false
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        backgroundLocationLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                    }
                }) {
                    Text("Continue to Settings")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBackgroundRationale = false }) {
                    Text("Not Now")
                }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 24.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Gym Proximity Alerts",
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = "Show notification and preload QR code when near a gym",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = proximityEnabled,
                onCheckedChange = { enabled ->
                    scope.launch { sessionStore.setProximityEnabled(enabled) }
                    if (enabled) {
                        requestProximityPermissions()
                    }
                },
                modifier = Modifier.testTag("proximity_switch")
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = {
                scope.launch { sessionStore.clear() }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("sign_out_button")
        ) {
            Text("Sign Out")
        }
    }
}
