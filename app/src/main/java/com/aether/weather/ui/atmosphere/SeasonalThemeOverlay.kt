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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.aether.weather.data.SeasonalThemePack
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Seasonal border/FX overlay only — drawn above the weather atmosphere,
 * never replaces sky / precip / feel.
 */
@Composable
fun SeasonalThemeOverlay(
    pack: SeasonalThemePack,
    isNight: Boolean,
    modifier: Modifier = Modifier
) {
    if (pack == SeasonalThemePack.Off) return

    var frameTick by remember { mutableIntStateOf(0) }
    var time by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(pack) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last == 0L) last = now
                val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.048f)
                last = now
                time += dt
                frameTick++
            }
        }
    }

    val christmasLights = remember { buildLightSlots(42) }
    val tick = frameTick
    Canvas(modifier.fillMaxSize()) {
        if (tick < 0 || size.width < 1f) return@Canvas
        when (pack) {
            SeasonalThemePack.Christmas -> drawChristmas(time, isNight, christmasLights)
            SeasonalThemePack.Halloween -> drawHalloween(time, isNight)
            SeasonalThemePack.Easter -> drawEaster(time, isNight)
            SeasonalThemePack.NewYear -> drawNewYear(time, isNight)
            SeasonalThemePack.Valentines -> drawValentines(time, isNight)
            SeasonalThemePack.BonfireNight -> drawBonfire(time, isNight)
            SeasonalThemePack.AutumnLeaves -> drawAutumn(time, isNight)
            SeasonalThemePack.Off -> Unit
        }
    }
}

// ── Christmas: day = tinsel border; night = garland + twinkly lights ────────

private fun DrawScope.drawChristmas(time: Float, isNight: Boolean, lights: List<LightSlot>) {
    val w = size.width
    val h = size.height
    val margin = 10f

    if (isNight) {
        // Evergreen garland band along the frame
        val green = Color(0xFF1F6B3A)
        val greenDeep = Color(0xFF0E3D22)
        val berry = Color(0xFFC62828)
        drawRect(
            brush = Brush.verticalGradient(
                listOf(greenDeep.copy(alpha = 0.55f), Color.Transparent, Color.Transparent, greenDeep.copy(alpha = 0.45f))
            )
        )
        drawRect(
            brush = Brush.horizontalGradient(
                listOf(greenDeep.copy(alpha = 0.50f), Color.Transparent, Color.Transparent, greenDeep.copy(alpha = 0.50f))
            )
        )

        val leafStroke = Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        for (i in 0 until 18) {
            val t = i / 17f
            val tx = margin + t * (w - 2 * margin)
            drawLeafSprig(Offset(tx, margin + 6f), 0f, green, greenDeep, leafStroke, 14f + (i % 3) * 2f)
            drawLeafSprig(Offset(tx, h - margin - 6f), Math.PI.toFloat(), green, greenDeep, leafStroke, 14f + (i % 3) * 2f)
        }
        for (i in 0 until 12) {
            val t = i / 11f
            val ly = margin + t * (h - 2 * margin)
            drawLeafSprig(Offset(margin + 6f, ly), -Math.PI.toFloat() / 2f, green, greenDeep, leafStroke, 12f)
            drawLeafSprig(Offset(w - margin - 6f, ly), Math.PI.toFloat() / 2f, green, greenDeep, leafStroke, 12f)
        }

        for (i in 0 until 14) {
            val t = (i + 0.5f) / 14f
            drawCircle(berry.copy(alpha = 0.85f), 3.2f, Offset(margin + t * (w - 2 * margin), margin + 10f))
            drawCircle(berry.copy(alpha = 0.75f), 3.0f, Offset(margin + t * (w - 2 * margin), h - margin - 10f))
        }

        // Twinkly fairy lights along the garland
        val palette = listOf(
            Color(0xFFFFF4C2),
            Color(0xFFFF6B6B),
            Color(0xFF7CFFB2),
            Color(0xFFFFD166),
            Color(0xFF7EC8FF),
            Color(0xFFFF9CEE)
        )
        for ((i, slot) in lights.withIndex()) {
            val pos = borderPoint(slot, w, h, margin + 4f)
            val twinkle = 0.35f + 0.65f * ((sin(time * (2.1f + slot.speed) + slot.phase) + 1f) * 0.5f)
            val c = palette[i % palette.size]
            val r = 3.2f + slot.size
            drawCircle(c.copy(alpha = 0.25f * twinkle), r * 3.2f, pos)
            drawCircle(c.copy(alpha = 0.85f * twinkle), r, pos)
            drawCircle(Color.White.copy(alpha = 0.55f * twinkle), r * 0.35f, pos)
        }
    } else {
        // Day: thick bushy dark-green tinsel frame + baubles + gold stars
        drawDayTinselFrame(time)
    }
}

