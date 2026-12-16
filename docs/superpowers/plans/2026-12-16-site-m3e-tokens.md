# The website on the design system: implementation plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** the website's CSS and `design/landing.figcraft` take Material 3 Expressive's tokens at their web size, with the same mix as the app, and a check keeps every literal value in the tokens.

**Architecture:** one block of custom properties at the top of `site/style-v4.css` holds the system tokens (colour roles, type scale, corner scale, spacing grid, motion) and each component's tokens; every rule reads `var()`. The design file mirrors the block: collections for the roles and scales, the Viewport modes for the fluid values. A Python test reads the stylesheet and fails on a literal outside a custom property's value.

**Tech stack:** plain CSS (custom properties, `clamp()`, `linear()`), Python 3 `unittest`, FigCraft (`figcraft-cli`), GitHub Actions.

**Spec:** `docs/superpowers/specs/2026-12-16-site-m3e-tokens-design.md`

## Global constraints

- Same mix as the app: M3E's steps at 1× (one CSS px is one M3E unit); hero headlines keep their fluid sizes; component sizes stay; colours keep their values.
- The stylesheet changes once live, so it becomes `site/style-v4.css`; `app-v3.js` and `screens-v2.js` don't change.
- The design file changes first, and Andrian approves it before the CSS changes.
- The site is checked at 390, 584, 1320, 1440, 2560 × 1440 and 1440 × 2560, with motion paused, by keyboard and without JavaScript.
- Python runs as `python -I`. Don't run the site's tests on a port while Andrian has the preview open.
- FigCraft: work on the file with `figcraft-cli run` (or the hub naming the document on every call), save after every batch, compare every screen before and after binding a main component (`figcraft.md`).
- Commit messages follow the repository's voice (`git log`), with no AI attribution. Design files go through Git LFS; no PNGs in Git.

## Review focus

