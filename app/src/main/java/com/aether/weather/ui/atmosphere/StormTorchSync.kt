package com.aether.weather.ui.atmosphere

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.aether.weather.data.WeatherFeel

/** Visual bolt windows — must match [AtmosphereBackdrop] storm flash drawing. */
internal fun stormBoltOn(flashPhase: Float): Boolean =
    flashPhase in 0.88f..0.91f || flashPhase in 0.93f..0.95f

/**
 * Pulses the phone torch in sync with on-screen lightning while Storm is active
 * and the user setting is on. Always extinguishes on pause / leave / dispose.
 */
@Composable
fun StormTorchSync(
    feel: WeatherFeel,
    flashPhase: Float,
    enabled: Boolean
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val torch = remember { TorchController(context) }
    var resumed by remember { mutableStateOf(true) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> resumed = true
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP -> {
                    resumed = false
                    torch.release()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        // Reflect current state (e.g. started while already resumed).
        resumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            torch.release()
        }
    }

    val shouldPulse = enabled &&
        feel == WeatherFeel.Storm &&
        resumed &&
        torch.hasFlash &&
        stormBoltOn(flashPhase)

    DisposableEffect(shouldPulse) {
        if (shouldPulse) {
            torch.setTorch(true, maxOnMs = 140L)
        } else {
            torch.setTorch(false)
        }
        onDispose { torch.setTorch(false) }
    }

    // Leaving Storm or disabling the toggle must clear torch even if pulse window mid-flight.
    DisposableEffect(enabled, feel) {
        if (!enabled || feel != WeatherFeel.Storm) {
            torch.release()
        }
        onDispose {
            if (!enabled || feel != WeatherFeel.Storm) {
                torch.release()
            }
        }
    }
}
