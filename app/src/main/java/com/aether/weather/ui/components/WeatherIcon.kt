package com.aether.weather.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aether.weather.data.WeatherIcon
import kotlin.math.cos
import kotlin.math.sin

enum class WeatherGlyphStyle {
    /** Uniform outline in ink tint — hourly / compact rows. */
    Simple,
    /** Larger multi-colour set — landing hero + 10-day cells. */
    Colored
}

/**
 * Aether weather glyphs — neon line-art, modular cloud + overlays.
 * Adaptive contrast: slate/ink on bright day skies, light neon on night.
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
        // Day Simple needs a heavier stroke than night neon — frosted glass washes thin ink.
        val strokeW = s * when {
            colored -> 0.090f
            onDarkSky -> 0.078f
            else -> 0.100f
        }
        val stroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        // Bright sky: never trust a light tint for Simple — same slate path as Colored day.
        val palette = when {
            onDarkSky && colored -> NeonPalette.night()
            onDarkSky -> NeonPalette.mono(tint)
            colored -> NeonPalette.day()
            else -> NeonPalette.simpleDay()
        }
        if (!onDarkSky) {
            // Soft slate disc behind the glyph so line-art holds over sky / glass wash.
            drawCircle(
                color = Color(0x3390A8C0),
                radius = s * 0.48f,
                center = Offset(s * 0.5f, s * 0.5f)
            )
            // Opaque-ish understroke (not a faint alpha bump on the main stroke).
            val halo = Stroke(
                width = strokeW * 2.05f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
            val haloPalette = NeonPalette(
                cloud = Color(0xE6101824),
                warm = Color(0xE6281400),
                precip = Color(0xE6082038),
                accent = Color(0xE6101824)
            )
            drawAetherGlyph(icon, s, halo, haloPalette)
        }
        drawAetherGlyph(icon, s, stroke, palette)
    }
}

private data class NeonPalette(
    val cloud: Color,
    val warm: Color,
    val precip: Color,
    val accent: Color
) {
    companion object {
        fun mono(tint: Color) = NeonPalette(tint, tint, tint, tint)

        /** Night / dark sky — light neon. */
        fun night() = NeonPalette(
            cloud = Color(0xFFF4F7FF),
            warm = Color(0xFFFFC857),
            precip = Color(0xFF6EC6FF),
            accent = Color(0xFFB8C4E8)
        )

        /** Day / bright sky — slate ink + deeper accents (readable on blue/white wash). */
        fun day() = NeonPalette(
            cloud = Color(0xFF1E2A3C),
            warm = Color(0xFFB86A00),
            precip = Color(0xFF1A527F),
            accent = Color(0xFF1E2A3C)
        )

        /** Hourly / Simple on day — uniform slate (same ink as Colored day cloud). */
        fun simpleDay() = NeonPalette(
            cloud = Color(0xFF1E2A3C),
            warm = Color(0xFF1E2A3C),
            precip = Color(0xFF1E2A3C),
            accent = Color(0xFF1E2A3C)
        )
    }
}

private fun DrawScope.drawAetherGlyph(
    icon: WeatherIcon,
    s: Float,
    stroke: Stroke,
    p: NeonPalette
) {
    when (icon) {
        WeatherIcon.Sun -> drawSun(s, stroke, p.warm)
        WeatherIcon.Moon -> drawMoon(s, stroke, p.warm, p.accent)
        WeatherIcon.Cloud -> drawCloud(s, stroke, p.cloud, y = 0.52f)
        WeatherIcon.CloudDrizzle -> {
            drawCloud(s, stroke, p.cloud, y = 0.42f, scale = 0.92f)
            drawDrizzleBeads(s, stroke, p.precip, top = 0.64f)
        }
        WeatherIcon.Partly -> {
            // Sun peeks upper-left (distinct from sheets that tuck sun upper-right).
            drawSunCompact(s, stroke, p.warm, center = Offset(s * 0.30f, s * 0.30f), scale = 0.55f)
            drawCloud(s, stroke, p.cloud, y = 0.58f, scale = 0.92f)
        }
        WeatherIcon.Rain -> {
            drawCloud(s, stroke, p.cloud, y = 0.40f, scale = 0.9f)
            drawRainDots(s, stroke, p.precip, top = 0.62f)
        }
        WeatherIcon.Storm -> {
            drawCloud(s, stroke, p.cloud, y = 0.36f, scale = 0.9f)
            drawBolt(s, stroke, p.warm)
        }
        WeatherIcon.Snow -> {
            drawCloud(s, stroke, p.cloud, y = 0.40f, scale = 0.9f)
            drawSnowMarks(s, stroke, p.precip, top = 0.62f)
        }
        WeatherIcon.Fog -> drawFog(s, stroke, p.precip, p.accent)
    }
}

