# Lanternfish Launcher — design tokens in the Material 3 Expressive structure

A short design, decided with Andrian on 2026-12-15. It sits beside the main [design spec](2026-12-12-shield-launcher-design.md), whose look it keeps.

## Intent

Andrian asked whether the launcher follows a solid, well-defined design system, and wants it "structured properly, following the M3E guidelines". An audit on 2026-12-15 found colours, type, motion and components systematic, but 110 different raw sizes in the code (208 inside the shared components), radii and gaps with no scale, a spacing token file holding a single value, and design files where about 1,350 values (launcher) and 2,300 (website) equal a token without being bound to it. The goal is one token system, organised the way Material 3 Expressive organises one, in the code and in the launcher's FigCraft file, so that every value has a role and a change to a token reaches every place that uses it.

## Goals

- The code's tokens use M3 Expressive's own structure and names: colour roles, the type scale with its emphasized styles, the shape scale, the motion scheme, and component tokens for sizes, as M3 does.
- Every literal size, radius, colour and type value lives in a token file, and a check keeps it that way.
- `design/lanternfish-launcher.figcraft` uses the same tokens, bound wherever a value matches one.
- What the screen shows stays the same, apart from the small moves below.

## Non-goals

- New colours: every colour keeps its value; only its name changes.
- A light theme: the launcher stays dark only.
- The website's own CSS tokens. The site only follows the launcher where it draws the launcher's screens (`site/screens-v1.js`, and their drawings in `design/landing.figcraft`).
- New components, or any change to what the app does.

## Anti-goals (a failure even if it works)

- A change anyone notices on the TV beyond the few pixels below: the huge names, the digits and the motion must feel the same.
- Text that no longer fits, in any of the 13 languages.
- M3 defaults leaking in at phone size (half as large as they should be on this launcher).

## Constraints

- **Units:** the launcher draws on a 1920-wide grid (`LauncherTheme`: 1 dp = 1/1920 of the width), where one standard TV dp is 2 units. Every M3E value below is doubled: corner `large`, 16 dp in M3, is 32 here.
- **Libraries:** Compose Material 3 1.5.0, already a dependency of `:core:designsystem`, has every M3E container (`ColorScheme`, `Typography` with the emphasized styles, `Shapes` with `largeIncreased`, `extraLargeIncreased`, `extraExtraLarge`, `MotionScheme`, `MaterialExpressiveTheme`). tv-material 1.1.0 stays for its TV components.
- **Values of M3E** (read from the library on 2026-12-15): corners none 0, extra small 4, small 8, medium 12, large 16, large increased 20, extra large 28, extra large increased 32, extra extra large 48, full; type sizes 57, 45, 36 (display), 32, 28, 24 (headline), 22, 16, 14 (title), 16, 14, 12 (body), 14, 12, 11 (label); expressive springs: spatial fast 0.6/800, default 0.8/380, slow 0.8/200; effects fast 1/3800, default 1/1600, slow 1/800.
- The project's rules hold: mockups before code, the code is the truth for what the app does, no gradients, OLED, names never touch icons.

## Approaches

1. **Keep every value, rename by role.** No change on screen, but many roles would hold values off M3E's scales, and 110 sizes would stay 110.
2. **Snap everything to M3E's scales.** The most regular, but the huge names and digits, which M3E has no size for, would shrink, and that is the launcher's character.
3. **The mix (chosen by Andrian, 2026-12-15).** M3E's structure everywhere. The everyday values (corners, interface text, gaps and padding) move to the nearest step of M3E's scales: text and spacing by 1 to 4 units, the large tiles' corners by up to 12. A comparison of all 82 designed screens, today against these values (2026-12-15), found 78 changed, typically 0.6% of their pixels and at most 3.7% (the settings). The huge names and digits, and the two springs M3E has no match for, stay as the launcher's own named roles.

## The design

### Three tiers, as in M3

