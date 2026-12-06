package com.aether.weather.ui.atmosphere

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.aether.weather.data.AtmosphereState
import com.aether.weather.data.WeatherFeel
import kotlin.math.sin

/**
 * Soft multi-layer mist for Fog atmospheres — no frame/controls, gentle horizontal drift.
 */
@Composable
fun FogMistLayer(
    state: AtmosphereState,
    modifier: Modifier = Modifier
) {
    if (state.feel != WeatherFeel.Fog) return

    var frameTick by remember { mutableIntStateOf(0) }
    var time by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last == 0L) last = now
                val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.048f)
                last = now
                time += dt
                frameTick++
            }
        }
    }

    val tick = frameTick
    val night = state.isNight
    Canvas(modifier.fillMaxSize()) {
        if (tick < 0 || size.width < 1f) return@Canvas
        val w = size.width
        val h = size.height
        val baseAlpha = if (night) 0.22f else 0.38f

        // Soft overall veil
        drawRect(
            brush = Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = baseAlpha * 0.35f),
                    Color.White.copy(alpha = baseAlpha * 0.55f),
                    Color.White.copy(alpha = baseAlpha * 0.85f)
                )
            )
        )

        // Drifting mist bands (far → near)
        for (i in 0 until 5) {
            val phase = time * (0.12f + i * 0.03f) + i * 1.7f
            val drift = sin(phase) * (28f + i * 10f) + time * (6f + i * 3f) % (w * 0.4f)
            val y = h * (0.28f + i * 0.12f) + sin(phase * 0.7f) * 10f
            val bandH = h * (0.10f + i * 0.015f)
            val alpha = (if (night) 0.18f else 0.32f) + i * 0.04f
            drawRect(
                brush = Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = alpha * 0.55f),
                        Color.White.copy(alpha = alpha),
                        Color.White.copy(alpha = alpha * 0.55f),
                        Color.Transparent
                    )
                ),
                topLeft = Offset(-w * 0.2f + drift, y),
                size = Size(w * 1.4f, bandH)
            )
        }

        // Ground-hugging denser mist
        drawRect(
            brush = Brush.verticalGradient(
                listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = if (night) 0.28f else 0.48f)
                )
            ),
            topLeft = Offset(0f, h * 0.62f),
            size = Size(w, h * 0.38f)
        )
    }
}
