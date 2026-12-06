# Aether Weather Card

Mood-first Lovelace card for Home Assistant. Atmosphere follows the forecast feel on the locked **Sunrise · Cloud Line · Cruising · Stratosphere** palettes — the Home Assistant sibling of the [Aether Android app](https://github.com/richx83-ux/aether-weather).

This is a **custom Lovelace card** (frontend UI). It is not an integration or add-on: it reads your existing `weather.*` entity (Open-Meteo, Met.no, AccuWeather, etc.).

## Install

### HACS (custom repository)

1. HACS → Frontend → ⋮ → Custom repositories
2. Repository URL: `https://github.com/richx83-ux/aether-weather` (monorepo root `hacs.json`)
3. Category: **Lovelace**
4. Download **Aether Weather Card**
5. Add resource (HACS usually does this):  
   `/hacsfiles/aether-weather/homeassistant/aether-card/aether-card.js` as **JavaScript Module**
6. Reload the browser (clear cache if needed)

To install from only this folder, copy it into its own repo with the nested `hacs.json` at that repo’s root (`filename`: `aether-card.js`).

### Manual

1. Copy the entire `homeassistant/aether-card/` folder into `config/www/aether-card/`
2. **Settings → Dashboards → ⋮ → Resources → Add resource**
   - URL: `/local/aether-card/aether-card.js`
   - Type: **JavaScript Module**
3. Reload the browser

## Use

```yaml
type: custom:aether-weather-card
entity: weather.home
```

| Option | Default | Description |
|--------|---------|-------------|
| `entity` | required | A `weather.*` entity |
| `name` | entity name | Optional label override |
| `show_forecast` | `true` | Show calendar control for the 10-day grid |
| `forecast_days` | `10` | Max days in the forecast grid |
| `hourly_hours` | `12` | Hours shown on the Now page |

### Features

- Animated sky (clear sun, partly peach wash, fog bands, rain/snow/blizzard/storm particles, night moon + stars)
- Landing: temp, condition, Feels · Wind · H/L · Rain, next hours
- Day chevrons (Now ↔ forecast days); atmosphere follows the focused day
- 10-day forecast grid (tap a day to focus it on Landing)
- Forecast via `weather/subscribe_forecast` (HA 2024.4+), with legacy `attributes.forecast` fallback

### Not ported from Android

- Phone torch sync with lightning
- Shake-to-clear settling snow
- GPS Auto location (use HA weather entity / zone location)

## Demo

Open `demo/index.html` in a browser (serve the parent folder so ES modules resolve):

```bash
cd homeassistant/aether-card
python3 -m http.server 8765
# → http://127.0.0.1:8765/demo/
```

## License

Same as the Aether project. Weather data attribution belongs to your HA weather integration provider.
