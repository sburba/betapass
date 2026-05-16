package io.burba.betapass.ui

import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import io.burba.betapass.SessionStore
import io.burba.betapass.UserSession
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class SettingsScreenTest {

    @Rule
    @JvmField
    val composeTestRule = createComposeRule()

    private lateinit var sessionStore: SessionStore

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        sessionStore = SessionStore(context)
        runBlocking {
            sessionStore.setProximityEnabled(false)
        }
    }

    @Test
    fun settingsScreen_displaysTitle() {
        composeTestRule.setContent {
            SettingsScreen(sessionStore = sessionStore)
        }

        composeTestRule.onNodeWithText("Settings").assertExists()
    }

    @Test
    fun settingsScreen_displaysProximityAlertsOption() {
        composeTestRule.setContent {
            SettingsScreen(sessionStore = sessionStore)
        }

        composeTestRule.onNodeWithText("Gym Proximity Alerts").assertExists()
        composeTestRule.onNodeWithText("Show notification and preload QR code when near a gym").assertExists()
    }

    @Test
    fun settingsScreen_proximitySwitch_reflectsSessionStore() {
        runBlocking { sessionStore.setProximityEnabled(true) }

        composeTestRule.setContent {
            SettingsScreen(sessionStore = sessionStore)
        }

        composeTestRule.onNodeWithTag("proximity_switch").assertIsOn()
    }

    @Test
    fun settingsScreen_togglingSwitch_updatesSessionStore() {
        composeTestRule.setContent {
            SettingsScreen(sessionStore = sessionStore)
        }

        composeTestRule.onNodeWithTag("proximity_switch").assertIsOff()
        composeTestRule.onNodeWithTag("proximity_switch").performClick()

        runBlocking {
            assert(sessionStore.proximityEnabled.first())
        }
    }

    @Test
    fun settingsScreen_signOut_clearsSessionStore() {
        runBlocking {
            sessionStore.save(UserSession("session", "profile"))
            sessionStore.saveQrCode("qr_code")
        }

        composeTestRule.setContent {
            SettingsScreen(sessionStore = sessionStore)
        }

        composeTestRule.onNodeWithTag("sign_out_button").performClick()

        runBlocking {
            assertNull(sessionStore.userSession.first())
            assertNull(sessionStore.qrCode.first())
        }
    }
}
