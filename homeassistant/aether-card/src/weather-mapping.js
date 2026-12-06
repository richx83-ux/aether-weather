/**
 * Port of Aether WeatherMapping / models for Home Assistant conditions.
 * HA weather states → feel → locked Sunrise · Cloud Line · Cruising · Stratosphere palettes.
 */

export const AtmospherePalette = Object.freeze({
  Sunrise: "Sunrise",
  CloudLine: "Cloud Line",
  Cruising: "Cruising",
  Stratosphere: "Stratosphere",
});

export const WeatherFeel = Object.freeze({
  Clear: "Clear",
  WarmPartly: "WarmPartly",
  Cloudy: "Cloudy",
  Rain: "Rain",
  Snow: "Snow",
  Blizzard: "Blizzard",
  Storm: "Storm",
  Fog: "Fog",
  Night: "Night",
});

export const PrecipMode = Object.freeze({
  None: "None",
  Rain: "Rain",
  Snow: "Snow",
  Blizzard: "Blizzard",
  Mixed: "Mixed",
  Storm: "Storm",
});

export const PALETTE_COLORS = Object.freeze({
  Sunrise: ["#FEE2CE", "#FDD2C7", "#FCA3A4", "#E78DA5"],
  CloudLine: ["#B4BDC6", "#9AA5B0", "#7E8996", "#66707C"],
  Cruising: ["#64C5FC", "#59BEFD", "#4B9EF4", "#3A86EB"],
  Stratosphere: ["#6F96F0", "#628DEC", "#628ACE", "#4854B7"],
  StratosphereNight: ["#1A2240", "#151C38", "#10162C", "#0A0E1C"],
});

/** Map Home Assistant weather entity state → daytime feel. */
export function feelFromHaCondition(condition, windKmh = 0) {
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

export function conditionLabel(condition, isDay = true) {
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

export function iconForCondition(condition, isDay = true) {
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
        chipLabel: "Cruising · Clear",
        supportLine: "Thin cirrus and a hard blue — pressure falling slowly.",
        cloudDensity: 0,
        windStrength: 0.12,
        precipMode: PrecipMode.None,
        precipIntensity: 0,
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
        chipLabel: "Sunrise · Clear",
        supportLine: "Soft peach light and still air — the day opens gently.",
        cloudDensity: 0.46,
        windStrength: 0.22,
        precipMode: PrecipMode.None,
        precipIntensity: 0,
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
        chipLabel: "Cloud Line · Cloudy",
        supportLine: "Cool grey depth — shade under the piles.",
        cloudDensity: 0.78,
        windStrength: 0.32,
        precipMode: PrecipMode.None,
        precipIntensity: 0,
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
        chipLabel: "Cloud Line · Rain",
        supportLine: "Grey curtains of rain — streets gloss under a cool sky.",
        cloudDensity: 0.9,
        windStrength: 0.4,
        precipMode: PrecipMode.Rain,
        precipIntensity: 0.55,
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
        chipLabel: "Cloud Line · Snow",
        supportLine: "Quiet flakes over a grey vault — the city hush thickens.",
        cloudDensity: 0.88,
        windStrength: 0.28,
        precipMode: PrecipMode.Snow,
        precipIntensity: 0.5,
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
        chipLabel: "Stratosphere · Blizzard",
        supportLine: "Wind-driven snow and a white roar — lean into the gust.",
        cloudDensity: 0.96,
        windStrength: 0.92,
        precipMode: PrecipMode.Blizzard,
        precipIntensity: 0.9,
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
        chipLabel: "Stratosphere · Storm",
        supportLine: "Dark stacks and sudden light — keep the windows shut.",
        cloudDensity: 1,
        windStrength: 0.7,
        precipMode: PrecipMode.Storm,
        precipIntensity: 0.8,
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
        chipLabel: "Sunrise · Fog",
        supportLine: "Soft peach light thinned by mist — edges dissolve.",
        cloudDensity: 0.3,
        windStrength: 0.12,
        precipMode: PrecipMode.None,
        precipIntensity: 0,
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
        chipLabel: "Stratosphere · Night",
        supportLine: "A thin moon and quiet air — the day is done.",
        cloudDensity: 0.1,
        windStrength: 0.15,
        precipMode: PrecipMode.None,
        precipIntensity: 0,
      };
  }
}

