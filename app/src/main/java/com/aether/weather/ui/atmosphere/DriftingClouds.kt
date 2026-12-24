package com.aether.weather.ui.atmosphere

import android.graphics.Bitmap
import android.os.Build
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.aether.weather.data.AtmosphereState
import com.aether.weather.data.WeatherFeel
import kotlin.math.floor
import kotlin.math.hypot

/**
 * Continuous cloud field from layered value noise.
 * Forecast cover sets the density threshold. Wind advects the field.
 * Lighting comes from the sun or moon. No circles, ovals, or puffs.
 */
@Composable
fun DriftingCloudLayer(
    state: AtmosphereState,
    lightX: Float,
    lightY: Float,
    modifier: Modifier = Modifier
) {
    if (state.cloudDensity < 0.04f) return

    var frameTick by remember { mutableIntStateOf(0) }
    var timeSec by remember { mutableFloatStateOf(0f) }
    var widthPx by remember { mutableFloatStateOf(0f) }
    var heightPx by remember { mutableFloatStateOf(0f) }
    val shaderBrush = remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) CloudShaderBrush() else null
    }
    val cpuField = remember { CpuCloudField() }

    LaunchedEffect(Unit) {
        var last = 0L
        var elapsed = 0f
        while (true) {
            withFrameNanos { now ->
                if (last == 0L) last = now
                val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.048f)
                last = now
                elapsed += dt
                timeSec = elapsed
                frameTick++
            }
        }
    }

    val tick = frameTick
    val time = timeSec
    Canvas(
        modifier
            .fillMaxSize()
            .onSizeChanged { sz ->
                widthPx = sz.width.toFloat()
                heightPx = sz.height.toFloat()
            }
    ) {
        if (tick >= 0 && size.width > 1f) {
            drawNoiseClouds(
                scope = this,
                state = state,
                lightX = lightX,
                lightY = lightY,
                time = time,
                shaderBrush = shaderBrush,
                cpuField = cpuField
            )
        }
    }
}

private fun drawNoiseClouds(
    scope: DrawScope,
    state: AtmosphereState,
    lightX: Float,
    lightY: Float,
    time: Float,
    shaderBrush: CloudShaderBrush?,
    cpuField: CpuCloudField
) {
    val palette = cloudFieldPalette(state)
    val heavy = state.heavyClouds ||
        state.feel == WeatherFeel.Rain ||
        state.feel == WeatherFeel.Snow ||
        state.feel == WeatherFeel.Storm ||
        state.feel == WeatherFeel.Blizzard ||
        (state.feel == WeatherFeel.Cloudy && state.cloudDensity >= 0.72f)
    if (shaderBrush != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        shaderBrush.update(
            width = scope.size.width,
            height = scope.size.height,
            time = time,
            wind = state.windStrength.coerceIn(0.05f, 1f),
            cover = state.cloudDensity.coerceIn(0f, 1f),
            lightX = lightX,
            lightY = lightY,
            night = state.isNight,
            heavy = heavy,
            body = palette.bodyRgb,
            lit = palette.litRgb,
            shade = palette.shadeRgb,
            haze = palette.hazeRgb
        )
        scope.drawRect(brush = shaderBrush.brush)
        return
    }
    cpuField.draw(
        scope = scope,
        time = time,
        wind = state.windStrength,
        cover = state.cloudDensity,
        lightX = lightX,
        lightY = lightY,
        night = state.isNight,
        heavy = heavy,
        palette = palette
    )
}

private data class CloudFieldPalette(
    val body: Color,
    val lit: Color,
    val shade: Color,
    val haze: Color
) {
    val bodyRgb = floatArrayOf(body.red, body.green, body.blue)
    val litRgb = floatArrayOf(lit.red, lit.green, lit.blue)
    val shadeRgb = floatArrayOf(shade.red, shade.green, shade.blue)
    val hazeRgb = floatArrayOf(haze.red, haze.green, haze.blue)
}

private fun cloudFieldPalette(state: AtmosphereState): CloudFieldPalette {
    val heavy = state.heavyClouds ||
        state.feel == WeatherFeel.Rain ||
        state.feel == WeatherFeel.Snow ||
        state.feel == WeatherFeel.Storm ||
        state.feel == WeatherFeel.Blizzard ||
        (state.feel == WeatherFeel.Cloudy && state.cloudDensity >= 0.72f)
    return when {
        state.isNight && heavy -> CloudFieldPalette(
            body = Color(0xFF6E7A96),
            lit = Color(0xFF93A0BA),
            shade = Color(0xFF3C465C),
            haze = Color(0xFF4A556C)
        )
        state.isNight -> CloudFieldPalette(
            body = Color(0xFF8A96B4),
            lit = Color(0xFFB7C2DA),
            shade = Color(0xFF4A5670),
            haze = Color(0xFF5A6780)
        )
        heavy -> CloudFieldPalette(
            body = Color(0xFFD5DCE2),
            lit = Color(0xFFE8EDF1),
            shade = Color(0xFF6E7A86),
            haze = Color(0xFFD0D6DC)
        )
        else -> CloudFieldPalette(
            body = Color(0xFFD4DEE8),
            lit = Color(0xFFF2F6F8),
            shade = Color(0xFF6E7E90),
            haze = Color(0xFFE4EBF0)
        )
    }
}

/** API 26–32 fallback: the same noise field baked into a bitmap each frame. */
private class CpuCloudField {
    private var bitmap: Bitmap? = null
    private var pixels: IntArray = IntArray(0)
    private var bw = 0
    private var bh = 0

