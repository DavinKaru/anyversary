# Anyversary illustrations (Wave 1 drafts)

64 illustrations, one SVG each in `motifs/`, described in `motifs.json`. They are design drafts: correct in structure, style and motion, but an illustrator may refine the drawing. The art is dedicated to the public domain under CC0 1.0 Universal (see `LICENSE`); the app's code is MPL-2.0.

## Palette slots

Colours in the SVGs are placeholders. Replace them at draw time from the moment's colour `c`:

| Placeholder | Slot | Normal mode | Poster mode (on a filled card) | Dim mode (quiet share card) |
|---|---|---|---|---|
| `#FF00C0` | C — key | `c` | mix(c, dark, 0.6) | mix(c, dark, 0.45) |
| `#FF00C1` | S — deeper | mix(c, dark, 0.42) | mix(c, dark, 0.75) | mix(c, dark, 0.65) |
| `#FF00C2` | L — lighter | mix(c, cream, 0.45) | mix(c, dark, 0.4) | mix(c, dark, 0.25) |
| `#FF00C3` | K — cream | `#F3F0EC` | `#FFF8EC` | mix(cream, dark, 0.35) |
| `#FF00C4` | D — dark | `#141314` | `#141314` | `#141314` |

`mix(a, b, t)` is a straight per-channel RGB blend. cream = `#F3F0EC` and dark = `#141314`: the app's text and background colours (the "Warm ink" palette).

Poster mode is "ink on colour": the drawing in deeper tones of the card's own colour, so its main shapes keep at least 3:1 contrast against the card in every moment colour (key 3.4–4.0:1, deeper 4.8–6.1:1, dark 7.6–10.8:1; cream highlights stay soft). It replaced an earlier tone-on-tone formula (lighter tints of `c`, with dark = `c`) that measured 1.1–2.3:1 and made dark details vanish.

Masks and clip paths may use pure white (`#fff`) and black (`#000`); these are cut-out shapes, not painted colours. The converter must allow them inside `<mask>` and `<clipPath>` only.

**Fixed colours (never recoloured):** warm light `#FFC46B`, `#FF9A4D`, `#FFF1D6` (flames, glowing windows, sun), plus a few confetti/sprinkle accents (`#E98A9A`, `#8DB8E8`, `#9CC5A1`). Light always stays warm.

## Motion

Moving parts carry `class="mo mo-<primitive>"`. Optional inline `style` sets `animation-delay` (phase offset) and `transform-origin` (pivot). `motion.css` is the reference implementation of every primitive's keyframes and timing from the design canvas: re-implement these ~20 primitives in Compose; do not ship CSS.

Primitives: flick, glow, bob, run, dash, sway, rise, float, twinkle, swing, press, lift, clinkl, clinkr, glide, step, pop, wiggle, lightpulse, streak, spin, beat, wag.

Rules:
- Slow and gentle. Respect the timings in `motion.css`.
- **Quiet** illustrations (`use: "quiet"`) never move.
- The still frame is the drawing with all motion at rest. Used for tiles, the picker grid, remembrance, widgets and when Android's "Remove animations" is on.
- On home screens only today's moment animates.

## Metadata (`motifs.json`)

Per illustration: `id`, `name`, `category`, `use` (celebratory / everyday / quiet), `animated`, `tags`, `phrases`, `exclusions`, `leans` (kinds it suits), `file`. Also `kindDefaults` and the 10 `categories` in picker order.

- Remembrance moments may only ever receive `quiet` illustrations.
- Celebratory illustrations are never offered for remembrance.
