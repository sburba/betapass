package io.burba.betapass

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class GymGeofenceReceiver : BroadcastReceiver() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onReceive(context: Context, intent: Intent) {
        Log.d("GymGeofenceReceiver", "onReceive triggered with action: ${intent.action}")
        
        // Handle manual test broadcast from ADB
        val isTestAction = intent.action == "com.google.android.gms.location.geofence.transition" || 
                           intent.action == "io.burba.betapass.ACTION_GEOFENCE_EVENT"
        
        if (isTestAction && !intent.hasExtra("com.google.android.location.geofence.EXTRA_GEOFENCE_LIST")) {
            Log.d("GymGeofenceReceiver", "Manual test trigger detected")
            showNotification(context, "Test Gym")
            return
        }

        val geofencingEvent = GeofencingEvent.fromIntent(intent) ?: run {
            Log.e("GymGeofenceReceiver", "GeofencingEvent is null")
            return
        }

        if (geofencingEvent.hasError()) {
            Log.e("GymGeofenceReceiver", "GeofencingEvent error: ${geofencingEvent.errorCode}")
            return
        }

        val geofenceTransition = geofencingEvent.geofenceTransition
        Log.d("GymGeofenceReceiver", "Geofence transition: $geofenceTransition")

        if (geofenceTransition == Geofence.GEOFENCE_TRANSITION_ENTER) {
            val triggeringGeofences = geofencingEvent.triggeringGeofences ?: run {
                Log.d("GymGeofenceReceiver", "No triggering geofences")
                return
            }

            triggeringGeofences.forEach { geofence ->
                Log.d("GymGeofenceReceiver", "Triggered geofence: ${geofence.requestId}")
                val gymName = gyms.find { it.id == geofence.requestId }?.name ?: "a gym"
                showNotification(context, gymName)
            }
        } else if (geofenceTransition == Geofence.GEOFENCE_TRANSITION_EXIT) {
            Log.d("GymGeofenceReceiver", "Exited geofence, dismissing notification")
            dismissNotification(context)
        }

        // Preload QR code
        scope.launch {
            val sessionStore = SessionStore(context)
            val touchstoneClient = TouchstoneClient(httpClient)
            val data = combine(sessionStore.userSession, sessionStore.proximityEnabled) { session, enabled ->
                session to enabled
            }.first()

            val session = data.first
            val proximityEnabled = data.second

            if (session != null && proximityEnabled) {
                if (geofenceTransition == Geofence.GEOFENCE_TRANSITION_ENTER) {
                    val result = touchstoneClient.fetchQrCode(session)
                    sessionStore.saveQrCode(result.code, result.newSessionId, result.cookies)
                }
            }
        }
    }

    private fun showNotification(context: Context, gymName: String) {
        val channelId = "gym_proximity"
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Gym Proximity",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            notificationManager.createNotificationChannel(channel)
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_map)
            .setContentTitle("Near $gymName")
            .setContentText("Tap to open your QR code")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    private fun dismissNotification(context: Context) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(NOTIFICATION_ID)
    }

    companion object {
        private const val NOTIFICATION_ID = 1
    }
}
