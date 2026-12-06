/**
 * Aether Weather Card — mood-first Lovelace custom card for Home Assistant.
 *
 * type: custom:aether-weather-card
 * entity: weather.home
 */

import {
  atmosphereFromHa,
  conditionLabel,
  iconForCondition,
  windToKmh,
  formatTemp,
  formatWind,
  formatPrecip,
} from "./src/weather-mapping.js";
import { AtmosphereRenderer } from "./src/atmosphere.js";
import { weatherGlyph } from "./src/icons.js";

const CARD_VERSION = "1.0.0";

const FORECAST_DAILY = 1;
const FORECAST_HOURLY = 2;

function supportsFeature(stateObj, feature) {
  return ((stateObj?.attributes?.supported_features ?? 0) & feature) === feature;
}

function weekdayShort(iso) {
  try {
    return new Date(iso).toLocaleDateString(undefined, { weekday: "short" });
  } catch {
    return "";
  }
}

function weekdayLong(iso) {
  try {
    return new Date(iso).toLocaleDateString(undefined, { weekday: "long" });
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
    return d.toLocaleTimeString(undefined, { hour: "numeric", hour12: true });
  } catch {
    return "";
  }
}

function isDayFromSun(hass) {
  const sun = hass?.states?.["sun.sun"];
  if (!sun) return true;
  return sun.state === "above_horizon";
}

class AetherWeatherCard extends HTMLElement {
  static getStubConfig(hass) {
    const entity = Object.keys(hass?.states || {}).find((e) => e.startsWith("weather."));
    return { type: "custom:aether-weather-card", entity: entity || "weather.home" };
  }

