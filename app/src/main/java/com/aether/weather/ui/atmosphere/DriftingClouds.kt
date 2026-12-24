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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.onSizeChanged
import com.aether.weather.data.AtmosphereState
import com.aether.weather.data.WeatherFeel
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Multi-layer drifting cumulus lit as volumes:
 * sun by day, weaker cool moon light by night, flatter grey lids for
 * overcast / rain / snow / storm. Far cloud pales into the horizon;
 * near cloud stays more solid. Structured flat base + crown — not blobs.
 */
@Composable
fun DriftingCloudLayer(
    state: AtmosphereState,
    lightX: Float,
    lightY: Float,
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
            sim.draw(this, lightX, lightY)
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
    private var feel = WeatherFeel.Cloudy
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
        this.feel = feel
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
                0 -> 0.16f + rng.nextFloat() * 0.20f
                1 -> 0.26f + rng.nextFloat() * 0.28f
                else -> 0.36f + rng.nextFloat() * 0.30f
            }
            val scaleMul = when (layer) {
                0 -> 0.50f + rng.nextFloat() * 0.22f
                1 -> 0.75f + rng.nextFloat() * 0.35f
                else -> 1.00f + rng.nextFloat() * 0.48f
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

    fun draw(scope: DrawScope, lightX: Float, lightY: Float) {
        if (!isActive()) return
        val w = scope.size.width
        val h = scope.size.height
        val flatLid = heavy || feel == WeatherFeel.Rain || feel == WeatherFeel.Snow ||
            feel == WeatherFeel.Storm || feel == WeatherFeel.Blizzard ||
            (feel == WeatherFeel.Cloudy && density >= 0.72f)
        for (layer in 0..2) {
            for (c in clouds) {
                if (c.layer != layer) continue
                val cx = c.x * w
                val cy = c.y * h
                val baseR = (minOf(w, h) * 0.075f) * c.scale *
                    (if (heavy) 1.12f else 1f) *
                    (0.85f + density * 0.25f)
                val horizon = (cy / h).coerceIn(0f, 1f)
                val layerAlpha = when {
                    night -> when (layer) {
                        0 -> 0.18f + density * 0.10f
                        1 -> 0.26f + density * 0.12f
                        else -> 0.34f + density * 0.14f
                    }
                    else -> when (layer) {
                        0 -> 0.32f + density * 0.12f
                        1 -> 0.50f + density * 0.18f
                        else -> 0.64f + density * 0.22f
                    }
                }.coerceAtMost(if (night) 0.52f else 0.90f)
                // Far cloud softens toward the horizon; near stays more solid.
                val depthFade = when (layer) {
                    0 -> (0.82f - horizon * 0.28f).coerceIn(0.48f, 0.82f)
                    1 -> (0.94f - horizon * 0.10f).coerceIn(0.82f, 0.94f)
                    else -> 1f
                }
                drawLitCumulus(
                    scope = scope,
                    center = Offset(cx, cy),
                    baseR = baseR,
                    lobeCount = c.lobeCount,
                    seed = c.seed,
                    flatness = c.flatness,
                    alpha = layerAlpha * depthFade,
                    night = night,
                    heavy = heavy,
                    cirrus = cirrus,
                    flatLid = flatLid,
                    layer = layer,
                    light = Offset(lightX * w, lightY * h),
                    horizon = horizon
                )
            }
        }
    }
}

/**
 * Structured cumulus volume: flat readable base, crown lobes,
 * light face toward the sun/moon and a cooler shade face opposite.
 */