/**
 * Daytime Christmas border — thick bushy dark-green tinsel as a rectangular
 * frame (~#1B301A / #253D26), with red/gold baubles and small gold stars.
 * Not thin dots or fairy lights.
 */
private fun DrawScope.drawDayTinselFrame(time: Float) {
    val w = size.width
    val h = size.height
    val band = 28f
    val forest = Color(0xFF1B301A)
    val forestMid = Color(0xFF253D26)
    val forestLit = Color(0xFF314F32)
    val redBauble = Color(0xFFC62828)
    val goldBauble = Color(0xFFC9A227)
    val goldStar = Color(0xFFE0B84A)

    // Opaque rectangular frame so tinsel reads on light sky
    drawRect(forest.copy(alpha = 0.97f), Offset(0f, 0f), androidx.compose.ui.geometry.Size(w, band))
    drawRect(forest.copy(alpha = 0.97f), Offset(0f, h - band), androidx.compose.ui.geometry.Size(w, band))
    drawRect(forest.copy(alpha = 0.97f), Offset(0f, 0f), androidx.compose.ui.geometry.Size(band, h))
    drawRect(forest.copy(alpha = 0.97f), Offset(w - band, 0f), androidx.compose.ui.geometry.Size(band, h))
    // Soft inner fade into sky
    drawRect(
        brush = Brush.verticalGradient(
            listOf(forestMid.copy(alpha = 0.55f), Color.Transparent),
            startY = band,
            endY = band + 18f
        )
    )
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color.Transparent, forestMid.copy(alpha = 0.55f)),
            startY = h - band - 18f,
            endY = h - band
        )
    )

    // Dense bushy tinsel needles along each edge (overlapping fronds)
    fun tinselEdge(edge: Int, count: Int) {
        for (i in 0 until count) {
            val t = i / (count - 1f).coerceAtLeast(1f)
            val jitter = sin(time * 0.4f + i * 0.7f + edge).toFloat()
            val base = when (edge) {
                0 -> Offset(t * w, band * 0.42f + jitter * 2f) // top, grow down
                1 -> Offset(w - band * 0.42f - jitter * 2f, t * h) // right, grow left
                2 -> Offset(t * w, h - band * 0.42f - jitter * 2f) // bottom, grow up
                else -> Offset(band * 0.42f + jitter * 2f, t * h) // left, grow right
            }
            val outward = when (edge) {
                0 -> Math.PI.toFloat() / 2f
                1 -> Math.PI.toFloat()
                2 -> -Math.PI.toFloat() / 2f
                else -> 0f
            }
            // Multiple needle layers per tuft = bushy tinsel
            for (layer in 0 until 5) {
                val spread = (layer - 2) * 0.28f + jitter * 0.05f
                val ang = outward + spread
                val len = band * (0.55f + (i % 3) * 0.08f + layer * 0.04f)
                val tip = Offset(base.x + cos(ang) * len, base.y + sin(ang) * len)
                val col = when (layer % 3) {
                    0 -> forest
                    1 -> forestMid
                    else -> forestLit
                }
                drawLine(col.copy(alpha = 0.95f), base, tip, 2.8f + (layer % 2), StrokeCap.Round)
                // Side needles for volume
                val mid = Offset((base.x + tip.x) * 0.55f, (base.y + tip.y) * 0.55f)
                val px = -sin(ang)
                val py = cos(ang)
                val side = len * 0.28f
                drawLine(
                    col.copy(alpha = 0.85f),
                    mid,
                    Offset(mid.x + px * side, mid.y + py * side),
                    2.1f,
                    StrokeCap.Round
                )
                drawLine(
                    col.copy(alpha = 0.85f),
                    mid,
                    Offset(mid.x - px * side, mid.y - py * side),
                    2.1f,
                    StrokeCap.Round
                )
            }
        }
    }
    tinselEdge(0, 28)
    tinselEdge(1, 22)
    tinselEdge(2, 28)
    tinselEdge(3, 22)

    // Extra corner puffs (bushier corners like real tinsel frames)
    val corners = listOf(
        Offset(band * 0.55f, band * 0.55f),
        Offset(w - band * 0.55f, band * 0.55f),
        Offset(band * 0.55f, h - band * 0.55f),
        Offset(w - band * 0.55f, h - band * 0.55f)
    )
    corners.forEachIndexed { ci, c ->
        for (k in 0 until 14) {
            val ang = k * (Math.PI * 2.0 / 14.0) + ci * 0.2
            val len = band * (0.7f + (k % 3) * 0.12f)
            drawLine(
                forestMid.copy(alpha = 0.95f),
                c,
                Offset(c.x + cos(ang).toFloat() * len, c.y + sin(ang).toFloat() * len),
                3.2f,
                StrokeCap.Round
            )
        }
    }

    // Red / gold baubles along the frame (proper ornaments, not light dots)
    fun bauble(pos: Offset, r: Float, fill: Color) {
        drawCircle(fill.copy(alpha = 0.95f), r, pos)
        drawCircle(Color.White.copy(alpha = 0.35f), r * 0.28f, Offset(pos.x - r * 0.28f, pos.y - r * 0.32f))
        // Cap
        drawRect(
            Color(0xFF5D4037).copy(alpha = 0.9f),
            topLeft = Offset(pos.x - r * 0.22f, pos.y - r * 1.05f),
            size = androidx.compose.ui.geometry.Size(r * 0.44f, r * 0.28f)
        )
    }
    val baubleSlots = buildList {
        for (i in 1 until 7) {
            val t = i / 7f
            add(Offset(t * w, band * 0.48f) to (i % 2 == 0))
            add(Offset(t * w, h - band * 0.48f) to (i % 2 != 0))
        }
        for (i in 1 until 5) {
            val t = i / 5f
            add(Offset(band * 0.48f, t * h) to (i % 2 == 0))
            add(Offset(w - band * 0.48f, t * h) to (i % 2 != 0))
        }
    }
    baubleSlots.forEachIndexed { i, (pos, gold) ->
        val bob = sin(time * 0.9f + i * 0.6f).toFloat() * 1.2f
        bauble(
            Offset(pos.x, pos.y + bob),
            6.5f + (i % 3),
            if (gold) goldBauble else redBauble
        )
    }

    // Small gold stars nestled in the tinsel
    fun star(c: Offset, s: Float) {
        val path = Path()
        for (i in 0 until 5) {
            val a = -Math.PI / 2.0 + i * (Math.PI * 2.0 / 5.0)
            val a2 = a + Math.PI / 5.0
            val ox = cos(a).toFloat() * s
            val oy = sin(a).toFloat() * s
            val ix = cos(a2).toFloat() * s * 0.4f
            val iy = sin(a2).toFloat() * s * 0.4f
            if (i == 0) path.moveTo(c.x + ox, c.y + oy) else path.lineTo(c.x + ox, c.y + oy)
            path.lineTo(c.x + ix, c.y + iy)
        }
        path.close()
        drawPath(path, goldStar.copy(alpha = 0.92f))
    }
    val starPts = listOf(
        Offset(band * 1.1f, band * 0.55f),
        Offset(w * 0.5f, band * 0.42f),
        Offset(w - band * 1.1f, band * 0.55f),
        Offset(band * 0.55f, h * 0.35f),
        Offset(w - band * 0.55f, h * 0.35f),
        Offset(band * 0.55f, h * 0.65f),
        Offset(w - band * 0.55f, h * 0.65f),
        Offset(band * 1.1f, h - band * 0.55f),
        Offset(w * 0.5f, h - band * 0.42f),
        Offset(w - band * 1.1f, h - band * 0.55f)
    )
    starPts.forEachIndexed { i, p ->
        val twinkle = 0.85f + 0.15f * sin(time * 1.3f + i).toFloat()
        star(p, 5.5f * twinkle)
    }
}