- **System tokens:** colour roles, type scale, shape scale, motion scheme, and layout (screen margins and the spacing grid).
- **Component tokens:** each component's own sizes and its use of system tokens, in an object named for it (`BlockCardTokens`, `BoardTileTokens`, `SettingRowTokens` …), in the same file as the component or beside it. Component dimensions (a card's height, a tile's width) keep their values: only their gaps, padding and corners follow the scales.
- **Launcher roles:** what M3E has no token for, named and kept: hero type, the two springs, the background's fade.

In code the system tokens are Material 3's own types, given through `MaterialExpressiveTheme` inside `LauncherTheme`; tv-material's theme takes the same values. Components read `MaterialTheme.colorScheme`, `.typography`, `.shapes` and `.motionScheme`, plus `LauncherTheme`'s own roles.

### Colour

Values stay; names move to M3 roles. The launcher's neutral scheme:

| Today | M3 role |
|---|---|
| `Background` #000000 | `background`, `surface` |
| `SurfaceContainerHigh` #141416 | `surfaceContainerLow` |
| `Tile` #1A1A1E | `surfaceContainer` |
| `SurfaceShape` #26262A | `surfaceContainerHigh` |
| `TileShape` #2E2E34 | `surfaceContainerHighest` |
| `ContentPrimary` #EDEDF0 | `onSurface` |
| `ContentSecondary` #8E8E96 | `onSurfaceVariant` |
| `FocusSurface` #EDEDF0 | `inverseSurface` |
| `FocusOnSurface` #111113 | `inverseOnSurface` |
| `ContentIcon` #B4B4BC, `ContentToolbar` #A8A8B0, `FocusShape` #D2D2D8 | component tokens (tile icon, toolbar icon, shape on the focused white) |

Each app's colours become a `ColorScheme` made from its `Hue`, as M3's dynamic colour makes one from a seed, and the parts that draw an app read it from a nested theme:

| Today (`AppTones`) | M3 role |
|---|---|
| `solid` | `primary` |
| `ink` | `onPrimary` |
| `dim` | `primaryContainer` |
| `dimText` | `onPrimaryContainer` |
| `dimIcon` | `primaryFixed` |
| `night` | `surface` |
| `nightShape` | `surfaceContainerHigh` |
| `title` | `onSurface` |
| `label` | `secondaryContainer` |
| `onLabel` | `onSecondaryContainer` |
| `dimShape`, `solidShape` | component tokens: the shape on a tile at rest and in focus, from the app's own tones |

Grey and the launcher's own colour (`AppTones.Grey`, `AppTones.Own`) become two such schemes. The roles an app's scheme does not set (secondary, tertiary, error, outline …) take the neutral scheme's values (builder's call).

### Type

Two typefaces, as M3's brand and plain: Bricolage Grotesque and Rethink Sans. Weights, line heights and tracking stay the launcher's (M3 lets a theme set them). Sizes, doubled:

| Today | Size now → then | M3E role |
|---|---|---|
| `SettingsTitle` | 88 → 90 | `displayMediumEmphasized` |
| `StageClock` | 64 | `headlineLargeEmphasized` |
| `SectionTitle` | 44 | `titleLargeEmphasized` |
| `SaverDate` | 36 → 32 | `titleMedium` |
| `HomeDate` | 30 → 32 | `titleMedium` |
| `Row` | 30 → 32 | `bodyLarge` |
| `Date` | 26 → 28 | `bodyMedium` |
| `Menu` | 26 → 28 | `labelLarge` |
| `Chip` | 26 → 28 | `labelLargeEmphasized` |
| `Secondary` | 24 | `bodySmall` |
| `Toolbar` | 23 → 24 | `labelMediumEmphasized` |
| `Tile` | 22 | `labelSmall` |

**Hero type, the launcher's own, unchanged:** `StageName` 212, `Clock` 124, `BlockName` 104, `TileName` 96 (62 when wide), `Digits` 220 and the sizes the screensavers give them, `NightDigits` 250. They sit above M3E's largest size (114 here) on purpose.

