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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import com.aether.weather.data.AtmosphereState
import com.aether.weather.data.WeatherFeel
import kotlin.math.cos
import kotlin.math.sin

/**
 * Frosted-window overlay for [WeatherFeel.Frost]: edge ice, soft opacity veil,
 * and sparse ice crystals. Hour lists stay readable through the soft center.
 */
@Composable
fun FrostWindowLayer(
    state: AtmosphereState,
    modifier: Modifier = Modifier
) {
    if (state.feel != WeatherFeel.Frost) return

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
        val ice = if (night) Color(0xFFD8E8FF) else Color(0xFFE8F4FF)
        val veil = if (night) 0.28f else 0.38f

        // Soft frosted glass opacity across the pane
        drawRect(Color.White.copy(alpha = veil * 0.45f))

        // Edge frost vignette (heavier at frame)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    ice.copy(alpha = 0.08f),
                    ice.copy(alpha = 0.42f)
                ),
                center = Offset(w * 0.5f, h * 0.45f),
                radius = w * 0.78f
            )
        )
        drawRect(
            brush = Brush.verticalGradient(
                listOf(
                    ice.copy(alpha = 0.50f),
                    Color.Transparent,
                    Color.Transparent,
                    ice.copy(alpha = 0.35f)
                )
            )
        )
        drawRect(
            brush = Brush.horizontalGradient(
                listOf(
                    ice.copy(alpha = 0.40f),
                    Color.Transparent,
                    Color.Transparent,
                    ice.copy(alpha = 0.40f)
                )
            )
        )

        // Dendrite crystals along edges
        val stroke = Stroke(width = 1.6f, cap = StrokeCap.Round)
        val seeds = listOf(
            Offset(w * 0.08f, h * 0.12f),
            Offset(w * 0.92f, h * 0.18f),
            Offset(w * 0.12f, h * 0.78f),
            Offset(w * 0.88f, h * 0.72f),
            Offset(w * 0.22f, h * 0.08f),
            Offset(w * 0.78f, h * 0.90f)
        )
        seeds.forEachIndexed { i, c ->
            val pulse = 0.85f + 0.15f * sin(time * 0.7f + i).toFloat()
            val arm = (28f + i * 4f) * pulse
            for (k in 0 until 6) {
                val a = Math.toRadians(k * 60.0 - 90.0 + i * 7.0)
                val tip = Offset(c.x + cos(a).toFloat() * arm, c.y + sin(a).toFloat() * arm)
                drawLine(ice.copy(alpha = 0.55f), c, tip, stroke.width, StrokeCap.Round)
                val mid = Offset(
                    c.x + cos(a).toFloat() * arm * 0.55f,
                    c.y + sin(a).toFloat() * arm * 0.55f
                )
                val perp = a + Math.PI / 2.0
                val branch = arm * 0.28f
                drawLine(
                    ice.copy(alpha = 0.4f),
                    mid,
                    Offset(mid.x + cos(perp).toFloat() * branch, mid.y + sin(perp).toFloat() * branch),
                    stroke.width * 0.85f,
                    StrokeCap.Round
                )
                drawLine(
                    ice.copy(alpha = 0.4f),
                    mid,
                    Offset(mid.x - cos(perp).toFloat() * branch, mid.y - sin(perp).toFloat() * branch),
                    stroke.width * 0.85f,
                    StrokeCap.Round
                )
            }
        }

        // Feathered ice veins near corners
        val vein = Path().apply {
            moveTo(0f, h * 0.22f)
            cubicTo(w * 0.08f, h * 0.18f, w * 0.12f, h * 0.08f, w * 0.18f, 0f)
        }
        drawPath(vein, ice.copy(alpha = 0.35f), style = Stroke(width = 2.2f, cap = StrokeCap.Round))
        val vein2 = Path().apply {
            moveTo(w, h * 0.28f)
            cubicTo(w * 0.9f, h * 0.22f, w * 0.86f, h * 0.1f, w * 0.78f, 0f)
        }
        drawPath(vein2, ice.copy(alpha = 0.32f), style = Stroke(width = 2f, cap = StrokeCap.Round))
    }
}