private fun DrawScope.drawLeafSprig(
    origin: Offset,
    angle: Float,
    green: Color,
    deep: Color,
    stroke: Stroke,
    length: Float
) {
    val ux = cos(angle)
    val uy = sin(angle)
    val tip = Offset(origin.x + ux * length, origin.y + uy * length)
    drawLine(deep.copy(alpha = 0.7f), origin, tip, stroke.width, StrokeCap.Round)
    val mid = Offset((origin.x + tip.x) * 0.55f, (origin.y + tip.y) * 0.55f)
    val px = -uy
    val py = ux
    drawLine(green.copy(alpha = 0.75f), mid, Offset(mid.x + px * length * 0.35f, mid.y + py * length * 0.35f), 2f, StrokeCap.Round)
    drawLine(green.copy(alpha = 0.75f), mid, Offset(mid.x - px * length * 0.35f, mid.y - py * length * 0.35f), 2f, StrokeCap.Round)
}

// ── Halloween ──────────────────────────────────────────────────────────────

private fun DrawScope.drawHalloween(time: Float, isNight: Boolean) {
    val w = size.width
    val h = size.height
    val orange = Color(0xFFFF8A1F)
    val purple = Color(0xFF5B2C8A)
    val edgeA = if (isNight) 0.55f else 0.38f

    drawRect(
        brush = Brush.verticalGradient(
            listOf(purple.copy(alpha = edgeA), Color.Transparent, Color.Transparent, orange.copy(alpha = edgeA * 0.7f))
        )
    )
    drawRect(
        brush = Brush.horizontalGradient(
            listOf(orange.copy(alpha = edgeA * 0.65f), Color.Transparent, Color.Transparent, purple.copy(alpha = edgeA * 0.65f))
        )
    )

    // Corner spiderwebs
    drawWeb(Offset(0f, 0f), 1f, 1f, w * 0.22f, Color.White.copy(alpha = if (isNight) 0.35f else 0.22f))
    drawWeb(Offset(w, 0f), -1f, 1f, w * 0.20f, Color.White.copy(alpha = if (isNight) 0.32f else 0.20f))
    drawWeb(Offset(0f, h), 1f, -1f, w * 0.18f, Color.White.copy(alpha = if (isNight) 0.28f else 0.18f))
    drawWeb(Offset(w, h), -1f, -1f, w * 0.18f, Color.White.copy(alpha = if (isNight) 0.28f else 0.18f))

    // Floating bats along top
    for (i in 0 until 5) {
        val t = (i + 1f) / 6f
        val flap = sin(time * 6f + i * 1.3f).toFloat()
        val y = 28f + flap * 6f + (i % 2) * 10f
        drawBat(Offset(w * t, y), 16f + (i % 3) * 3f, Color(0xFF1A1020).copy(alpha = 0.75f), flap)
    }

    // Jack-o'-lantern pumpkin (bottom-centre)
    val pulse = 0.55f + 0.45f * ((sin(time * 2.0f) + 1f) * 0.5f)
    drawPumpkin(Offset(w * 0.5f, h - 42f), 28f, pulse, isNight)

    // Soft jack-o glow dots along bottom
    for (i in 0 until 7) {
        val t = (i + 0.5f) / 7f
        if (t in 0.35f..0.65f) continue // leave space for pumpkin
        val g = 0.5f + 0.5f * sin(time * 2.2f + i).toFloat()
        drawCircle(orange.copy(alpha = 0.45f * g), 3.5f + g * 1.5f, Offset(w * t, h - 16f))
    }
}

