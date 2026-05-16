package io.burba.betapass.ui

import android.app.Activity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext

@Composable
fun MaxBrightnessEffect() {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val activity = context as? Activity
        val window = activity?.window
        val originalBrightness = window?.attributes?.screenBrightness

        window?.let { w ->
            w.attributes = w.attributes.apply {
                screenBrightness = 1f
            }
        }

        onDispose {
            window?.let { w ->
                w.attributes = w.attributes.apply {
                    screenBrightness = originalBrightness ?: -1f
                }
            }
        }
    }
}