1. **A corner that animates to full** (buttons, tabs, the index's button and links): it must be half its element's height (`calc(var(--…-height) / 2)`), not `--md-sys-shape-corner-full` (9999px), or the hover and press morphs jump at the end.
2. **`.tones` scope:** the colour roles are computed from `--a` and `--b`; they must be declared on `:root, .tones` as today, or a dock app or a tile takes the page's colour instead of its own.
3. **Fit at 390 and 584:** the tabs' labels in 84 px columns, the top bar's buttons and the index's links at their new label sizes.
4. **Without JavaScript and with motion paused:** `.is-still` still stops every transition, and the page looks whole without the script.
5. **Fluid values:** at 1440 × 900 and 2560 × 1440 each fluid value resolves to the design file's value for that Viewport mode.

---

### Task 1: The design file on the tokens

**Files:**
- Modify: `design/landing.figcraft`
- Scratch (not committed): a generator script and before/after exports in the session's scratchpad

**Interfaces:**
- Produces: the token names and values Task 3 writes into the CSS (the tables below), drawn in the design file.

- [ ] **Step 1: Read the file's structure.** `figcraft-cli convert design/landing.figcraft landing.json`; list the collections (Tone, Brand, Colour, Role, Viewport, Radius), every variable with its value per mode, the 32 text styles, and which layers bind them.
- [ ] **Step 2: Export every screen before the change**, at its four Viewport modes, to compare with later.
- [ ] **Step 3: Write the generator** (one `command.batch`, run with `figcraft-cli run --in … --out …`):
  - Rename the colour variables to the roles of the colour table; values stay.
  - A Shape collection with the corner scale (none 0, extra-small 4, small 8, medium 12, large 16, large-increased 20, extra-large 28, extra-large-increased 32, extra-extra-large 48, full); the `radius/*` variables become aliases of it, with the corner table's values.
  - A Spacing collection with the grid (2, 4, 8, 12, 16, 20, 24, 32, 40, 48, 56, 64, 72, 80, 96, 112, 128…); the `space/*` variables take the spacing table's values per Viewport mode and alias the grid where a mode's value is on it.
  - Text styles renamed to M3E's roles at 1× (Display/Headline/Title/Body/Label Large/Medium/Small, and the emphasized ones the site uses) with the type table's sizes; the hero styles (H1, H2, H3, H3 large, H3 full, Clock, Credits H1) stay apart as `Hero/*`; the TV styles stay.
  - Bind every layer whose value equals a token and isn't bound.
- [ ] **Step 4: Run it and export every screen again.**
- [ ] **Step 5: Compare before and after, screen by screen.** Every difference must be a move in the tables below; write down any other and fix it.
- [ ] **Step 6: Commit.**

```bash
git add design/landing.figcraft
git commit -m "Give the website's design file the tokens of Material 3 Expressive"
```

- [ ] **Step 7: Checkpoint.** Show Andrian the screens before and after at 1440 × 900 and 390 × 844, with the list of moves. Task 3 waits for his OK; Task 2 may go on.

### Task 2: The check

**Files:**
- Create: `site/test_style_tokens.py`
- Modify: `.github/workflows/ci.yml` (run it beside the design tools' tests), `docs/development.md` (the landing's paragraph: what the check catches and why)
- Rename: `site/style-v3.css` → `site/style-v4.css`, and its name in `site/index.html`, `site/credits.html`, `site/build.py`

**Interfaces:**
- Produces: `offends(declaration: str) -> bool` and `declarations(css: str) -> list[str]` in `site/test_style_tokens.py`.

- [ ] **Step 1: Write the tests.**

```python
class StyleTokensTest(unittest.TestCase):
    def test_literals_in_rules_offend(self):
        for d in ["padding: 10px 22px", "font-size: 1.25rem", "letter-spacing: -.04em", "max-width: 36ch",
                  "color: #c9c9cf", "background: oklab(.2 0 0)", "color: white",
                  "transition: scale .5s var(--spring)", "transition-delay: 70ms",
                  "transition: rotate var(--d) cubic-bezier(.2, 0, 0, 1)"]:
            self.assertTrue(offends(d), d)

    def test_tokens_and_plain_numbers_pass(self):
        for d in ["--button-height: 48px", "--md-sys-color-primary: oklab(.84 var(--a) var(--b))",
                  "padding: 0", "width: 100%", "gap: clamp(var(--space-8), 1vw, var(--space-16))",
                  "scale: .96", "line-height: 1", "opacity: 0", "color: currentColor", "background: transparent",
                  "border-radius: calc(var(--button-height) / 2)"]:
            self.assertFalse(offends(d), d)

    def test_comments_and_strings_are_not_read(self):
        self.assertEqual([], [d for d in declarations('/* 16px */ .a { content: "2px"; }') if offends(d)])

    def test_the_stylesheet_holds_no_values_of_its_own(self):
        css = (SITE / "style-v4.css").read_text(encoding="utf-8")
        self.assertEqual([], [d for d in declarations(css) if offends(d)])
```

- [ ] **Step 2: Rename the stylesheet** (`git mv`) and its three references.
- [ ] **Step 3: Run the tests; the first three fail on the missing functions, then pass once they exist; the last one fails, listing today's literals.**

Run: `python -I -m unittest discover -s site -v`
Expected: `test_the_stylesheet_holds_no_values_of_its_own` FAILS with a list of over a hundred declarations; the others PASS.

- [ ] **Step 4: Implement `declarations` and `offends`.** `declarations` drops comments and the insides of strings, and returns every `property: value` inside rule blocks, at-rules' blocks included. `offends` is true when the property is not a custom property (`--…`) and the value holds a length with a unit other than `%` and the viewport units (`px`, `rem`, `em`, `ch`), a time (`s`, `ms`), `cubic-bezier(` or `linear(`, a colour literal (`#…`, `rgb(`, `hsl(`, `oklab(`, `oklch(`) or a named colour (CSS's list, except `transparent` and `currentColor`); a bare `0` and unitless numbers pass. `@font-face` and `@property` blocks are skipped.
- [ ] **Step 5: Add the CI step** beside the design tools': `python3 -I -m unittest discover -s site`. Leave the last test failing until Task 3; commit with it skipped only if Task 3 isn't in the same push (`@unittest.expectedFailure`, removed in Task 3).
- [ ] **Step 6: Commit.**

```bash
git add site .github/workflows/ci.yml docs/development.md
git commit -m "Check that the website's stylesheet takes every value from its tokens"
```

### Task 3: The stylesheet on the tokens

