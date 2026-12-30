# Zen Slate Design System

> Quiet dark-first reading interface with solid matte slate surfaces, compact radii, hairline dividers, mineral accents, and tabular figures.

**Default palette:** Slate
**Secondary palette:** Charcoal
**Modes:** Dark and Light

The interface rests on a matte slate canvas `#14141b`, card surface `#1c1c26`, and raised surface `#242430`. Light mode mirrors the same hierarchy on `#f3f4f7`, `#fbfcfd`, and `#e6e8ef`. Charcoal remains selectable as a warmer secondary palette. Borders stay borderless or single-pixel hairlines. Elevated panels avoid glossy gradients, blur overlays, and pitch black `#000000`. Reader chrome stays hidden during reading until summoned. All counts, progress indicators, dates, and timers use tabular figures.

## Palettes

### Slate Dark default

| Role | Value | Token |
|---|---|---|
| Canvas | `#14141b` | `background` |
| Inset | `#101016` | `surfaceInset` |
| Card | `#1c1c26` | `surfaceContainer` |
| Surface | `#242430` | `surfaceContainerHigh` |
| Primary Ink | `#f2f2f5` | `onBackground` |
| Muted Ink | `#a0a2b0` | `onSurfaceVariant` |
| Subtle Ink | `#8e91a2` | `subtle` |
| Hairline | `rgba(255, 255, 255, 0.07)` | `borderHairline` |
| Error | `#e28d82` | `crimson` |
| Amber | `#ddb978` | `amber` |
| Sage | `#86bf96` | `emerald` |

### Slate Light

| Role | Value | Token |
|---|---|---|
| Canvas | `#f3f4f7` | `background` |
| Card | `#fbfcfd` | `surfaceContainer` |
| Surface | `#e6e8ef` | `surfaceContainerHigh` |
| Primary Ink | `#171820` | `onBackground` |
| Muted Ink | `#5d606c` | `onSurfaceVariant` |
| Subtle Ink | `#656875` | `subtle` |
| Hairline | `rgba(23, 24, 32, 0.09)` | `borderHairline` |
| Error | `#a2544a` | `crimson` |
| Amber | `#8a6b34` | `amber` |
| Sage | `#4f7357` | `emerald` |

### Charcoal Dark secondary

| Role | Value | Token |
|---|---|---|
| Canvas | `#08090b` | `background` |
| Card | `#121316` | `surfaceContainer` |
| Surface | `#17181c` | `surfaceContainerHigh` |
| Raised | `#1f2025` | `surfaceContainerHighest` |
| Primary CTA | `#f2f1ec` | `primary` |
| Primary Ink | `#f4f4f2` | `onBackground` |
| Muted Ink | `#a1a3aa` | `onSurfaceVariant` |
| Subtle Ink | `#8a8c92` | `subtle` |
| Hairline | `rgba(255, 255, 255, 0.07)` | `borderHairline` |
| Error | `#c99a90` | `crimson` |
| Amber | `#d2bd93` | `amber` |
| Sage | `#a9bfa9` | `emerald` |

### Charcoal Light secondary

| Role | Value | Token |
|---|---|---|
| Canvas | `#f2f1ed` | `background` |
| Card | `#faf9f6` | `surfaceContainer` |
| Surface | `#e8e6e0` | `surfaceContainerHigh` |
| Primary Ink | `#151514` | `onBackground` |
| Muted Ink | `#63615b` | `onSurfaceVariant` |
| Subtle Ink | `#686660` | `subtle` |
| Hairline | `rgba(21, 21, 20, 0.09)` | `borderHairline` |
| Error | `#a2544a` | `crimson` |
| Amber | `#8a6b34` | `amber` |
| Sage | `#4f7357` | `emerald` |

## Mineral Accents

Dark mode splits pigment for solid fills and signal for text or icons. Light mode uses one darkened ink per mineral. Charcoal paired with Steel keeps its original monochrome `#f2f1ec` primary CTA and `#a6b0bd` steel signal in dark mode.

| Accent | Dark Pigment | Dark Signal | Light |
|---|---|---|---|
| Steel default | `#506384` | `#93add4` | `#506384` |
| Sage | `#4e6b58` | `#86bf96` | `#4f7357` |
| Amber | `#7c6742` | `#ddb978` | `#8a6b34` |
| Clay | `#7d4c47` | `#e28d82` | `#a2544a` |

## Verified Contrast Ratios

All primary, muted, and subtle text tokens clear WCAG AA 4.5:1 on canvas, card, and surface.

| Palette and Mode | Ink vs Canvas | Ink vs Card | Ink vs Surface |
|---|---|---|---|
| Slate Dark Primary `#f2f2f5` | 16.41:1 | 15.11:1 | 13.72:1 |
| Slate Dark Muted `#a0a2b0` | 7.24:1 | 6.67:1 | 6.05:1 |
| Slate Dark Subtle `#8e91a2` | 5.87:1 | 5.41:1 | 4.91:1 |
| Slate Light Primary `#171820` | 16.07:1 | 17.21:1 | 14.44:1 |
| Slate Light Muted `#5d606c` | 5.69:1 | 6.09:1 | 5.11:1 |
| Slate Light Subtle `#656875` | 5.05:1 | 5.40:1 | 4.53:1 |
| Charcoal Dark Primary `#f4f4f2` | 18.09:1 | 16.87:1 | 16.12:1 |
| Charcoal Dark Muted `#a1a3aa` | 7.91:1 | 7.37:1 | 7.04:1 |
| Charcoal Dark Subtle `#8a8c92` | 5.93:1 | 5.53:1 | 5.28:1 |
| Charcoal Light Primary `#151514` | 16.17:1 | 17.36:1 | 14.64:1 |
| Charcoal Light Muted `#63615b` | 5.48:1 | 5.88:1 | 4.96:1 |
| Charcoal Light Subtle `#686660` | 5.08:1 | 5.45:1 | 4.60:1 |

Accent ink and fill pairs also clear WCAG AA 4.5:1 on Slate Dark cards and both light cards.

| Accent | Dark `onPrimary` / Pigment | Dark `onSecondary` / Signal | Light `onPrimary` / Accent |
|---|---|---|---|
| Steel | 5.43:1 | 8.00:1 | 5.91:1 |
| Sage | 5.27:1 | 8.65:1 | 5.21:1 |
| Amber | 4.85:1 | 9.85:1 | 4.83:1 |
| Clay | 6.27:1 | 7.30:1 | 5.24:1 |

## Shapes and Layout

Compact radii align with Material `Shapes`.

| Scale | Value | Usage |
|---|---|---|
| `extraSmall` | `2dp` | Progress ticks and micro indicators |
| `small` | `6dp` | Chips, badges, compact tags |
| `medium` | `8dp` | Inputs, search wells, inner tiles |
| `large` | `10dp` | Buttons, list groups, rows |
| `extraLarge` | `12dp` | Cards, sheets, dialogs |

- **Spacing unit:** `4dp` base grid.
- **Surfaces:** Solid matte fills separated by tonal steps or single hairline rules.
- **Reader chrome:** Hidden by default during active reading.
- **Typography:** Neutral sans for structure and monospace tabular figures for every numeric value.

## Rules

- Never use pitch black `#000000` for canvas or card backgrounds.
- Never use neon accents, gradient card fills, or glossy blur overlays.
- Keep badges strictly functional and omit decorative subtitle copy.
- Omit emojis from UI copy and labels.
