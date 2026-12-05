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
import androidx.compose.ui.graphics.drawscope.DrawScope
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
import kotlin.math.sin

@Composable
fun AtmosphereBackdrop(
    state: AtmosphereState,
    modifier: Modifier = Modifier
) {
    val colors = paletteColors(state.palette)
    val c0 by animateColorAsState(colors[0], tween(900), label = "sky0")
    val c1 by animateColorAsState(colors[1], tween(900), label = "sky1")
    val c2 by animateColorAsState(colors[2], tween(900), label = "sky2")
    val c3 by animateColorAsState(colors[3], tween(900), label = "sky3")

    val transition = rememberInfiniteTransition(label = "atm")
    val drift by transition.animateFloat(
        initialValue = -12f,
        targetValue = 18f,
        animationSpec = infiniteRepeatable(
            animation = tween(28000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift"
    )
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
    val snowPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "snow"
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(c0, c1, c2, c3)))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val dim = when {
                state.isNight -> 0.62f
                state.dimSky -> 0.78f
                else -> 1f
            }
            if (dim < 1f) {
                drawRect(Color.Black.copy(alpha = 1f - dim))
            }

            // Night overlays (moon + stars) layer under / with condition FX
            if (state.isNight || state.feel == WeatherFeel.Night) {
                drawNightSky(
                    floatY = floatY,
                    twinklePhase = rainPhase,
                    showMoon = state.feel == WeatherFeel.Night ||
                        state.feel == WeatherFeel.Clear ||
                        state.feel == WeatherFeel.WarmPartly ||
                        state.feel == WeatherFeel.Fog,
                    starAlpha = if (state.heavyClouds) 0.35f else 1f
                )
            }

            when (state.feel) {
                WeatherFeel.Clear -> if (!state.isNight) {
                    for (i in 0..2) {
                        val y = size.height * (0.28f + i * 0.08f)
                        drawLine(
                            color = Color.White.copy(alpha = 0.55f - i * 0.1f),
                            start = Offset(size.width * 0.08f + drift, y),
                            end = Offset(size.width * 0.78f + drift, y - 8f),
                            strokeWidth = 2.2f
                        )
                    }
                    val sunCenter = Offset(size.width * 0.78f, size.height * 0.22f + floatY)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFFFF8E8),
                                Color(0xFFFFE29A),
                                Color(0xFFFFC060).copy(alpha = 0f)
                            ),
                            center = sunCenter,
                            radius = 70f
                        ),
                        radius = 70f,
                        center = sunCenter
                    )
                }
                WeatherFeel.WarmPartly -> if (!state.isNight) {
                    val sunCenter = Offset(size.width * 0.22f, size.height * 0.58f + floatY)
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
                WeatherFeel.Cloudy, WeatherFeel.Rain, WeatherFeel.Snow, WeatherFeel.Storm -> {
                    val cloudAlpha = if (state.heavyClouds) 0.62f else 0.55f
                    val tint = when {
                        state.isNight || state.heavyClouds -> Color(0xFF969FB4)
                        else -> Color.White
                    }
                    drawCloud(
                        Offset(size.width * 0.18f + drift, size.height * 0.30f),
                        90f,
                        tint.copy(alpha = cloudAlpha)
                    )
                    drawCloud(
                        Offset(size.width * 0.72f - drift, size.height * 0.38f),
                        110f,
                        tint.copy(alpha = cloudAlpha - 0.08f)
                    )
                    drawCloud(
                        Offset(size.width * 0.45f + drift * 0.5f, size.height * 0.48f),
                        70f,
                        tint.copy(alpha = cloudAlpha - 0.15f)
                    )
                }
                WeatherFeel.Fog -> {
                    for (i in 0..2) {
                        val y = size.height * (0.62f - i * 0.12f)
                        drawRect(
                            brush = Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = if (state.isNight) 0.28f else 0.45f),
                                    Color.Transparent
                                )
                            ),
                            topLeft = Offset(-40f + drift, y),
                            size = Size(size.width + 80f, size.height * 0.12f)
                        )
                    }
                }
                WeatherFeel.Night -> {
                    // Moon/stars already drawn above via isNight
                }
            }

            if (state.feel == WeatherFeel.Rain || state.feel == WeatherFeel.Storm) {
                for (i in 0 until 40) {
                    val x = ((i * 37) % size.width.toInt()).toFloat()
                    val base = ((i * 53) % size.height.toInt()).toFloat()
                    val y = (base + rainPhase * size.height) % (size.height + 40f) - 20f
                    drawLine(
                        color = Color.White.copy(alpha = 0.7f),
                        start = Offset(x, y),
                        end = Offset(x - 2f, y + 16f),
                        strokeWidth = 1.5f
                    )
                }
            }
            if (state.feel == WeatherFeel.Snow) {
                for (i in 0 until 28) {
                    val x = ((i * 41) % size.width.toInt()).toFloat() + snowPhase * 20f
                    val base = ((i * 67) % size.height.toInt()).toFloat()
                    val y = (base + snowPhase * size.height) % (size.height + 20f) - 10f
                    drawCircle(
                        Color.White.copy(alpha = 0.9f),
                        radius = 3.2f,
                        center = Offset(x % size.width, y)
                    )
                }
            }
            if (state.feel == WeatherFeel.Storm) {
                drawRect(Color(0x40283250))
                val bolt = when {
                    flash in 0.88f..0.91f -> 0.55f
                    flash in 0.93f..0.95f -> 0.7f
                    else -> 0f
                }
                if (bolt > 0f) drawRect(Color.White.copy(alpha = bolt))
            }
        }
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
        drawCircle(Color(0xFFF5F0FF), radius = 28f, center = moon)
        drawCircle(Color(0x594854B7), radius = 28f, center = moon + Offset(10f, 0f))
    }
    for (i in 0 until 18) {
        val x = (i * 47 % size.width.toInt()).toFloat()
        val y = (i * 89 % (size.height * 0.55f).toInt()).toFloat() + 40f
        val twinkle = (0.35f + 0.65f * ((sin((twinklePhase * 6.28f) + i) + 1f) / 2f)) * starAlpha
        drawCircle(Color.White.copy(alpha = twinkle), radius = 1.6f, center = Offset(x, y))
    }
}

private fun DrawScope.drawCloud(
    center: Offset,
    scale: Float,
    color: Color
) {
    drawCircle(color, radius = scale * 0.45f, center = center)
    drawCircle(color, radius = scale * 0.38f, center = center + Offset(-scale * 0.35f, 8f))
    drawCircle(color, radius = scale * 0.42f, center = center + Offset(scale * 0.32f, 6f))
    drawCircle(color, radius = scale * 0.28f, center = center + Offset(0f, -scale * 0.25f))
}

private fun paletteColors(palette: AtmospherePalette): List<Color> = when (palette) {
    AtmospherePalette.Sunrise -> listOf(Sunrise0, Sunrise33, Sunrise67, Sunrise100)
    AtmospherePalette.CloudLine -> listOf(Cloud0, Cloud33, Cloud67, Cloud100)
    AtmospherePalette.Cruising -> listOf(Cruising0, Cruising33, Cruising67, Cruising100)
    AtmospherePalette.Stratosphere -> listOf(Strato0, Strato33, Strato67, Strato100)
}
