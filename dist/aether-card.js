// homeassistant/aether-card/src/weather-mapping.js
var AtmospherePalette = Object.freeze({
  Sunrise: "Sunrise",
  CloudLine: "Cloud Line",
  Cruising: "Cruising",
  Stratosphere: "Stratosphere"
});
var WeatherFeel = Object.freeze({
  Clear: "Clear",
  WarmPartly: "WarmPartly",
  Cloudy: "Cloudy",
  Rain: "Rain",
  Snow: "Snow",
  Blizzard: "Blizzard",
  Storm: "Storm",
  Fog: "Fog",
  Night: "Night"
});
var PrecipMode = Object.freeze({
  None: "None",
  Rain: "Rain",
  Snow: "Snow",
  Blizzard: "Blizzard",
  Mixed: "Mixed",
  Storm: "Storm"
});
var PALETTE_COLORS = Object.freeze({
  Sunrise: ["#FEE2CE", "#FDD2C7", "#FCA3A4", "#E78DA5"],
  CloudLine: ["#B4BDC6", "#9AA5B0", "#7E8996", "#66707C"],
  Cruising: ["#64C5FC", "#59BEFD", "#4B9EF4", "#3A86EB"],
  Stratosphere: ["#6F96F0", "#628DEC", "#628ACE", "#4854B7"],
  StratosphereNight: ["#1A2240", "#151C38", "#10162C", "#0A0E1C"]
});
function feelFromHaCondition(condition, windKmh = 0) {
  const c = (condition || "").toLowerCase();
  switch (c) {
    case "sunny":
    case "clear":
      return WeatherFeel.Clear;
    case "clear-night":
      return WeatherFeel.Night;
    case "partlycloudy":
      return WeatherFeel.WarmPartly;
    case "cloudy":
    case "windy":
    case "windy-variant":
      return WeatherFeel.Cloudy;
    case "fog":
      return WeatherFeel.Fog;
    case "rainy":
    case "pouring":
      return WeatherFeel.Rain;
    case "snowy":
      return windKmh >= 40 ? WeatherFeel.Blizzard : WeatherFeel.Snow;
    case "snowy-rainy":
      return WeatherFeel.Snow;
    case "hail":
    case "lightning":
    case "lightning-rainy":
    case "thunderstorm":
      return WeatherFeel.Storm;
    case "exceptional":
      return WeatherFeel.Storm;
    default:
      return WeatherFeel.Cloudy;
  }
}
function conditionLabel(condition, isDay = true) {
  const c = (condition || "").toLowerCase();
  switch (c) {
    case "sunny":
    case "clear":
      return isDay ? "Clear" : "Clear night";
    case "clear-night":
      return "Clear night";
    case "partlycloudy":
      return "Partly cloudy";
    case "cloudy":
      return "Cloudy";
    case "fog":
      return "Fog";
    case "rainy":
      return "Rain";
    case "pouring":
      return "Heavy rain";
    case "snowy":
      return "Snow";
    case "snowy-rainy":
      return "Sleet";
    case "hail":
      return "Hail";
    case "lightning":
    case "lightning-rainy":
    case "thunderstorm":
      return "Storms";
    case "windy":
    case "windy-variant":
      return "Windy";
    default:
      return condition ? String(condition).replace(/-/g, " ") : "Cloudy";
  }
}
function iconForCondition(condition, isDay = true) {
  const c = (condition || "").toLowerCase();
  switch (c) {
    case "sunny":
    case "clear":
      return isDay ? "sun" : "moon";
    case "clear-night":
      return "moon";
    case "partlycloudy":
      return isDay ? "partly" : "cloud";
    case "cloudy":
    case "windy":
    case "windy-variant":
      return "cloud";
    case "fog":
      return "fog";
    case "rainy":
    case "pouring":
      return "rain";
    case "snowy":
    case "snowy-rainy":
      return "snow";
    case "hail":
    case "lightning":
    case "lightning-rainy":
    case "thunderstorm":
      return "storm";
    default:
      return isDay ? "cloud" : "moon";
  }
}
function atmosphereForFeel(feel) {
  switch (feel) {
    case WeatherFeel.Clear:
      return {
        palette: AtmospherePalette.Cruising,
        feel,
        icon: "sun",
        lightInk: false,
        dimSky: false,
        heavyClouds: false,
        warmSun: true,
        isNight: false,
        chipLabel: "Cruising \xB7 Clear",
        supportLine: "Thin cirrus and a hard blue \u2014 pressure falling slowly.",
        cloudDensity: 0,
        windStrength: 0.12,
        precipMode: PrecipMode.None,
        precipIntensity: 0
      };
    case WeatherFeel.WarmPartly:
      return {
        palette: AtmospherePalette.Sunrise,
        feel,
        icon: "partly",
        lightInk: false,
        dimSky: false,
        heavyClouds: false,
        warmSun: true,
        isNight: false,
        chipLabel: "Sunrise \xB7 Clear",
        supportLine: "Soft peach light and still air \u2014 the day opens gently.",
        cloudDensity: 0.46,
        windStrength: 0.22,
        precipMode: PrecipMode.None,
        precipIntensity: 0
      };
    case WeatherFeel.Cloudy:
      return {
        palette: AtmospherePalette.CloudLine,
        feel,
        icon: "cloud",
        lightInk: false,
        dimSky: false,
        heavyClouds: false,
        warmSun: false,
        isNight: false,
        chipLabel: "Cloud Line \xB7 Cloudy",
        supportLine: "Cool grey depth \u2014 shade under the piles.",
        cloudDensity: 0.78,
        windStrength: 0.32,
        precipMode: PrecipMode.None,
        precipIntensity: 0
      };
    case WeatherFeel.Rain:
      return {
        palette: AtmospherePalette.CloudLine,
        feel,
        icon: "rain",
        lightInk: false,
        dimSky: true,
        heavyClouds: true,
        warmSun: false,
        isNight: false,
        chipLabel: "Cloud Line \xB7 Rain",
        supportLine: "Grey curtains of rain \u2014 streets gloss under a cool sky.",
        cloudDensity: 0.9,
        windStrength: 0.4,
        precipMode: PrecipMode.Rain,
        precipIntensity: 0.55
      };
    case WeatherFeel.Snow:
      return {
        palette: AtmospherePalette.CloudLine,
        feel,
        icon: "snow",
        lightInk: false,
        dimSky: true,
        heavyClouds: true,
        warmSun: false,
        isNight: false,
        chipLabel: "Cloud Line \xB7 Snow",
        supportLine: "Quiet flakes over a grey vault \u2014 the city hush thickens.",
        cloudDensity: 0.88,
        windStrength: 0.28,
        precipMode: PrecipMode.Snow,
        precipIntensity: 0.5
      };
    case WeatherFeel.Blizzard:
      return {
        palette: AtmospherePalette.Stratosphere,
        feel,
        icon: "snow",
        lightInk: true,
        dimSky: true,
        heavyClouds: true,
        warmSun: false,
        isNight: false,
        chipLabel: "Stratosphere \xB7 Blizzard",
        supportLine: "Wind-driven snow and a white roar \u2014 lean into the gust.",
        cloudDensity: 0.96,
        windStrength: 0.92,
        precipMode: PrecipMode.Blizzard,
        precipIntensity: 0.9
      };
    case WeatherFeel.Storm:
      return {
        palette: AtmospherePalette.Stratosphere,
        feel,
        icon: "storm",
        lightInk: true,
        dimSky: true,
        heavyClouds: true,
        warmSun: false,
        isNight: false,
        chipLabel: "Stratosphere \xB7 Storm",
        supportLine: "Dark stacks and sudden light \u2014 keep the windows shut.",
        cloudDensity: 1,
        windStrength: 0.7,
        precipMode: PrecipMode.Storm,
        precipIntensity: 0.8
      };
    case WeatherFeel.Fog:
      return {
        palette: AtmospherePalette.Sunrise,
        feel,
        icon: "fog",
        lightInk: false,
        dimSky: false,
        heavyClouds: false,
        warmSun: false,
        isNight: false,
        chipLabel: "Sunrise \xB7 Fog",
        supportLine: "Soft peach light thinned by mist \u2014 edges dissolve.",
        cloudDensity: 0.3,
        windStrength: 0.12,
        precipMode: PrecipMode.None,
        precipIntensity: 0
      };
    case WeatherFeel.Night:
    default:
      return {
        palette: AtmospherePalette.Stratosphere,
        feel: WeatherFeel.Night,
        icon: "moon",
        lightInk: true,
        dimSky: true,
        heavyClouds: false,
        warmSun: false,
        isNight: true,
        chipLabel: "Stratosphere \xB7 Night",
        supportLine: "A thin moon and quiet air \u2014 the day is done.",
        cloudDensity: 0.1,
        windStrength: 0.15,
        precipMode: PrecipMode.None,
        precipIntensity: 0
      };
  }
}
function nightOverlay(base, condition) {
  const clearNight = base.feel === WeatherFeel.Clear || base.feel === WeatherFeel.WarmPartly || base.feel === WeatherFeel.Night;
  if (clearNight) {
    return {
      ...atmosphereForFeel(WeatherFeel.Night),
      supportLine: "A thin moon and quiet air \u2014 the day is done."
    };
  }
  const label = conditionLabel(condition, false);
  const support = {
    [WeatherFeel.Rain]: "Night rain on dark air \u2014 the streets take the light.",
    [WeatherFeel.Snow]: "Quiet flakes under a deep sky \u2014 the city hush thickens.",
    [WeatherFeel.Blizzard]: "Night blizzard \u2014 white sheets erase the street.",
    [WeatherFeel.Storm]: "Dark stacks and sudden light \u2014 keep the windows shut.",
    [WeatherFeel.Fog]: "Mist over a violet night \u2014 edges dissolve.",
    [WeatherFeel.Cloudy]: "Cloud piles under a dark vault \u2014 cool shade holds."
  }[base.feel] || "A thin moon and quiet air \u2014 the day is done.";
  return {
    ...base,
    palette: AtmospherePalette.Stratosphere,
    lightInk: true,
    dimSky: true,
    warmSun: false,
    isNight: true,
    icon: iconForCondition(condition, false),
    chipLabel: `Stratosphere \xB7 ${label}`,
    supportLine: support
  };
}
function precipModeForFeel(feel, condition) {
  const c = (condition || "").toLowerCase();
  if (feel === WeatherFeel.Storm || c.includes("lightning") || c === "hail") {
    return PrecipMode.Storm;
  }
  if (feel === WeatherFeel.Blizzard) return PrecipMode.Blizzard;
  if (c === "snowy-rainy") return PrecipMode.Mixed;
  if (feel === WeatherFeel.Snow || c === "snowy") return PrecipMode.Snow;
  if (feel === WeatherFeel.Rain || c === "rainy" || c === "pouring") {
    return PrecipMode.Rain;
  }
  return PrecipMode.None;
}
function atmosphereFromHa({
  condition,
  isDay = true,
  windKmh = 0,
  precipProbability = 0,
  precipMm = 0
}) {
  let feel = feelFromHaCondition(condition, windKmh);
  if (!isDay && feel === WeatherFeel.Clear) feel = WeatherFeel.Night;
  let state = atmosphereForFeel(feel);
  if (!isDay) state = nightOverlay(state, condition);
  const wind = Math.min(1, Math.max(0.08, windKmh / 45));
  let mode = precipModeForFeel(state.feel, condition);
  if (mode === PrecipMode.Rain && precipMm < 0.5 && precipProbability < 40) {
    mode = PrecipMode.None;
  }
  if (mode === PrecipMode.None) {
    return {
      ...state,
      precipMode: PrecipMode.None,
      precipIntensity: 0,
      windStrength: Math.max(state.feel === WeatherFeel.Fog ? 0.1 : wind, wind)
    };
  }
  const popTerm = Math.min(1, Math.max(0, precipProbability / 100)) * 0.45;
  const mmTerm = Math.min(1, Math.max(0, precipMm / 8)) * 0.55;
  let intensity = Math.min(1, Math.max(0.12, popTerm + mmTerm));
  if (mode === PrecipMode.Storm) intensity = Math.max(intensity, 0.75);
  if (mode === PrecipMode.Blizzard) intensity = Math.max(intensity, 0.88);
  if (mode === PrecipMode.Rain || mode === PrecipMode.Snow) {
    intensity = Math.max(intensity, 0.42);
  }
  if (mode === PrecipMode.Mixed) intensity = Math.max(intensity, 0.38);
  return {
    ...state,
    precipMode: mode,
    precipIntensity: intensity,
    windStrength: mode === PrecipMode.Blizzard ? Math.max(wind, 0.72) : wind
  };
}
function paletteStops(palette, isNight) {
  if (isNight && palette === AtmospherePalette.Stratosphere) {
    return PALETTE_COLORS.StratosphereNight;
  }
  const key = palette === AtmospherePalette.Sunrise ? "Sunrise" : palette === AtmospherePalette.CloudLine ? "CloudLine" : palette === AtmospherePalette.Cruising ? "Cruising" : "Stratosphere";
  const day = PALETTE_COLORS[key];
  if (!isNight) return day;
  return day.map((hex) => darkenHex(hex, 0.22, 0.24, 0.38));
}
function darkenHex(hex, rMul, gMul, bMul) {
  const n = hex.replace("#", "");
  const r = parseInt(n.slice(0, 2), 16);
  const g = parseInt(n.slice(2, 4), 16);
  const b = parseInt(n.slice(4, 6), 16);
  const to = (v) => Math.round(v).toString(16).padStart(2, "0");
  return `#${to(r * rMul)}${to(g * gMul)}${to(b * bMul)}`;
}
function windToKmh(speed, unit) {
  if (speed == null || Number.isNaN(Number(speed))) return 0;
  const s = Number(speed);
  const u = (unit || "km/h").toLowerCase();
  if (u.includes("mph")) return s * 1.60934;
  if (u.includes("m/s") || u === "m/s") return s * 3.6;
  if (u.includes("kt") || u.includes("knot")) return s * 1.852;
  return s;
}
function formatTemp(value, unit) {
  if (value == null || Number.isNaN(Number(value))) return "\u2014";
  const n = Math.round(Number(value));
  const u = (unit || "\xB0C").includes("F") ? "\xB0F" : "\xB0C";
  return `${n}\xB0`;
}
function formatWind(kmh, displayUnit) {
  const u = (displayUnit || "km/h").toLowerCase();
  if (u.includes("mph")) return `${Math.round(kmh * 0.621371)} mph`;
  if (u.includes("m/s")) return `${Math.round(kmh / 3.6)} m/s`;
  return `${Math.round(kmh)} km/h`;
}
function formatPrecip(probability, amountMm) {
  const p = probability == null ? null : Math.round(Number(probability));
  const mm = amountMm == null ? null : Number(amountMm);
  if (p == null && (mm == null || mm < 0.1)) return "\u2014";
  if (mm != null && mm >= 0.1) {
    return `${p ?? 0}% \xB7 ${mm.toFixed(1)} mm`;
  }
  return p != null ? `${p}%` : "\u2014";
}