private fun DrawScope.drawWeb(origin: Offset, sx: Float, sy: Float, radius: Float, color: Color) {
    val stroke = Stroke(width = 1.3f, cap = StrokeCap.Round)
    for (k in 1..4) {
        val r = radius * k / 4f
        val path = Path()
        path.moveTo(origin.x, origin.y + sy * r)
        path.quadraticTo(
            origin.x + sx * r * 0.55f,
            origin.y + sy * r * 0.55f,
            origin.x + sx * r,
            origin.y
        )
        drawPath(path, color, style = stroke)
    }
    for (a in 0..3) {
        val ang = a * (Math.PI / 6.0)
        drawLine(
            color,
            origin,
            Offset(origin.x + sx * cos(ang).toFloat() * radius, origin.y + sy * sin(ang).toFloat() * radius),
            1.1f,
            StrokeCap.Round
        )
    }
}

private fun DrawScope.drawBat(c: Offset, size: Float, color: Color, flap: Float) {
    val wing = size * (0.85f + flap * 0.15f)
    val path = Path().apply {
        moveTo(c.x, c.y)
        cubicTo(c.x - wing * 0.4f, c.y - size * 0.35f, c.x - wing, c.y - size * 0.1f, c.x - wing, c.y + size * 0.15f)
        quadraticTo(c.x - wing * 0.5f, c.y + size * 0.05f, c.x, c.y + size * 0.1f)
        quadraticTo(c.x + wing * 0.5f, c.y + size * 0.05f, c.x + wing, c.y + size * 0.15f)
        cubicTo(c.x + wing, c.y - size * 0.1f, c.x + wing * 0.4f, c.y - size * 0.35f, c.x, c.y)
        close()
    }
    drawPath(path, color)
}

