package com.aether.weather.ui.atmosphere

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import com.aether.weather.data.AtmosphereState
import com.aether.weather.data.PrecipMode
import kotlin.math.min
import kotlin.random.Random

private const val MAX_SETTLED = 180
private const val MAX_PER_SHELF = 48

private class SettledFlake(
    var x: Float,
    var y: Float,
    var r: Float,
    var alpha: Float,
    val shelfId: String,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var clearing: Boolean = false
)

/**
 * Accumulates soft flakes on registered shelves (glass cards / headers).
 * Falling flakes stay in [PrecipParticleLayer]; this only grows/clears piles.
 * Shake the device to clear. Drawn via [settledSnowDraw] so touches pass through.
 */
@Stable
class SettlingSnowController {
    private val rng = Random(77)
    private val settled = ArrayList<SettledFlake>(MAX_SETTLED)
    private var mode = PrecipMode.None
    private var intensity = 0f
    private var spawnAcc = 0f

    /** Bump to force redraws of drawWithContent modifiers. */
    val revision = mutableIntStateOf(0)

    fun configure(mode: PrecipMode, intensity: Float, wind: Float) {
        val wasSnow = isSnowMode(this.mode)
        this.mode = mode
        this.intensity = intensity.coerceIn(0f, 1f)
        if (wasSnow && !isSnowMode(mode)) {
            beginClear(gentle = true)
        }
    }

    fun clearWithShake() = beginClear(gentle = false)

    private fun beginClear(gentle: Boolean) {
        for (s in settled) {
            s.clearing = true
            if (gentle) {
                s.vx = (rng.nextFloat() - 0.5f) * 60f
                s.vy = 30f + rng.nextFloat() * 50f
            } else {
                s.vx = (rng.nextFloat() - 0.5f) * 460f
                s.vy = -100f - rng.nextFloat() * 260f
            }
        }
        revision.intValue++
    }

    fun step(dt: Float, shelves: List<SnowShelf>, screenH: Float) {
        val snowing = isSnowMode(mode)
        var spawned = false
        if (snowing && shelves.isNotEmpty() && settled.size < MAX_SETTLED) {
            val rate = when (mode) {
                PrecipMode.Blizzard -> 28f + intensity * 36f
                PrecipMode.Mixed -> 8f + intensity * 10f
                else -> 14f + intensity * 18f
            }
            spawnAcc += rate * dt
            while (spawnAcc >= 1f && settled.size < MAX_SETTLED) {
                spawnAcc -= 1f
                val shelf = shelves[rng.nextInt(shelves.size)]
                val onShelf = settled.count { it.shelfId == shelf.id && !it.clearing }
                if (onShelf >= MAX_PER_SHELF || shelf.width < 12f) continue
                val lift = min(12f, onShelf * 0.12f)
                val x = shelf.left + 4f + rng.nextFloat() * (shelf.width - 8f).coerceAtLeast(1f)
                settled += SettledFlake(
                    x = x,
                    y = shelf.top - lift,
                    r = 1.3f + rng.nextFloat() * (1.8f + intensity * 1.6f),
                    alpha = 0.55f + rng.nextFloat() * 0.4f,
                    shelfId = shelf.id
                )
                spawned = true
            }
        }

        var i = 0
        var changed = spawned
        val hadClearing = settled.any { it.clearing }
        while (i < settled.size) {
            val p = settled[i]
            if (!p.clearing) {
                val shelf = shelves.find { it.id == p.shelfId }
                if (shelf == null) {
                    settled.removeAt(i)
                    changed = true
                    continue
                }
                p.x = p.x.coerceIn(shelf.left + 2f, shelf.right - 2f)
                val idx = settled.subList(0, i).count { it.shelfId == p.shelfId && !it.clearing }
                val lift = min(12f, idx * 0.12f)
                val newY = shelf.top - lift
                if (kotlin.math.abs(newY - p.y) > 0.5f) changed = true
                p.y = newY
            } else {
                p.vy += 560f * dt
                p.x += p.vx * dt
                p.y += p.vy * dt
                p.alpha -= dt * 1.5f
                changed = true
                if (p.alpha <= 0f || p.y > screenH + 60f) {
                    settled.removeAt(i)
                    continue
                }
            }
            i++
        }
        // Also mark changed when we spawned this frame (spawnAcc loop above).
        if (changed || hadClearing) {
            revision.intValue++
        }
    }

    fun drawShelfPiles(
        scope: ContentDrawScope,
        shelfId: String,
        shelfRootTop: Float,
        shelfRootLeft: Float
    ) {
        for (p in settled) {
            if (p.shelfId != shelfId) continue
            val lx = p.x - shelfRootLeft
            val ly = p.y - shelfRootTop
            scope.drawCircle(
                Color.White.copy(alpha = p.alpha.coerceIn(0f, 1f)),
                radius = p.r,
                center = Offset(lx, ly)
            )
            scope.drawCircle(
                Color.White.copy(alpha = p.alpha * 0.28f),
                radius = p.r * 1.45f,
                center = Offset(lx, ly)
            )
        }
    }

    private fun isSnowMode(m: PrecipMode) =
        m == PrecipMode.Snow || m == PrecipMode.Blizzard || m == PrecipMode.Mixed
}

val LocalSettlingSnow = compositionLocalOf<SettlingSnowController?> { null }

@Composable
fun rememberSettlingSnowController(): SettlingSnowController =
    remember { SettlingSnowController() }

@Composable
fun SettlingSnowHost(
    state: AtmosphereState,
    registry: SnowShelfRegistry,
    controller: SettlingSnowController
) {
    LaunchedEffect(state.precipMode, state.precipIntensity, state.windStrength) {
        controller.configure(state.precipMode, state.precipIntensity, state.windStrength)
    }
    RememberShakeToClear(enabled = true) {
        controller.clearWithShake()
    }
    LaunchedEffect(controller) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last == 0L) last = now
                val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.048f)
                last = now
                val shelves = registry.snapshot()
                val h = shelves.maxOfOrNull { it.bottom }?.plus(400f) ?: 2000f
                controller.step(dt, shelves, h)
            }
        }
    }
}

/** Draw accumulated snow on this shelf after content (touches unaffected). */
fun Modifier.settledSnowDraw(shelfId: String): Modifier = composed {
    val controller = LocalSettlingSnow.current
    val registry = LocalSnowShelfRegistry.current
    if (controller == null || registry == null) return@composed this
    val rev = controller.revision.intValue
    this.drawWithContent {
        drawContent()
        @Suppress("UNUSED_EXPRESSION")
        rev
        val shelf = registry.snapshot().find { it.id == shelfId } ?: return@drawWithContent
        controller.drawShelfPiles(this, shelfId, shelf.top, shelf.left)
    }
}