**Files:**
- Modify: `site/style-v4.css`

**Interfaces:**
- Consumes: Task 1's tables (as drawn and approved), Task 2's test.

- [ ] **Step 1: Write the token block** at the top of `style-v4.css`, after the fonts and `@property`: the system tokens of the tables below, then each component's tokens (`--button-*`, `--index-*`, `--tab-*`, `--tile-*`, `--dock-*`, `--screen-*`, `--steps-*`, `--night-*`…). The colour roles stay on `:root, .tones`.
- [ ] **Step 2: Move every rule onto `var()`**, with the values of the tables. Remove the `max-width: 900px` body size (body large is the same size there now).
- [ ] **Step 3: Run the check.**

Run: `python -I -m unittest discover -s site -v`
Expected: all PASS (remove `expectedFailure` if Task 2 added it).

- [ ] **Step 4: Build the site** with `python -I site/build.py --out build/site` and open it; nothing is unstyled.
- [ ] **Step 5: Commit.**

```bash
git add site/style-v4.css site/test_style_tokens.py
git commit -m "Draw the website from the design tokens"
```

### Task 4: The site side by side with the design

**Files:**
- Modify: whatever the comparison shows is wrong; `design/README.md` and `docs/development.md` where they name the old stylesheet or tokens.

- [ ] **Step 1: Serve `build/site`** and look at 390, 584, 1320, 1440, 2560 × 1440 and 1440 × 2560, with motion paused, by keyboard and without JavaScript.
- [ ] **Step 2: Put each width next to the design file's screen** at the same scale; compare sizes, corners, gaps and type, and write down the differences.
- [ ] **Step 3: Fix each difference** where it belongs (CSS or design file), and rerun the check.
- [ ] **Step 4: Commit** and update the project's memory note.

```bash
git commit -am "Match the website with its design at every width"
```

---

## The tables

### Colour (values stay)

| Token | Today |
|---|---|
| `--md-sys-color-surface` | `--night` |
| `--md-sys-color-surface-container-high` | `--night-shape` |
| `--md-sys-color-primary-container` | `--dim` |
| `--md-sys-color-on-primary-container` | `--dim-text` |
| `--md-sys-color-primary-fixed` | `--dim-icon` |
| `--md-sys-color-primary` | `--solid` |
| `--md-sys-color-on-primary` | `--ink` |
| `--md-sys-color-on-surface` | `--title` |
| `--md-sys-color-secondary-container` | `--label` |
| `--md-sys-color-on-secondary-container` | `--on-label` |
| `--shape-at-rest`, `--shape-in-focus` | `--dim-shape`, `--solid-shape` |
| `--md-sys-color-inverse-surface`, `--md-sys-color-inverse-on-surface` | `--focus` #ededf0, `--on-focus` #111113 |
| `--md-sys-color-background` | #000 |
| `--bar-container`, `--bar-container-hover`, `--bar-content` | #111113, #2a2a2f, #c9c9cf |
| `--footer-link-hover` | #fff |
| `--night-line`, `--night-gone`, `--night-date` | #33190a, #8f5a2c, #5c3a1c |

### Type (M3E at 1×, in rem; Rethink Sans 500, emphasized 600)

Scale: display 3.5625/2.8125/2.25 (line 4/3.25/2.75), headline 2/1.75/1.5 (2.5/2.25/2), title 1.375/1/.875 (1.75/1.5/1.25), body 1/.875/.75 (1.5/1.25/1), label .875/.75/.6875 (1.25/1/1). Roles set in Bricolage keep the site's line height and tracking.

| Where | Today | Role |
|---|---|---|
| `body` | 1.25rem / 1.5 | body large |
| `.lead`, `.captions`, `.steps li` | fluid 1.15–1.6rem | title large |
| `.tile p`, `.languages` | fluid 1.1–1.3rem | body large |
| `.note` | .95rem | body medium |
| `.footer` | 1rem | body large |
| `.button`, `.tab`, `.index__link`, `.index__now`, top bar buttons | 1–1.15rem, 600 | title medium, emphasized |
| `.button--solid`, `.button--ink` | 1.4rem (1.25rem ≤ 560) | title large, emphasized |
| `.steps li::before` | Bricolage 800 1.6rem | headline small, Bricolage 800 |
| `.credits h2` | Bricolage 2.2rem | display small, Bricolage 800 |
| `h1`, `h2`, `h3`, `.tile--large h3`, `.tile--full h3`, `.tile--clock`, `.credits h1` | fluid | hero: stay |

