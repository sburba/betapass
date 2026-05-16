package io.burba.betapass

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingClient
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices

class GeofenceManager(private val context: Context) {
    private val geofencingClient: GeofencingClient = LocationServices.getGeofencingClient(context)

    private val geofencePendingIntent: PendingIntent by lazy {
        val intent = Intent(context, GymGeofenceReceiver::class.java).apply {
            action = "io.burba.betapass.ACTION_GEOFENCE_EVENT"
        }
        PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
    }

    @SuppressLint("MissingPermission")
    fun registerGeofences() {
        Log.d("GeofenceManager", "Registering geofences")
        val geofenceList = gyms.map { gym ->
            Geofence.Builder()
                .setRequestId(gym.id)
                .setCircularRegion(gym.latitude, gym.longitude, gym.radius)
                .setExpirationDuration(Geofence.NEVER_EXPIRE)
                .setTransitionTypes(
                    Geofence.GEOFENCE_TRANSITION_ENTER or
                            Geofence.GEOFENCE_TRANSITION_EXIT
                )
                .setLoiteringDelay(10000) // 10 seconds
                .build()
        }

        if (geofenceList.isEmpty()) {
            Log.d("GeofenceManager", "No geofences to register")
            return
        }

        val request = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER or GeofencingRequest.INITIAL_TRIGGER_DWELL)
            .addGeofences(geofenceList)
            .build()

        geofencingClient.addGeofences(request, geofencePendingIntent).run {
            addOnSuccessListener {
                Log.d("GeofenceManager", "Geofences registered successfully")
            }
            addOnFailureListener {
                Log.e("GeofenceManager", "Failed to register geofences", it)
            }
        }
    }

    fun removeGeofences() {
        Log.d("GeofenceManager", "Removing geofences")
        geofencingClient.removeGeofences(geofencePendingIntent).run {
            addOnSuccessListener {
                Log.d("GeofenceManager", "Geofences removed successfully")
            }
            addOnFailureListener {
                Log.e("GeofenceManager", "Failed to remove geofences", it)
            }
        }
    }
}