private fun drawLitCumulus(
    scope: DrawScope,
    center: Offset,
    baseR: Float,
    lobeCount: Int,
    seed: Int,
    flatness: Float,
    alpha: Float,
    night: Boolean,
    heavy: Boolean,
    cirrus: Boolean,
    flatLid: Boolean,
    layer: Int,
    light: Offset,
    horizon: Float
) {
    if (alpha < 0.04f) return
    val rng = Random(seed)
    val palette = cloudPalette(night, heavy, cirrus, flatLid, layer, horizon)
    val body = palette.body
    val lit = palette.lit
    val shade = palette.shade

    val dx = light.x - center.x
    val dy = light.y - center.y
    val dist = hypot(dx, dy).coerceAtLeast(1f)
    val lx = dx / dist
    val ly = dy / dist
    // Directional contrast: full on partly-cloudy day; weaker at night;
    // overcast / rain / snow / storm stay flatter.
    val contrast = when {
        flatLid && night -> 0.34f
        flatLid -> 0.28f
        night -> 0.50f
        else -> 1f
    }
    val lightShift = baseR * (if (cirrus) 0.22f else 0.38f) * contrast

    val halfW = baseR * flatness * (if (cirrus) 1.35f else 1.55f)
    val bankH = baseR * (if (cirrus) 0.32f else 0.42f)
    val farSoft = layer == 0

    // Underside shade, pushed away from the light so the belly reads as volume.
    scope.drawOval(
        color = shade.copy(alpha = alpha * (if (night) 0.58f else 0.52f) * (if (flatLid) 0.85f else 1f)),
        topLeft = Offset(
            center.x - halfW * 0.95f - lx * lightShift * 0.35f,
            center.y - bankH * 0.05f - ly * lightShift * 0.15f + bankH * 0.12f
        ),
        size = Size(halfW * 1.9f, bankH * 1.2f)
    )

    // Body bank — horizontal light-to-shade plus a readable flat base.
    scope.drawOval(
        brush = Brush.linearGradient(
            colors = listOf(
                lit.copy(alpha = alpha * (0.55f + 0.28f * contrast)),
                body.copy(alpha = alpha * 0.90f),
                shade.copy(alpha = alpha * (0.62f + 0.12f * (1f - contrast)))
            ),
            start = Offset(center.x + lx * halfW, center.y + ly * bankH),
            end = Offset(center.x - lx * halfW, center.y - ly * bankH + bankH)
        ),
        topLeft = Offset(center.x - halfW * 0.88f, center.y - bankH * 0.55f),
        size = Size(halfW * 1.76f, bankH * 1.35f)
    )

    // Flat base strip so the cumulus sits on a line, not a puff.
    if (!cirrus) {
        scope.drawOval(
            brush = Brush.verticalGradient(
                colors = listOf(
                    shade.copy(alpha = alpha * 0.15f),
                    shade.copy(alpha = alpha * (if (flatLid) 0.55f else 0.72f))
                ),
                startY = center.y + bankH * 0.15f,
                endY = center.y + bankH * 0.95f
            ),
            topLeft = Offset(center.x - halfW * 0.82f, center.y + bankH * 0.18f),
            size = Size(halfW * 1.64f, bankH * 0.72f)
        )
    }

    val lobes = if (cirrus) lobeCount.coerceIn(3, 4) else lobeCount.coerceIn(5, 7)
    for (i in 0 until lobes) {
        val t = if (lobes == 1) 0.5f else i / (lobes - 1f)
        val jitter = (rng.nextFloat() - 0.5f) * 0.06f
        val ox = (-0.85f + (t + jitter) * 1.7f) * halfW * 0.92f
        val rise = sin(t * Math.PI.toFloat()) * baseR * (if (cirrus) 0.35f else 0.55f)
        val oy = -bankH * 0.35f - rise
        val r = baseR * when {
            cirrus -> 0.28f + rng.nextFloat() * 0.12f
            i == 0 || i == lobes - 1 -> 0.38f + rng.nextFloat() * 0.1f
            else -> 0.48f + rng.nextFloat() * 0.18f
        }
        val lobe = center + Offset(ox, oy)
        val lobeR = if (farSoft) r * 1.08f else r

        // Shade mass on the anti-light side
        scope.drawCircle(
            color = shade.copy(alpha = alpha * (0.28f + 0.18f * contrast)),
            radius = lobeR * 0.96f,
            center = lobe + Offset(-lx * lobeR * 0.28f, -ly * lobeR * 0.22f + lobeR * 0.22f)
        )
        // Body with the highlight origin shifted toward the light
        val hi = lobe + Offset(lx * lobeR * 0.32f * contrast, ly * lobeR * 0.28f * contrast - lobeR * 0.12f)
        scope.drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    lit.copy(alpha = alpha * (0.55f + 0.40f * contrast)),
                    body.copy(alpha = alpha * 0.92f),
                    body.copy(alpha = alpha * if (farSoft) 0.08f else 0.18f)
                ),
                center = hi,
                radius = lobeR * if (farSoft) 1.35f else 1.18f
            ),
            radius = lobeR,
            center = lobe
        )
        // Lit rim on the sun/moon face
        if (contrast > 0.3f) {
            scope.drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        lit.copy(alpha = alpha * (if (night) 0.32f else 0.78f) * contrast),
                        lit.copy(alpha = 0f)
                    ),
                    center = lobe + Offset(lx * lobeR * 0.42f, ly * lobeR * 0.38f - lobeR * 0.18f),
                    radius = lobeR * 0.62f
                ),
                radius = lobeR * 0.52f,
                center = lobe + Offset(lx * lobeR * 0.22f, ly * lobeR * 0.18f - lobeR * 0.22f)
            )
        }
    }

    if (!cirrus) {
        for (side in listOf(-1f, 1f)) {
            val ox = side * halfW * 0.72f
            val r = baseR * 0.4f
            val sideLit = (side * lx) > 0f
            val tone = if (sideLit) lit else shade
            scope.drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        tone.copy(alpha = alpha * if (sideLit) 0.55f + 0.25f * contrast else 0.55f),
                        body.copy(alpha = alpha * 0.35f),
                        body.copy(alpha = 0f)
                    ),
                    center = center + Offset(ox + lx * r * 0.2f, -bankH * 0.1f),
                    radius = r * 1.3f
                ),
                radius = r,
                center = center + Offset(ox, -bankH * 0.05f)
            )
        }
    }
}

