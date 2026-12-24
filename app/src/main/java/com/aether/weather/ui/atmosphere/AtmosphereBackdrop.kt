package com.aether.weather.ui.atmosphere

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.aether.weather.data.AtmospherePalette
import com.aether.weather.data.AtmosphereState
import com.aether.weather.data.WeatherFeel
import com.aether.weather.ui.theme.Cloud0
import com.aether.weather.ui.theme.Cloud100
import com.aether.weather.ui.theme.Cloud33
import com.aether.weather.ui.theme.Cloud67
import com.aether.weather.ui.theme.Cruising0
import com.aether.weather.ui.theme.Cruising100
import com.aether.weather.ui.theme.Cruising33
import com.aether.weather.ui.theme.Cruising67
import com.aether.weather.ui.theme.Strato0
import com.aether.weather.ui.theme.Strato100
import com.aether.weather.ui.theme.Strato33
import com.aether.weather.ui.theme.Strato67
import com.aether.weather.ui.theme.Sunrise0
import com.aether.weather.ui.theme.Sunrise100
import com.aether.weather.ui.theme.Sunrise33
import com.aether.weather.ui.theme.Sunrise67
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AtmosphereBackdrop(
    state: AtmosphereState,
    modifier: Modifier = Modifier,
    /** Persisted setting: pulse device torch with storm lightning (default off). */
    flashTorchWithLightning: Boolean = false
) {
    val colors = paletteColors(state.palette, night = state.isNight || state.feel == WeatherFeel.Night)
    val c0 by animateColorAsState(colors[0], tween(900), label = "sky0")
    val c1 by animateColorAsState(colors[1], tween(900), label = "sky1")
    val c2 by animateColorAsState(colors[2], tween(900), label = "sky2")
    val c3 by animateColorAsState(colors[3], tween(900), label = "sky3")

    val transition = rememberInfiniteTransition(label = "atm")
    val floatY by transition.animateFloat(
        initialValue = 0f,
        targetValue = -10f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float"
    )
    val rainPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rain"
    )
    val flash by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "flash"
    )
    val rayPulse by transition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(3800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "rays"
    )
    val sunOrbit by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(42000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sunOrbit"
    )
    val sunBreath by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(4600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sunBreath"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(c0, c1, c2, c3)))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            // Night must read clearly darker than day (deepen over palette stops).
            val dim = when {
                state.isNight || state.feel == WeatherFeel.Night -> 0.34f
                state.dimSky -> 0.72f
                else -> 1f
            }
            if (dim < 1f) {
                drawRect(Color.Black.copy(alpha = 1f - dim))
            }

            if (state.isNight || state.feel == WeatherFeel.Night) {
                drawNightSky(
                    floatY = floatY,
                    twinklePhase = rainPhase,
                    showMoon = state.feel == WeatherFeel.Night ||
                        state.feel == WeatherFeel.Clear ||
                        state.feel == WeatherFeel.WarmPartly ||
                        state.feel == WeatherFeel.Fog ||
                        state.feel == WeatherFeel.Frost,
                    starAlpha = if (state.heavyClouds || state.cloudDensity > 0.55f) 0.22f else 0.55f
                )
            }

            when (state.feel) {
                WeatherFeel.Clear -> if (!state.isNight) {
                    val orbitRad = Math.toRadians(sunOrbit.toDouble())
                    val sunCenter = Offset(
                        size.width * (0.76f + 0.04f * cos(orbitRad).toFloat()),
                        size.height * (0.20f + 0.025f * sin(orbitRad).toFloat()) + floatY
                    )
                    drawSoftSunRays(
                        sunCenter = sunCenter,
                        pulse = rayPulse,
                        strength = 0.78f,
                        rotationDeg = sunOrbit * 0.35f,
                        rayCount = 10
                    )
                    val glow = 78f * sunBreath
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFFBF0),
                                Color(0xFFFFE29A),
                                Color(0xFFFFC060).copy(alpha = 0f)
                            ),
                            center = sunCenter,
                            radius = glow
                        ),
                        radius = glow,
                        center = sunCenter
                    )
                    drawCircle(
                        color = Color(0xFFFFF3C8).copy(alpha = 0.55f + 0.25f * ((sunBreath - 0.94f) / 0.14f)),
                        radius = 18f * sunBreath,
                        center = sunCenter
                    )
                }
                WeatherFeel.WarmPartly -> if (!state.isNight) {
                    val sunCenter = Offset(size.width * 0.22f, size.height * 0.58f + floatY)
                    drawSoftSunRays(sunCenter, rayPulse, strength = 0.42f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFF8E8),
                                Color(0xFFFFD9A0),
                                Color(0xFFFFB070).copy(alpha = 0f)
                            ),
                            center = sunCenter,
                            radius = 80f
                        ),
                        radius = 80f,
                        center = sunCenter
                    )
                    drawRect(
                        brush = Brush.verticalGradient(
                            listOf(Color.Transparent, Color(0x73FFB48C), Color(0x8CE78DA5))
                        ),
                        topLeft = Offset(0f, size.height * 0.7f),
                        size = Size(size.width, size.height * 0.3f)
                    )
                }
                WeatherFeel.Fog,
                WeatherFeel.Frost,
                WeatherFeel.Cloudy,
                WeatherFeel.Rain,
                WeatherFeel.Snow,
                WeatherFeel.Blizzard,
                WeatherFeel.Storm,
                WeatherFeel.Night -> Unit
            }

            if (state.feel == WeatherFeel.Storm) {
                drawRect(Color(0x40283250))
                val bolt = when {
                    flash in 0.88f..0.91f -> 0.55f
                    flash in 0.93f..0.95f -> 0.7f
                    else -> 0f
                }
                if (bolt > 0f) {
                    // Sky flash plus visible strike strokes (not flash alone).
                    drawRect(Color.White.copy(alpha = bolt * 0.55f))
                    drawStormLightningBolts(alpha = bolt)
                }
            }
        }

        // Multi-layer drifting cumulus, lit from the sun or moon (under precip).
        val cloudLight = cloudLightFor(state)
        DriftingCloudLayer(
            state = state,
            lightX = cloudLight.first,
            lightY = cloudLight.second,
            modifier = Modifier.fillMaxSize()
        )

        // Soft mist bands for fog codes (above light clouds, under precip).
        FogMistLayer(state = state, modifier = Modifier.fillMaxSize())

        // Frosted window for cold/frost feel.
        FrostWindowLayer(state = state, modifier = Modifier.fillMaxSize())

        // Wind-angled streaks + glass beads / snow flakes over sky.
        PrecipParticleLayer(state = state, modifier = Modifier.fillMaxSize())
    }

    StormTorchSync(
        feel = state.feel,
        flashPhase = flash,
        enabled = flashTorchWithLightning
    )
}

