# Aether Weather Card (source)

Source for the Home Assistant **Dashboard** (Lovelace) card. The Marketplace-installable build lives at the **repository root**:

```text
dist/aether-card.js   ← what Marketplace / HACS installs
hacs.json             ← filename: "aether-card.js"
```

Sources here (`src/`, `aether-card.js`) are bundled into `dist/` with:

```bash
npx esbuild homeassistant/aether-card/aether-card.js --bundle --format=esm --outfile=dist/aether-card.js
```

## Why not only this folder?

Home Assistant Marketplace expects **one dashboard plugin per repository**, with the JS in `dist/` or the root (not an arbitrary subfolder path). This monorepo keeps Android + card sources together; `dist/aether-card.js` is the install artifact.

## Local demo

```bash
# from repo root, after bundling
python3 -m http.server 8765 --bind 127.0.0.1
# → http://127.0.0.1:8765/homeassistant/aether-card/demo/
```

## Tests

```bash
node homeassistant/aether-card/src/weather-mapping.test.mjs
```
