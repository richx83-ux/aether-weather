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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.aether.weather.data.AtmosphereState
import com.aether.weather.data.WeatherFeel
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/**
 * Frosted-window look inspired by rimed glass photos: cool blue pane,
 * dense feathery fern/plume crystals packed along the edges, sparkling
 * white highlights, and a clearer sparse center for readability.
 */
@Composable
fun FrostWindowLayer(
    state: AtmosphereState,
    modifier: Modifier = Modifier
) {
    if (state.feel != WeatherFeel.Frost) return

    var frameTick by remember { mutableIntStateOf(0) }
    var time by remember { mutableFloatStateOf(0f) }

    val plumes = remember { buildFernGarden() }
    val sparkles = remember { buildSparkles() }
    val bloomPatches = remember { buildBloomPatches() }

    LaunchedEffect(Unit) {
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

    val tick = frameTick
    val night = state.isNight
    Canvas(modifier.fillMaxSize()) {
        if (tick < 0 || size.width < 1f) return@Canvas
        val w = size.width
        val h = size.height
        val scale = minOf(w, h)

        // Cool blue glass pane
        val glassTop = if (night) Color(0xFF15263F) else Color(0xFF5E96C0)
        val glassMid = if (night) Color(0xFF1E334C) else Color(0xFF7AADCB)
        val glassBot = if (night) Color(0xFF101C2E) else Color(0xFF93C0D8)
        drawRect(
            brush = Brush.verticalGradient(
                listOf(
                    glassTop.copy(alpha = if (night) 0.62f else 0.48f),
                    glassMid.copy(alpha = if (night) 0.40f else 0.32f),
                    glassBot.copy(alpha = if (night) 0.58f else 0.44f)
                )
            )
        )

        // Soft frost haze — denser at edges, clearer center
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.02f),
                    Color.White.copy(alpha = 0.08f),
                    Color(0xFFEAF4FF).copy(alpha = 0.42f)
                ),
                center = Offset(w * 0.5f, h * 0.46f),
                radius = w * 0.88f
            )
        )
        drawRect(
            brush = Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.62f),
                    Color.White.copy(alpha = 0.18f),
                    Color.Transparent,
                    Color.Transparent,
                    Color.White.copy(alpha = 0.14f),
                    Color.White.copy(alpha = 0.55f)
                )
            )
        )
        drawRect(
            brush = Brush.horizontalGradient(
                listOf(
                    Color.White.copy(alpha = 0.58f),
                    Color.Transparent,
                    Color.Transparent,
                    Color.White.copy(alpha = 0.58f)
                )
            )
        )

        // Soft white rime blooms near corners / frame (photo-like density base)
        val ice = Color(0xFFF7FCFF)
        val iceBlue = Color(0xFFC5DFF4)
        for (patch in bloomPatches) {
            val c = Offset(patch.x * w, patch.y * h)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ice.copy(alpha = 0.55f * patch.alpha),
                        iceBlue.copy(alpha = 0.22f * patch.alpha),
                        Color.Transparent
                    ),
                    center = c,
                    radius = scale * patch.radius
                ),
                radius = scale * patch.radius,
                center = c
            )
        }

        for (seed in plumes) {
            val breathe = 0.94f + 0.06f * sin(time * 0.5f + seed.phase).toFloat()
            drawFernPlume(
                origin = Offset(seed.origin.x * w, seed.origin.y * h),
                dir = seed.dir,
                length = seed.length * scale * breathe,
                curl = seed.curl,
                branches = seed.branches,
                ice = ice,
                iceBlue = iceBlue
            )
        }

        // Sparkling white highlights (twinkle) — mostly on the frosted rim
        for (s in sparkles) {
            val twinkle = 0.30f + 0.70f * ((sin(time * 2.6f + s.phase) + 1f) * 0.5f)
            val c = Offset(s.x * w, s.y * h)
            val r = s.size * twinkle
            drawCircle(Color.White.copy(alpha = 0.70f * twinkle), radius = r, center = c)
            drawCircle(iceBlue.copy(alpha = 0.28f * twinkle), radius = r * 2.4f, center = c)
            // Tiny cross sparkle for brighter ones
            if (s.size > 1.6f) {
                val arm = r * 2.2f
                drawLine(
                    Color.White.copy(alpha = 0.45f * twinkle),
                    Offset(c.x - arm, c.y),
                    Offset(c.x + arm, c.y),
                    1.1f,
                    StrokeCap.Round
                )
                drawLine(
                    Color.White.copy(alpha = 0.45f * twinkle),
                    Offset(c.x, c.y - arm),
                    Offset(c.x, c.y + arm),
                    1.1f,
                    StrokeCap.Round
                )
            }
        }
    }
}