    fun draw(
        scope: DrawScope,
        time: Float,
        wind: Float,
        cover: Float,
        lightX: Float,
        lightY: Float,
        night: Boolean,
        heavy: Boolean,
        palette: CloudFieldPalette
    ) {
        val w = scope.size.width
        val h = scope.size.height
        val nw = (w * 0.28f).toInt().coerceIn(96, 220)
        val nh = (h * 0.28f).toInt().coerceIn(160, 420)
        if (bitmap == null || bw != nw || bh != nh) {
            bw = nw
            bh = nh
            pixels = IntArray(nw * nh)
            bitmap = Bitmap.createBitmap(nw, nh, Bitmap.Config.ARGB_8888)
        }
        val bmp = bitmap ?: return
        val threshold = lerp(0.62f, 0.28f, cover.coerceIn(0f, 1f))
        val edge = lerp(0.14f, 0.09f, cover.coerceIn(0f, 1f))
        val contrast = (if (heavy) 0.62f else 1f) * (if (night) 0.78f else 1f)
        val windClamped = wind.coerceIn(0.05f, 1f)
        for (y in 0 until nh) {
            val v = (y + 0.5f) / nh
            for (x in 0 until nw) {
                val u = (x + 0.5f) / nw
                val aspect = w / h
                val farN = fbm(u * aspect * 2.4f - time * windClamped * 0.035f, v * 3.1f + 0.15f)
                val midN = fbm(u * aspect * 3.6f - time * windClamped * 0.070f, v * 4.4f + 1.7f)
                val nearN = fbm(u * aspect * 5.1f - time * windClamped * 0.115f, v * 6.0f + 3.4f)
                var density = farN * 0.34f + midN * 0.38f + nearN * 0.28f
                density = smoothstep(0.34f, 0.70f, density)
                val band = smoothstep(0.00f, 0.10f, v) * (1f - smoothstep(0.78f, 1.0f, v))
                density *= lerp(0.72f, 1f, band)
                val mask = smoothstep(threshold, threshold + edge, density)
                if (mask < 0.01f) {
                    pixels[y * nw + x] = 0
                    continue
                }
                val dx = lightX - u
                val dy = lightY - v
                val len = hypot(dx, dy).coerceAtLeast(0.0001f)
                var toward = fbm(
                    (u + dx / len * 0.045f) * aspect * 3.6f - time * windClamped * 0.070f,
                    (v + dy / len * 0.045f) * 4.4f + 1.7f
                )
                toward = smoothstep(0.34f, 0.70f, toward)
                val litFace = ((toward - density) * 3.2f + 0.48f).coerceIn(0f, 1f)
                var below = fbm(
                    u * aspect * 3.6f - time * windClamped * 0.070f,
                    (v + 0.035f) * 4.4f + 1.7f
                )
                below = smoothstep(0.34f, 0.70f, below)
                val belly = ((below - density) * 3.4f).coerceIn(0f, 1f)
                val thick = smoothstep(threshold + edge, threshold + edge + 0.22f, density)
                var col = lerp(palette.shade, palette.body, (litFace * contrast + 0.12f).coerceIn(0f, 1f))
                col = lerp(col, palette.lit, litFace * 0.70f * contrast)
                col = lerp(col, palette.shade, belly * 0.70f * contrast + thick * 0.28f)
                val horizon = smoothstep(0.48f, 0.98f, v)
                col = lerp(col, palette.haze, horizon * 0.32f + (1f - nearN) * 0.06f)
                var alpha = mask * lerp(0.96f, 0.70f, horizon) * lerp(0.88f, 1f, cover)
                if (night) alpha *= 0.90f
                pixels[y * nw + x] = col.copy(alpha = alpha.coerceIn(0f, 1f)).toArgb()
            }
        }
        bmp.setPixels(pixels, 0, nw, 0, 0, nw, nh)
        scope.drawImage(
            image = bmp.asImageBitmap(),
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(w.toInt(), h.toInt()),
            filterQuality = FilterQuality.Medium
        )
    }
}

private fun hash(x: Int, y: Int): Float {
    var n = x * 374761393 + y * 668265263
    n = (n xor (n ushr 13)) * 1274126177
    n = n xor (n ushr 16)
    return (n and 0x7fffffff) / 2147483647f
}

private fun valueNoise(x: Float, y: Float): Float {
    val x0 = floor(x).toInt()
    val y0 = floor(y).toInt()
    val fx = x - x0
    val fy = y - y0
    val sx = fx * fx * (3f - 2f * fx)
    val sy = fy * fy * (3f - 2f * fy)
    val n00 = hash(x0, y0)
    val n10 = hash(x0 + 1, y0)
    val n01 = hash(x0, y0 + 1)
    val n11 = hash(x0 + 1, y0 + 1)
    val nx0 = n00 * (1f - sx) + n10 * sx
    val nx1 = n01 * (1f - sx) + n11 * sx
    return nx0 * (1f - sy) + nx1 * sy
}

private fun fbm(x: Float, y: Float): Float {
    var sum = 0f
    var amp = 0.5f
    var px = x
    var py = y
    var norm = 0f
    repeat(5) {
        sum += amp * valueNoise(px, py)
        px = px * 2.03f + 17.1f
        py = py * 2.03f + 9.7f
        norm += amp
        amp *= 0.5f
    }
    return sum / norm
}

private fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
    val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
