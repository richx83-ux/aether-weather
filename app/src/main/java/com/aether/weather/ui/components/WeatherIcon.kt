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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aether.weather.data.WeatherIcon
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun WeatherGlyph(
    icon: WeatherIcon,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val stroke = Stroke(width = size.toPx() * 0.07f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val s = this.size.minDimension
        when (icon) {
            WeatherIcon.Sun -> {
                drawCircle(color = Color.Transparent, radius = s * 0.2f, center = center, style = stroke)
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
                val cloud = Path().apply {
                    moveTo(s * 0.28f, s * 0.72f)
                    cubicTo(s * 0.18f, s * 0.72f, s * 0.16f, s * 0.55f, s * 0.30f, s * 0.52f)
                    cubicTo(s * 0.32f, s * 0.38f, s * 0.55f, s * 0.38f, s * 0.60f, s * 0.50f)
                    cubicTo(s * 0.78f, s * 0.48f, s * 0.86f, s * 0.72f, s * 0.68f, s * 0.72f)
                    close()
                }
                drawPath(cloud, tint, style = stroke)
            }
            WeatherIcon.Cloud -> {
                val cloud = Path().apply {
                    moveTo(s * 0.22f, s * 0.62f)
                    cubicTo(s * 0.10f, s * 0.62f, s * 0.10f, s * 0.42f, s * 0.28f, s * 0.40f)
                    cubicTo(s * 0.32f, s * 0.22f, s * 0.62f, s * 0.22f, s * 0.68f, s * 0.40f)
                    cubicTo(s * 0.88f, s * 0.38f, s * 0.92f, s * 0.62f, s * 0.72f, s * 0.62f)
                    close()
                }
                drawPath(cloud, tint, style = stroke)
            }
            WeatherIcon.Rain -> {
                val cloud = Path().apply {
                    moveTo(s * 0.22f, s * 0.48f)
                    cubicTo(s * 0.12f, s * 0.48f, s * 0.12f, s * 0.30f, s * 0.28f, s * 0.28f)
                    cubicTo(s * 0.32f, s * 0.12f, s * 0.62f, s * 0.12f, s * 0.68f, s * 0.28f)
                    cubicTo(s * 0.86f, s * 0.26f, s * 0.90f, s * 0.48f, s * 0.72f, s * 0.48f)
                    close()
                }
                drawPath(cloud, tint, style = stroke)
                drawLine(tint, Offset(s * 0.36f, s * 0.58f), Offset(s * 0.36f, s * 0.78f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(s * 0.50f, s * 0.56f), Offset(s * 0.50f, s * 0.82f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(s * 0.64f, s * 0.58f), Offset(s * 0.64f, s * 0.78f), stroke.width, StrokeCap.Round)
            }
            WeatherIcon.Storm -> {
                val cloud = Path().apply {
                    moveTo(s * 0.22f, s * 0.44f)
                    cubicTo(s * 0.12f, s * 0.44f, s * 0.12f, s * 0.26f, s * 0.28f, s * 0.24f)
                    cubicTo(s * 0.32f, s * 0.10f, s * 0.62f, s * 0.10f, s * 0.68f, s * 0.24f)
                    cubicTo(s * 0.86f, s * 0.22f, s * 0.90f, s * 0.44f, s * 0.72f, s * 0.44f)
                    close()
                }
                drawPath(cloud, tint, style = stroke)
                val bolt = Path().apply {
                    moveTo(s * 0.52f, s * 0.48f)
                    lineTo(s * 0.40f, s * 0.66f)
                    lineTo(s * 0.52f, s * 0.66f)
                    lineTo(s * 0.44f, s * 0.86f)
                }
                drawPath(bolt, tint, style = stroke)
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
                val path = Path().apply {
                    moveTo(s * 0.62f, s * 0.22f)
                    cubicTo(s * 0.90f, s * 0.30f, s * 0.90f, s * 0.78f, s * 0.52f, s * 0.82f)
                    cubicTo(s * 0.78f, s * 0.70f, s * 0.78f, s * 0.34f, s * 0.62f, s * 0.22f)
                    close()
                }
                drawPath(path, tint, style = stroke)
            }
        }
    }
}
