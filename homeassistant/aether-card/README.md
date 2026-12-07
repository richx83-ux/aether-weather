# Aether Weather Card (source)

Source for the Home Assistant **Dashboard** (Lovelace) card.

**Install from the dedicated repo:** [richx83-ux/aether-homeassistant](https://github.com/richx83-ux/aether-homeassistant)

Bundle into that repo’s root / `dist/` with:

```bash
npx esbuild homeassistant/aether-card/aether-card.js --bundle --format=esm --outfile=dist/aether-card.js
# then copy dist/aether-card.js (+ hacs.json) into aether-homeassistant and push
```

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
