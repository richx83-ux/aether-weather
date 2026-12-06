/**
 * Canvas atmosphere: sky gradient, sun/moon/stars, drifting clouds, fog, precip.
 * Port of Aether AtmosphereBackdrop + simplified particle layers.
 */

import {
  WeatherFeel,
  PrecipMode,
  paletteStops,
} from "./weather-mapping.js";

function lerp(a, b, t) {
  return a + (b - a) * t;
}

function mulberry32(a) {
  return function () {
    let t = (a += 0x6d2b79f5);
    t = Math.imul(t ^ (t >>> 15), t | 1);
    t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

export class AtmosphereRenderer {
  constructor(canvas) {
    this.canvas = canvas;
    this.ctx = canvas.getContext("2d");
    this.state = null;
    this.t0 = performance.now();
    this.raf = 0;
    this.particles = [];
    this.clouds = [];
    this._dpr = 1;
    this._running = false;
  }

  setState(state) {
    this.state = state;
    this._seedLayers();
  }

  start() {
    if (this._running) return;
    this._running = true;
    const loop = (now) => {
      this.raf = requestAnimationFrame(loop);
      this.draw(now);
    };
    this.raf = requestAnimationFrame(loop);
  }

  stop() {
    this._running = false;
    if (this.raf) cancelAnimationFrame(this.raf);
    this.raf = 0;
  }

  resize(cssWidth, cssHeight) {
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    this._dpr = dpr;
    this.canvas.width = Math.max(1, Math.floor(cssWidth * dpr));
    this.canvas.height = Math.max(1, Math.floor(cssHeight * dpr));
    this.canvas.style.width = `${cssWidth}px`;
    this.canvas.style.height = `${cssHeight}px`;
    this._seedLayers();
  }

  _seedLayers() {
    const w = this.canvas.width / this._dpr;
    const h = this.canvas.height / this._dpr;
    if (!this.state || w < 2 || h < 2) return;

    const rand = mulberry32(
      Math.floor((this.state.feel?.length || 1) * 997 + (this.state.cloudDensity || 0) * 1000)
    );

    const density = this.state.cloudDensity || 0;
    const count = Math.round(lerp(0, 7, density));
    this.clouds = [];
    for (let i = 0; i < count; i++) {
      this.clouds.push({
        x: rand() * w,
        y: h * (0.08 + rand() * 0.42),
        scale: 0.55 + rand() * 0.9,
        speed: (0.08 + rand() * 0.22) * (0.4 + (this.state.windStrength || 0.25)),
        alpha: 0.35 + rand() * 0.4,
        layer: i % 3,
      });
    }

    this.particles = [];
    const mode = this.state.precipMode;
    if (mode === PrecipMode.None || (this.state.precipIntensity || 0) < 0.01) return;

    const intensity = this.state.precipIntensity || 0.4;
    const wind = this.state.windStrength || 0.25;
    let n = Math.round(lerp(24, 110, intensity));
    if (mode === PrecipMode.Blizzard) n = Math.round(n * 1.35);
    if (mode === PrecipMode.Storm) n = Math.round(n * 1.2);

    for (let i = 0; i < n; i++) {
      const snowy =
        mode === PrecipMode.Snow ||
        mode === PrecipMode.Blizzard ||
        (mode === PrecipMode.Mixed && rand() > 0.45);
      this.particles.push({
        x: rand() * w,
        y: rand() * h,
        len: snowy ? 0 : lerp(8, 18, rand()),
        r: snowy ? lerp(1.2, 3.2, rand()) : 0,
        speed: snowy
          ? lerp(18, 55, rand()) * (mode === PrecipMode.Blizzard ? 1.6 : 1)
          : lerp(220, 480, rand()) * (0.7 + intensity),
        drift: wind * lerp(40, 140, rand()) * (mode === PrecipMode.Blizzard ? 1.8 : 1),
        snow: snowy,
        alpha: snowy ? lerp(0.35, 0.85, rand()) : lerp(0.25, 0.55, rand()),
      });
    }
  }

  draw(now) {
    const ctx = this.ctx;
    const state = this.state;
    if (!ctx || !state) return;

    const dpr = this._dpr;
    const w = this.canvas.width / dpr;
    const h = this.canvas.height / dpr;
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);

    const t = (now - this.t0) / 1000;
    const floatY = Math.sin(t * (Math.PI * 2) / 8) * -5;
    const flashPhase = (t % 7) / 7;
    const sunOrbit = (t / 42) * Math.PI * 2;
    const sunBreath = lerp(0.94, 1.08, (Math.sin(t * (Math.PI * 2) / 4.6) + 1) / 2);
    const rayPulse = lerp(0.72, 1.08, (Math.sin(t * (Math.PI * 2) / 3.8) + 1) / 2);

    const stops = paletteStops(state.palette, state.isNight || state.feel === WeatherFeel.Night);
    const grad = ctx.createLinearGradient(0, 0, 0, h);
    stops.forEach((c, i) => grad.addColorStop(i / (stops.length - 1), c));
    ctx.fillStyle = grad;
    ctx.fillRect(0, 0, w, h);

    const dim =
      state.isNight || state.feel === WeatherFeel.Night
        ? 0.34
        : state.dimSky
          ? 0.72
          : 1;
    if (dim < 1) {
      ctx.fillStyle = `rgba(0,0,0,${1 - dim})`;
      ctx.fillRect(0, 0, w, h);
    }

    if (state.isNight || state.feel === WeatherFeel.Night) {
      this._drawNight(ctx, w, h, floatY, t, state);
    }

    if (state.feel === WeatherFeel.Clear && !state.isNight) {
      const sx = w * (0.76 + 0.04 * Math.cos(sunOrbit));
      const sy = h * (0.2 + 0.025 * Math.sin(sunOrbit)) + floatY;
      this._drawSun(ctx, sx, sy, sunBreath, rayPulse, 0.78, sunOrbit * 0.35);
    } else if (state.feel === WeatherFeel.WarmPartly && !state.isNight) {
      const sx = w * 0.22;
      const sy = h * 0.58 + floatY;
      this._drawSun(ctx, sx, sy, 1, rayPulse, 0.42, 0);
      const wash = ctx.createLinearGradient(0, h * 0.7, 0, h);
      wash.addColorStop(0, "rgba(255,180,140,0)");
      wash.addColorStop(0.5, "rgba(255,180,140,0.45)");
      wash.addColorStop(1, "rgba(231,141,165,0.55)");
      ctx.fillStyle = wash;
      ctx.fillRect(0, h * 0.7, w, h * 0.3);
    }

    if (state.feel === WeatherFeel.Storm) {
      ctx.fillStyle = "rgba(40,50,80,0.25)";
      ctx.fillRect(0, 0, w, h);
      let bolt = 0;
      if (flashPhase >= 0.88 && flashPhase <= 0.91) bolt = 0.55;
      else if (flashPhase >= 0.93 && flashPhase <= 0.95) bolt = 0.7;
      if (bolt > 0) {
        ctx.fillStyle = `rgba(255,255,255,${bolt})`;
        ctx.fillRect(0, 0, w, h);
      }
    }

    this._drawClouds(ctx, w, h, t, state);
    if (state.feel === WeatherFeel.Fog) this._drawFog(ctx, w, h, t);
    this._drawPrecip(ctx, w, h, t, state);
  }

  _drawSun(ctx, x, y, breath, pulse, strength, rot) {
    const rayLen = Math.min(ctx.canvas.width, ctx.canvas.height) / this._dpr * 0.55;
    const rayCount = 8;
    const span = 1.25;
    for (let i = 0; i < rayCount; i++) {
      const angle = -span / 2 + (i * span) / (rayCount - 1) + rot;
      const half = 0.038 + (i % 2) * 0.018;
      ctx.beginPath();
      ctx.moveTo(x, y);
      ctx.lineTo(x + Math.cos(angle - half) * rayLen * 0.14, y + Math.sin(angle - half) * rayLen * 0.14);
      ctx.lineTo(x + Math.cos(angle) * rayLen, y + Math.sin(angle) * rayLen);
      ctx.lineTo(x + Math.cos(angle + half) * rayLen * 0.14, y + Math.sin(angle + half) * rayLen * 0.14);
      ctx.closePath();
      const g = ctx.createRadialGradient(x, y, 0, x, y, rayLen);
      g.addColorStop(0, `rgba(255,242,200,${0.28 * strength * pulse})`);
      g.addColorStop(0.45, `rgba(255,224,160,${0.1 * strength * pulse})`);
      g.addColorStop(1, "rgba(255,224,160,0)");
      ctx.fillStyle = g;
      ctx.fill();
    }
    const glow = 78 * breath;
    const rg = ctx.createRadialGradient(x, y, 0, x, y, glow);
    rg.addColorStop(0, "#FFFBF0");
    rg.addColorStop(0.35, "#FFE29A");
    rg.addColorStop(1, "rgba(255,192,96,0)");
    ctx.fillStyle = rg;
    ctx.beginPath();
    ctx.arc(x, y, glow, 0, Math.PI * 2);
    ctx.fill();
    ctx.fillStyle = `rgba(255,243,200,${0.55 + 0.25 * ((breath - 0.94) / 0.14)})`;
    ctx.beginPath();
    ctx.arc(x, y, 18 * breath, 0, Math.PI * 2);
    ctx.fill();
  }

  _drawNight(ctx, w, h, floatY, t, state) {
    const showMoon =
      state.feel === WeatherFeel.Night ||
      state.feel === WeatherFeel.Clear ||
      state.feel === WeatherFeel.WarmPartly ||
      state.feel === WeatherFeel.Fog;
    const starAlpha = state.heavyClouds || state.cloudDensity > 0.55 ? 0.22 : 0.55;
    if (showMoon) {
      const mx = w * 0.78;
      const my = h * 0.2 + floatY;
      ctx.fillStyle = "rgba(216,210,232,0.85)";
      ctx.beginPath();
      ctx.arc(mx, my, 22, 0, Math.PI * 2);
      ctx.fill();
      ctx.fillStyle = "rgba(64,64,112,0.4)";
      ctx.beginPath();
      ctx.arc(mx + 8, my, 22, 0, Math.PI * 2);
      ctx.fill();
      const mg = ctx.createRadialGradient(mx, my, 0, mx, my, 48);
      mg.addColorStop(0, "rgba(232,228,245,0.2)");
      mg.addColorStop(1, "rgba(232,228,245,0)");
      ctx.fillStyle = mg;
      ctx.beginPath();
      ctx.arc(mx, my, 48, 0, Math.PI * 2);
      ctx.fill();
    }
    for (let i = 0; i < 14; i++) {
      const x = (i * 47) % w;
      const y = ((i * 89) % (h * 0.55)) + 40;
      const twinkle =
        (0.22 + 0.45 * ((Math.sin(t * 6.28 + i) + 1) / 2)) * starAlpha;
      ctx.fillStyle = `rgba(255,255,255,${twinkle})`;
      ctx.beginPath();
      ctx.arc(x, y, 1.25, 0, Math.PI * 2);
      ctx.fill();
    }
  }

  _drawClouds(ctx, w, h, t, state) {
    if (!this.clouds.length) return;
    const wind = state.windStrength || 0.25;
    for (const c of this.clouds) {
      const x = ((c.x + t * c.speed * 28 * (0.5 + wind)) % (w + 160)) - 80;
      const y = c.y + Math.sin(t * 0.4 + c.layer) * 4;
      const s = c.scale * 42;
      ctx.globalAlpha = c.alpha * (state.isNight ? 0.45 : 0.75);
      this._puff(ctx, x, y, s, state.isNight);
      this._puff(ctx, x + s * 0.7, y - s * 0.15, s * 0.85, state.isNight);
      this._puff(ctx, x + s * 1.35, y + s * 0.05, s * 0.7, state.isNight);
      this._puff(ctx, x + s * 0.45, y + s * 0.25, s * 0.75, state.isNight);
      ctx.globalAlpha = 1;
    }
  }

  _puff(ctx, x, y, r, night) {
    const g = ctx.createRadialGradient(x, y - r * 0.2, r * 0.1, x, y, r);
    if (night) {
      g.addColorStop(0, "rgba(90,100,140,0.55)");
      g.addColorStop(1, "rgba(40,48,80,0)");
    } else {
      g.addColorStop(0, "rgba(255,255,255,0.85)");
      g.addColorStop(0.55, "rgba(230,235,242,0.45)");
      g.addColorStop(1, "rgba(180,190,205,0)");
    }
    ctx.fillStyle = g;
    ctx.beginPath();
    ctx.arc(x, y, r, 0, Math.PI * 2);
    ctx.fill();
  }

  _drawFog(ctx, w, h, t) {
    for (let i = 0; i < 4; i++) {
      const y = h * (0.35 + i * 0.14) + Math.sin(t * 0.3 + i) * 10;
      const g = ctx.createLinearGradient(0, y - 30, 0, y + 40);
      g.addColorStop(0, "rgba(255,245,235,0)");
      g.addColorStop(0.5, `rgba(255,240,230,${0.18 + i * 0.04})`);
      g.addColorStop(1, "rgba(255,245,235,0)");
      ctx.fillStyle = g;
      ctx.fillRect(0, y - 40, w, 80);
    }
  }

  _drawPrecip(ctx, w, h, t, state) {
    if (!this.particles.length) return;
    const mode = state.precipMode;
    if (mode === PrecipMode.None) return;

    if (mode !== PrecipMode.Snow) {
      const alpha =
        mode === PrecipMode.Blizzard
          ? 0.1 + state.precipIntensity * 0.14
          : 0.06 + state.precipIntensity * 0.1;
      const mist = ctx.createLinearGradient(0, 0, 0, h);
      mist.addColorStop(0, `rgba(255,255,255,${alpha * 0.35})`);
      mist.addColorStop(0.5, `rgba(255,255,255,${alpha})`);
      mist.addColorStop(1, `rgba(255,255,255,${alpha * 1.15})`);
      ctx.fillStyle = mist;
      ctx.fillRect(0, 0, w, h);
    }

    const angle = Math.atan2(1, (state.windStrength || 0.25) * 0.85);
    for (const p of this.particles) {
      p.y += (p.speed * 0.016);
      p.x += p.drift * 0.016;
      if (p.y > h + 20) {
        p.y = -20;
        p.x = Math.random() * w;
      }
      if (p.x > w + 30) p.x = -30;
      if (p.x < -30) p.x = w + 30;

      if (p.snow) {
        ctx.fillStyle = `rgba(255,255,255,${p.alpha})`;
        ctx.beginPath();
        ctx.arc(p.x, p.y, p.r, 0, Math.PI * 2);
        ctx.fill();
      } else {
        const dx = Math.cos(angle - Math.PI / 2) * p.len;
        const dy = Math.sin(angle - Math.PI / 2) * p.len;
        ctx.strokeStyle = `rgba(210,220,235,${p.alpha})`;
        ctx.lineWidth = mode === PrecipMode.Storm ? 1.6 : 1.15;
        ctx.lineCap = "round";
        ctx.beginPath();
        ctx.moveTo(p.x, p.y);
        ctx.lineTo(p.x + dx, p.y + dy);
        ctx.stroke();
      }
    }
  }
}