/** Six uneven rays + ring — not 8 equal spokes. */
private fun DrawScope.drawSun(s: Float, stroke: Stroke, color: Color) {
    val c = Offset(s * 0.5f, s * 0.48f)
    drawCircle(color, radius = s * 0.16f, center = c, style = stroke)
    val lengths = floatArrayOf(0.30f, 0.36f, 0.30f, 0.38f, 0.30f, 0.36f)
    for (i in 0 until 6) {
        val a = Math.toRadians(i * 60.0 - 10.0)
        val inner = s * 0.24f
        val outer = s * lengths[i]
        val x1 = c.x + cos(a).toFloat() * inner
        val y1 = c.y + sin(a).toFloat() * inner
        val x2 = c.x + cos(a).toFloat() * outer
        val y2 = c.y + sin(a).toFloat() * outer
        drawLine(color, Offset(x1, y1), Offset(x2, y2), stroke.width, StrokeCap.Round)
        // Dot tips (distinct from continuous ray sheets).
        drawCircle(color, radius = stroke.width * 0.55f, center = Offset(x2, y2))
    }
}

private fun DrawScope.drawSunCompact(
    s: Float,
    stroke: Stroke,
    color: Color,
    center: Offset,
    scale: Float
) {
    drawCircle(color, radius = s * 0.10f * scale, center = center, style = stroke)
    for (i in 0 until 6) {
        val a = Math.toRadians(i * 60.0)
        val x1 = center.x + cos(a).toFloat() * s * 0.14f * scale
        val y1 = center.y + sin(a).toFloat() * s * 0.14f * scale
        val x2 = center.x + cos(a).toFloat() * s * 0.22f * scale
        val y2 = center.y + sin(a).toFloat() * s * 0.22f * scale
        drawLine(color, Offset(x1, y1), Offset(x2, y2), stroke.width * 0.9f, StrokeCap.Round)
    }
}

/**
 * Aether cloud: four lobes + gently arched underside (not a flat 3-lobe bar).
 */
private fun DrawScope.drawCloud(
    s: Float,
    stroke: Stroke,
    color: Color,
    y: Float,
    scale: Float = 1f
) {
    val cx = s * 0.5f
    val cy = s * y
    val path = Path().apply {
        // Left bolster
        moveTo(cx - s * 0.34f * scale, cy + s * 0.06f * scale)
        // Arched belly (subtle upward curve — distinct from flat baseline)
        quadraticTo(
            cx, cy + s * 0.14f * scale,
            cx + s * 0.34f * scale, cy + s * 0.06f * scale
        )
        // Right lobe
        cubicTo(
            cx + s * 0.46f * scale, cy + s * 0.04f * scale,
            cx + s * 0.46f * scale, cy - s * 0.16f * scale,
            cx + s * 0.28f * scale, cy - s * 0.18f * scale
        )
        // Upper-right crown
        cubicTo(
            cx + s * 0.30f * scale, cy - s * 0.34f * scale,
            cx + s * 0.08f * scale, cy - s * 0.36f * scale,
            cx - s * 0.02f * scale, cy - s * 0.26f * scale
        )
        // Upper-left crown (4th lobe feel)
        cubicTo(
            cx - s * 0.12f * scale, cy - s * 0.38f * scale,
            cx - s * 0.36f * scale, cy - s * 0.32f * scale,
            cx - s * 0.34f * scale, cy - s * 0.12f * scale
        )
        // Left return
        cubicTo(
            cx - s * 0.46f * scale, cy - s * 0.10f * scale,
            cx - s * 0.46f * scale, cy + s * 0.08f * scale,
            cx - s * 0.34f * scale, cy + s * 0.06f * scale
        )
        close()
    }
    drawPath(path, color, style = stroke)
}

/** Two small vertical beads — drizzle, not multi-streak rain. */
private fun DrawScope.drawDrizzleBeads(s: Float, stroke: Stroke, color: Color, top: Float) {
    val xs = floatArrayOf(0.42f, 0.58f)
    for (xFrac in xs) {
        val x = s * xFrac
        val y0 = s * top
        val y1 = y0 + s * 0.10f
        drawCircle(color, radius = stroke.width * 0.55f, center = Offset(x, y0))
        drawCircle(color, radius = stroke.width * 0.70f, center = Offset(x, y1))
    }
}

