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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.onSizeChanged
import com.aether.weather.data.AtmosphereState
import com.aether.weather.data.WeatherFeel
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Multi-layer drifting cumulus drawn as soft volumes:
 * rounded billows, a darker shaded belly, a lighter crown, and edges that
 * fade into the sky. Sun by day, weaker cool moon light by night.
 * Overcast / rain / snow / storm stay flatter and greyer.
 * Far cloud pales into the horizon; near cloud stays more solid.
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
            density < 0.35f -> (4 + density * 5).toInt().coerceIn(4, 6)
            density < 0.7f -> (5 + density * 5).toInt().coerceIn(5, 8)
            else -> (8 + density * 5).toInt().coerceIn(8, 12)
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
                0 -> 0.14f + rng.nextFloat() * 0.22f
                1 -> 0.24f + rng.nextFloat() * 0.30f
                else -> 0.34f + rng.nextFloat() * 0.32f
            }
            val scaleMul = when (layer) {
                0 -> 0.62f + rng.nextFloat() * 0.28f
                1 -> 0.92f + rng.nextFloat() * 0.38f
                else -> 1.18f + rng.nextFloat() * 0.52f
            }
            clouds += CloudSprite(
                x = rng.nextFloat(),
                y = yBase,
                scale = scaleMul,
                layer = layer,
                seed = rng.nextInt(),
                lobeCount = if (cirrus) 4 + rng.nextInt(2) else 6 + rng.nextInt(3),
                flatness = if (cirrus) 1.85f + rng.nextFloat() * 0.4f else 1.28f + rng.nextFloat() * 0.28f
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
                val baseR = (minOf(w, h) * 0.092f) * c.scale *
                    (if (heavy) 1.10f else 1f) *
                    (0.88f + density * 0.22f)
                val horizon = (cy / h).coerceIn(0f, 1f)
                val layerAlpha = when {
                    night -> when (layer) {
                        0 -> 0.16f + density * 0.10f
                        1 -> 0.24f + density * 0.12f
                        else -> 0.32f + density * 0.14f
                    }
                    else -> when (layer) {
                        0 -> 0.34f + density * 0.12f
                        1 -> 0.52f + density * 0.16f
                        else -> 0.66f + density * 0.18f
                    }
                }.coerceAtMost(if (night) 0.50f else 0.88f)
                // Far cloud softens toward the horizon; near stays more solid.
                val depthFade = when (layer) {
                    0 -> (0.78f - horizon * 0.26f).coerceIn(0.46f, 0.78f)
                    1 -> (0.92f - horizon * 0.10f).coerceIn(0.80f, 0.92f)
                    else -> 1f
                }
                drawSoftCumulus(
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

private data class Billow(
    val center: Offset,
    val radius: Float,
    val shadeBias: Float
)

/**
 * Soft cumulus volume: overlapping rounded billows, shaded underside,
 * lighter crown, and every edge faded to the sky. No hard circle rims.
 */
private fun drawSoftCumulus(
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
    val dx = light.x - center.x
    val dy = light.y - center.y
    val dist = hypot(dx, dy).coerceAtLeast(1f)
    val lx = dx / dist
    val ly = dy / dist
    // Keep some belly/crown contrast even on overcast, but flatten rain/snow/storm.
    val contrast = when {
        flatLid && night -> 0.42f
        flatLid -> 0.48f
        night -> 0.58f
        else -> 1f
    }
    val farSoft = layer == 0
    val halfW = baseR * flatness * (if (cirrus) 1.42f else 1.62f)
    val billows = buildBillows(
        rng = rng,
        center = center,
        baseR = baseR,
        halfW = halfW,
        lobeCount = lobeCount,
        cirrus = cirrus,
        flatLid = flatLid
    )

    // Shared belly wash so the mass has a darker underside before individual lobes.
    val belly = center + Offset(-lx * baseR * 0.08f, baseR * (if (cirrus) 0.10f else 0.22f))
    drawSoftPuff(
        scope = scope,
        center = belly,
        radius = halfW * 0.92f,
        lit = palette.shade,
        body = palette.shade,
        shade = palette.shade,
        alpha = alpha * (if (night) 0.34f else 0.30f) * (if (flatLid) 0.82f else 1f),
        farSoft = true,
        bellyOnly = true
    )

    // Lower shaded billows first, then body, then the lit crown.
    val ordered = billows.sortedByDescending { it.center.y }
    for (billow in ordered) {
        val lobe = billow.center
        val r = billow.radius * if (farSoft) 1.12f else 1f
        val shadeAmt = billow.shadeBias
        val hi = lobe + Offset(
            lx * r * 0.22f * contrast,
            -r * 0.26f + ly * r * 0.10f * contrast
        )
        val bodyTone = lerp(palette.body, palette.shade, shadeAmt * 0.55f)
        val litTone = lerp(palette.lit, palette.body, shadeAmt * 0.35f)
        drawSoftPuff(
            scope = scope,
            center = lobe,
            radius = r,
            lit = litTone,
            body = bodyTone,
            shade = palette.shade,
            alpha = alpha * (0.78f + 0.18f * (1f - shadeAmt)),
            farSoft = farSoft,
            bellyOnly = false
        )
        // Smaller lit wash toward the sun/moon, also fully faded at its own edge.
        if (shadeAmt < 0.55f) {
            drawSoftPuff(
                scope = scope,
                center = hi,
                radius = r * 0.62f,
                lit = palette.lit,
                body = litTone,
                shade = bodyTone,
                alpha = alpha * 0.28f * contrast * (1f - shadeAmt),
                farSoft = true,
                bellyOnly = false
            )
        }
    }

    // Soft crown light along the top of the mass, faded so it never draws a rim.
    if (!cirrus) {
        val crown = center + Offset(lx * halfW * 0.18f * contrast, -baseR * 0.42f)
        drawSoftPuff(
            scope = scope,
            center = crown,
            radius = halfW * 0.62f,
            lit = palette.lit,
            body = palette.lit,
            shade = palette.body,
            alpha = alpha * (if (night) 0.16f else 0.22f) * contrast,
            farSoft = true,
            bellyOnly = false
        )
    }
}

private fun buildBillows(
    rng: Random,
    center: Offset,
    baseR: Float,
    halfW: Float,
    lobeCount: Int,
    cirrus: Boolean,
    flatLid: Boolean
): List<Billow> {
    val billows = ArrayList<Billow>(14)
    val lobes = if (cirrus) lobeCount.coerceIn(4, 5) else lobeCount.coerceIn(6, 8)
    val riseScale = when {
        cirrus -> 0.22f
        flatLid -> 0.32f
        else -> 0.52f
    }
    for (i in 0 until lobes) {
        val t = if (lobes == 1) 0.5f else i / (lobes - 1f)
        val jitterX = (rng.nextFloat() - 0.5f) * 0.10f
        val jitterY = (rng.nextFloat() - 0.5f) * 0.12f
        val ox = (-0.92f + (t + jitterX) * 1.84f) * halfW
        val rise = sin((t.coerceIn(0f, 1f)) * Math.PI.toFloat()) * baseR * riseScale
        val oy = -baseR * 0.08f - rise + jitterY * baseR
        val edge = i == 0 || i == lobes - 1
        val r = baseR * when {
            cirrus -> 0.34f + rng.nextFloat() * 0.12f
            edge -> 0.46f + rng.nextFloat() * 0.10f
            else -> 0.58f + rng.nextFloat() * 0.20f
        }
        billows += Billow(
            center = center + Offset(ox, oy),
            radius = r,
            shadeBias = 0.18f + (1f - sin(t * Math.PI.toFloat())) * 0.22f
        )
    }
    if (!cirrus) {
        // Extra overlapping masses so the silhouette is a volume, not a scalloped row.
        val extras = 3 + rng.nextInt(3)
        repeat(extras) {
            val ox = (rng.nextFloat() - 0.5f) * halfW * 1.35f
            val oy = -baseR * (0.18f + rng.nextFloat() * 0.42f)
            val r = baseR * (0.42f + rng.nextFloat() * 0.28f)
            billows += Billow(
                center = center + Offset(ox, oy),
                radius = r,
                shadeBias = 0.08f + rng.nextFloat() * 0.12f
            )
        }
        // Lower belly lumps, darker and slightly smaller.
        repeat(3) {
            val ox = (rng.nextFloat() - 0.5f) * halfW * 1.20f
            val oy = baseR * (0.10f + rng.nextFloat() * 0.16f)
            val r = baseR * (0.38f + rng.nextFloat() * 0.16f)
            billows += Billow(
                center = center + Offset(ox, oy),
                radius = r,
                shadeBias = 0.62f + rng.nextFloat() * 0.18f
            )
        }
    }
    return billows
}

/**
 * One rounded billow. Radial falloff ends fully transparent so the circle
 * clip never shows as an outline.
 */
private fun drawSoftPuff(
    scope: DrawScope,
    center: Offset,
    radius: Float,
    lit: Color,
    body: Color,
    shade: Color,
    alpha: Float,
    farSoft: Boolean,
    bellyOnly: Boolean
) {
    if (alpha < 0.02f || radius < 1f) return
    val fadeR = radius * if (farSoft) 1.55f else 1.38f
    val core = if (bellyOnly) 0.22f else if (farSoft) 0.42f else 0.58f
    // Fade through the body into the sky. Dark rims on each lobe read as outlines.
    val edge = if (bellyOnly) shade else body
    scope.drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.00f to lit.copy(alpha = alpha * if (bellyOnly) 0.55f else 0.92f),
                0.28f to body.copy(alpha = alpha * core),
                0.58f to lerp(body, shade, if (bellyOnly) 0.15f else 0.18f)
                    .copy(alpha = alpha * if (farSoft) 0.20f else 0.28f),
                0.82f to edge.copy(alpha = alpha * if (farSoft) 0.05f else 0.08f),
                1.00f to edge.copy(alpha = 0f)
            ),
            center = center,
            radius = fadeR
        ),
        radius = fadeR,
        center = center
    )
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
            body = Color(0xFF3A4256),
            lit = Color(0xFF66708A),
            shade = Color(0xFF1C2230)
        )
        night -> CloudPalette(
            body = Color(0xFF465068),
            lit = Color(0xFF8490AE),
            shade = Color(0xFF242A3C)
        )
        heavy || flatLid -> CloudPalette(
            body = Color(0xFFB0B8C2),
            lit = Color(0xFFD4DAE0),
            shade = Color(0xFF6A7380)
        )
        cirrus -> CloudPalette(
            body = Color(0xFFE4EAF2),
            lit = Color(0xFFF6F8FB),
            shade = Color(0xFFB0BCCE)
        )
        else -> CloudPalette(
            // Soft blue-grey volume on Aether skies; not Cielo’s photographic palette.
            body = Color(0xFFD2DCE6),
            lit = Color(0xFFF3F6F8),
            shade = Color(0xFF7E8C9C)
        )
    }
    val hazeAmt = when (layer) {
        0 -> 0.32f + horizon * 0.22f
        1 -> 0.10f + horizon * 0.08f
        else -> 0f
    }
    if (hazeAmt <= 0.01f) return raw
    val haze = when {
        night -> Color(0xFF6A7388)
        heavy || flatLid -> Color(0xFFD0D5DC)
        else -> Color(0xFFE8EEF2)
    }
    return CloudPalette(
        body = lerp(raw.body, haze, hazeAmt),
        lit = lerp(raw.lit, haze, hazeAmt * 0.7f),
        shade = lerp(raw.shade, haze, hazeAmt * 0.45f)
    )
}
