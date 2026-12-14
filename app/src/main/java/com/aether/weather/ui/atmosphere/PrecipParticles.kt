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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.onSizeChanged
import com.aether.weather.data.AtmosphereState
import com.aether.weather.data.PrecipMode
import kotlin.math.cbrt
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Rainy-window–inspired precip layer:
 * - Far wind-angled streaks
 * - Mid/glass beads (gravity + wind + simplified coalescence) for rain/storm
 * - Soft drifting flakes for snow (and mixed)
 * - Light mist veil; storm lightning stays in sky canvas
 *
 * Capped particle counts for mid-device 60fps Compose Canvas.
 */
@Composable
fun PrecipParticleLayer(
    state: AtmosphereState,
    modifier: Modifier = Modifier
) {
    if (state.precipMode == PrecipMode.None || state.precipIntensity <= 0.01f) return

    val sim = remember { PrecipSimulator() }
    var frameTick by remember { mutableIntStateOf(0) }
    var widthPx by remember { mutableFloatStateOf(0f) }
    var heightPx by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(state.precipMode, state.precipIntensity, state.windStrength) {
        sim.configure(state.precipMode, state.precipIntensity, state.windStrength)
    }

    // Keep the frame loop alive across Landing ↔ Forecast and preview switches.
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last == 0L) last = now
                val dt = ((now - last) / 1_000_000_000f).coerceIn(0f, 0.048f)
                last = now
                if (widthPx > 1f && heightPx > 1f && sim.isActive()) {
                    sim.step(dt, widthPx, heightPx)
                    frameTick++
                }
            }
        }
    }

    // Read tick so Canvas redraws each frame.
    val tick = frameTick
    Canvas(
        modifier
            .fillMaxSize()
            .onSizeChanged { sz ->
                widthPx = sz.width.toFloat()
                heightPx = sz.height.toFloat()
            }
    ) {
        if (tick >= 0 && size.width > 1f) {
            drawMist(state)
            sim.draw(this)
        }
    }
}

private fun DrawScope.drawMist(state: AtmosphereState) {
    if (state.precipMode == PrecipMode.Snow) return
    val alpha = when (state.precipMode) {
        PrecipMode.Blizzard -> 0.10f + state.precipIntensity * 0.14f
        else -> 0.06f + state.precipIntensity * 0.10f
    }
    drawRect(
        brush = Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = alpha * 0.35f),
                Color.White.copy(alpha = alpha),
                Color.White.copy(alpha = alpha * 1.15f)
            )
        )
    )
}

private class Streak(
    var x: Float,
    var y: Float,
    var speed: Float,
    var len: Float,
    var thick: Float,
    var alpha: Float
)

private class Bead(
    var x: Float,
    var y: Float,
    var r: Float,
    var vx: Float,
    var vy: Float,
    var sliding: Boolean,
    var age: Float
)

private class Flake(
    var x: Float,
    var y: Float,
    var r: Float,
    var speed: Float,
    var phase: Float,
    var wobble: Float,
    var drift: Float,
    var alpha: Float
)

private class PrecipSimulator {
    private val rng = Random(42)
    private val streaks = ArrayList<Streak>(128)
    private val beads = ArrayList<Bead>(96)
    private val flakes = ArrayList<Flake>(120)

    private var mode = PrecipMode.Rain
    private var intensity = 0.5f
    private var wind = 0.3f
    private var coalesceTimer = 0f

    fun configure(mode: PrecipMode, intensity: Float, wind: Float) {
        val modeChanged = this.mode != mode
        this.mode = mode
        this.intensity = intensity.coerceIn(0f, 1f)
        this.wind = wind.coerceIn(0f, 1f)
        if (modeChanged) {
            streaks.clear()
            beads.clear()
            flakes.clear()
        }
    }

    fun isActive(): Boolean = mode != PrecipMode.None && intensity > 0.01f