// homeassistant/aether-card/src/atmosphere.js
function lerp(a, b, t) {
  return a + (b - a) * t;
}
function mulberry32(a) {
  return function() {
    let t = a += 1831565813;
    t = Math.imul(t ^ t >>> 15, t | 1);
    t ^= t + Math.imul(t ^ t >>> 7, t | 61);
    return ((t ^ t >>> 14) >>> 0) / 4294967296;
  };
}
var AtmosphereRenderer = class {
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
      Math.floor((this.state.feel?.length || 1) * 997 + (this.state.cloudDensity || 0) * 1e3)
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
        layer: i % 3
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
      const snowy = mode === PrecipMode.Snow || mode === PrecipMode.Blizzard || mode === PrecipMode.Mixed && rand() > 0.45;
      this.particles.push({
        x: rand() * w,
        y: rand() * h,
        len: snowy ? 0 : lerp(8, 18, rand()),
        r: snowy ? lerp(1.2, 3.2, rand()) : 0,
        speed: snowy ? lerp(18, 55, rand()) * (mode === PrecipMode.Blizzard ? 1.6 : 1) : lerp(220, 480, rand()) * (0.7 + intensity),
        drift: wind * lerp(40, 140, rand()) * (mode === PrecipMode.Blizzard ? 1.8 : 1),
        snow: snowy,
        alpha: snowy ? lerp(0.35, 0.85, rand()) : lerp(0.25, 0.55, rand())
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
    const t = (now - this.t0) / 1e3;
    const floatY = Math.sin(t * (Math.PI * 2) / 8) * -5;
    const flashPhase = t % 7 / 7;
    const sunOrbit = t / 42 * Math.PI * 2;
    const sunBreath = lerp(0.94, 1.08, (Math.sin(t * (Math.PI * 2) / 4.6) + 1) / 2);
    const rayPulse = lerp(0.72, 1.08, (Math.sin(t * (Math.PI * 2) / 3.8) + 1) / 2);
    const stops = paletteStops(state.palette, state.isNight || state.feel === WeatherFeel.Night);
    const grad = ctx.createLinearGradient(0, 0, 0, h);
    stops.forEach((c, i) => grad.addColorStop(i / (stops.length - 1), c));
    ctx.fillStyle = grad;
    ctx.fillRect(0, 0, w, h);
    const dim = state.isNight || state.feel === WeatherFeel.Night ? 0.34 : state.dimSky ? 0.72 : 1;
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
      const angle = -span / 2 + i * span / (rayCount - 1) + rot;
      const half = 0.038 + i % 2 * 0.018;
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
    const showMoon = state.feel === WeatherFeel.Night || state.feel === WeatherFeel.Clear || state.feel === WeatherFeel.WarmPartly || state.feel === WeatherFeel.Fog;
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
      const x = i * 47 % w;
      const y = i * 89 % (h * 0.55) + 40;
      const twinkle = (0.22 + 0.45 * ((Math.sin(t * 6.28 + i) + 1) / 2)) * starAlpha;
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
      const x = (c.x + t * c.speed * 28 * (0.5 + wind)) % (w + 160) - 80;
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
      const alpha = mode === PrecipMode.Blizzard ? 0.1 + state.precipIntensity * 0.14 : 0.06 + state.precipIntensity * 0.1;
      const mist = ctx.createLinearGradient(0, 0, 0, h);
      mist.addColorStop(0, `rgba(255,255,255,${alpha * 0.35})`);
      mist.addColorStop(0.5, `rgba(255,255,255,${alpha})`);
      mist.addColorStop(1, `rgba(255,255,255,${alpha * 1.15})`);
      ctx.fillStyle = mist;
      ctx.fillRect(0, 0, w, h);
    }
    const angle = Math.atan2(1, (state.windStrength || 0.25) * 0.85);
    for (const p of this.particles) {
      p.y += p.speed * 0.016;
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
};

// homeassistant/aether-card/src/icons.js
function weatherGlyph(icon, color = "currentColor") {
  const c = color;
  switch (icon) {
    case "sun":
      return `<svg viewBox="0 0 48 48" width="1em" height="1em" aria-hidden="true"><circle cx="24" cy="24" r="9" fill="${c}" opacity="0.95"/><g stroke="${c}" stroke-width="2.5" stroke-linecap="round" opacity="0.85">${[0, 45, 90, 135, 180, 225, 270, 315].map((deg) => {
        const r = deg * Math.PI / 180;
        const x1 = 24 + Math.cos(r) * 14;
        const y1 = 24 + Math.sin(r) * 14;
        const x2 = 24 + Math.cos(r) * 20;
        const y2 = 24 + Math.sin(r) * 20;
        return `<line x1="${x1}" y1="${y1}" x2="${x2}" y2="${y2}"/>`;
      }).join("")}</g></svg>`;
    case "moon":
      return `<svg viewBox="0 0 48 48" width="1em" height="1em" aria-hidden="true"><path fill="${c}" d="M30 8a16 16 0 1 0 10 28 14 14 0 1 1-10-28z"/></svg>`;
    case "partly":
      return `<svg viewBox="0 0 48 48" width="1em" height="1em" aria-hidden="true"><circle cx="18" cy="16" r="7" fill="${c}" opacity="0.9"/><path fill="${c}" opacity="0.92" d="M16 34h18a8 8 0 0 0 1-16 10 10 0 0 0-19 4 7 7 0 0 0 0 12z"/></svg>`;
    case "cloud":
      return `<svg viewBox="0 0 48 48" width="1em" height="1em" aria-hidden="true"><path fill="${c}" d="M14 36h22a9 9 0 0 0 1.2-18 11 11 0 0 0-21.2 4.5A8 8 0 0 0 14 36z"/></svg>`;
    case "rain":
      return `<svg viewBox="0 0 48 48" width="1em" height="1em" aria-hidden="true"><path fill="${c}" d="M14 28h22a9 9 0 0 0 1.2-18 11 11 0 0 0-21.2 4.5A8 8 0 0 0 14 28z"/><g stroke="${c}" stroke-width="2.2" stroke-linecap="round"><line x1="18" y1="32" x2="16" y2="40"/><line x1="24" y1="33" x2="22" y2="41"/><line x1="30" y1="32" x2="28" y2="40"/></g></svg>`;
    case "snow":
      return `<svg viewBox="0 0 48 48" width="1em" height="1em" aria-hidden="true"><path fill="${c}" d="M14 28h22a9 9 0 0 0 1.2-18 11 11 0 0 0-21.2 4.5A8 8 0 0 0 14 28z"/><g fill="${c}"><circle cx="18" cy="36" r="2"/><circle cx="24" cy="40" r="2"/><circle cx="30" cy="35" r="2"/></g></svg>`;
    case "storm":
      return `<svg viewBox="0 0 48 48" width="1em" height="1em" aria-hidden="true"><path fill="${c}" d="M14 26h22a9 9 0 0 0 1.2-18 11 11 0 0 0-21.2 4.5A8 8 0 0 0 14 26z"/><path fill="${c}" d="M26 28 20 38h6l-2 8 10-14h-6l4-4z"/></svg>`;
    case "fog":
      return `<svg viewBox="0 0 48 48" width="1em" height="1em" aria-hidden="true"><g stroke="${c}" stroke-width="3" stroke-linecap="round"><line x1="10" y1="18" x2="38" y2="18"/><line x1="12" y1="26" x2="36" y2="26"/><line x1="14" y1="34" x2="34" y2="34"/></g></svg>`;
    default:
      return weatherGlyph("cloud", c);
  }
}

// homeassistant/aether-card/aether-card.js
var CARD_VERSION = "1.0.0";
var FORECAST_DAILY = 1;
var FORECAST_HOURLY = 2;
function supportsFeature(stateObj, feature) {
  return ((stateObj?.attributes?.supported_features ?? 0) & feature) === feature;
}
function weekdayShort(iso) {
  try {
    return new Date(iso).toLocaleDateString(void 0, { weekday: "short" });
  } catch {
    return "";
  }
}
function weekdayLong(iso) {
  try {
    return new Date(iso).toLocaleDateString(void 0, { weekday: "long" });
  } catch {
    return "";
  }
}
function dayOfMonth(iso) {
  try {
    return new Date(iso).getDate();
  } catch {
    return "";
  }
}
function hourLabel(iso) {
  try {
    const d = new Date(iso);
    return d.toLocaleTimeString(void 0, { hour: "numeric", hour12: true });
  } catch {
    return "";
  }
}
function isDayFromSun(hass) {
  const sun = hass?.states?.["sun.sun"];
  if (!sun) return true;
  return sun.state === "above_horizon";
}
var AetherWeatherCard = class extends HTMLElement {
  static getStubConfig(hass) {
    const entity = Object.keys(hass?.states || {}).find((e) => e.startsWith("weather."));
    return { type: "custom:aether-weather-card", entity: entity || "weather.home" };
  }
  setConfig(config) {
    if (!config?.entity) {
      throw new Error("Aether card requires an `entity` (weather.*).");
    }
    this._config = {
      name: void 0,
      show_forecast: true,
      forecast_days: 10,
      hourly_hours: 12,
      ...config
    };
    this._view = "landing";
    this._dayIndex = null;
    if (this._built) this._render();
  }
  set hass(hass) {
    this._hass = hass;
    if (!this._built) this._build();
    this._subscribeForecasts();
    this._render();
  }
  getCardSize() {
    return this._view === "forecast" ? 8 : 6;
  }
  connectedCallback() {
    if (this._hass && !this._built) this._build();
    this._atmosphere?.start();
  }
  disconnectedCallback() {
    this._atmosphere?.stop();
    this._unsubDaily?.();
    this._unsubHourly?.();
    this._unsubDaily = null;
    this._unsubHourly = null;
    this._subscribedEntity = null;
  }
  _build() {
    if (this._built) return;
    this._built = true;
    const root = this.attachShadow({ mode: "open" });
    root.innerHTML = `
      <style>
        :host {
          display: block;
          font-family: "Segoe UI", "Avenir Next", "Helvetica Neue", sans-serif;
          --aether-radius: 20px;
        }
        .wrap {
          position: relative;
          overflow: hidden;
          border-radius: var(--ha-card-border-radius, 12px);
          min-height: 420px;
          color: var(--ink, #1a2233);
          box-shadow: var(--ha-card-box-shadow, none);
          border: var(--ha-card-border-width, 1px) solid var(--ha-card-border-color, transparent);
        }
        canvas.sky {
          position: absolute;
          inset: 0;
          width: 100%;
          height: 100%;
          display: block;
        }
        .content {
          position: relative;
          z-index: 1;
          padding: 18px 16px 16px;
          display: flex;
          flex-direction: column;
          gap: 10px;
          min-height: 420px;
          box-sizing: border-box;
        }
        .top {
          display: flex;
          justify-content: space-between;
          align-items: flex-start;
          gap: 8px;
        }
        .brand {
          font-size: 1.85rem;
          font-weight: 800;
          letter-spacing: -0.04em;
          line-height: 1;
          margin: 0;
        }
        .chip {
          font-size: 0.7rem;
          opacity: 0.75;
          margin-top: 4px;
        }
        .actions {
          display: flex;
          gap: 6px;
        }
        button.icon-btn {
          width: 36px;
          height: 36px;
          border-radius: 10px;
          border: 1px solid var(--glass-border, rgba(255,255,255,0.55));
          background: var(--glass, rgba(255,255,255,0.4));
          color: inherit;
          cursor: pointer;
          display: grid;
          place-items: center;
          backdrop-filter: blur(8px);
        }
        button.icon-btn:hover { filter: brightness(1.05); }
        button.icon-btn svg { width: 18px; height: 18px; }
        .nav {
          display: flex;
          align-items: center;
          border-radius: 14px;
          background: var(--glass, rgba(255,255,255,0.4));
          border: 1px solid var(--glass-border, rgba(255,255,255,0.55));
          backdrop-filter: blur(10px);
          padding: 2px;
        }
        .nav button {
          width: 44px;
          height: 44px;
          border: 0;
          background: transparent;
          color: inherit;
          cursor: pointer;
          font-size: 1.4rem;
          opacity: 0.95;
        }
        .nav button:disabled { opacity: 0.3; cursor: default; }
        .nav .center {
          flex: 1;
          text-align: center;
          cursor: pointer;
          padding: 4px 8px;
          border-radius: 10px;
        }
        .nav .center .label {
          font-weight: 700;
          font-size: 1.05rem;
          text-decoration: underline;
          text-underline-offset: 3px;
        }
        .nav .center .sub {
          font-size: 0.7rem;
          opacity: 0.7;
        }
        .hero {
          display: flex;
          align-items: center;
          gap: 10px;
          flex-wrap: wrap;
        }
        .hero .glyph { font-size: 2.6rem; line-height: 1; display: grid; }
        .hero .temp {
          font-size: 2.5rem;
          font-weight: 800;
          letter-spacing: -0.03em;
          line-height: 1;
        }
        .hero .meta { display: flex; flex-direction: column; gap: 2px; min-width: 0; }
        .hero .cond { font-weight: 700; font-size: 1rem; }
        .hero .place { font-size: 0.75rem; opacity: 0.7; }
        .metrics {
          display: flex;
          flex-wrap: wrap;
          gap: 10px 14px;
          font-size: 0.78rem;
          opacity: 0.9;
        }
        .metrics span strong { font-weight: 700; }
        .updated { font-size: 0.7rem; opacity: 0.65; }
        .glass {
          flex: 1;
          border-radius: var(--aether-radius);
          background: var(--glass, rgba(255,255,255,0.4));
          border: 1px solid var(--glass-border, rgba(255,255,255,0.55));
          backdrop-filter: blur(12px);
          padding: 12px;
          min-height: 160px;
          display: flex;
          flex-direction: column;
        }
        .glass-head {
          display: flex;
          justify-content: space-between;
          align-items: baseline;
          margin-bottom: 8px;
        }
        .glass-head h3 {
          margin: 0;
          font-size: 0.95rem;
          font-weight: 700;
        }
        .glass-head .hint { font-size: 0.7rem; opacity: 0.65; }
        .hours {
          overflow: auto;
          max-height: 220px;
          display: flex;
          flex-direction: column;
          gap: 2px;
        }
        .hour {
          display: grid;
          grid-template-columns: 64px 28px 1fr auto;
          gap: 8px;
          align-items: center;
          padding: 6px 4px;
          border-radius: 8px;
          font-size: 0.82rem;
        }
        .hour:nth-child(odd) { background: rgba(255,255,255,0.12); }
        .hour .glyph { font-size: 1.15rem; display: grid; place-items: center; }
        .hour .temps { font-weight: 700; text-align: right; }
        .hour .precip { opacity: 0.75; font-size: 0.75rem; }
        .grid {
          display: grid;
          grid-template-columns: repeat(5, 1fr);
          gap: 8px;
        }
        @media (max-width: 520px) {
          .grid { grid-template-columns: repeat(2, 1fr); }
        }
        .day-cell {
          border-radius: 14px;
          border: 1px solid var(--glass-border, rgba(255,255,255,0.45));
          background: rgba(255,255,255,0.18);
          padding: 10px 8px;
          text-align: center;
          cursor: pointer;
          min-height: 88px;
        }
        .day-cell.selected {
          background: rgba(255,255,255,0.55);
          box-shadow: inset 0 0 0 1px rgba(255,255,255,0.5);
        }
        .day-cell .d { font-weight: 700; font-size: 0.85rem; }
        .day-cell .glyph { font-size: 1.5rem; margin: 4px 0; display: grid; place-items: center; }
        .day-cell .hl { font-size: 0.75rem; opacity: 0.85; }
        .warn {
          padding: 24px;
          text-align: center;
          opacity: 0.85;
        }
        .support {
          font-size: 0.72rem;
          opacity: 0.7;
          margin: 0;
          line-height: 1.35;
        }
        .back-row {
          display: flex;
          align-items: center;
          gap: 8px;
        }
        .back-row button.link {
          border: 0;
          background: transparent;
          color: inherit;
          font-weight: 700;
          cursor: pointer;
          font-size: 0.95rem;
          padding: 4px 0;
        }
      </style>
      <ha-card>
        <div class="wrap">
          <canvas class="sky" part="sky"></canvas>
          <div class="content"></div>
        </div>
      </ha-card>
    `;
    this._canvas = root.querySelector("canvas.sky");
    this._content = root.querySelector(".content");
    this._wrap = root.querySelector(".wrap");
    this._atmosphere = new AtmosphereRenderer(this._canvas);
    this._ro = new ResizeObserver((entries) => {
      for (const entry of entries) {
        const { width, height } = entry.contentRect;
        if (width > 0 && height > 0) this._atmosphere.resize(width, height);
      }
    });
    this._ro.observe(this._wrap);
    this._atmosphere.start();
    this._content.addEventListener("click", (ev) => this._onClick(ev));
  }
  _onClick(ev) {
    const t = ev.target.closest("[data-action]");
    if (!t) return;
    const action = t.getAttribute("data-action");
    if (action === "prev-day") this._shiftDay(-1);
    else if (action === "next-day") this._shiftDay(1);
    else if (action === "open-forecast") {
      this._view = "forecast";
      this._render();
    } else if (action === "back-landing") {
      this._view = "landing";
      this._render();
    } else if (action === "select-day") {
      const idx = Number(t.getAttribute("data-day"));
      this._dayIndex = Number.isFinite(idx) ? idx : null;
      this._view = "landing";
      this._render();
    } else if (action === "select-now") {
      this._dayIndex = null;
      this._view = "landing";
      this._render();
    } else if (action === "more-info") {
      this._fireMoreInfo();
    }
  }
  _shiftDay(delta) {
    const days = this._daily?.length || 0;
    const max = days;
    let page = this._dayIndex == null ? 0 : this._dayIndex + 1;
    page = Math.min(max, Math.max(0, page + delta));
    this._dayIndex = page === 0 ? null : page - 1;
    this._render();
  }
  _fireMoreInfo() {
    this.dispatchEvent(
      new CustomEvent("hass-more-info", {
        bubbles: true,
        composed: true,
        detail: { entityId: this._config.entity }
      })
    );
  }
  async _subscribeForecasts() {
    const hass = this._hass;
    const entity = this._config?.entity;
    if (!hass?.connection || !entity) return;
    if (this._subscribedEntity === entity && (this._unsubDaily || this._unsubHourly)) {
      return;
    }
    this._unsubDaily?.();
    this._unsubHourly?.();
    this._unsubDaily = null;
    this._unsubHourly = null;
    this._subscribedEntity = entity;
    const stateObj = hass.states[entity];
    if (!stateObj) return;
    if (Array.isArray(stateObj.attributes?.forecast) && stateObj.attributes.forecast.length) {
      this._applyLegacyForecast(stateObj.attributes.forecast);
    }
    try {
      if (supportsFeature(stateObj, FORECAST_DAILY) || !stateObj.attributes?.supported_features) {
        this._unsubDaily = await hass.connection.subscribeMessage(
          (event) => {
            if (event?.forecast) {
              this._daily = event.forecast;
              this._render();
            }
          },
          { type: "weather/subscribe_forecast", entity_id: entity, forecast_type: "daily" }
        );
      }
    } catch {
    }
    try {
      if (supportsFeature(stateObj, FORECAST_HOURLY) || !stateObj.attributes?.supported_features) {
        this._unsubHourly = await hass.connection.subscribeMessage(
          (event) => {
            if (event?.forecast) {
              this._hourly = event.forecast;
              this._render();
            }
          },
          { type: "weather/subscribe_forecast", entity_id: entity, forecast_type: "hourly" }
        );
      }
    } catch {
    }
  }
  _applyLegacyForecast(forecast) {
    const hourly = [];
    const daily = [];
    for (const item of forecast) {
      if (!item?.datetime) continue;
      const d = new Date(item.datetime);
      if (item.templow != null || forecast.length <= 15 && d.getHours() === 0) {
        daily.push(item);
      } else {
        hourly.push(item);
      }
    }
    if (daily.length) this._daily = daily;
    if (hourly.length) this._hourly = hourly;
    if (!daily.length && !hourly.length) this._daily = forecast;
  }
  _inkVars(lightInk) {
    if (lightInk) {
      return {
        ink: "#F4F7FF",
        soft: "rgba(244,247,255,0.72)",
        glass: "rgba(255,255,255,0.16)",
        glassBorder: "rgba(255,255,255,0.28)"
      };
    }
    return {
      ink: "#1A2233",
      soft: "rgba(26,34,51,0.72)",
      glass: "rgba(255,255,255,0.4)",
      glassBorder: "rgba(255,255,255,0.55)"
    };
  }
  _render() {
    if (!this._built || !this._config) return;
    const hass = this._hass;
    const entity = this._config.entity;
    const stateObj = hass?.states?.[entity];
    if (!stateObj) {
      const available = Object.keys(hass?.states || {}).filter((id) => id.startsWith("weather.")).sort();
      const list = available.length ? `<p>Available weather entities:</p><ul>${available.map((id) => `<li><code>${id}</code></li>`).join("")}</ul><p>Set <code>entity:</code> in the card config to one of these.</p>` : `<p>No <code>weather.*</code> entities found. Add a weather integration first (e.g. Open-Meteo, Met.no) under <strong>Settings \u2192 Devices &amp; services</strong>.</p>`;
      this._content.innerHTML = `<div class="warn"><p>Entity not found: <code>${entity}</code></p>${list}</div>`;
      return;
    }
    const attrs = stateObj.attributes || {};
    const windKmh = windToKmh(attrs.wind_speed, attrs.wind_speed_unit);
    const isDay = isDayFromSun(hass) && stateObj.state !== "clear-night";
    const today = this._daily?.[0];
    const precipProbability = today?.precipitation_probability ?? attrs.precipitation_probability ?? 0;
    const precipMm = today?.precipitation ?? 0;
    const focused = this._dayIndex != null ? this._daily?.[this._dayIndex] : null;
    const condition = focused?.condition || stateObj.state;
    const focusIsDay = this._dayIndex == null ? isDay : true;
    const atmosphere = atmosphereFromHa({
      condition,
      isDay: focusIsDay,
      windKmh: focused?.wind_speed != null ? windToKmh(focused.wind_speed, attrs.wind_speed_unit) : windKmh,
      precipProbability: focused?.precipitation_probability ?? precipProbability,
      precipMm: focused?.precipitation ?? precipMm
    });
    this._atmosphere.setState(atmosphere);
    const ink = this._inkVars(atmosphere.lightInk);
    this._wrap.style.setProperty("--ink", ink.ink);
    this._wrap.style.setProperty("--glass", ink.glass);
    this._wrap.style.setProperty("--glass-border", ink.glassBorder);
    this._wrap.style.color = ink.ink;
    const name = this._config.name ?? attrs.friendly_name ?? "Aether";
    const tempUnit = attrs.temperature_unit || "\xB0C";
    if (this._view === "forecast") {
      this._content.innerHTML = this._forecastHtml({
        name,
        atmosphere,
        tempUnit,
        attrs,
        place: name
      });
      return;
    }
    this._content.innerHTML = this._landingHtml({
      name,
      stateObj,
      attrs,
      atmosphere,
      tempUnit,
      windKmh,
      isDay,
      today,
      focused,
      precipProbability,
      precipMm
    });
  }
  _landingHtml(ctx) {
    const {
      name,
      stateObj,
      attrs,
      atmosphere,
      tempUnit,
      windKmh,
      isDay,
      today,
      focused,
      precipProbability,
      precipMm
    } = ctx;
    const days = this._daily || [];
    const page = this._dayIndex == null ? 0 : this._dayIndex + 1;
    const canPrev = page > 0;
    const canNext = page < days.length;
    const navLabel = page === 0 ? "Now" : `${weekdayShort(focused?.datetime)} ${dayOfMonth(focused?.datetime)}`;
    const navSub = page === 0 ? attrs.friendly_name || name : weekdayLong(focused?.datetime);
    const icon = iconForCondition(
      focused?.condition || stateObj.state,
      page === 0 ? isDay : true
    );
    const temp = page === 0 ? formatTemp(attrs.temperature, tempUnit) : formatTemp(focused?.temperature, tempUnit);
    const feels = page === 0 ? formatTemp(attrs.apparent_temperature ?? attrs.temperature, tempUnit) : formatTemp(focused?.apparent_temperature ?? focused?.temperature, tempUnit);
    const hl = page === 0 && today ? `${formatTemp(today.temperature, tempUnit)} / ${formatTemp(today.templow ?? today.temperature, tempUnit)}` : focused ? `${formatTemp(focused.temperature, tempUnit)} / ${formatTemp(focused.templow ?? focused.temperature, tempUnit)}` : "\u2014";
    const windStr = formatWind(
      page === 0 ? windKmh : windToKmh(focused?.wind_speed ?? windKmh, attrs.wind_speed_unit),
      attrs.wind_speed_unit
    );
    const rainStr = formatPrecip(
      page === 0 ? precipProbability : focused?.precipitation_probability ?? 0,
      page === 0 ? precipMm : focused?.precipitation ?? 0
    );
    const cond = conditionLabel(
      focused?.condition || stateObj.state,
      page === 0 ? isDay : true
    );
    const hours = this._hoursForLanding();
    const hourRows = hours.map((h) => {
      const ic = iconForCondition(h.condition, h.is_daytime !== false);
      return `<div class="hour">
          <span>${hourLabel(h.datetime)}</span>
          <span class="glyph">${weatherGlyph(ic)}</span>
          <span class="precip">${formatPrecip(h.precipitation_probability, h.precipitation)}</span>
          <span class="temps">${formatTemp(h.temperature, tempUnit)}</span>
        </div>`;
    }).join("");
    return `
      <div class="top">
        <div>
          <h1 class="brand">Aether</h1>
          <div class="chip">${atmosphere.chipLabel}</div>
        </div>
        <div class="actions">
          <button class="icon-btn" data-action="more-info" title="More info" aria-label="More info">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="9"/><path d="M12 10v6M12 7h.01"/></svg>
          </button>
          ${this._config.show_forecast !== false ? `<button class="icon-btn" data-action="open-forecast" title="10-day forecast" aria-label="Forecast">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="5" width="18" height="16" rx="2"/><path d="M3 10h18M8 3v4M16 3v4"/></svg>
          </button>` : ""}
        </div>
      </div>

      <div class="nav">
        <button data-action="prev-day" ${canPrev ? "" : "disabled"} aria-label="Previous day">\u2039</button>
        <div class="center" data-action="open-forecast">
          <div class="label">${navLabel}</div>
          <div class="sub">${navSub}</div>
        </div>
        <button data-action="next-day" ${canNext ? "" : "disabled"} aria-label="Next day">\u203A</button>
      </div>

      <div class="hero">
        <span class="glyph">${weatherGlyph(icon)}</span>
        <span class="temp">${temp}</span>
        <div class="meta">
          <span class="cond">${cond}</span>
          <span class="place">${attrs.friendly_name || name}${page === 0 ? " \xB7 now" : ""}</span>
        </div>
      </div>

      <div class="metrics">
        <span><strong>Feels</strong> ${feels}</span>
        <span><strong>Wind</strong> ${windStr}</span>
        <span><strong>H/L</strong> ${hl}</span>
        <span><strong>Rain</strong> ${rainStr}</span>
      </div>
      <p class="support">${atmosphere.supportLine}</p>
      <div class="updated">Updated ${this._updatedLabel(stateObj)}</div>

      <div class="glass">
        <div class="glass-head">
          <h3>${page === 0 ? "Next 12 hours" : "All day"}</h3>
          <span class="hint">Rain % \xB7 mm when wet</span>
        </div>
        <div class="hours">${hourRows || `<div class="warn">No hourly forecast</div>`}</div>
      </div>
    `;
  }
  _forecastHtml({ atmosphere, tempUnit, attrs }) {
    const days = (this._daily || []).slice(0, this._config.forecast_days || 10);
    const cells = days.map((d, i) => {
      const selected = this._dayIndex === i ? "selected" : "";
      const ic = iconForCondition(d.condition, true);
      return `<button type="button" class="day-cell ${selected}" data-action="select-day" data-day="${i}">
          <div class="d">${weekdayShort(d.datetime)} ${dayOfMonth(d.datetime)}</div>
          <div class="glyph">${weatherGlyph(ic)}</div>
          <div class="hl">${formatTemp(d.temperature, tempUnit)} / ${formatTemp(d.templow ?? d.temperature, tempUnit)}</div>
        </button>`;
    }).join("");
    return `
      <div class="top">
        <div class="back-row">
          <button class="link" data-action="back-landing" aria-label="Back">\u2190 Aether</button>
        </div>
        <div class="actions">
          <button class="link" data-action="select-now" title="Jump to Now">Now</button>
        </div>
      </div>
      <div class="chip">${atmosphere.chipLabel}</div>
      <p class="support">${atmosphere.supportLine}</p>
      <div class="glass" style="flex:1">
        <div class="glass-head">
          <h3>Next ${days.length} days</h3>
          <span class="hint">${attrs.friendly_name || ""}</span>
        </div>
        <div class="grid">${cells || `<div class="warn">No daily forecast</div>`}</div>
      </div>
    `;
  }
  _hoursForLanding() {
    const hourly = this._hourly || [];
    if (this._dayIndex == null) {
      return hourly.slice(0, this._config.hourly_hours || 12);
    }
    const day = this._daily?.[this._dayIndex];
    if (!day?.datetime) return hourly.slice(0, 12);
    const dayKey = new Date(day.datetime).toDateString();
    const filtered = hourly.filter(
      (h) => new Date(h.datetime).toDateString() === dayKey
    );
    return filtered.length ? filtered : hourly.slice(0, 12);
  }
  _updatedLabel(stateObj) {
    const ts = stateObj.last_updated || stateObj.last_changed;
    if (!ts) return "\u2014";
    try {
      const d = new Date(ts);
      return d.toLocaleTimeString(void 0, { hour: "numeric", minute: "2-digit" });
    } catch {
      return "\u2014";
    }
  }
};
if (!customElements.get("aether-weather-card")) {
  customElements.define("aether-weather-card", AetherWeatherCard);
}
window.customCards = window.customCards || [];
window.customCards.push({
  type: "aether-weather-card",
  name: "Aether Weather Card",
  description: "Mood-first weather atmosphere card (Sunrise \xB7 Cloud Line \xB7 Cruising \xB7 Stratosphere).",
  preview: true,
  documentationURL: "https://github.com/richx83-ux/aether-weather"
});
console.info(
  `%c AETHER-WEATHER-CARD %c v${CARD_VERSION} `,
  "background:#3A86EB;color:#fff;border-radius:4px 0 0 4px;padding:2px 6px",
  "background:#1A2233;color:#F4F7FF;border-radius:0 4px 4px 0;padding:2px 6px"
);
