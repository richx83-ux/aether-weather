package com.aether.weather.ui.atmosphere

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.sqrt

/** Flat UI tops (cards / headers) where settling snow can land. */
data class SnowShelf(
    val id: String,
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = right - left
}

@Stable
class SnowShelfRegistry {
    private val shelves = mutableStateMapOf<String, SnowShelf>()

    fun upsert(shelf: SnowShelf) {
        shelves[shelf.id] = shelf
    }

    fun remove(id: String) {
        shelves.remove(id)
    }

    fun snapshot(): List<SnowShelf> = shelves.values.toList()
}

val LocalSnowShelfRegistry = compositionLocalOf<SnowShelfRegistry?> { null }

/**
 * Register this composable’s top edge as a snow-settling shelf.
 * Call on glass cards / day headers / settings sheet.
 */
fun Modifier.snowShelf(id: String): Modifier = composed {
    val registry = LocalSnowShelfRegistry.current
    val density = LocalDensity.current
    if (registry == null) return@composed this
    val inset = with(density) { 2.dp.toPx() }
    DisposableEffect(id) {
        onDispose { registry.remove(id) }
    }
    this.onGloballyPositioned { coords ->
        val pos = coords.localToRoot(androidx.compose.ui.geometry.Offset.Zero)
        val w = coords.size.width.toFloat()
        val h = coords.size.height.toFloat()
        if (w > 8f && h > 8f) {
            registry.upsert(
                SnowShelf(
                    id = id,
                    left = pos.x + inset,
                    top = pos.y,
                    right = pos.x + w - inset,
                    bottom = pos.y + h
                )
            )
        }
    }
}

/**
 * Accelerometer shake → [onShake]. Cooldown avoids repeat clears.
 */
@Composable
fun RememberShakeToClear(
    enabled: Boolean,
    onShake: () -> Unit
) {
    val context = LocalContext.current
    DisposableEffect(enabled, context) {
        if (!enabled) return@DisposableEffect onDispose { }
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sm == null || sensor == null) return@DisposableEffect onDispose { }

        var lastShakeMs = 0L
        var lastX = 0f
        var lastY = 0f
        var lastZ = 0f
        var lastT = 0L
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val now = System.currentTimeMillis()
                if (lastT == 0L) {
                    lastT = now
                    lastX = event.values[0]
                    lastY = event.values[1]
                    lastZ = event.values[2]
                    return
                }
                val dt = (now - lastT).coerceAtLeast(1)
                if (dt < 40) return
                val dx = event.values[0] - lastX
                val dy = event.values[1] - lastY
                val dz = event.values[2] - lastZ
                lastX = event.values[0]
                lastY = event.values[1]
                lastZ = event.values[2]
                lastT = now
                val speed = sqrt(dx * dx + dy * dy + dz * dz) / dt * 1000f
                if (speed > 14f && now - lastShakeMs > 900L) {
                    lastShakeMs = now
                    onShake()
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm.unregisterListener(listener) }
    }
}

@Composable
fun rememberSnowShelfRegistry(): SnowShelfRegistry = remember { SnowShelfRegistry() }
