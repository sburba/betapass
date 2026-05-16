package io.burba.betapass

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GymGeofenceReceiverTest {

    private val context = mockk<Context>(relaxed = true)
    private val intent = mockk<Intent>()
    private val notificationManager = mockk<NotificationManager>(relaxed = true)
    private val geofencingEvent = mockk<GeofencingEvent>()

    @Before
    fun setup() {
        mockkStatic(GeofencingEvent::class)
        every { GeofencingEvent.fromIntent(any()) } returns geofencingEvent
        every { context.getSystemService(Context.NOTIFICATION_SERVICE) } returns notificationManager
    }

    @After
    fun tearDown() {
        unmockkStatic(GeofencingEvent::class)
    }

    @Test
    fun `onReceive shows notification when entering gym geofence`() = runTest {
        val receiver = GymGeofenceReceiver()
        
        every { geofencingEvent.hasError() } returns false
        every { geofencingEvent.geofenceTransition } returns Geofence.GEOFENCE_TRANSITION_ENTER
        val gym = gyms.first()
        val mockGeofence = mockk<Geofence> {
            every { requestId } returns gym.id
        }
        every { geofencingEvent.triggeringGeofences } returns listOf(mockGeofence)

        // Mocking SessionStore and TouchstoneClient is tricky inside BroadcastReceiver 
        // because it creates them internally. For a true unit test we might want to 
        // dependency inject them, but let's at least verify notification for now.

        receiver.onReceive(context, intent)

        verify { notificationManager.notify(any(), any()) }
    }

    @Test
    fun `onReceive does nothing on geofence error`() {
        val receiver = GymGeofenceReceiver()
        every { geofencingEvent.hasError() } returns true

        receiver.onReceive(context, intent)

        verify(exactly = 0) { notificationManager.notify(any(), any()) }
    }

    @Test
    fun `onReceive dismisses notification when exiting gym geofence`() {
        val receiver = GymGeofenceReceiver()

        every { geofencingEvent.hasError() } returns false
        every { geofencingEvent.geofenceTransition } returns Geofence.GEOFENCE_TRANSITION_EXIT

        receiver.onReceive(context, intent)

        verify { notificationManager.cancel(any()) }
    }
}
