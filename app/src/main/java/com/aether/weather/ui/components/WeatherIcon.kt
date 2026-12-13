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
import kotlin.math.cos
import kotlin.math.sin

enum class WeatherGlyphStyle {
    /** Uniform outline in ink tint — rare compact mono uses. */
    Simple,
    /** Distinct multi-colour set — hero, 10-day, and hourly rows. */
    Colored
}

/**
 * Aether weather glyphs — original neon line-art with clearer silhouettes.
 * Colored style adds soft volume fills so sun / cloud / drop / bolt read apart
 * at a glance (inspired by glossy reference sheets, not a copy).
 */
@Composable
fun WeatherGlyph(
    icon: WeatherIcon,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp,
    style: WeatherGlyphStyle = WeatherGlyphStyle.Simple,
    /** True when atmosphere uses light ink (dark sky / night). */
    onDarkSky: Boolean = false
) {
    val colored = style == WeatherGlyphStyle.Colored
    Canvas(modifier = modifier.size(size)) {
        val s = this.size.minDimension
        val strokeW = s * if (colored) 0.074f else 0.070f
        val stroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val palette = when {
            onDarkSky && colored -> NeonPalette.night()
            onDarkSky -> NeonPalette.mono(tint)
            colored -> NeonPalette.day()
            else -> NeonPalette.simpleDay()
        }
        if (!onDarkSky) {
            val halo = Stroke(
                width = strokeW * 1.32f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
            val haloPalette = NeonPalette(
                cloud = Color(0x55101824),
                warm = Color(0x55281400),
                precip = Color(0x55082038),
                accent = Color(0x55101824),
                fill = Color(0x22101824)
            )
            drawAetherGlyph(icon, s, halo, haloPalette, filled = false)
        }
        drawAetherGlyph(icon, s, stroke, palette, filled = colored)
    }
}

private data class NeonPalette(
    val cloud: Color,
    val warm: Color,
    val precip: Color,
    val accent: Color,
    val fill: Color = Color.Transparent
) {
    companion object {
        fun mono(tint: Color) = NeonPalette(tint, tint, tint, tint, tint.copy(alpha = 0.12f))

        fun night() = NeonPalette(
            cloud = Color(0xFFF4F7FF),
            warm = Color(0xFFFFC857),
            precip = Color(0xFF6EC6FF),
            accent = Color(0xFFB8C4E8),
            fill = Color(0x33FFFFFF)
        )

        fun day() = NeonPalette(
            cloud = Color(0xFF1E2A3C),
            warm = Color(0xFFC47A00),
            precip = Color(0xFF1565A0),
            accent = Color(0xFF1E2A3C),
            fill = Color(0x221E2A3C)
        )

        fun simpleDay() = NeonPalette(
            cloud = Color(0xFF1E2A3C),
            warm = Color(0xFF1E2A3C),
            precip = Color(0xFF1E2A3C),
            accent = Color(0xFF1E2A3C),
            fill = Color.Transparent
        )
    }
}

private fun DrawScope.drawAetherGlyph(
    icon: WeatherIcon,
    s: Float,
    stroke: Stroke,
    p: NeonPalette,
    filled: Boolean
) {
    when (icon) {
        WeatherIcon.Sun -> drawSun(s, stroke, p.warm, p.fill, filled)
        WeatherIcon.Moon -> drawMoon(s, stroke, p.warm, p.accent, p.fill, filled)
        WeatherIcon.Cloud -> drawCloud(s, stroke, p.cloud, p.fill, y = 0.52f, filled = filled)
        WeatherIcon.CloudDrizzle -> {
            drawCloud(s, stroke, p.cloud, p.fill, y = 0.40f, scale = 0.90f, filled = filled)
            drawDrizzleBeads(s, stroke, p.precip, top = 0.62f)
        }
        WeatherIcon.Partly -> {
            drawSunCompact(s, stroke, p.warm, p.fill, Offset(s * 0.28f, s * 0.28f), 0.58f, filled)
            drawCloud(s, stroke, p.cloud, p.fill, y = 0.58f, scale = 0.90f, filled = filled)
        }
        WeatherIcon.Rain -> {
            drawCloud(s, stroke, p.cloud, p.fill, y = 0.38f, scale = 0.88f, filled = filled)
            drawRainDrops(s, stroke, p.precip, p.fill, top = 0.58f, filled = filled)
        }
        WeatherIcon.Storm -> {
            drawCloud(s, stroke, p.cloud, p.fill, y = 0.34f, scale = 0.88f, filled = filled)
            drawBolt(s, stroke, p.warm, p.fill, filled)
        }
        WeatherIcon.Snow -> {
            drawCloud(s, stroke, p.cloud, p.fill, y = 0.38f, scale = 0.88f, filled = filled)
            drawSnowflakes(s, stroke, p.precip, top = 0.60f)
        }
        WeatherIcon.Fog -> drawFog(s, stroke, p.precip, p.accent)
        WeatherIcon.Frost -> drawFrostCrystal(s, stroke, p.precip, p.accent, p.fill, filled)
    }
}

private fun DrawScope.drawSun(
    s: Float,
    stroke: Stroke,
    color: Color,
    fill: Color,
    filled: Boolean
) {
    val c = Offset(s * 0.5f, s * 0.48f)
    val r = s * 0.17f
    if (filled) {
        drawCircle(
            brush = Brush.radialGradient(
                listOf(color.copy(alpha = 0.55f), color.copy(alpha = 0.12f), Color.Transparent),
                center = c,
                radius = r * 1.55f
            ),
            radius = r * 1.55f,
            center = c
        )
        drawCircle(color.copy(alpha = 0.28f), radius = r * 0.92f, center = c, style = Fill)
    }
    drawCircle(color, radius = r, center = c, style = stroke)
    val lengths = floatArrayOf(0.31f, 0.38f, 0.31f, 0.40f, 0.31f, 0.37f)
    for (i in 0 until 6) {
        val a = Math.toRadians(i * 60.0 - 8.0)
        val inner = s * 0.25f
        val outer = s * lengths[i]
        val x1 = c.x + cos(a).toFloat() * inner
        val y1 = c.y + sin(a).toFloat() * inner
        val x2 = c.x + cos(a).toFloat() * outer
        val y2 = c.y + sin(a).toFloat() * outer
        drawLine(color, Offset(x1, y1), Offset(x2, y2), stroke.width, StrokeCap.Round)
        drawCircle(color, radius = stroke.width * 0.6f, center = Offset(x2, y2))
    }
}

private fun DrawScope.drawSunCompact(
    s: Float,
    stroke: Stroke,
    color: Color,
    fill: Color,
    center: Offset,
    scale: Float,
    filled: Boolean
) {
    val r = s * 0.11f * scale
    if (filled) {
        drawCircle(color.copy(alpha = 0.30f), radius = r * 0.9f, center = center, style = Fill)
    }
    drawCircle(color, radius = r, center = center, style = stroke)
    for (i in 0 until 6) {
        val a = Math.toRadians(i * 60.0)
        val x1 = center.x + cos(a).toFloat() * s * 0.15f * scale
        val y1 = center.y + sin(a).toFloat() * s * 0.15f * scale
        val x2 = center.x + cos(a).toFloat() * s * 0.24f * scale
        val y2 = center.y + sin(a).toFloat() * s * 0.24f * scale
        drawLine(color, Offset(x1, y1), Offset(x2, y2), stroke.width * 0.9f, StrokeCap.Round)
    }
}

/** Soft multi-lobe cloud; optional fill for glossy volume. */
private fun DrawScope.drawCloud(
    s: Float,
    stroke: Stroke,
    color: Color,
    fill: Color,
    y: Float,
    scale: Float = 1f,
    filled: Boolean = false
) {
    val cx = s * 0.5f
    val cy = s * y
    val path = Path().apply {
        moveTo(cx - s * 0.34f * scale, cy + s * 0.07f * scale)
        quadraticTo(cx, cy + s * 0.16f * scale, cx + s * 0.34f * scale, cy + s * 0.07f * scale)
        cubicTo(
            cx + s * 0.48f * scale, cy + s * 0.05f * scale,
            cx + s * 0.48f * scale, cy - s * 0.16f * scale,
            cx + s * 0.30f * scale, cy - s * 0.19f * scale
        )
        cubicTo(
            cx + s * 0.32f * scale, cy - s * 0.36f * scale,
            cx + s * 0.08f * scale, cy - s * 0.38f * scale,
            cx - s * 0.02f * scale, cy - s * 0.27f * scale
        )
        cubicTo(
            cx - s * 0.14f * scale, cy - s * 0.40f * scale,
            cx - s * 0.38f * scale, cy - s * 0.34f * scale,
            cx - s * 0.36f * scale, cy - s * 0.12f * scale
        )
        cubicTo(
            cx - s * 0.48f * scale, cy - s * 0.10f * scale,
            cx - s * 0.48f * scale, cy + s * 0.09f * scale,
            cx - s * 0.34f * scale, cy + s * 0.07f * scale
        )
        close()
    }
    if (filled && fill.alpha > 0.01f) {
        drawPath(path, fill, style = Fill)
        // Soft highlight lobe (upper-left) — volume without copying sheet fills.
        drawCircle(
            color = color.copy(alpha = 0.10f),
            radius = s * 0.12f * scale,
            center = Offset(cx - s * 0.12f * scale, cy - s * 0.14f * scale),
            style = Fill
        )
    }
    drawPath(path, color, style = stroke)
}

/** Small round beads — drizzle, never long rain streaks. */
private fun DrawScope.drawDrizzleBeads(s: Float, stroke: Stroke, color: Color, top: Float) {
    val xs = floatArrayOf(0.40f, 0.52f, 0.64f)
    for ((i, xFrac) in xs.withIndex()) {
        val x = s * xFrac
        val y = s * (top + i * 0.04f)
        drawCircle(color, radius = stroke.width * (0.55f + i * 0.08f), center = Offset(x, y))
    }
}

/** Teardrop rain marks — clearly different from drizzle beads / snow arms. */
private fun DrawScope.drawRainDrops(
    s: Float,
    stroke: Stroke,
    color: Color,
    fill: Color,
    top: Float,
    filled: Boolean
) {
    val xs = floatArrayOf(0.34f, 0.50f, 0.66f)
    val lens = floatArrayOf(0.16f, 0.20f, 0.16f)
    for (i in xs.indices) {
        val x = s * xs[i]
        val y0 = s * top
        val y1 = y0 + s * lens[i]
        val drop = Path().apply {
            moveTo(x, y0)
            quadraticTo(x + s * 0.045f, y0 + (y1 - y0) * 0.45f, x, y1)
            quadraticTo(x - s * 0.045f, y0 + (y1 - y0) * 0.45f, x, y0)
            close()
        }
        if (filled) drawPath(drop, color.copy(alpha = 0.35f), style = Fill)
        drawPath(drop, color, style = stroke)
        if (!filled) {
            drawLine(color, Offset(x, y0), Offset(x, y1), stroke.width, StrokeCap.Round)
        }
    }
}

/** Six-point flakes — distinct from rain teardrops. */
private fun DrawScope.drawSnowflakes(s: Float, stroke: Stroke, color: Color, top: Float) {
    val pts = listOf(
        Offset(s * 0.34f, s * (top + 0.05f)),
        Offset(s * 0.50f, s * (top + 0.14f)),
        Offset(s * 0.66f, s * (top + 0.04f))
    )
    val arm = s * 0.065f
    for (c in pts) {
        for (i in 0 until 3) {
            val a = Math.toRadians(i * 60.0)
            val dx = cos(a).toFloat() * arm
            val dy = sin(a).toFloat() * arm
            drawLine(color, c - Offset(dx, dy), c + Offset(dx, dy), stroke.width * 0.85f, StrokeCap.Round)
        }
        drawCircle(color, radius = stroke.width * 0.45f, center = c)
    }
}

/** Sharp zig bolt under cloud — high-contrast storm cue. */
private fun DrawScope.drawBolt(
    s: Float,
    stroke: Stroke,
    color: Color,
    fill: Color,
    filled: Boolean
) {
    val path = Path().apply {
        moveTo(s * 0.58f, s * 0.46f)
        lineTo(s * 0.42f, s * 0.62f)
        lineTo(s * 0.52f, s * 0.62f)
        lineTo(s * 0.38f, s * 0.86f)
        lineTo(s * 0.56f, s * 0.64f)
        lineTo(s * 0.46f, s * 0.64f)
        close()
    }
    if (filled) drawPath(path, color.copy(alpha = 0.40f), style = Fill)
    drawPath(path, color, style = stroke)
}

private fun DrawScope.drawMoon(
    s: Float,
    stroke: Stroke,
    warm: Color,
    accent: Color,
    fill: Color,
    filled: Boolean
) {
    val path = Path().apply {
        moveTo(s * 0.58f, s * 0.20f)
        cubicTo(s * 0.88f, s * 0.26f, s * 0.90f, s * 0.76f, s * 0.52f, s * 0.84f)
        cubicTo(s * 0.76f, s * 0.68f, s * 0.74f, s * 0.32f, s * 0.58f, s * 0.20f)
        close()
    }
    if (filled) drawPath(path, warm.copy(alpha = 0.28f), style = Fill)
    drawPath(path, warm, style = stroke)
    val st = Offset(s * 0.26f, s * 0.28f)
    val d = s * 0.05f
    drawLine(accent, st + Offset(0f, -d), st + Offset(0f, d), stroke.width * 0.85f, StrokeCap.Round)
    drawLine(accent, st + Offset(-d, 0f), st + Offset(d, 0f), stroke.width * 0.85f, StrokeCap.Round)
    drawLine(
        accent,
        st + Offset(-d * 0.7f, -d * 0.7f),
        st + Offset(d * 0.7f, d * 0.7f),
        stroke.width * 0.7f,
        StrokeCap.Round
    )
    drawLine(
        accent,
        st + Offset(-d * 0.7f, d * 0.7f),
        st + Offset(d * 0.7f, -d * 0.7f),
        stroke.width * 0.7f,
        StrokeCap.Round
    )
}

private fun DrawScope.drawFog(s: Float, stroke: Stroke, precip: Color, accent: Color) {
    val rows = listOf(
        Triple(0.28f, 0.16f, 0.84f),
        Triple(0.44f, 0.22f, 0.80f),
        Triple(0.60f, 0.14f, 0.86f),
        Triple(0.76f, 0.26f, 0.74f)
    )
    rows.forEachIndexed { i, (y, x0, x1) ->
        val color = if (i % 2 == 0) precip else accent
        val path = Path().apply {
            moveTo(s * x0, s * y)
            cubicTo(
                s * (x0 + 0.18f), s * (y - 0.035f),
                s * (x1 - 0.18f), s * (y + 0.035f),
                s * x1, s * y
            )
        }
        drawPath(path, color, style = stroke)
    }
}

/** Hex ice crystal — frost, not snow-under-cloud. */
private fun DrawScope.drawFrostCrystal(
    s: Float,
    stroke: Stroke,
    precip: Color,
    accent: Color,
    fill: Color,
    filled: Boolean
) {
    val c = Offset(s * 0.5f, s * 0.5f)
    val arm = s * 0.32f
    if (filled) {
        drawCircle(precip.copy(alpha = 0.12f), radius = arm * 0.55f, center = c, style = Fill)
    }
    for (i in 0 until 6) {
        val a = Math.toRadians(i * 60.0 - 90.0)
        val tip = Offset(c.x + cos(a).toFloat() * arm, c.y + sin(a).toFloat() * arm)
        drawLine(precip, c, tip, stroke.width, StrokeCap.Round)
        val mid = Offset(c.x + cos(a).toFloat() * arm * 0.55f, c.y + sin(a).toFloat() * arm * 0.55f)
        val perp = a + Math.PI / 2.0
        val branch = s * 0.09f
        drawLine(
            accent,
            mid,
            Offset(mid.x + cos(perp).toFloat() * branch, mid.y + sin(perp).toFloat() * branch),
            stroke.width * 0.8f,
            StrokeCap.Round
        )
        drawLine(
            accent,
            mid,
            Offset(mid.x - cos(perp).toFloat() * branch, mid.y - sin(perp).toFloat() * branch),
            stroke.width * 0.8f,
            StrokeCap.Round
        )
    }
    drawCircle(precip, radius = stroke.width * 0.7f, center = c)
}
