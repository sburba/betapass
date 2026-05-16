package io.burba.betapass

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.burba.betapass.ui.login.LoginScreen
import io.burba.betapass.ui.qrcode.QrCodeScreen
import io.burba.betapass.ui.SettingsScreen
import io.burba.betapass.ui.theme.BetapassTheme
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

class MainActivity : ComponentActivity() {
    private val touchstoneClient = TouchstoneClient(httpClient)
    private lateinit var sessionStore: SessionStore
    private lateinit var networkMonitor: NetworkMonitor
    private lateinit var userPresenceMonitor: UserPresenceMonitor
    private lateinit var geofenceManager: GeofenceManager

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sessionStore = SessionStore(this)
        networkMonitor = NetworkMonitor(this)
        userPresenceMonitor = UserPresenceMonitor(this)
        geofenceManager = GeofenceManager(this)
        enableEdgeToEdge()
        setContent {
            BetapassTheme(dynamicColor = false) {
                val session by sessionStore.userSession.collectAsState(initial = null)
                val proximityEnabled by sessionStore.proximityEnabled.collectAsState(initial = false)
                BetapassApp(
                    session = session,
                    proximityEnabled = proximityEnabled,
                    touchstoneClient = touchstoneClient,
                    sessionStore = sessionStore,
                    networkMonitor = networkMonitor,
                    userPresenceMonitor = userPresenceMonitor,
                    geofenceManager = geofenceManager,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Serializable
object Login

@Serializable
object QrCode

@Serializable
object Settings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BetapassApp(
    session: UserSession?,
    proximityEnabled: Boolean,
    touchstoneClient: TouchstoneClient,
    sessionStore: SessionStore,
    networkMonitor: NetworkMonitor,
    userPresenceMonitor: UserPresenceMonitor,
    geofenceManager: GeofenceManager,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val context = LocalContext.current

    val sessionProfileId = session?.profileId
    LaunchedEffect(sessionProfileId, proximityEnabled) {
        if (sessionProfileId == null || !proximityEnabled) {
            geofenceManager.removeGeofences()
            if (sessionProfileId == null) {
                navController.navigate(Login) {
                    popUpTo(Login) { inclusive = true }
                }
            }
        } else {
            val permissions = mutableListOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                permissions.add(Manifest.permission.POST_NOTIFICATIONS)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                permissions.add(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
            }

            val allGranted = permissions.all {
                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
            }

            if (allGranted) {
                geofenceManager.registerGeofences()
            } else {
                geofenceManager.removeGeofences()
            }

            if (currentDestination?.hasRoute<Login>() == true) {
                navController.navigate(QrCode) {
                    popUpTo(Login) { inclusive = true }
                }
            }
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("Betapass") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
                navigationIcon = {
                    if (currentDestination?.hasRoute<Settings>() == true) {
                        IconButton(onClick = { navController.navigateUp() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    }
                },
                actions = {
                    if (session != null && currentDestination?.hasRoute<Settings>() == false) {
                        IconButton(onClick = {
                            navController.navigate(Settings)
                        }) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings"
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = if (session == null) Login else QrCode,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable<Login> {
                LoginScreen(
                    touchstoneClient = touchstoneClient,
                    sessionStore = sessionStore
                )
            }

            composable<QrCode> {
                if (session != null) {
                    QrCodeScreen(
                        session = session,
                        touchstoneClient = touchstoneClient,
                        sessionStore = sessionStore,
                        networkMonitor = networkMonitor,
                        userPresenceMonitor = userPresenceMonitor
                    )
                }
            }

            composable<Settings> {
                SettingsScreen(sessionStore = sessionStore)
            }
        }
    }
}