private fun DrawScope.drawSoftSunRays(
    sunCenter: Offset,
    pulse: Float,
    strength: Float,
    rotationDeg: Float = 0f,
    rayCount: Int = 7
) {
    val rayLen = size.minDimension * 0.92f
    val rot = Math.toRadians(rotationDeg.toDouble()).toFloat()
    val span = 1.25f
    val start = -span / 2f
    for (i in 0 until rayCount) {
        val angle = start + i * (span / (rayCount - 1).coerceAtLeast(1)) + rot
        val half = 0.038f + (i % 2) * 0.018f
        val tip = sunCenter + Offset(
            x = cos(angle) * rayLen,
            y = sin(angle) * rayLen
        )
        val left = sunCenter + Offset(
            x = cos(angle - half) * rayLen * 0.14f,
            y = sin(angle - half) * rayLen * 0.14f
        )
        val right = sunCenter + Offset(
            x = cos(angle + half) * rayLen * 0.14f,
            y = sin(angle + half) * rayLen * 0.14f
        )
        val path = Path().apply {
            moveTo(sunCenter.x, sunCenter.y)
            lineTo(left.x, left.y)
            lineTo(tip.x, tip.y)
            lineTo(right.x, right.y)
            close()
        }
        drawPath(
            path = path,
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFF2C8).copy(alpha = 0.28f * strength * pulse),
                    Color(0xFFFFE0A0).copy(alpha = 0.10f * strength * pulse),
                    Color.Transparent
                ),
                center = sunCenter,
                radius = rayLen
            )
        )
    }
}