    fun step(dt: Float, w: Float, h: Float) {
        if (!isActive()) return
        val wantStreaks = when (mode) {
            PrecipMode.Storm -> (70 + intensity * 70).toInt()
            PrecipMode.Rain, PrecipMode.Mixed -> (40 + intensity * 55).toInt()
            PrecipMode.Blizzard -> (40 + intensity * 50).toInt()
            PrecipMode.Snow -> (18 + intensity * 22).toInt()
            PrecipMode.None -> 0
        }
        val wantBeads = when (mode) {
            PrecipMode.Storm -> (36 + intensity * 40).toInt()
            PrecipMode.Rain -> (24 + intensity * 36).toInt()
            PrecipMode.Mixed -> (12 + intensity * 18).toInt()
            else -> 0
        }.coerceAtMost(80)
        val wantFlakes = when (mode) {
            PrecipMode.Blizzard -> (70 + intensity * 50).toInt()
            PrecipMode.Snow -> (45 + intensity * 55).toInt()
            PrecipMode.Mixed -> (20 + intensity * 28).toInt()
            else -> 0
        }.coerceAtMost(130)

        while (streaks.size < wantStreaks) streaks += spawnStreak(w, h, randomY = true)
        while (streaks.size > wantStreaks) streaks.removeAt(streaks.lastIndex)
        while (beads.size < wantBeads) beads += spawnBead(w, h)
        while (beads.size > wantBeads) beads.removeAt(beads.lastIndex)
        while (flakes.size < wantFlakes) flakes += spawnFlake(w, h, randomY = true)
        while (flakes.size > wantFlakes) flakes.removeAt(flakes.lastIndex)

        val windMul = if (mode == PrecipMode.Blizzard) 1.85f else 1f
        val windPx = wind * 140f * windMul
        val angle = (0.14f + wind * 0.38f) * (if (mode == PrecipMode.Blizzard) 1.45f else 1f)

        // Far streaks (rain / storm / wind-driven blizzard snow needles)
        for (s in streaks) {
            s.y += s.speed * dt * (if (mode == PrecipMode.Blizzard) 0.55f else 1f)
            s.x += s.speed * angle * dt + windPx * 0.15f * dt
            if (s.y > h + s.len || s.x > w + 80f) {
                recycleStreak(s, w)
            }
        }

        // Glass beads
        val g = 520f + intensity * 380f
        for (b in beads) {
            b.age += dt
            if (!b.sliding) {
                // Pin until volume wins; bigger beads start sooner
                val chance = ((b.r - 2.2f) / 6f).coerceIn(0f, 1f) * (0.35f + intensity * 0.8f) * dt
                if (rng.nextFloat() < chance) b.sliding = true
                b.vx += (windPx * 0.08f - b.vx) * dt * 1.5f
                b.x += b.vx * dt
            } else {
                b.vy += g * dt * (b.r / 5f).coerceIn(0.55f, 1.6f)
                b.vy = min(b.vy, 520f + b.r * 40f)
                // Stick-slip wobble
                b.vx += (windPx * 0.55f + sin(b.age * 3.1f + b.x * 0.02f) * 18f - b.vx) * dt * 2.2f
                b.x += b.vx * dt
                b.y += b.vy * dt
                // Occasional shed: shrink slightly
                if (rng.nextFloat() < 0.08f * dt) {
                    b.r = max(1.6f, b.r * 0.97f)
                }
            }
            if (b.y - b.r > h || b.x < -40f || b.x > w + 40f) {
                recycleBead(b, w)
            }
        }

        coalesceTimer += dt
        if (coalesceTimer > 0.045f && beads.size > 1) {
            coalesceTimer = 0f
            coalesceBeads()
        }

        // Snow flakes (blizzard: faster fall + strong horizontal drive)
        val flakeWind = if (mode == PrecipMode.Blizzard) windPx * 0.55f else windPx * 0.22f
        val flakeFall = if (mode == PrecipMode.Blizzard) 1.7f else 1f
        for (f in flakes) {
            f.phase += dt
            f.y += f.speed * dt * flakeFall
            f.x += (f.drift + flakeWind + sin(f.phase * f.wobble) * 22f) * dt
            if (f.y > h + f.r * 2f || f.x < -30f || f.x > w + 30f) {
                recycleFlake(f, w)
            }
        }
    }