/** Classic jack-o'-lantern with stem, ribs, and glowing face. */
private fun DrawScope.drawPumpkin(c: Offset, r: Float, glow: Float, isNight: Boolean) {
    val body = Color(0xFFE65100)
    val bodyDeep = Color(0xFFBF360C)
    val stem = Color(0xFF33691E)
    val face = Color(0xFFFFF59D).copy(alpha = if (isNight) 0.55f + 0.4f * glow else 0.35f)

    // Soft glow behind (night)
    if (isNight) {
        drawCircle(Color(0xFFFF8A1F).copy(alpha = 0.35f * glow), r * 1.55f, c)
    }

    // Three lobes
    drawCircle(bodyDeep, r * 0.78f, Offset(c.x - r * 0.42f, c.y + r * 0.05f))
    drawCircle(bodyDeep, r * 0.78f, Offset(c.x + r * 0.42f, c.y + r * 0.05f))
    drawCircle(body, r * 0.92f, c)

    // Stem
    drawRect(
        stem,
        topLeft = Offset(c.x - r * 0.12f, c.y - r * 1.15f),
        size = androidx.compose.ui.geometry.Size(r * 0.24f, r * 0.38f)
    )
    // Leaf curl
    drawLine(
        stem,
        Offset(c.x + r * 0.05f, c.y - r * 1.05f),
        Offset(c.x + r * 0.35f, c.y - r * 1.25f),
        3f,
        StrokeCap.Round
    )

    // Face cutouts (eyes + smile) lit from within
    val eyeY = c.y - r * 0.18f
    val eyePath = Path().apply {
        moveTo(c.x - r * 0.38f, eyeY + r * 0.12f)
        lineTo(c.x - r * 0.18f, eyeY - r * 0.22f)
        lineTo(c.x - r * 0.05f, eyeY + r * 0.12f)
        close()
    }
    val eyePathR = Path().apply {
        moveTo(c.x + r * 0.05f, eyeY + r * 0.12f)
        lineTo(c.x + r * 0.18f, eyeY - r * 0.22f)
        lineTo(c.x + r * 0.38f, eyeY + r * 0.12f)
        close()
    }
    drawPath(eyePath, face)
    drawPath(eyePathR, face)
    val smile = Path().apply {
        moveTo(c.x - r * 0.42f, c.y + r * 0.22f)
        quadraticTo(c.x, c.y + r * 0.55f, c.x + r * 0.42f, c.y + r * 0.22f)
        lineTo(c.x + r * 0.28f, c.y + r * 0.22f)
        quadraticTo(c.x, c.y + r * 0.38f, c.x - r * 0.28f, c.y + r * 0.22f)
        close()
    }
    drawPath(smile, face)
}

// ── Easter ─────────────────────────────────────────────────────────────────