### Shape (M3E at 1×)

| Where | Today | Token |
|---|---|---|
| `.button` | 64 | full: half its height |
| `.button:hover`, `:active` | 24, 14 | extra-large 28, large 16 |
| `.index__list` | 28 | extra-large 28 |
| `.index__link`; its ends; current | 14; 20; 20 | large 16; large-increased 20; large-increased 20 |
| `.tab`; ends and selected | 20; 40 | large-increased 20; full: half its height |
| `.screen` | `clamp(20px, 3.4vw, 60px)` | `clamp(large-increased, 3.4vw, extra-extra-large)` |
| `.tile`; hover (≤ 900: 44) | 60; 92 | extra-large-increased 32; extra-extra-large 48 |
| `.steps li::before` | 22 | large-increased 20 |
| `.index__now` (≤ 1319); open | 30; 20 | full: half its height; large-increased 20 |
| `.index__link` (≤ 1319) | 26 | full: half its height |
| `.dock__app` | 99 | full |

### Spacing (2 joined, 4 inside a component, 8 outside; ties to the larger; fluid ends move, slopes stay)

| Where | Today | Then |
|---|---|---|
| `.button` padding; gap | 10 22; 10 | 12 24; 12 |
| `.button--solid/ink` padding (≤ 560) | 18 40 (14 32) | 20 40 (16 32) |
| `.top-bar` padding; gap | 20; 12 | 24; 12 |
| `.brand` gap | 14 | 16 |
| `.index` inset (≤ 1319: 20; gap 10) | 20 | 24 (24; 8) |
| `.index__list` padding; gap | 4; 2 | 4; 2 |
| `.index__link` padding (≤ 1319: 12 22) | 15 | 16 (12 24) |
| `.index__now` gap; its shape's margin (≤ 1319) | 10; 10 | 12; 12 |
| `.hero` padding top; bottom; gap | 108; clamp 24–56; clamp 28–64 | 112; 24–56; 32–64 |
| `.hero__copy` gap; `.hero__actions` gap | clamp 20–36; 18 24 | 24–40; 16 24 |
| `.band` padding; `.gallery` gap | clamp 72–180; clamp 16–28 | 72–184; 16–32 |
| `.tabs` gap | 6 | 8 |
| `.tab` padding | 10 28 10 12 | 12 28 12 12 |
| `.mosaic__copy` gap | 28 | 32 |
| `.board` gap | clamp 10–16 | 8–16 |
| `.tile` gap | 10 | 12 |
| `.steps` gap; `li` gap | 14; 18 | 16; 20 |
| `.install__copy` gap | clamp 28–48 | 32–48 |
| `.footer` gap; padding-bottom ≤ 1319 | 12 24; 108 | 16 24; 112 |
| `.credits` padding top; `li` margin | 140; 6 | 144; 8 |
| `.skip-link` inset | 12 | 16 |
| `[data-reveal="rise"]` offset | 110 | 112 |

Values already on the grid stay (24, 28 inside a tile, 40, 44, 48, 56, 64, 72, 80, 96, 200…); a nudge such as the index shape's −6 stays as its component's token.

### Motion

`--md-sys-motion-easing-standard`: `cubic-bezier(.2, 0, 0, 1)` (today's `--settle`); `--md-sys-motion-spring`: today's `--spring`, both forms. Durations snap to M3's tokens, nearest, ties to the longer: .12 s → short2 100 ms, .15 → short3, .2 → short4, .25 → medium1, .3 → medium2, .35 → medium3, .4 → medium4, .5 → long2, .55 → long3, .6 → long4, .7 → extra-long1, .75 → extra-long2 800, .85 → extra-long3 900, .9 → extra-long3, .95 → extra-long4 1000, 1 s → extra-long4. Stay, as component tokens: 1.1 s and 1.3 s swings, 90 s and 150 s turns, the 28, 60 and 70 ms staggers, and `.is-still`'s .01 ms.