    fun draw(scope: DrawScope) = with(scope) {
        val angle = 0.14f + wind * 0.38f
        // Streaks (behind beads)
        for (s in streaks) {
            val dx = s.len * angle
            drawLine(
                color = Color.White.copy(alpha = s.alpha),
                start = Offset(s.x, s.y),
                end = Offset(s.x + dx, s.y + s.len),
                strokeWidth = s.thick,
                cap = StrokeCap.Round
            )
        }
        // Flakes
        for (f in flakes) {
            drawCircle(
                color = Color.White.copy(alpha = f.alpha),
                radius = f.r,
                center = Offset(f.x, f.y)
            )
            // Soft halo
            drawCircle(
                color = Color.White.copy(alpha = f.alpha * 0.35f),
                radius = f.r * 1.55f,
                center = Offset(f.x, f.y)
            )
        }
        // Beads with rim + highlight (lens-ish, no refraction for GPU budget)
        for (b in beads) {
            drawCircle(Color(0xB8DCEEFF), radius = b.r, center = Offset(b.x, b.y))
            drawCircle(
                Color.White.copy(alpha = 0.55f),
                radius = b.r * 0.28f,
                center = Offset(b.x - b.r * 0.28f, b.y - b.r * 0.32f)
            )
            drawCircle(
                Color(0x332A4058),
                radius = b.r,
                center = Offset(b.x, b.y),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = max(1f, b.r * 0.12f))
            )
            if (b.sliding && b.vy > 40f) {
                // Short trail
                drawLine(
                    color = Color.White.copy(alpha = 0.22f),
                    start = Offset(b.x - b.vx * 0.02f, b.y - b.r * 0.2f),
                    end = Offset(b.x - b.vx * 0.04f, b.y - min(28f, b.vy * 0.06f)),
                    strokeWidth = b.r * 0.55f,
                    cap = StrokeCap.Round
                )
            }
        }
    }

    private fun coalesceBeads() {
        var i = 0
        while (i < beads.size) {
            val a = beads[i]
            var j = i + 1
            while (j < beads.size) {
                val b = beads[j]
                val dx = a.x - b.x
                val dy = a.y - b.y
                val dist = kotlin.math.sqrt(dx * dx + dy * dy)
                if (dist < a.r + b.r) {
                    // Volume-conserving merge (r = cbrt(r1^3 + r2^3))
                    val big = if (a.r >= b.r) a else b
                    val small = if (a.r >= b.r) b else a
                    val vol = big.r.pow(3) + small.r.pow(3)
                    big.r = cbrt(vol)
                    val t = small.r / (big.r + 0.001f)
                    big.x = big.x * (1f - t * 0.35f) + small.x * (t * 0.35f)
                    big.y = big.y * (1f - t * 0.35f) + small.y * (t * 0.35f)
                    big.vx = (big.vx + small.vx) * 0.5f
                    big.vy = max(big.vy, small.vy)
                    if (big.r > 3.4f) big.sliding = true
                    beads.removeAt(if (a.r >= b.r) j else i)
                    if (a.r < b.r) {
                        // removed i; restart outer at same index
                        i--
                        break
                    }
                    // removed j; don't advance j
                    continue
                }
                j++
            }
            i++
        }
    }

    private fun spawnStreak(w: Float, h: Float, randomY: Boolean): Streak {
        val i = intensity
        return Streak(
            x = rng.nextFloat() * (w + 80f) - 40f,
            y = if (randomY) rng.nextFloat() * h else -rng.nextFloat() * 80f,
            speed = 700f + rng.nextFloat() * (500f + i * 600f),
            len = 12f + rng.nextFloat() * (10f + i * 18f),
            thick = 1.1f + rng.nextFloat() * 1.4f,
            alpha = 0.28f + rng.nextFloat() * 0.45f
        )
    }

    private fun recycleStreak(s: Streak, w: Float) {
        s.x = rng.nextFloat() * (w + 80f) - 40f
        s.y = -rng.nextFloat() * 60f - s.len
        s.speed = 700f + rng.nextFloat() * (500f + intensity * 600f)
        s.len = 12f + rng.nextFloat() * (10f + intensity * 18f)
        s.thick = 1.1f + rng.nextFloat() * 1.4f
        s.alpha = 0.28f + rng.nextFloat() * 0.45f
    }

    private fun spawnBead(w: Float, h: Float): Bead {
        val r = 1.5f + rng.nextFloat() * (2.2f + intensity * 3.5f)
        return Bead(
            x = rng.nextFloat() * w,
            y = rng.nextFloat() * h * 0.85f,
            r = r,
            vx = (rng.nextFloat() - 0.5f) * 20f,
            vy = 0f,
            sliding = r > 4.2f && rng.nextFloat() < 0.25f,
            age = rng.nextFloat() * 4f
        )
    }

    private fun recycleBead(b: Bead, w: Float) {
        b.x = rng.nextFloat() * w
        b.y = -rng.nextFloat() * 40f
        b.r = 1.5f + rng.nextFloat() * (2.2f + intensity * 3.5f)
        b.vx = wind * 30f + (rng.nextFloat() - 0.5f) * 16f
        b.vy = 0f
        b.sliding = false
        b.age = 0f
    }

    private fun spawnFlake(w: Float, h: Float, randomY: Boolean): Flake {
        val r = 1.6f + rng.nextFloat() * (2.8f + intensity * 2.5f)
        return Flake(
            x = rng.nextFloat() * w,
            y = if (randomY) rng.nextFloat() * h else -rng.nextFloat() * 40f,
            r = r,
            speed = 28f + rng.nextFloat() * (36f + intensity * 40f),
            phase = rng.nextFloat() * 6.28f,
            wobble = 0.7f + rng.nextFloat() * 1.6f,
            drift = (rng.nextFloat() - 0.5f) * 30f,
            alpha = 0.55f + rng.nextFloat() * 0.4f
        )
    }

    private fun recycleFlake(f: Flake, w: Float) {
        f.x = rng.nextFloat() * w
        f.y = -8f - rng.nextFloat() * 40f
        f.r = 1.6f + rng.nextFloat() * (2.8f + intensity * 2.5f)
        f.speed = 28f + rng.nextFloat() * (36f + intensity * 40f)
        f.phase = rng.nextFloat() * 6.28f
        f.wobble = 0.7f + rng.nextFloat() * 1.6f
        f.drift = (rng.nextFloat() - 0.5f) * 30f
        f.alpha = 0.55f + rng.nextFloat() * 0.4f
    }
}
