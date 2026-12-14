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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.onSizeChanged
import com.aether.weather.data.AtmosphereState
import com.aether.weather.data.WeatherFeel
import kotlin.math.sin
import kotlin.random.Random

/**
 * Sky Window–inspired drifting cumulus:
 * far / mid / near parallax, structured multi-lobe silhouette (flat base + crown),
 * lit tops / shaded underbelly. Density + wind from forecast.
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
    val lobeCount: Int,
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
                lobeCount = if (cirrus) 3 + rng.nextInt(2) else 5 + rng.nextInt(3),
                flatness = if (cirrus) 1.7f + rng.nextFloat() * 0.35f else 1.15f + rng.nextFloat() * 0.2f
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
        for (layer in 0..2) {
            for (c in clouds) {
                if (c.layer != layer) continue
                val cx = c.x * w
                val cy = c.y * h
                val baseR = (minOf(w, h) * 0.075f) * c.scale *
                    (if (heavy) 1.12f else 1f) *
                    (0.85f + density * 0.25f)
                val layerAlpha = when {
                    night -> when (layer) {
                        0 -> 0.22f + density * 0.12f
                        1 -> 0.28f + density * 0.14f
                        else -> 0.34f + density * 0.16f
                    }
                    else -> when (layer) {
                        0 -> 0.42f + density * 0.16f
                        1 -> 0.52f + density * 0.20f
                        else -> 0.62f + density * 0.24f
                    }
                }.coerceAtMost(if (night) 0.55f else 0.92f)
                drawCumulus(
                    scope = scope,
                    center = Offset(cx, cy),
                    baseR = baseR,
                    lobeCount = c.lobeCount,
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

/**
 * Structured cumulus: wide flat bank + crown lobes (not a ring of soft circles).
 */
private fun drawCumulus(
    scope: DrawScope,
    center: Offset,
    baseR: Float,
    lobeCount: Int,
    seed: Int,
    flatness: Float,
    alpha: Float,
    night: Boolean,
    heavy: Boolean,
    cirrus: Boolean
) {
    val rng = Random(seed)
    val body = when {
        night && heavy -> Color(0xFF3A4054)
        night -> Color(0xFF4A5168)
        heavy -> Color(0xFFA8B0C4)
        cirrus -> Color(0xFFF4F8FF)
        else -> Color(0xFFF0F4FA)
    }
    val lit = when {
        night -> Color(0xFF7A8298)
        heavy -> Color(0xFFD5DBE8)
        else -> Color(0xFFFFFFFF)
    }
    val shade = when {
        night && heavy -> Color(0xFF222634)
        night -> Color(0xFF2C3244)
        heavy -> Color(0xFF6E7690)
        else -> Color(0xFF9AA4B8)
    }

    val halfW = baseR * flatness * (if (cirrus) 1.35f else 1.55f)
    val bankH = baseR * (if (cirrus) 0.32f else 0.42f)

    // --- Underside shade strip (flat belly) ---
    scope.drawOval(
        color = shade.copy(alpha = alpha * (if (night) 0.55f else 0.5f)),
        topLeft = Offset(center.x - halfW * 0.95f, center.y - bankH * 0.15f),
        size = Size(halfW * 1.9f, bankH * 1.15f)
    )

    // --- Body bank (wide oval core) ---
    scope.drawOval(
        brush = Brush.verticalGradient(
            colors = listOf(
                body.copy(alpha = alpha * 0.92f),
                body.copy(alpha = alpha * 0.75f),
                shade.copy(alpha = alpha * 0.55f)
            ),
            startY = center.y - bankH,
            endY = center.y + bankH * 0.85f
        ),
        topLeft = Offset(center.x - halfW * 0.88f, center.y - bankH * 0.55f),
        size = Size(halfW * 1.76f, bankH * 1.35f)
    )

    // --- Crown lobes along the top ridge (deterministic silhouette) ---
    val lobes = if (cirrus) lobeCount.coerceIn(3, 4) else lobeCount.coerceIn(5, 7)
    for (i in 0 until lobes) {
        val t = if (lobes == 1) 0.5f else i / (lobes - 1f)
        // Slight uneven spacing for organic crown
        val jitter = (rng.nextFloat() - 0.5f) * 0.06f
        val ox = (-0.85f + (t + jitter) * 1.7f) * halfW * 0.92f
        // End lobes sit lower; center lobes rise (classic cumulus mound)
        val rise = sin(t * Math.PI.toFloat()) * baseR * (if (cirrus) 0.35f else 0.55f)
        val oy = -bankH * 0.35f - rise
        val r = baseR * when {
            cirrus -> 0.28f + rng.nextFloat() * 0.12f
            i == 0 || i == lobes - 1 -> 0.38f + rng.nextFloat() * 0.1f
            else -> 0.48f + rng.nextFloat() * 0.18f
        }
        // Shade lower half of lobe
        scope.drawCircle(
            color = shade.copy(alpha = alpha * 0.35f),
            radius = r * 0.95f,
            center = center + Offset(ox, oy + r * 0.35f)
        )
        // Body lobe
        scope.drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    body.copy(alpha = alpha * 0.98f),
                    body.copy(alpha = alpha * 0.7f),
                    body.copy(alpha = alpha * 0.15f)
                ),
                center = center + Offset(ox, oy - r * 0.2f),
                radius = r * 1.2f
            ),
            radius = r,
            center = center + Offset(ox, oy)
        )
        // Lit crown highlight
        if (!night || !cirrus) {
            scope.drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        lit.copy(alpha = alpha * (if (night) 0.28f else 0.72f)),
                        lit.copy(alpha = 0f)
                    ),
                    center = center + Offset(ox - r * 0.12f, oy - r * 0.45f),
                    radius = r * 0.65f
                ),
                radius = r * 0.55f,
                center = center + Offset(ox - r * 0.1f, oy - r * 0.4f)
            )
        }
    }

    // Soft side bolsters so the bank doesn’t look like a single oval
    if (!cirrus) {
        for (side in listOf(-1f, 1f)) {
            val ox = side * halfW * 0.72f
            val r = baseR * 0.4f
            scope.drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        body.copy(alpha = alpha * 0.85f),
                        body.copy(alpha = 0f)
                    ),
                    center = center + Offset(ox, -bankH * 0.1f),
                    radius = r * 1.3f
                ),
                radius = r,
                center = center + Offset(ox, -bankH * 0.05f)
            )
        }
    }
}