private data class FernSeed(
    val origin: Offset,
    val dir: Offset,
    val length: Float,
    val curl: Float,
    val branches: Int,
    val phase: Float
)

private data class Sparkle(
    val x: Float,
    val y: Float,
    val size: Float,
    val phase: Float
)

private data class BloomPatch(
    val x: Float,
    val y: Float,
    val radius: Float,
    val alpha: Float
)

private fun buildFernGarden(): List<FernSeed> = buildList {
    // Dense packed plumes along all four edges, growing inward.
    fun addEdge(
        count: Int,
        alongTop: Boolean = false,
        alongBottom: Boolean = false,
        alongLeft: Boolean = false,
        alongRight: Boolean = false
    ) {
        for (i in 0 until count) {
            val t = (i + 0.5f) / count
            val jitter = ((i * 37) % 11) / 110f
            val (origin, dir) = when {
                alongTop -> Offset(0.02f + t * 0.96f, 0.01f + jitter * 0.04f) to
                    Offset((i % 5 - 2) * 0.12f, 1f)
                alongBottom -> Offset(0.02f + t * 0.96f, 0.99f - jitter * 0.04f) to
                    Offset((i % 5 - 2) * 0.12f, -1f)
                alongLeft -> Offset(0.01f + jitter * 0.04f, 0.04f + t * 0.92f) to
                    Offset(1f, (i % 5 - 2) * 0.12f)
                else -> Offset(0.99f - jitter * 0.04f, 0.04f + t * 0.92f) to
                    Offset(-1f, (i % 5 - 2) * 0.12f)
            }
            add(
                FernSeed(
                    origin = origin,
                    dir = dir,
                    length = 0.16f + (i % 6) * 0.028f + if (i % 3 == 0) 0.06f else 0f,
                    curl = if (i % 2 == 0) 0.42f else -0.42f,
                    branches = 6 + (i % 5),
                    phase = i * 0.41f + if (alongTop) 0f else if (alongBottom) 1.7f else if (alongLeft) 3.1f else 4.6f
                )
            )
        }
    }
    addEdge(14, alongTop = true)
    addEdge(14, alongBottom = true)
    addEdge(12, alongLeft = true)
    addEdge(12, alongRight = true)

    // Corner fans — densest fern clusters like real window frost
    val corners = listOf(
        Offset(0.02f, 0.03f) to Offset(1f, 1f),
        Offset(0.98f, 0.03f) to Offset(-1f, 1f),
        Offset(0.02f, 0.97f) to Offset(1f, -1f),
        Offset(0.98f, 0.97f) to Offset(-1f, -1f)
    )
    corners.forEachIndexed { ci, (o, baseDir) ->
        for (k in 0 until 7) {
            val ang = (k - 3) * 0.22f
            val dx = baseDir.x * cos(ang) - baseDir.y * sin(ang)
            val dy = baseDir.x * sin(ang) + baseDir.y * cos(ang)
            add(
                FernSeed(
                    origin = o,
                    dir = Offset(dx, dy),
                    length = 0.20f + k * 0.022f,
                    curl = if (k % 2 == 0) 0.5f else -0.45f,
                    branches = 7 + (k % 3),
                    phase = ci * 1.3f + k * 0.5f
                )
            )
        }
    }

    // Sparse mid-rim only (keep center clear)
    for (i in 0 until 6) {
        val a = i * (Math.PI * 2.0 / 6.0) + 0.2
        val ox = 0.5f + cos(a).toFloat() * 0.40f
        val oy = 0.5f + sin(a).toFloat() * 0.42f
        add(
            FernSeed(
                origin = Offset(ox, oy),
                dir = Offset(-cos(a).toFloat(), -sin(a).toFloat()),
                length = 0.10f + (i % 3) * 0.02f,
                curl = if (i % 2 == 0) 0.35f else -0.35f,
                branches = 4 + (i % 2),
                phase = i * 0.88f
            )
        )
    }
}