### Shape

M3E's scale, doubled: none 0, extraSmall 8, small 16, medium 24, large 32, largeIncreased 40, extraLarge 56, extraLargeIncreased 64, extraExtraLarge 96, full. Today's corners move to the nearest step, ties to the larger: 8, 16, 24, 32 and 40 already match; 14 → 16, 20 → 24, 26 → 24, 34 → 32, 44 → 40; on the large tiles and frames 60 → 64, 72 → 64, 84 → 96, 100 → 96. A corner that is half its shape's height is `full` and stays round: the toolbar buttons, the dock, the blocks at rest, and the focused menu items, sidebar items, choice rows and setting rows (35, 37, 46, 52). Corners under 8 stay (hairlines and small marks). The Material shapes of the apps (`IconShapes`, `ShapeTable`) are not corners and do not change.

### Spacing and layout

M3 has no spacing tokens: components and layouts sit on an 8 dp grid, and parts inside components on a 4 dp grid. Doubled: gaps between components and screen margins on a 16-unit grid; padding and gaps inside a component on an 8-unit grid. Today's values move to the nearest step (14 → 16, 18 → 16, 26 → 24, 34 → 32, 10 → 8, 5 and 6 → 8, 22 → 24 …); ties go to the larger. Values of 4 and below stay where they nudge a drawing by a hair. Joined rows and the toolbar's pair of buttons are M3E's connected groups, with a 2 dp gap: 4 here (today 5 and 6). "Between components" means the gaps a screen puts between the components it lays out (in the feature modules); "inside a component" means the padding and gaps within a composable of `:core:designsystem` (builder's call). Screen margins are layout tokens: Android TV's safe area, 48 × 27 dp, is 96 × 54 here (All apps already uses 96).

### Motion

| Today | M3E |
|---|---|
| `LauncherMotion.spring()` 0.8 / 380 | `motionScheme.defaultSpatialSpec()`, the same spring |
| colour cross-fades, 250 ms | `defaultEffectsSpec()` |
| `swell()` 0.62 / 210 | launcher role: kept |
| `settle()` 1 / 380 | launcher role: kept (a morph that must never overshoot) |
| the background's 600 ms fade (GL, outside Compose) | launcher role: kept |
| the start screen's and the home's entrance | unchanged: choreography, not tokens |

### The check

A unit test reads the sources of `:core:designsystem` and every feature, and fails on a literal size (`dp`, `sp`), colour (`Color(0x…)`, `Color.White`, `Color.Black`) or spring outside the token files, with a short allow-list (drawing coordinates inside a `Canvas`, `0.dp`, the hairline nudges). It is what keeps the system solid after this change; the reason goes in its comment and in `docs/development.md`.

### The design file

`design/lanternfish-launcher.figcraft` follows the same structure: its colour collections renamed to the M3 roles (the Tones collection keeps a mode per app); text styles renamed to the M3E roles, with the hero styles apart; a Shape collection with the corner scale; a Spacing collection with the two grids and the margins; motion as notes. Its values move as the code's do, and every layer whose value equals a token is bound to it (FigCraft's `design.fix` binds most of them). This comes first: Andrian sees the screens with the moved values before any code changes. `design/landing.figcraft` binds its own unbound values to its own tokens, and its drawings of the launcher follow the moved values, as `site/screens-v1.js` does.

## Testing

- Every existing test passes, the fit tests among them (`NameRoomTest`, `ClockRoomTest`, the languages that fit).
- Lint stays at no issues; the new check passes.
- Side by side, at the same scale, the emulator's screens against the FigCraft screens, sizes included; every difference written down.

## Left to the builder

Where each component's token object lives, the exact allow-list of the check, how tv-material's theme is fed from Material 3's, and the order of the files, within the design above.