  setConfig(config) {
    if (!config?.entity) {
      throw new Error("Aether card requires an `entity` (weather.*).");
    }
    this._config = {
      name: undefined,
      show_forecast: true,
      forecast_days: 10,
      hourly_hours: 12,
      ...config,
    };
    this._view = "landing"; // landing | forecast
    this._dayIndex = null; // null = Now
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
    const max = days; // 0 = Now, 1..days = forecast days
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
        detail: { entityId: this._config.entity },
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

    // Legacy attribute fallback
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
      /* entity may not support daily */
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
      /* entity may not support hourly */
    }
  }

  _applyLegacyForecast(forecast) {
    const hourly = [];
    const daily = [];
    for (const item of forecast) {
      if (!item?.datetime) continue;
      const d = new Date(item.datetime);
      if (item.templow != null || (forecast.length <= 15 && d.getHours() === 0)) {
        daily.push(item);
      } else {
        hourly.push(item);
      }
    }
    if (daily.length) this._daily = daily;
    if (hourly.length) this._hourly = hourly;
    // If ambiguous, treat as daily
    if (!daily.length && !hourly.length) this._daily = forecast;
  }

  _inkVars(lightInk) {
    if (lightInk) {
      return {
        ink: "#F4F7FF",
        soft: "rgba(244,247,255,0.72)",
        glass: "rgba(255,255,255,0.16)",
        glassBorder: "rgba(255,255,255,0.28)",
      };
    }
    return {
      ink: "#1A2233",
      soft: "rgba(26,34,51,0.72)",
      glass: "rgba(255,255,255,0.4)",
      glassBorder: "rgba(255,255,255,0.55)",
    };
  }

  _render() {
    if (!this._built || !this._config) return;
    const hass = this._hass;
    const entity = this._config.entity;
    const stateObj = hass?.states?.[entity];

    if (!stateObj) {
      const available = Object.keys(hass?.states || {})
        .filter((id) => id.startsWith("weather."))
        .sort();
      const list = available.length
        ? `<p>Available weather entities:</p><ul>${available
            .map((id) => `<li><code>${id}</code></li>`)
            .join("")}</ul><p>Set <code>entity:</code> in the card config to one of these.</p>`
        : `<p>No <code>weather.*</code> entities found. Add a weather integration first (e.g. Open-Meteo, Met.no) under <strong>Settings → Devices &amp; services</strong>.</p>`;
      this._content.innerHTML = `<div class="warn"><p>Entity not found: <code>${entity}</code></p>${list}</div>`;
      return;
    }

    const attrs = stateObj.attributes || {};
    const windKmh = windToKmh(attrs.wind_speed, attrs.wind_speed_unit);
    const isDay = isDayFromSun(hass) && stateObj.state !== "clear-night";
    const today = this._daily?.[0];
    const precipProbability =
      today?.precipitation_probability ?? attrs.precipitation_probability ?? 0;
    const precipMm = today?.precipitation ?? 0;

    const focused = this._dayIndex != null ? this._daily?.[this._dayIndex] : null;
    const condition = focused?.condition || stateObj.state;
    const focusIsDay = this._dayIndex == null ? isDay : true;

    const atmosphere = atmosphereFromHa({
      condition,
      isDay: focusIsDay,
      windKmh: focused?.wind_speed != null
        ? windToKmh(focused.wind_speed, attrs.wind_speed_unit)
        : windKmh,
      precipProbability: focused?.precipitation_probability ?? precipProbability,
      precipMm: focused?.precipitation ?? precipMm,
    });

    this._atmosphere.setState(atmosphere);
    const ink = this._inkVars(atmosphere.lightInk);
    this._wrap.style.setProperty("--ink", ink.ink);
    this._wrap.style.setProperty("--glass", ink.glass);
    this._wrap.style.setProperty("--glass-border", ink.glassBorder);
    this._wrap.style.color = ink.ink;

    const name = this._config.name ?? attrs.friendly_name ?? "Aether";
    const tempUnit = attrs.temperature_unit || "°C";

    if (this._view === "forecast") {
      this._content.innerHTML = this._forecastHtml({
        name,
        atmosphere,
        tempUnit,
        attrs,
        place: name,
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
      precipMm,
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
      precipMm,
    } = ctx;

    const days = this._daily || [];
    const page = this._dayIndex == null ? 0 : this._dayIndex + 1;
    const canPrev = page > 0;
    const canNext = page < days.length;
    const navLabel =
      page === 0
        ? "Now"
        : `${weekdayShort(focused?.datetime)} ${dayOfMonth(focused?.datetime)}`;
    const navSub =
      page === 0
        ? attrs.friendly_name || name
        : weekdayLong(focused?.datetime);

    const icon = iconForCondition(
      focused?.condition || stateObj.state,
      page === 0 ? isDay : true
    );
    const temp =
      page === 0
        ? formatTemp(attrs.temperature, tempUnit)
        : formatTemp(focused?.temperature, tempUnit);
    const feels =
      page === 0
        ? formatTemp(attrs.apparent_temperature ?? attrs.temperature, tempUnit)
        : formatTemp(focused?.apparent_temperature ?? focused?.temperature, tempUnit);
    const hl =
      page === 0 && today
        ? `${formatTemp(today.temperature, tempUnit)} / ${formatTemp(today.templow ?? today.temperature, tempUnit)}`
        : focused
          ? `${formatTemp(focused.temperature, tempUnit)} / ${formatTemp(focused.templow ?? focused.temperature, tempUnit)}`
          : "—";
    const windStr = formatWind(
      page === 0
        ? windKmh
        : windToKmh(focused?.wind_speed ?? windKmh, attrs.wind_speed_unit),
      attrs.wind_speed_unit
    );
    const rainStr = formatPrecip(
      page === 0
        ? precipProbability
        : focused?.precipitation_probability ?? 0,
      page === 0 ? precipMm : focused?.precipitation ?? 0
    );
    const cond = conditionLabel(
      focused?.condition || stateObj.state,
      page === 0 ? isDay : true
    );

    const hours = this._hoursForLanding();
    const hourRows = hours
      .map((h) => {
        const ic = iconForCondition(h.condition, h.is_daytime !== false);
        return `<div class="hour">
          <span>${hourLabel(h.datetime)}</span>
          <span class="glyph">${weatherGlyph(ic)}</span>
          <span class="precip">${formatPrecip(h.precipitation_probability, h.precipitation)}</span>
          <span class="temps">${formatTemp(h.temperature, tempUnit)}</span>
        </div>`;
      })
      .join("");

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
          ${
            this._config.show_forecast !== false
              ? `<button class="icon-btn" data-action="open-forecast" title="10-day forecast" aria-label="Forecast">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="5" width="18" height="16" rx="2"/><path d="M3 10h18M8 3v4M16 3v4"/></svg>
          </button>`
              : ""
          }
        </div>
      </div>

      <div class="nav">
        <button data-action="prev-day" ${canPrev ? "" : "disabled"} aria-label="Previous day">‹</button>
        <div class="center" data-action="open-forecast">
          <div class="label">${navLabel}</div>
          <div class="sub">${navSub}</div>
        </div>
        <button data-action="next-day" ${canNext ? "" : "disabled"} aria-label="Next day">›</button>
      </div>

      <div class="hero">
        <span class="glyph">${weatherGlyph(icon)}</span>
        <span class="temp">${temp}</span>
        <div class="meta">
          <span class="cond">${cond}</span>
          <span class="place">${attrs.friendly_name || name}${page === 0 ? " · now" : ""}</span>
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
          <span class="hint">Rain % · mm when wet</span>
        </div>
        <div class="hours">${hourRows || `<div class="warn">No hourly forecast</div>`}</div>
      </div>
    `;
  }

  _forecastHtml({ atmosphere, tempUnit, attrs }) {
    const days = (this._daily || []).slice(0, this._config.forecast_days || 10);
    const cells = days
      .map((d, i) => {
        const selected = this._dayIndex === i ? "selected" : "";
        const ic = iconForCondition(d.condition, true);
        return `<button type="button" class="day-cell ${selected}" data-action="select-day" data-day="${i}">
          <div class="d">${weekdayShort(d.datetime)} ${dayOfMonth(d.datetime)}</div>
          <div class="glyph">${weatherGlyph(ic)}</div>
          <div class="hl">${formatTemp(d.temperature, tempUnit)} / ${formatTemp(d.templow ?? d.temperature, tempUnit)}</div>
        </button>`;
      })
      .join("");

    return `
      <div class="top">
        <div class="back-row">
          <button class="link" data-action="back-landing" aria-label="Back">← Aether</button>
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
    if (!ts) return "—";
    try {
      const d = new Date(ts);
      return d.toLocaleTimeString(undefined, { hour: "numeric", minute: "2-digit" });
    } catch {
      return "—";
    }
  }
}

if (!customElements.get("aether-weather-card")) {
  customElements.define("aether-weather-card", AetherWeatherCard);
}

window.customCards = window.customCards || [];
window.customCards.push({
  type: "aether-weather-card",
  name: "Aether Weather Card",
  description: "Mood-first weather atmosphere card (Sunrise · Cloud Line · Cruising · Stratosphere).",
  preview: true,
  documentationURL: "https://github.com/richx83-ux/aether-weather",
});

console.info(
  `%c AETHER-WEATHER-CARD %c v${CARD_VERSION} `,
  "background:#3A86EB;color:#fff;border-radius:4px 0 0 4px;padding:2px 6px",
  "background:#1A2233;color:#F4F7FF;border-radius:0 4px 4px 0;padding:2px 6px"
);