private fun buildSparkles(): List<Sparkle> =
    List(64) { i ->
        val rng = Random(i * 97 + 13)
        Sparkle(
            x = rng.nextFloat(),
            y = rng.nextFloat(),
            size = 0.7f + rng.nextFloat() * 2.0f,
            phase = rng.nextFloat() * 6.28f
        )
    }.filter { s ->
        val dx = s.x - 0.5f
        val dy = s.y - 0.48f
        // Prefer rim; leave center mostly clear
        dx * dx + dy * dy > 0.07f
    }

private fun buildBloomPatches(): List<BloomPatch> = listOf(
    BloomPatch(0.06f, 0.08f, 0.22f, 0.9f),
    BloomPatch(0.94f, 0.07f, 0.20f, 0.85f),
    BloomPatch(0.05f, 0.92f, 0.18f, 0.8f),
    BloomPatch(0.95f, 0.93f, 0.21f, 0.88f),
    BloomPatch(0.5f, 0.03f, 0.16f, 0.55f),
    BloomPatch(0.5f, 0.97f, 0.15f, 0.5f),
    BloomPatch(0.02f, 0.5f, 0.14f, 0.55f),
    BloomPatch(0.98f, 0.5f, 0.14f, 0.55f),
    BloomPatch(0.18f, 0.04f, 0.12f, 0.45f),
    BloomPatch(0.82f, 0.05f, 0.11f, 0.42f)
)

/** Feathery fern / plume: curved spine with paired pinnae + sub-fronds. */
private fun DrawScope.drawFernPlume(
    origin: Offset,
    dir: Offset,
    length: Float,
    curl: Float,
    branches: Int,
    ice: Color,
    iceBlue: Color
) {
    val len = hypot(dir.x.toDouble(), dir.y.toDouble()).toFloat().coerceAtLeast(0.001f)
    val ux = dir.x / len
    val uy = dir.y / len
    val px = -uy
    val py = ux

    val spine = Path()
    val steps = 16
    spine.moveTo(origin.x, origin.y)
    for (i in 1..steps) {
        val t = i / steps.toFloat()
        val along = length * t
        val side = sin(t * Math.PI.toFloat() * 1.15f) * length * 0.10f * curl
        spine.lineTo(
            origin.x + ux * along + px * side,
            origin.y + uy * along + py * side
        )
    }
    drawPath(spine, iceBlue.copy(alpha = 0.30f), style = Stroke(width = 5.2f, cap = StrokeCap.Round))
    drawPath(spine, ice.copy(alpha = 0.78f), style = Stroke(width = 2.0f, cap = StrokeCap.Round))

    for (b in 1..branches) {
        val t = b / (branches + 1f)
        val along = length * t
        val side = sin(t * Math.PI.toFloat() * 1.15f) * length * 0.10f * curl
        val base = Offset(
            origin.x + ux * along + px * side,
            origin.y + uy * along + py * side
        )
        val pinnaLen = length * (0.20f + (1f - t) * 0.34f)
        for (sign in floatArrayOf(-1f, 1f)) {
            val tip = Offset(
                base.x + ux * pinnaLen * 0.32f + px * sign * pinnaLen,
                base.y + uy * pinnaLen * 0.32f + py * sign * pinnaLen
            )
            val mid = Offset(
                (base.x + tip.x) * 0.5f + px * sign * pinnaLen * 0.18f * curl,
                (base.y + tip.y) * 0.5f + py * sign * pinnaLen * 0.18f * curl
            )
            val leaflet = Path().apply {
                moveTo(base.x, base.y)
                quadraticTo(mid.x, mid.y, tip.x, tip.y)
            }
            drawPath(
                leaflet,
                ice.copy(alpha = 0.52f + (1f - t) * 0.28f),
                style = Stroke(width = 1.25f, cap = StrokeCap.Round)
            )
            // Sub-fronds (feathery detail)
            val sub = pinnaLen * 0.32f
            for (s in 1..2) {
                val st = s / 3f
                val alongLeaf = Offset(
                    base.x + (tip.x - base.x) * st,
                    base.y + (tip.y - base.y) * st
                )
                drawLine(
                    ice.copy(alpha = 0.38f),
                    alongLeaf,
                    Offset(
                        alongLeaf.x + px * sign * sub * (1.1f - st) - ux * sub * 0.25f,
                        alongLeaf.y + py * sign * sub * (1.1f - st) - uy * sub * 0.25f
                    ),
                    0.95f,
                    StrokeCap.Round
                )
            }
        }
    }
}
