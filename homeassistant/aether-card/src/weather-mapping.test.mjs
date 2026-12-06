import {
  feelFromHaCondition,
  atmosphereFromHa,
  WeatherFeel,
  AtmospherePalette,
  PrecipMode,
  windToKmh,
  formatPrecip,
} from "./weather-mapping.js";

function assert(cond, msg) {
  if (!cond) throw new Error(msg);
}

assert(feelFromHaCondition("sunny") === WeatherFeel.Clear, "sunny → Clear");
assert(feelFromHaCondition("partlycloudy") === WeatherFeel.WarmPartly, "partly");
assert(feelFromHaCondition("rainy") === WeatherFeel.Rain, "rainy");
assert(feelFromHaCondition("snowy", 50) === WeatherFeel.Blizzard, "blizzard wind");
assert(feelFromHaCondition("lightning-rainy") === WeatherFeel.Storm, "storm");
assert(feelFromHaCondition("fog") === WeatherFeel.Fog, "fog");

const day = atmosphereFromHa({
  condition: "sunny",
  isDay: true,
  windKmh: 8,
});
assert(day.palette === AtmospherePalette.Cruising, "clear day cruising");
assert(day.lightInk === false, "clear day dark ink");
assert(day.warmSun === true, "clear day sun");

const night = atmosphereFromHa({
  condition: "sunny",
  isDay: false,
});
assert(night.isNight === true, "night flag");
assert(night.palette === AtmospherePalette.Stratosphere, "night stratosphere");
assert(night.lightInk === true, "night light ink");

const rain = atmosphereFromHa({
  condition: "rainy",
  isDay: true,
  precipProbability: 80,
  precipMm: 4,
  windKmh: 20,
});
assert(rain.precipMode === PrecipMode.Rain, "rain mode");
assert(rain.precipIntensity >= 0.42, "rain intensity");
assert(rain.dimSky === true, "rain dim sky");

assert(Math.abs(windToKmh(10, "mph") - 16.0934) < 0.01, "mph→kmh");
assert(formatPrecip(40, 1.25) === "40% · 1.3 mm", "precip format");

console.log("weather-mapping.test.mjs: ok");