private data class CloudPalette(val body: Color, val lit: Color, val shade: Color)

private fun cloudPalette(
    night: Boolean,
    heavy: Boolean,
    cirrus: Boolean,
    flatLid: Boolean,
    layer: Int,
    horizon: Float
): CloudPalette {
    val raw = when {
        night && (heavy || flatLid) -> CloudPalette(
            body = Color(0xFF3A4054),
            lit = Color(0xFF6A738C),
            shade = Color(0xFF222634)
        )
        night -> CloudPalette(
            body = Color(0xFF4A5168),
            lit = Color(0xFF8A96B4), // cool moonlit face
            shade = Color(0xFF2C3244)
        )
        heavy || flatLid -> CloudPalette(
            body = Color(0xFFA4ACB8),
            lit = Color(0xFFC8CED6),
            shade = Color(0xFF6C7484)
        )
        cirrus -> CloudPalette(
            body = Color(0xFFF4F8FF),
            lit = Color(0xFFFFFFFF),
            shade = Color(0xFFB7C2D4)
        )
        else -> CloudPalette(
            body = Color(0xFFF0F4FA),
            lit = Color(0xFFFFF8EE), // warm sunlit crown
            shade = Color(0xFF8E9AAE)
        )
    }
    // Far layer picks up horizon haze: paler by day, slightly lifted at night.
    val hazeAmt = when (layer) {
        0 -> 0.28f + horizon * 0.22f
        1 -> 0.08f + horizon * 0.08f
        else -> 0f
    }
    if (hazeAmt <= 0.01f) return raw
    val haze = when {
        night -> Color(0xFF6A7388)
        heavy || flatLid -> Color(0xFFD0D5DC)
        else -> Color(0xFFF7F4EE)
    }
    return CloudPalette(
        body = lerp(raw.body, haze, hazeAmt),
        lit = lerp(raw.lit, haze, hazeAmt * 0.7f),
        shade = lerp(raw.shade, haze, hazeAmt * 0.45f)
    )
}