private fun DrawScope.drawNightSky(
    floatY: Float,
    twinklePhase: Float,
    showMoon: Boolean,
    starAlpha: Float
) {
    if (showMoon) {
        val moon = Offset(size.width * 0.78f, size.height * 0.20f + floatY)
        // Softer moon so it doesn’t wash out the dark vault.
        drawCircle(Color(0xFFD8D2E8).copy(alpha = 0.85f), radius = 22f, center = moon)
        drawCircle(Color(0x66404070), radius = 22f, center = moon + Offset(8f, 0f))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x33E8E4F5), Color.Transparent),
                center = moon,
                radius = 48f
            ),
            radius = 48f,
            center = moon
        )
    }
    for (i in 0 until 14) {
        val x = (i * 47 % size.width.toInt()).toFloat()
        val y = (i * 89 % (size.height * 0.55f).toInt()).toFloat() + 40f
        val twinkle = (0.22f + 0.45f * ((sin((twinklePhase * 6.28f) + i) + 1f) / 2f)) * starAlpha
        drawCircle(Color.White.copy(alpha = twinkle), radius = 1.25f, center = Offset(x, y))
    }
}

/** Jagged bolt strokes for storm sky — paired with the white flash pulse. */
private fun DrawScope.drawStormLightningBolts(alpha: Float) {
    val w = size.width
    val h = size.height
    val stroke = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val glow = Stroke(width = 9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val bolts = listOf(
        listOf(
            Offset(w * 0.58f, h * 0.08f),
            Offset(w * 0.52f, h * 0.22f),
            Offset(w * 0.60f, h * 0.24f),
            Offset(w * 0.48f, h * 0.42f),
            Offset(w * 0.54f, h * 0.44f),
            Offset(w * 0.40f, h * 0.68f)
        ),
        listOf(
            Offset(w * 0.28f, h * 0.10f),
            Offset(w * 0.34f, h * 0.26f),
            Offset(w * 0.26f, h * 0.28f),
            Offset(w * 0.36f, h * 0.48f)
        )
    )
    for (pts in bolts) {
        val path = Path().apply {
            moveTo(pts.first().x, pts.first().y)
            for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
        }
        drawPath(path, Color(0xFFFFF6C8).copy(alpha = alpha * 0.35f), style = glow)
        drawPath(path, Color.White.copy(alpha = alpha * 0.95f), style = stroke)
        // Fork
        val mid = pts.getOrNull(pts.size / 2) ?: continue
        val fork = Path().apply {
            moveTo(mid.x, mid.y)
            lineTo(mid.x + w * 0.06f, mid.y + h * 0.08f)
            lineTo(mid.x + w * 0.03f, mid.y + h * 0.16f)
        }
        drawPath(fork, Color(0xFFFFF0A0).copy(alpha = alpha * 0.75f), style = stroke)
    }
}

/** Normalized light position: moon upper-right at night, sun matching the drawn disc by day. */
private fun cloudLightFor(state: AtmosphereState): Pair<Float, Float> {
    if (state.isNight || state.feel == WeatherFeel.Night) return 0.78f to 0.20f
    return when (state.feel) {
        WeatherFeel.WarmPartly -> 0.22f to 0.58f
        WeatherFeel.Clear -> 0.76f to 0.20f
        else -> 0.68f to 0.18f
    }
}

private fun paletteColors(palette: AtmospherePalette, night: Boolean): List<Color> {
    val day = when (palette) {
        AtmospherePalette.Sunrise -> listOf(Sunrise0, Sunrise33, Sunrise67, Sunrise100)
        AtmospherePalette.CloudLine -> listOf(Cloud0, Cloud33, Cloud67, Cloud100)
        AtmospherePalette.Cruising -> listOf(Cruising0, Cruising33, Cruising67, Cruising100)
        AtmospherePalette.Stratosphere -> listOf(Strato0, Strato33, Strato67, Strato100)
    }
    if (!night) return day
    // Deep night vault — keep hue family, crush luminance.
    return when (palette) {
        AtmospherePalette.Stratosphere -> listOf(
            Color(0xFF1A2240),
            Color(0xFF151C38),
            Color(0xFF10162C),
            Color(0xFF0A0E1C)
        )
        else -> day.map { c ->
            Color(
                red = c.red * 0.22f,
                green = c.green * 0.24f,
                blue = c.blue * 0.38f,
                alpha = 1f
            )
        }
    }
}
