package com.aether.weather.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aether.weather.data.WeatherIcon
import com.aether.weather.ui.theme.Cloud67
import com.aether.weather.ui.theme.Cruising67
import com.aether.weather.ui.theme.Strato100
import com.aether.weather.ui.theme.Strato67
import com.aether.weather.ui.theme.Sunrise67
import com.aether.weather.ui.theme.Sunrise100
import kotlin.math.cos
import kotlin.math.sin

enum class WeatherGlyphStyle {
    /** Outline icons for hourly rows / compact lists. */
    Simple,
    /** Slightly larger filled/tinted icons for hero & day grid. */
    Colored
}

/**
 * Simple outline weather glyph (existing look).
 * Prefer [WeatherGlyphStyle.Simple] for compact lists.
 */
@Composable
fun WeatherGlyph(
    icon: WeatherIcon,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    style: WeatherGlyphStyle = WeatherGlyphStyle.Simple
) {
    when (style) {
        WeatherGlyphStyle.Simple -> SimpleWeatherGlyph(icon, tint, modifier, size)
        WeatherGlyphStyle.Colored -> ColoredWeatherGlyph(icon, modifier, size)
    }
}

@Composable
private fun SimpleWeatherGlyph(
    icon: WeatherIcon,
    tint: Color,
    modifier: Modifier,
    size: Dp
) {
    Canvas(modifier = modifier.size(size)) {
        val stroke = Stroke(width = size.toPx() * 0.07f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val s = this.size.minDimension
        drawSimpleIcon(icon, tint, s, stroke)
    }
}

@Composable
private fun ColoredWeatherGlyph(
    icon: WeatherIcon,
    modifier: Modifier,
    size: Dp
) {
    Canvas(modifier = modifier.size(size)) {
        val s = this.size.minDimension
        val strokeW = s * 0.055f
        val outline = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        drawColoredIcon(icon, s, outline)
    }
}

/** Condition colours within Aether palette families. */
private data class IconColors(
    val fill: Color,
    val accent: Color,
    val outline: Color
)

private fun colorsFor(icon: WeatherIcon): IconColors = when (icon) {
    WeatherIcon.Sun -> IconColors(
        fill = Color(0xFFFFE29A),
        accent = Color(0xFFFFC060),
        outline = Color(0xFFE8A040)
    )
    WeatherIcon.Partly -> IconColors(
        fill = Color(0xFFFFE8C8),
        accent = Sunrise67,
        outline = Color(0xFF8AA8C8)
    )
    WeatherIcon.Cloud -> IconColors(
        fill = Color(0xFFD8E8F5),
        accent = Cloud67,
        outline = Color(0xFF7A9BB8)
    )
    WeatherIcon.Rain -> IconColors(
        fill = Color(0xFFC5DCF5),
        accent = Cruising67,
        outline = Color(0xFF3A7EC8)
    )
    WeatherIcon.Storm -> IconColors(
        fill = Color(0xFF9AADD8),
        accent = Strato100,
        outline = Color(0xFF3A3F70)
    )
    WeatherIcon.Snow -> IconColors(
        fill = Color(0xFFE8F2FF),
        accent = Color(0xFFB8D4F0),
        outline = Color(0xFF6A90B8)
    )
    WeatherIcon.Fog -> IconColors(
        fill = Color(0xFFE8E0E6),
        accent = Sunrise100.copy(alpha = 0.55f),
        outline = Color(0xFF9A9098)
    )
    WeatherIcon.Moon -> IconColors(
        fill = Color(0xFFE4E0F5),
        accent = Strato67,
        outline = Color(0xFF6A68A0)
    )
}

private fun DrawScope.drawSimpleIcon(
    icon: WeatherIcon,
    tint: Color,
    s: Float,
    stroke: Stroke
) {
    when (icon) {
        WeatherIcon.Sun -> {
            drawCircle(color = tint, radius = s * 0.2f, center = center, style = stroke)
            for (i in 0 until 8) {
                val a = Math.toRadians(i * 45.0)
                val x1 = center.x + cos(a).toFloat() * s * 0.32f
                val y1 = center.y + sin(a).toFloat() * s * 0.32f
                val x2 = center.x + cos(a).toFloat() * s * 0.42f
                val y2 = center.y + sin(a).toFloat() * s * 0.42f
                drawLine(tint, Offset(x1, y1), Offset(x2, y2), strokeWidth = stroke.width, cap = StrokeCap.Round)
            }
        }
        WeatherIcon.Partly -> {
            drawCircle(tint, radius = s * 0.14f, center = Offset(s * 0.38f, s * 0.36f), style = stroke)
            drawPath(cloudPath(s, yShift = 0f), tint, style = stroke)
        }
        WeatherIcon.Cloud -> {
            drawPath(cloudPath(s, yShift = 0f), tint, style = stroke)
        }
        WeatherIcon.Rain -> {
            drawPath(cloudPath(s, yShift = -0.12f, scaleY = 0.85f), tint, style = stroke)
            drawLine(tint, Offset(s * 0.36f, s * 0.58f), Offset(s * 0.36f, s * 0.78f), stroke.width, StrokeCap.Round)
            drawLine(tint, Offset(s * 0.50f, s * 0.56f), Offset(s * 0.50f, s * 0.82f), stroke.width, StrokeCap.Round)
            drawLine(tint, Offset(s * 0.64f, s * 0.58f), Offset(s * 0.64f, s * 0.78f), stroke.width, StrokeCap.Round)
        }
        WeatherIcon.Storm -> {
            drawPath(cloudPath(s, yShift = -0.16f, scaleY = 0.8f), tint, style = stroke)
            drawPath(boltPath(s), tint, style = stroke)
        }
        WeatherIcon.Snow -> {
            drawLine(tint, Offset(s * 0.5f, s * 0.18f), Offset(s * 0.5f, s * 0.82f), stroke.width, StrokeCap.Round)
            drawLine(tint, Offset(s * 0.22f, s * 0.32f), Offset(s * 0.78f, s * 0.68f), stroke.width, StrokeCap.Round)
            drawLine(tint, Offset(s * 0.22f, s * 0.68f), Offset(s * 0.78f, s * 0.32f), stroke.width, StrokeCap.Round)
        }
        WeatherIcon.Fog -> {
            drawLine(tint, Offset(s * 0.18f, s * 0.34f), Offset(s * 0.82f, s * 0.34f), stroke.width, StrokeCap.Round)
            drawLine(tint, Offset(s * 0.24f, s * 0.48f), Offset(s * 0.76f, s * 0.48f), stroke.width, StrokeCap.Round)
            drawLine(tint, Offset(s * 0.20f, s * 0.62f), Offset(s * 0.80f, s * 0.62f), stroke.width, StrokeCap.Round)
            drawLine(tint, Offset(s * 0.30f, s * 0.76f), Offset(s * 0.70f, s * 0.76f), stroke.width, StrokeCap.Round)
        }
        WeatherIcon.Moon -> {
            drawPath(moonPath(s), tint, style = stroke)
        }
    }
}

private fun DrawScope.drawColoredIcon(
    icon: WeatherIcon,
    s: Float,
    outline: Stroke
) {
    val c = colorsFor(icon)
    when (icon) {
        WeatherIcon.Sun -> {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFF8E8), c.fill, c.accent),
                    center = center,
                    radius = s * 0.28f
                ),
                radius = s * 0.22f,
                center = center
            )
            drawCircle(c.outline, radius = s * 0.22f, center = center, style = outline)
            for (i in 0 until 8) {
                val a = Math.toRadians(i * 45.0)
                val x1 = center.x + cos(a).toFloat() * s * 0.32f
                val y1 = center.y + sin(a).toFloat() * s * 0.32f
                val x2 = center.x + cos(a).toFloat() * s * 0.44f
                val y2 = center.y + sin(a).toFloat() * s * 0.44f
                drawLine(c.accent, Offset(x1, y1), Offset(x2, y2), strokeWidth = outline.width * 1.15f, cap = StrokeCap.Round)
            }
        }
        WeatherIcon.Partly -> {
            val sunC = Offset(s * 0.36f, s * 0.34f)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color(0xFFFFF8E8), c.fill),
                    center = sunC,
                    radius = s * 0.2f
                ),
                radius = s * 0.15f,
                center = sunC
            )
            drawCircle(Color(0xFFE8A040), radius = s * 0.15f, center = sunC, style = outline)
            val cloud = cloudPath(s, yShift = 0.02f)
            drawPath(cloud, c.fill, style = Fill)
            drawPath(cloud, c.outline, style = outline)
        }
        WeatherIcon.Cloud -> {
            val cloud = cloudPath(s)
            drawPath(
                cloud,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.95f), c.fill, c.accent.copy(alpha = 0.85f))
                ),
                style = Fill
            )
            drawPath(cloud, c.outline, style = outline)
        }
        WeatherIcon.Rain -> {
            val cloud = cloudPath(s, yShift = -0.12f, scaleY = 0.85f)
            drawPath(cloud, c.fill, style = Fill)
            drawPath(cloud, c.outline, style = outline)
            val drop = c.accent
            drawLine(drop, Offset(s * 0.36f, s * 0.58f), Offset(s * 0.36f, s * 0.80f), outline.width * 1.2f, StrokeCap.Round)
            drawLine(drop, Offset(s * 0.50f, s * 0.56f), Offset(s * 0.50f, s * 0.84f), outline.width * 1.2f, StrokeCap.Round)
            drawLine(drop, Offset(s * 0.64f, s * 0.58f), Offset(s * 0.64f, s * 0.80f), outline.width * 1.2f, StrokeCap.Round)
        }
        WeatherIcon.Storm -> {
            val cloud = cloudPath(s, yShift = -0.16f, scaleY = 0.8f)
            drawPath(
                cloud,
                brush = Brush.verticalGradient(listOf(c.fill, Strato67, c.outline.copy(alpha = 0.9f))),
                style = Fill
            )
            drawPath(cloud, c.outline, style = outline)
            val bolt = boltPath(s)
            drawPath(bolt, Color(0xFFFFE29A), style = Fill)
            drawPath(bolt, Color(0xFFE8C060), style = outline)
        }
        WeatherIcon.Snow -> {
            // Soft disc behind flake so it reads at hero size
            drawCircle(c.fill.copy(alpha = 0.85f), radius = s * 0.28f, center = center)
            val flake = c.accent
            val edge = c.outline
            drawLine(flake, Offset(s * 0.5f, s * 0.18f), Offset(s * 0.5f, s * 0.82f), outline.width * 1.25f, StrokeCap.Round)
            drawLine(flake, Offset(s * 0.22f, s * 0.32f), Offset(s * 0.78f, s * 0.68f), outline.width * 1.25f, StrokeCap.Round)
            drawLine(flake, Offset(s * 0.22f, s * 0.68f), Offset(s * 0.78f, s * 0.32f), outline.width * 1.25f, StrokeCap.Round)
            drawCircle(edge.copy(alpha = 0.5f), radius = s * 0.28f, center = center, style = outline)
        }
        WeatherIcon.Fog -> {
            drawCircle(c.fill.copy(alpha = 0.55f), radius = s * 0.36f, center = center)
            val band = c.outline.copy(alpha = 0.75f)
            drawLine(band, Offset(s * 0.16f, s * 0.34f), Offset(s * 0.84f, s * 0.34f), outline.width * 1.3f, StrokeCap.Round)
            drawLine(c.accent, Offset(s * 0.22f, s * 0.48f), Offset(s * 0.78f, s * 0.48f), outline.width * 1.3f, StrokeCap.Round)
            drawLine(band, Offset(s * 0.18f, s * 0.62f), Offset(s * 0.82f, s * 0.62f), outline.width * 1.3f, StrokeCap.Round)
            drawLine(c.accent.copy(alpha = 0.7f), Offset(s * 0.28f, s * 0.76f), Offset(s * 0.72f, s * 0.76f), outline.width * 1.2f, StrokeCap.Round)
        }
        WeatherIcon.Moon -> {
            val path = moonPath(s)
            drawPath(
                path,
                brush = Brush.radialGradient(
                    listOf(Color(0xFFF5F0FF), c.fill, c.accent.copy(alpha = 0.8f)),
                    center = Offset(s * 0.55f, s * 0.45f),
                    radius = s * 0.4f
                ),
                style = Fill
            )
            drawPath(path, c.outline, style = outline)
        }
    }
}