/** Three vertical teardrop marks under cloud — true rain (not diagonal dashes). */
private fun DrawScope.drawRainDots(s: Float, stroke: Stroke, color: Color, top: Float) {
    val xs = floatArrayOf(0.34f, 0.50f, 0.66f)
    val lens = floatArrayOf(0.14f, 0.18f, 0.14f)
    for (i in xs.indices) {
        val x = s * xs[i]
        val y0 = s * top
        val y1 = y0 + s * lens[i]
        drawLine(color, Offset(x, y0), Offset(x, y1), stroke.width, StrokeCap.Round)
        // Soft terminal bead
        drawCircle(color, radius = stroke.width * 0.65f, center = Offset(x, y1))
    }
}

/** Small X / diamond marks — not six-point asterisks. */
private fun DrawScope.drawSnowMarks(s: Float, stroke: Stroke, color: Color, top: Float) {
    val pts = listOf(
        Offset(s * 0.34f, s * (top + 0.06f)),
        Offset(s * 0.50f, s * (top + 0.14f)),
        Offset(s * 0.66f, s * (top + 0.05f))
    )
    val arm = s * 0.055f
    for (c in pts) {
        drawLine(color, c + Offset(-arm, -arm), c + Offset(arm, arm), stroke.width * 0.85f, StrokeCap.Round)
        drawLine(color, c + Offset(-arm, arm), c + Offset(arm, -arm), stroke.width * 0.85f, StrokeCap.Round)
    }
}

/**
 * Soft Z-hook bolt (rounded zig) — not a sharp nested lightning clone.
 */
private fun DrawScope.drawBolt(s: Float, stroke: Stroke, color: Color) {
    val path = Path().apply {
        moveTo(s * 0.58f, s * 0.48f)
        lineTo(s * 0.44f, s * 0.62f)
        lineTo(s * 0.54f, s * 0.62f)
        lineTo(s * 0.40f, s * 0.84f)
        lineTo(s * 0.56f, s * 0.66f)
        lineTo(s * 0.46f, s * 0.66f)
        close()
    }
    // Stroke-only silhouette keeps neon language (no solid fill clone of sheet bolts).
    drawPath(path, color, style = stroke)
    // Inner glow line
    drawLine(
        color,
        Offset(s * 0.52f, s * 0.52f),
        Offset(s * 0.46f, s * 0.78f),
        stroke.width * 0.7f,
        StrokeCap.Round
    )
}

private fun DrawScope.drawMoon(s: Float, stroke: Stroke, warm: Color, accent: Color) {
    val path = Path().apply {
        moveTo(s * 0.58f, s * 0.22f)
        cubicTo(s * 0.86f, s * 0.28f, s * 0.88f, s * 0.74f, s * 0.54f, s * 0.82f)
        cubicTo(s * 0.74f, s * 0.68f, s * 0.72f, s * 0.34f, s * 0.58f, s * 0.22f)
        close()
    }
    drawPath(path, warm, style = stroke)
    // Tiny diamond star (not a 4-point sheet star)
    val st = Offset(s * 0.28f, s * 0.30f)
    val d = s * 0.045f
    drawLine(accent, st + Offset(0f, -d), st + Offset(0f, d), stroke.width * 0.8f, StrokeCap.Round)
    drawLine(accent, st + Offset(-d, 0f), st + Offset(d, 0f), stroke.width * 0.8f, StrokeCap.Round)
}

/** Wavy soft bands — not straight dashed fog bars. */
private fun DrawScope.drawFog(s: Float, stroke: Stroke, precip: Color, accent: Color) {
    val rows = listOf(
        Triple(0.28f, 0.18f, 0.82f),
        Triple(0.44f, 0.24f, 0.78f),
        Triple(0.60f, 0.16f, 0.84f),
        Triple(0.76f, 0.28f, 0.72f)
    )
    rows.forEachIndexed { i, (y, x0, x1) ->
        val color = if (i % 2 == 0) precip else accent
        val path = Path().apply {
            moveTo(s * x0, s * y)
            cubicTo(
                s * (x0 + 0.18f), s * (y - 0.03f),
                s * (x1 - 0.18f), s * (y + 0.03f),
                s * x1, s * y
            )
        }
        drawPath(path, color, style = stroke)
    }
}
