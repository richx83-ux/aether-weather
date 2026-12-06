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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.onSizeChanged
import com.aether.weather.data.AtmosphereState
import com.aether.weather.data.WeatherFeel
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Sky Window–inspired drifting cumulus:
 * far / mid / near parallax layers, soft puffs with lit tops + shaded underbelly.
 * Density + wind from forecast; sits under rain/snow particles.
 */
@Composable
fun DriftingCloudLayer(
    state: AtmosphereState,
    modifier: Modifier = Modifier
) {
    if (state.cloudDensity < 0.04f) return

    val sim = remember { CloudField() }
    var frameTick by remember { mutableIntStateOf(0) }
    var widthPx by remember { mutableFloatStateOf(0f) }
    var heightPx by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(
        state.cloudDensity,
        state.windStrength,
        state.heavyClouds,
        state.isNight,
        state.feel
    ) {
        sim.configure(
            density = state.cloudDensity,
            wind = state.windStrength,
            heavy = state.heavyClouds,
            night = state.isNight,
            feel = state.feel
        )
    }

    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last == 0L) last = now
                val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.048f)
                last = now
                if (widthPx > 1f && heightPx > 1f && sim.isActive()) {
                    sim.step(dt, widthPx, heightPx)
                    frameTick++
                }
            }
        }
    }

    val tick = frameTick
    Canvas(
        modifier
            .fillMaxSize()
            .onSizeChanged { sz ->
                widthPx = sz.width.toFloat()
                heightPx = sz.height.toFloat()
            }
    ) {
        if (tick >= 0 && size.width > 1f) {
            sim.draw(this)
        }
    }
}

private class CloudSprite(
    var x: Float,
    var y: Float,
    var scale: Float,
    val layer: Int,
    val seed: Int,
    val puffCount: Int,
    val flatness: Float
)

private class CloudField {
    private val clouds = ArrayList<CloudSprite>(18)
    private var density = 0f
    private var wind = 0.25f
    private var heavy = false
    private var night = false
    private var cirrus = false
    private var layoutKey = ""

    fun isActive(): Boolean = density >= 0.04f

    fun configure(
        density: Float,
        wind: Float,
        heavy: Boolean,
        night: Boolean,
        feel: WeatherFeel
    ) {
        this.density = density.coerceIn(0f, 1f)
        this.wind = wind.coerceIn(0.05f, 1f)
        this.heavy = heavy
        this.night = night
        this.cirrus = feel == WeatherFeel.Clear || feel == WeatherFeel.Night
        // Rebuild sprites when cover / style changes (preview switches, day swipe).
        val key = "${(this.density * 20).toInt()}|$heavy|$night|$cirrus|${feel.name}"
        if (key != layoutKey) {
            layoutKey = key
            rebuild()
        }
    }

    private fun rebuild() {
        val want = when {
            density < 0.04f -> 0
            cirrus -> (3 + density * 4).toInt().coerceIn(3, 5)
            density < 0.35f -> (4 + density * 6).toInt().coerceIn(4, 7)
            density < 0.7f -> (7 + density * 6).toInt().coerceIn(7, 11)
            else -> (10 + density * 6).toInt().coerceIn(10, 14)
        }
        clouds.clear()
        val rng = Random(42 + (density * 100).toInt() + if (heavy) 17 else 0)
        repeat(want) { i ->
            val layer = when {
                cirrus -> 0
                i % 5 == 0 -> 0
                i % 5 <= 2 -> 1
                else -> 2
            }
            val yBase = when (layer) {
                0 -> 0.18f + rng.nextFloat() * 0.22f
                1 -> 0.26f + rng.nextFloat() * 0.28f
                else -> 0.34f + rng.nextFloat() * 0.30f
            }
            val scaleMul = when (layer) {
                0 -> 0.55f + rng.nextFloat() * 0.25f
                1 -> 0.75f + rng.nextFloat() * 0.35f
                else -> 0.95f + rng.nextFloat() * 0.45f
            }
            clouds += CloudSprite(
                x = rng.nextFloat(),
                y = yBase,
                scale = scaleMul,
                layer = layer,
                seed = rng.nextInt(),
                puffCount = if (cirrus) 3 + rng.nextInt(2) else 4 + rng.nextInt(3),
                flatness = if (cirrus) 1.55f + rng.nextFloat() * 0.4f else 1f
            )
        }
    }

    fun step(dt: Float, w: Float, h: Float) {
        if (!isActive() || w < 1f) return
        val base = (18f + wind * 55f) * dt
        for (c in clouds) {
            val speed = when (c.layer) {
                0 -> base * 0.35f
                1 -> base * 0.7f
                else -> base * 1.15f
            }
            c.x += speed / w
            if (c.x > 1.35f) c.x -= 2.5f
            if (c.x < -1.35f) c.x += 2.5f
        }
    }