function nightOverlay(base, condition) {
  const clearNight =
    base.feel === WeatherFeel.Clear ||
    base.feel === WeatherFeel.WarmPartly ||
    base.feel === WeatherFeel.Night;
  if (clearNight) {
    return {
      ...atmosphereForFeel(WeatherFeel.Night),
      supportLine: "A thin moon and quiet air — the day is done.",
    };
  }
  const label = conditionLabel(condition, false);
  const support =
    {
      [WeatherFeel.Rain]: "Night rain on dark air — the streets take the light.",
      [WeatherFeel.Snow]: "Quiet flakes under a deep sky — the city hush thickens.",
      [WeatherFeel.Blizzard]: "Night blizzard — white sheets erase the street.",
      [WeatherFeel.Storm]: "Dark stacks and sudden light — keep the windows shut.",
      [WeatherFeel.Fog]: "Mist over a violet night — edges dissolve.",
      [WeatherFeel.Cloudy]: "Cloud piles under a dark vault — cool shade holds.",
    }[base.feel] || "A thin moon and quiet air — the day is done.";

  return {
    ...base,
    palette: AtmospherePalette.Stratosphere,
    lightInk: true,
    dimSky: true,
    warmSun: false,
    isNight: true,
    icon: iconForCondition(condition, false),
    chipLabel: `Stratosphere · ${label}`,
    supportLine: support,
  };
}

export function precipModeForFeel(feel, condition) {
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

/**
 * Build atmosphere from HA weather condition + day/night + precip/wind hints.
 */
export function atmosphereFromHa({
  condition,
  isDay = true,
  windKmh = 0,
  precipProbability = 0,
  precipMm = 0,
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
      windStrength: Math.max(state.feel === WeatherFeel.Fog ? 0.1 : wind, wind),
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
    windStrength: mode === PrecipMode.Blizzard ? Math.max(wind, 0.72) : wind,
  };
}

export function paletteStops(palette, isNight) {
  if (isNight && palette === AtmospherePalette.Stratosphere) {
    return PALETTE_COLORS.StratosphereNight;
  }
  const key =
    palette === AtmospherePalette.Sunrise
      ? "Sunrise"
      : palette === AtmospherePalette.CloudLine
        ? "CloudLine"
        : palette === AtmospherePalette.Cruising
          ? "Cruising"
          : "Stratosphere";
  const day = PALETTE_COLORS[key];
  if (!isNight) return day;
  return day.map((hex) => darkenHex(hex, 0.22, 0.24, 0.38));
}

function darkenHex(hex, rMul, gMul, bMul) {
  const n = hex.replace("#", "");
  const r = parseInt(n.slice(0, 2), 16);
  const g = parseInt(n.slice(2, 4), 16);
  const b = parseInt(n.slice(4, 6), 16);
  const to = (v) =>
    Math.round(v).toString(16).padStart(2, "0");
  return `#${to(r * rMul)}${to(g * gMul)}${to(b * bMul)}`;
}

/** Convert HA wind_speed + unit to km/h. */
export function windToKmh(speed, unit) {
  if (speed == null || Number.isNaN(Number(speed))) return 0;
  const s = Number(speed);
  const u = (unit || "km/h").toLowerCase();
  if (u.includes("mph")) return s * 1.60934;
  if (u.includes("m/s") || u === "m/s") return s * 3.6;
  if (u.includes("kt") || u.includes("knot")) return s * 1.852;
  return s; // km/h default
}

export function formatTemp(value, unit) {
  if (value == null || Number.isNaN(Number(value))) return "—";
  const n = Math.round(Number(value));
  const u = (unit || "°C").includes("F") ? "°F" : "°C";
  return `${n}°`;
}

export function formatWind(kmh, displayUnit) {
  const u = (displayUnit || "km/h").toLowerCase();
  if (u.includes("mph")) return `${Math.round(kmh * 0.621371)} mph`;
  if (u.includes("m/s")) return `${Math.round(kmh / 3.6)} m/s`;
  return `${Math.round(kmh)} km/h`;
}

export function formatPrecip(probability, amountMm) {
  const p = probability == null ? null : Math.round(Number(probability));
  const mm = amountMm == null ? null : Number(amountMm);
  if (p == null && (mm == null || mm < 0.1)) return "—";
  if (mm != null && mm >= 0.1) {
    return `${p ?? 0}% · ${mm.toFixed(1)} mm`;
  }
  return p != null ? `${p}%` : "—";
}