private fun DrawScope.drawEaster(time: Float, isNight: Boolean) {
    val w = size.width
    val h = size.height
    val pastels = listOf(
        Color(0xFFFFC1E3),
        Color(0xFFB8E0FF),
        Color(0xFFC8F7C5),
        Color(0xFFFFE6A7),
        Color(0xFFD7C6FF)
    )
    val edge = if (isNight) 0.40f else 0.32f
    drawRect(
        brush = Brush.verticalGradient(
            listOf(pastels[0].copy(alpha = edge), Color.Transparent, Color.Transparent, pastels[2].copy(alpha = edge))
        )
    )
    drawRect(
        brush = Brush.horizontalGradient(
            listOf(pastels[1].copy(alpha = edge * 0.9f), Color.Transparent, Color.Transparent, pastels[3].copy(alpha = edge * 0.9f))
        )
    )

    // Egg motifs in corners
    drawEgg(Offset(28f, 36f), 16f, 22f, pastels[0], pastels[1], time)
    drawEgg(Offset(w - 28f, 36f), 16f, 22f, pastels[2], pastels[3], time + 1f)
    drawEgg(Offset(28f, h - 36f), 15f, 20f, pastels[4], pastels[0], time + 2f)
    drawEgg(Offset(w - 28f, h - 36f), 15f, 20f, pastels[1], pastels[2], time + 3f)

    // Soft floral dots along edges
    for (i in 0 until 12) {
        val t = (i + 0.5f) / 12f
        val c = pastels[i % pastels.size]
        val pulse = 0.55f + 0.25f * sin(time * 1.4f + i).toFloat()
        drawCircle(c.copy(alpha = 0.55f * pulse), 3.5f, Offset(w * t, 14f))
        drawCircle(c.copy(alpha = 0.45f * pulse), 3.2f, Offset(w * t, h - 14f))
    }
}

private fun DrawScope.drawEgg(
    c: Offset,
    rx: Float,
    ry: Float,
    fill: Color,
    stripe: Color,
    phase: Float
) {
    val path = Path().apply {
        addOval(Rect(c.x - rx, c.y - ry, c.x + rx, c.y + ry))
    }
    drawPath(path, fill.copy(alpha = 0.85f))
    drawLine(
        stripe.copy(alpha = 0.7f),
        Offset(c.x - rx * 0.7f, c.y + sin(phase).toFloat() * 2f),
        Offset(c.x + rx * 0.7f, c.y + sin(phase).toFloat() * 2f),
        2.2f,
        StrokeCap.Round
    )
    drawCircle(Color.White.copy(alpha = 0.35f), 3f, Offset(c.x - rx * 0.25f, c.y - ry * 0.35f))
}

// ── Lighter stubs ──────────────────────────────────────────────────────────