    fun draw(scope: DrawScope) {
        if (!isActive()) return
        val w = scope.size.width
        val h = scope.size.height
        // Draw far → near for correct overlap.
        for (layer in 0..2) {
            for (c in clouds) {
                if (c.layer != layer) continue
                val cx = c.x * w
                val cy = c.y * h
                val baseR = (minOf(w, h) * 0.07f) * c.scale *
                    (if (heavy) 1.12f else 1f) *
                    (0.85f + density * 0.25f)
                val layerAlpha = when (layer) {
                    0 -> 0.38f + density * 0.18f
                    1 -> 0.48f + density * 0.22f
                    else -> 0.58f + density * 0.28f
                }.coerceAtMost(0.92f)
                drawCumulus(
                    scope = scope,
                    center = Offset(cx, cy),
                    baseR = baseR,
                    puffCount = c.puffCount,
                    seed = c.seed,
                    flatness = c.flatness,
                    alpha = layerAlpha,
                    night = night,
                    heavy = heavy,
                    cirrus = cirrus
                )
            }
        }
    }
}

private fun drawCumulus(
    scope: DrawScope,
    center: Offset,
    baseR: Float,
    puffCount: Int,
    seed: Int,
    flatness: Float,
    alpha: Float,
    night: Boolean,
    heavy: Boolean,
    cirrus: Boolean
) {
    val rng = Random(seed)
    val body = when {
        night && heavy -> Color(0xFF6E7690)
        night -> Color(0xFF8A92A8)
        heavy -> Color(0xFFA8B0C4)
        cirrus -> Color(0xFFF4F8FF)
        else -> Color(0xFFF2F5FA)
    }
    val lit = when {
        night -> Color(0xFFB0B8CC)
        heavy -> Color(0xFFD5DBE8)
        else -> Color(0xFFFFFFFF)
    }
    val shade = when {
        night && heavy -> Color(0xFF4A5166)
        night -> Color(0xFF5C6478)
        heavy -> Color(0xFF7E869A)
        else -> Color(0xFFB8C0D0)
    }

    // Soft underbelly first (shadow)
    for (i in 0 until puffCount) {
        val ang = (i / puffCount.toFloat()) * Math.PI.toFloat() * 2f + rng.nextFloat()
        val ox = cos(ang) * baseR * 0.55f * flatness * (0.7f + rng.nextFloat() * 0.5f)
        val oy = sin(ang) * baseR * 0.28f + baseR * 0.22f
        val r = baseR * (0.42f + rng.nextFloat() * 0.28f) * (if (cirrus) 0.85f else 1f)
        scope.drawCircle(
            color = shade.copy(alpha = alpha * 0.42f),
            radius = r,
            center = center + Offset(ox, oy)
        )
    }

    // Body puffs
    for (i in 0 until puffCount) {
        val ang = (i / puffCount.toFloat()) * Math.PI.toFloat() * 2f + 0.4f + rng.nextFloat()
        val ox = cos(ang) * baseR * 0.5f * flatness * (0.65f + rng.nextFloat() * 0.55f)
        val oy = sin(ang) * baseR * 0.32f * (0.4f + rng.nextFloat() * 0.4f)
        val r = baseR * (0.48f + rng.nextFloat() * 0.32f)
        scope.drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    body.copy(alpha = alpha * 0.95f),
                    body.copy(alpha = alpha * 0.55f),
                    body.copy(alpha = 0f)
                ),
                center = center + Offset(ox, oy - r * 0.15f),
                radius = r * 1.15f
            ),
            radius = r,
            center = center + Offset(ox, oy)
        )
    }

    // Lit tops
    if (!cirrus || !night) {
        val tops = if (cirrus) 2 else (puffCount / 2).coerceAtLeast(2)
        for (i in 0 until tops) {
            val ox = (i - tops / 2f) * baseR * 0.35f * flatness +
                (rng.nextFloat() - 0.5f) * baseR * 0.15f
            val oy = -baseR * (0.35f + rng.nextFloat() * 0.2f)
            val r = baseR * (0.28f + rng.nextFloat() * 0.18f)
            scope.drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        lit.copy(alpha = alpha * (if (night) 0.35f else 0.7f)),
                        lit.copy(alpha = 0f)
                    ),
                    center = center + Offset(ox, oy),
                    radius = r
                ),
                radius = r,
                center = center + Offset(ox, oy)
            )
        }
    }
}
