package com.aether.weather.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Small Aether line-art hints beside the hero temperature.
 * Coat: cold + windy. Umbrella: medium–high rain chance.
 */
object ConditionBadgeRules {
    /** Apparent / air temp at or below this (°C) counts as cold. */
    const val ColdTempC = 8.0
    /** Wind at or above this (km/h) with cold → coat. */
    const val WindyKmh = 18.0
    /** Precip probability at or above this → umbrella. */
    const val UmbrellaPopPct = 40

    fun showCoat(tempC: Double, windKmh: Double): Boolean =
        tempC <= ColdTempC && windKmh >= WindyKmh

    fun showUmbrella(precipProbability: Int): Boolean =
        precipProbability >= UmbrellaPopPct
}

@Composable
fun ConditionBadges(
    tempC: Double,
    windKmh: Double,
    precipProbability: Int,
    tint: Color,
    modifier: Modifier = Modifier,
    iconSize: Dp = 22.dp
) {
    val coat = ConditionBadgeRules.showCoat(tempC, windKmh)
    val umbrella = ConditionBadgeRules.showUmbrella(precipProbability)
    if (!coat && !umbrella) return

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (coat) {
            ConditionGlyph(kind = ConditionGlyphKind.Coat, tint = tint, size = iconSize)
        }
        if (umbrella) {
            ConditionGlyph(kind = ConditionGlyphKind.Umbrella, tint = tint, size = iconSize)
        }
    }
}

private enum class ConditionGlyphKind { Coat, Umbrella }

@Composable
private fun ConditionGlyph(
    kind: ConditionGlyphKind,
    tint: Color,
    size: Dp
) {
    Canvas(modifier = Modifier.size(size)) {
        val s = this.size.minDimension
        val stroke = Stroke(width = s * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (kind) {
            ConditionGlyphKind.Coat -> drawCoat(s, stroke, tint)
            ConditionGlyphKind.Umbrella -> drawUmbrella(s, stroke, tint)
        }
    }
}

/** Simple A-line coat silhouette — distinct neon outline, not emoji. */
private fun DrawScope.drawCoat(s: Float, stroke: Stroke, color: Color) {
    val path = Path().apply {
        // Collar / shoulders
        moveTo(s * 0.50f, s * 0.14f)
        lineTo(s * 0.28f, s * 0.28f)
        lineTo(s * 0.18f, s * 0.42f)
        // Left hem
        lineTo(s * 0.22f, s * 0.88f)
        lineTo(s * 0.42f, s * 0.88f)
        // Center slit
        lineTo(s * 0.50f, s * 0.52f)
        lineTo(s * 0.58f, s * 0.88f)
        lineTo(s * 0.78f, s * 0.88f)
        // Right side up
        lineTo(s * 0.82f, s * 0.42f)
        lineTo(s * 0.72f, s * 0.28f)
        close()
    }
    drawPath(path, color, style = stroke)
    // Belt hint
    drawLine(
        color,
        Offset(s * 0.30f, s * 0.55f),
        Offset(s * 0.70f, s * 0.55f),
        stroke.width,
        StrokeCap.Round
    )
}

/** Domed umbrella + stick — neon line, not a filled sheet clone. */
private fun DrawScope.drawUmbrella(s: Float, stroke: Stroke, color: Color) {
    val canopy = Path().apply {
        moveTo(s * 0.14f, s * 0.48f)
        quadraticTo(s * 0.50f, s * 0.08f, s * 0.86f, s * 0.48f)
        quadraticTo(s * 0.68f, s * 0.40f, s * 0.50f, s * 0.42f)
        quadraticTo(s * 0.32f, s * 0.40f, s * 0.14f, s * 0.48f)
        close()
    }
    drawPath(canopy, color, style = stroke)
    // Shaft
    drawLine(
        color,
        Offset(s * 0.50f, s * 0.42f),
        Offset(s * 0.50f, s * 0.82f),
        stroke.width,
        StrokeCap.Round
    )
    // Handle hook
    drawArc(
        color = color,
        startAngle = 0f,
        sweepAngle = 160f,
        useCenter = false,
        topLeft = Offset(s * 0.38f, s * 0.74f),
        size = Size(s * 0.24f, s * 0.20f),
        style = stroke
    )
}