/** Shared cloud silhouette (same language as simple set). */
private fun cloudPath(s: Float, yShift: Float = 0f, scaleY: Float = 1f): Path {
    val y = { v: Float -> (v + yShift) * scaleY + (1f - scaleY) * 0.5f }
    return Path().apply {
        moveTo(s * 0.22f, s * y(0.62f))
        cubicTo(s * 0.10f, s * y(0.62f), s * 0.10f, s * y(0.42f), s * 0.28f, s * y(0.40f))
        cubicTo(s * 0.32f, s * y(0.22f), s * 0.62f, s * y(0.22f), s * 0.68f, s * y(0.40f))
        cubicTo(s * 0.88f, s * y(0.38f), s * 0.92f, s * y(0.62f), s * 0.72f, s * y(0.62f))
        close()
    }
}

private fun boltPath(s: Float): Path = Path().apply {
    moveTo(s * 0.54f, s * 0.48f)
    lineTo(s * 0.40f, s * 0.66f)
    lineTo(s * 0.52f, s * 0.66f)
    lineTo(s * 0.42f, s * 0.88f)
    lineTo(s * 0.62f, s * 0.60f)
    lineTo(s * 0.50f, s * 0.60f)
    close()
}

private fun moonPath(s: Float): Path = Path().apply {
    moveTo(s * 0.62f, s * 0.22f)
    cubicTo(s * 0.90f, s * 0.30f, s * 0.90f, s * 0.78f, s * 0.52f, s * 0.82f)
    cubicTo(s * 0.78f, s * 0.70f, s * 0.78f, s * 0.34f, s * 0.62f, s * 0.22f)
    close()
}
