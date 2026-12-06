# Aether

Mood-first Android weather app. Atmosphere follows the forecast feel (Clear / Cloudy / Rain / Snow / Storm / Fog / Night) on the locked Sunrise · Cloud Line · Cruising · Stratosphere palettes.

## Open in Android Studio

1. Clone this repository:
   ```bash
   git clone https://github.com/richx83-ux/aether-weather.git
   cd aether-weather
   ```
2. Open the folder in **Android Studio** (File → Open → select the project root with `settings.gradle.kts`).
3. Let Gradle sync (Android Studio will download the AGP / SDK / Compose toolchain if needed).
4. Run the **app** configuration on an emulator or device (API 26+).

Minimum requirements: Android Studio Ladybug+ (or equivalent with AGP 8.7), JDK 17, Android SDK 35.

## Features (v1)

- **Landing** — animated atmosphere for the current condition, temp / symbol / condition, Feels · Wind · H/L · Rain, Updated + icon refresh, next 12 hours. Day header chevrons + swipe between Now and each forecast day; tap **Now** (center label) to open the 10-day forecast.
- **Forecast** — next 10 days in a 2×5 grid; tap or swipe for hour-by-hour + day metrics; sky shifts to that day’s feel.
- **Settings** — location Auto / Fixed (place search), °C / °F (wind km/h ↔ mph), **Background** live preview (Clear / Cloudy / Fog / Rain / Snow / Blizzard / Storm × Day / Night). Optional **Flash torch with lightning** (default off, persisted) pulses the phone torch with Storm bolts when hardware + CAMERA permission allow; hidden if the device has no flash. Preview is session-only; closing Settings returns to **condition-linked** atmosphere from the current / selected forecast day. No persistent mood override.
- Offline last-good cache + banner; empty error + Try again.
- Rain/snow/blizzard particle atmospheres run on **Landing and 10-day Forecast**, driven by the focused day’s Open-Meteo condition + precip.
- **Fog** — soft drifting mist layers for fog codes (45 / 48).
- **Blizzard** — denser wind-driven snow for heavy snow codes (75 / 86) or snow with wind ≥ 40 km/h.
- **Settling snow** — flakes accumulate on glass cards / headers; **shake the device** to clear (accelerometer).
- **Drifting clouds** — multi-layer cumulus (lit tops / shaded underbelly) with wind parallax and density from the condition; under rain/snow when wet. Clear / partly get soft sun rays + light cirrus; Settings → Background Cloudy preview uses the same look.

## Weather data

Forecast and geocoding from **[Open-Meteo](https://open-meteo.com/)**. Place labels are **city-first**: forward search uses Open-Meteo `name`; Auto GPS reverse uses Nominatim city/town (not county/region). Admin1/region is only for search disambiguation, never the sole primary label when a city exists.

> Weather data by Open-Meteo.com ([CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)).

## Stack

Kotlin · Jetpack Compose · Material 3 · OkHttp · Kotlinx Serialization · DataStore · Play Services Location

## Project layout

```
app/src/main/java/com/aether/weather/
  data/          Open-Meteo client, mapping, cache, settings
  ui/atmosphere/ Condition-linked sky + overlays
  ui/screens/    Landing, Forecast, Settings
  ui/components/ Glass panels, icons, shared chrome

homeassistant/aether-card/   Lovelace card **source** + demo
dist/aether-card.js          Marketplace / HACS install artifact
hacs.json                    Dashboard plugin manifest (filename: aether-card.js)
```

## Home Assistant

Aether ships a **Dashboard (Lovelace) custom card** — not an integration or add-on.

### Marketplace / HACS install

1. Add custom repository `https://github.com/richx83-ux/aether-weather` as type **Dashboard** (plugin).
2. Install a version/branch that contains `dist/aether-card.js` and root `hacs.json` (not an Android-only branch).
3. Reload the browser, then add the card:

```yaml
type: custom:aether-weather-card
entity: weather.home
```

Marketplace only looks for the card JS in **`dist/`**, the **repo root**, or **release assets** — not under `homeassistant/`. That is why the built file is published at [`dist/aether-card.js`](dist/aether-card.js).

### Manual install

Copy `dist/aether-card.js` to `config/www/aether-card.js`, add a Lovelace resource `/local/aether-card.js` (JavaScript module), then use the YAML above.

Card source and a mock demo live under [`homeassistant/aether-card/`](homeassistant/aether-card/README.md).
