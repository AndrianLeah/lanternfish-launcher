# The website on the design system

Andrian wants the website to use the design system too (2026-12-16: "vorrei che anche il sito usasse il design system"), after the launcher moved to Material 3 Expressive's tokens (`2026-12-15-m3e-design-tokens-design.md`). He chose the same mix as the app.

## Intent

The site shows the launcher, and today its own parts follow no scale: `site/style-v3.css` holds 128 raw lengths, 12 different corner radii and about 16 text sizes, each named after its use. Its colours already follow the app's (the same OKLab tones per app). The goal is the app's structure on the web: every size, corner, gap, colour and motion value has an M3E role, and one change to a token reaches every place that uses it.

## Goals

- The CSS takes M3E's structure: colour roles, the type scale with its emphasized styles, the corner scale, a spacing grid, M3's easing and durations, and component tokens for sizes.
- Everyday values move to M3E's steps at their web size: one CSS pixel is one M3E unit, so nothing is doubled as it is on the TV's 1920 grid.
- `design/landing.figcraft` uses the same tokens, and changes first: Andrian sees the site with the moved values before the CSS changes.
- A check keeps every literal value in the tokens.

## Non-goals

- New colours: every colour keeps its value; only its name changes.
- M3E's own component sizes (button heights 40/56/96, tabs, the index): approach B, declined.
- The launcher's screens drawn on the site (`site/screens-v2.js`, the night clock's SVG): they already take the launcher's measures, as the app draws them.
- The page's scripts (`app-v3.js`): they set only `--a`, `--b`, `--spin` and `--i`, which stay.
- A light theme: the site stays dark only.

## Anti-goals

- A restyle: the site keeps its layout, its fluid headlines, its springs and its one colour at a time. Only the steps of its values move.
- Text that no longer fits, at any of the widths the site is checked at.

## Approaches

- **A. The same mix as the app (chosen 2026-12-16):** text, corners and spacing move to M3E's steps; the big headlines keep growing with the screen; component sizes stay.
- **B. By the book:** A, plus M3E's own component sizes. A larger change to the look; declined.
- **C. Names only:** the tokens take M3E's names and keep today's values. Not what Andrian asked for ("usare le dimensioni m3e").

## The tokens

All in a block at the top of `site/style-v4.css` (the file changes once live, so it takes a new number): system tokens first, then each component's.

- **Colour:** M3's role names, `--md-sys-color-*`, as `AppColorScheme` maps them: `primary` (solid), `on-primary` (ink), `primary-container` (dim), `on-primary-container` (dim text), `primary-fixed` (dim icon), `surface` (night), `surface-container-high` (night shape), `on-surface` (title), `secondary-container` (label), `on-secondary-container` (on label); the shapes' two tones as `--shape-at-rest` and `--shape-in-focus`, as in the app. Neutral: `inverse-surface` (#ededf0, the focus), `inverse-on-surface` (#111113), `background` (#000). The bar's three greys (#111113, #2a2a2f, #c9c9cf) become component colours, as `ComponentColors` in the app.
- **Type:** M3E's type scale at 1×, in rem: display 57/45/36, headline 32/28/24, title 22/16/14, body 16/14/12, label 14/12/11, with M3's line heights. Roles carry the site's faces and weights: Rethink Sans 500, and 600 for the emphasized styles. The hero styles stay apart and keep their fluid sizes: `h1`, `h2`, the tiles' titles (`h3` and its large and full versions), the board's clock and the credits' title.
- **Shape:** M3E's corner scale at 1×: none 0, extra-small 4, small 8, medium 12, large 16, large-increased 20, extra-large 28, extra-large-increased 32, extra-extra-large 48, full.
- **Spacing:** M3E's grid at 1×: 2 for joined pieces (a connected group), 4 inside a component, 8 between components and around the page. The app's 4 / 8 / 16 is the same grid doubled.
- **Motion:** `--md-sys-motion-easing-standard` is today's `--settle` (M3's standard easing, `cubic-bezier(.2, 0, 0, 1)`); the spring stays as the expressive spatial spring; durations take M3's duration tokens (short 50–200, medium 250–400, long 450–600, extra-long 700–1000 ms). Longer choreography (the 1.1 and 1.3 s swings, the 90 and 150 s turns) stays, named in its component's tokens.
- **Corners that animate to full** take half their element's height, not a huge value: a radius far above it would make the morph jump at the end.
- **Components:** each component's sizes as tokens named after it (`--button-height`, `--tile-corner`…), on the scales above where they are corners, gaps or text.

## How values move

- **Text, by role:** running text → body large (20 → 16); intro lines, captions and the install steps → title large (fluid 18–26 → 22); a tile's text and the languages → body large (16); notes → body medium (15 → 14); the footer stays at 16; button, tab and index labels → title medium (16–18 → 16); the large buttons → title large (22.4 → 22); the steps' numbers → headline small (25.6 → 24); the credits' section titles → display small (35.2 → 36).
- **Corners, nearest step, ties to the larger:** buttons stay full, and their hover and press take 28 and 16 (24 and 14 today); the index's bar 28, its links 16 (14) and its ends 20; tabs 20 with full ends; a TV screen's frame `clamp(20px, 3.4vw, 48px)` (60 at most today); the install steps 20 (22). Elements whose radius reaches half their height are full.
- **Board tiles, by role, as the app's board tiles:** extra-large-increased 32 at rest and extra-extra-large 48 on hover (60 and 92 today, 44 on phones). The nearest steps (48 and 48) would lose the hover's morph.
- **Spacing:** gaps of 2–3 → 2; other gaps and paddings onto 4 inside components and 8 outside, ties to the larger; a fluid value keeps its slope and moves both ends.
- **Component sizes stay:** buttons 48 and 76 tall, tabs 64, the index's links 40 and 52, the dock's apps, the steps' circles 56, the tiles' shapes.

## The design file

`design/landing.figcraft` follows the same structure, as `lanternfish-launcher.figcraft` does: the Tone collection's variables renamed to the colour roles (its modes per app stay); a Shape collection with the corner scale and the components' corners as aliases; a Spacing collection with the grid; text styles renamed to the M3E roles, the hero styles apart; the Viewport modes (1440 × 900, 2560 × 1440, 1440 × 2560, 390 × 844) keep the fluid values per width. Its values move as the CSS's will, and every layer whose value equals a token is bound to it. The launcher's screens inside it stay as they are.

## The check

A test fails on a literal length (`px`, `rem`, `em`), colour (hex, `rgb()`, `oklab()`, a named colour other than `transparent` and `currentColor`), duration or easing anywhere in `site/style-v4.css` outside a custom property's value. Allowed: `0`, percentages, viewport units as a fluid value's slope, unitless numbers (scales, opacities, line heights), and the drawn launcher (the night clock's SVG). It runs in CI with the other design-tool tests, and its reason goes in its comment and in `docs/development.md`.

## Testing

- The site is checked at 390, 584, 1320, 1440, 2560 × 1440 and 1440 × 2560, with motion paused, by keyboard and without JavaScript, side by side with the design file (`plans/lanternfish-launcher-operations.md`).
- The check passes; it fails on a literal value added to a rule.
- Nothing is cut or overflows at any width.

## Left to the builder

- The exact name of each component token.
- The order of the token block.