private fun DrawScope.drawNewYear(time: Float, isNight: Boolean) {
    val w = size.width
    val h = size.height
    val gold = Color(0xFFFFD54F)
    val silver = Color(0xFFE8EEF5)
    val a = if (isNight) 0.45f else 0.28f
    drawRect(
        brush = Brush.verticalGradient(
            listOf(gold.copy(alpha = a), Color.Transparent, Color.Transparent, silver.copy(alpha = a * 0.8f))
        )
    )
    // Spark bursts in corners
    for (i in 0 until 8) {
        val ang = i * (Math.PI / 4.0) + time * 0.4
        val pulse = 0.4f + 0.6f * ((sin(time * 3f + i) + 1f) * 0.5f)
        listOf(Offset(24f, 24f), Offset(w - 24f, 24f), Offset(24f, h - 24f), Offset(w - 24f, h - 24f)).forEach { o ->
            drawLine(
                gold.copy(alpha = 0.55f * pulse),
                o,
                Offset(o.x + cos(ang).toFloat() * 18f, o.y + sin(ang).toFloat() * 18f),
                1.6f,
                StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawValentines(time: Float, isNight: Boolean) {
    val w = size.width
    val h = size.height
    val rose = Color(0xFFE91E63)
    val blush = Color(0xFFFF8AAB)
    val a = if (isNight) 0.42f else 0.30f
    drawRect(
        brush = Brush.verticalGradient(
            listOf(rose.copy(alpha = a), Color.Transparent, Color.Transparent, blush.copy(alpha = a * 0.85f))
        )
    )
    drawRect(
        brush = Brush.horizontalGradient(
            listOf(blush.copy(alpha = a * 0.7f), Color.Transparent, Color.Transparent, rose.copy(alpha = a * 0.7f))
        )
    )
    // Small hearts in corners
    listOf(Offset(26f, 32f), Offset(w - 26f, 32f), Offset(26f, h - 32f), Offset(w - 26f, h - 32f)).forEachIndexed { i, o ->
        val s = 10f + 2f * sin(time * 1.5f + i).toFloat()
        drawHeart(o, s, rose.copy(alpha = 0.75f))
    }
}

private fun DrawScope.drawHeart(c: Offset, s: Float, color: Color) {
    val path = Path().apply {
        moveTo(c.x, c.y + s * 0.35f)
        cubicTo(c.x - s, c.y - s * 0.1f, c.x - s * 0.85f, c.y - s, c.x, c.y - s * 0.45f)
        cubicTo(c.x + s * 0.85f, c.y - s, c.x + s, c.y - s * 0.1f, c.x, c.y + s * 0.35f)
        close()
    }
    drawPath(path, color)
}

private fun DrawScope.drawBonfire(time: Float, isNight: Boolean) {
    val w = size.width
    val h = size.height
    val ember = Color(0xFFFF6D00)
    val flame = Color(0xFFFFCA28)
    val a = if (isNight) 0.50f else 0.32f
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color.Transparent, Color.Transparent, ember.copy(alpha = a * 0.35f), ember.copy(alpha = a))
        )
    )
    // Ember sparks rising from bottom
    for (i in 0 until 14) {
        val t = (i + 0.3f) / 14f
        val rise = ((time * (0.28f + (i % 5) * 0.06f) + i * 0.2f) % 1f)
        val x = w * t + sin(time * 1.6f + i).toFloat() * 8f
        val y = h - 12f - rise * h * 0.28f
        val fade = (1f - rise)
        drawCircle(
            (if (i % 2 == 0) ember else flame).copy(alpha = 0.50f * fade),
            2.2f + (1f - rise) * 2f,
            Offset(x, y)
        )
    }

    // Firework launches — rocket trail up, then burst
    val fireworkColors = listOf(
        Color(0xFFFF5252),
        Color(0xFFFFEB3B),
        Color(0xFF69F0AE),
        Color(0xFF40C4FF),
        Color(0xFFFF80AB),
        Color(0xFFFFAB40)
    )
    for (f in 0 until 5) {
        val cycle = 3.2f + f * 0.55f
        val phase = ((time + f * 1.1f) % cycle) / cycle
        val launchX = w * (0.12f + f * 0.18f)
        val peakY = h * (0.22f + (f % 3) * 0.08f)
        val launchY = h - 8f
        if (phase < 0.45f) {
            // Ascending rocket + spark trail
            val t = phase / 0.45f
            val y = launchY + (peakY - launchY) * t
            val trail = fireworkColors[f % fireworkColors.size]
            drawCircle(trail.copy(alpha = 0.9f), 3.2f, Offset(launchX, y))
            for (k in 1..5) {
                val ty = y + k * 10f
                if (ty < launchY) {
                    drawCircle(trail.copy(alpha = 0.35f * (1f - k / 6f)), 2f, Offset(launchX + sin(time * 8f + k).toFloat() * 2f, ty))
                }
            }
        } else {
            // Burst
            val t = ((phase - 0.45f) / 0.55f).coerceIn(0f, 1f)
            val fade = (1f - t)
            val radius = 18f + t * 48f
            val burstColor = fireworkColors[(f + 2) % fireworkColors.size]
            val spokes = 10 + f
            for (s in 0 until spokes) {
                val ang = s * (Math.PI * 2.0 / spokes) + f * 0.2
                val spark = Offset(
                    launchX + cos(ang).toFloat() * radius,
                    peakY + sin(ang).toFloat() * radius * 0.85f + t * 12f
                )
                drawCircle(burstColor.copy(alpha = 0.75f * fade), 2.4f + fade, spark)
                if (s % 2 == 0) {
                    drawCircle(Color.White.copy(alpha = 0.45f * fade), 1.4f, spark)
                }
            }
            // Secondary inner ring
            val r2 = radius * 0.45f
            for (s in 0 until 6) {
                val ang = s * (Math.PI / 3.0) + time
                drawCircle(
                    flame.copy(alpha = 0.55f * fade),
                    2f,
                    Offset(launchX + cos(ang).toFloat() * r2, peakY + sin(ang).toFloat() * r2)
                )
            }
        }
    }
}

private fun DrawScope.drawAutumn(time: Float, isNight: Boolean) {
    val w = size.width
    val h = size.height
    val leaves = listOf(Color(0xFFD84315), Color(0xFFF9A825), Color(0xFFEF6C00), Color(0xFF8D6E63), Color(0xFFA1887F))
    val a = if (isNight) 0.38f else 0.28f
    drawRect(
        brush = Brush.verticalGradient(
            listOf(leaves[1].copy(alpha = a * 0.7f), Color.Transparent, Color.Transparent, leaves[0].copy(alpha = a))
        )
    )
    // Fewer, larger, slower-drifting leaves (not snow-like)
    for (i in 0 until 8) {
        val speed = 0.045f + (i % 3) * 0.012f
        val drift = ((time * speed + i * 0.21f) % 1f)
        val sway = sin(time * 0.55f + i * 1.1f).toFloat() * 28f
        val x = ((i * 137) % 1000) / 1000f * w + sway
        val y = -40f + drift * (h + 80f)
        val rot = time * (0.22f + i * 0.02f) + i
        val leafSize = 22f + (i % 4) * 6f
        drawLeafShape(Offset(x, y), leafSize, rot, leaves[i % leaves.size].copy(alpha = 0.82f))
    }
}

private fun DrawScope.drawLeafShape(c: Offset, s: Float, rot: Float, color: Color) {
    val ux = cos(rot)
    val uy = sin(rot)
    val tip = Offset(c.x + ux * s, c.y + uy * s)
    val left = Offset(c.x - uy * s * 0.62f, c.y + ux * s * 0.62f)
    val right = Offset(c.x + uy * s * 0.62f, c.y - ux * s * 0.62f)
    val base = Offset(c.x - ux * s * 0.35f, c.y - uy * s * 0.35f)
    val path = Path().apply {
        moveTo(base.x, base.y)
        quadraticTo(left.x, left.y, tip.x, tip.y)
        quadraticTo(right.x, right.y, base.x, base.y)
        close()
    }
    drawPath(path, color)
    // Stem vein so it reads as a leaf, not a flake
    drawLine(
        Color(0xFF5D4037).copy(alpha = 0.45f),
        base,
        tip,
        1.6f,
        StrokeCap.Round
    )
}

// ── helpers ────────────────────────────────────────────────────────────────

private data class LightSlot(val t: Float, val edge: Int, val phase: Float, val speed: Float, val size: Float)

private fun buildLightSlots(count: Int): List<LightSlot> = buildList {
    val perEdge = (count / 4).coerceAtLeast(6)
    for (edge in 0 until 4) {
        for (i in 0 until perEdge) {
            val rng = Random(edge * 97 + i * 41 + 7)
            add(
                LightSlot(
                    t = (i + 0.5f) / perEdge,
                    edge = edge,
                    phase = rng.nextFloat() * 6.28f,
                    speed = 0.4f + rng.nextFloat() * 1.6f,
                    size = rng.nextFloat() * 1.8f
                )
            )
        }
    }
}

private fun borderPoint(slot: LightSlot, w: Float, h: Float, inset: Float): Offset {
    val spanW = w - 2 * inset
    val spanH = h - 2 * inset
    return when (slot.edge) {
        0 -> Offset(inset + slot.t * spanW, inset) // top
        1 -> Offset(w - inset, inset + slot.t * spanH) // right
        2 -> Offset(inset + slot.t * spanW, h - inset) // bottom
        else -> Offset(inset, inset + slot.t * spanH) // left
    }
}
