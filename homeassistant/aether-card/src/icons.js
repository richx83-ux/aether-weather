/** Inline SVG weather glyphs (Aether-style). */

export function weatherGlyph(icon, color = "currentColor") {
  const c = color;
  switch (icon) {
    case "sun":
      return `<svg viewBox="0 0 48 48" width="1em" height="1em" aria-hidden="true"><circle cx="24" cy="24" r="9" fill="${c}" opacity="0.95"/><g stroke="${c}" stroke-width="2.5" stroke-linecap="round" opacity="0.85">${[0, 45, 90, 135, 180, 225, 270, 315]
        .map((deg) => {
          const r = (deg * Math.PI) / 180;
          const x1 = 24 + Math.cos(r) * 14;
          const y1 = 24 + Math.sin(r) * 14;
          const x2 = 24 + Math.cos(r) * 20;
          const y2 = 24 + Math.sin(r) * 20;
          return `<line x1="${x1}" y1="${y1}" x2="${x2}" y2="${y2}"/>`;
        })
        .join("")}</g></svg>`;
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
