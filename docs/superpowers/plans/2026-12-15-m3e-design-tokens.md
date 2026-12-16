# Design tokens in the M3 Expressive structure — implementation plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** One token system in Material 3 Expressive's structure, in the launcher's FigCraft file and its code, with everyday values on M3E's scales and a check that keeps literals in token files.

**Architecture:** The design files change first (mockups before code), then Andrian approves. In code, `:core:designsystem` gains Material 3's own containers (`ColorScheme`, `Typography`, `Shapes`, `MotionScheme`) given through `MaterialExpressiveTheme` in `LauncherTheme`, plus launcher roles (hero type, two springs, layout, component colours); every component and screen moves its literal values into a `*Tokens.kt` file beside it. Each app's colours become an `AppColorScheme` read through a nested `AppTheme`.

**Tech Stack:** Kotlin 2.5.0, Compose Material 3 1.5.0 (`@OptIn(ExperimentalMaterial3ExpressiveApi::class)`), tv-material 1.1.0, Robolectric 4.18.1, JUnit 4; FigCraft CLI (`C:\Program Files\FigCraft\figcraft-cli.exe`), Python 3 (`python -I`), Pillow.

**Spec:** [`docs/superpowers/specs/2026-12-15-m3e-design-tokens-design.md`](../specs/2026-12-15-m3e-design-tokens-design.md). Comparison of the target look: https://claude.ai/artifact/BVnybMYpP1NYHkT4VzKyuU

## Global Constraints

- Units: the launcher's 1920-wide grid; every M3E value is doubled (M3 corner `large` 16 dp = 32 here).
- Corner scale: none 0, extraSmall 8, small 16, medium 24, large 32, largeIncreased 40, extraLarge 56, extraLargeIncreased 64, extraExtraLarge 96, full. Moves: 14 → 16, 20 → 24, 26 → 24, 34 → 32, 44 → 40, 60 → 64, 72 → 64, 84 → 96, 100 → 96. A corner equal to half its shape's height is full and stays round (toolbar buttons, dock, blocks at rest, focused menu items 35, choice rows 37, sidebar items 46, setting rows 52). Corners under 8 stay.
- Interface text (old → size → role): `SettingsTitle` 88 → 90 `displayMediumEmphasized`; `StageClock` 64 `headlineLargeEmphasized`; `SectionTitle` 44 `titleLargeEmphasized`; `SaverDate` 36 → 32 and `HomeDate` 30 → 32 `titleMedium`; `Row` 30 → 32 `bodyLarge`; `Date` 26 → 28 `bodyMedium`; `Menu` 26 → 28 `labelLarge`; `Chip` 26 → 28 `labelLargeEmphasized`; `Secondary` 24 `bodySmall`; `Toolbar` 23 → 24 `labelMediumEmphasized`; `Tile` 22 `labelSmall`. Weights, line heights, tracking and fonts stay.
- Hero type, unchanged: StageName 212, Clock 124, BlockName 104, TileName 96, TileNameWide 62, Digits 220, NightDigits 250, `DIGIT_HEIGHT` 0.67.
- Colours keep their values. Neutral roles: background and surface #000000, surfaceContainerLow #141416, surfaceContainer #1A1A1E, surfaceContainerHigh #26262A, surfaceContainerHighest #2E2E34, onSurface and onBackground #EDEDF0, onSurfaceVariant #8E8E96, inverseSurface #EDEDF0, inverseOnSurface #111113; component colours TileIcon #B4B4BC, ToolbarIcon #A8A8B0, FocusShape #D2D2D8.
- App roles from `Hue.color(lightness, strong)`: primary (0.84) = `solid`, onPrimary (0.2, 0.5) = `ink`, primaryContainer (0.25, 0.42) = `dim`, onPrimaryContainer (0.93, 0.3) = `dimText`, primaryFixed (0.88, 0.7) = `dimIcon`, surface (0.17, 0.38) = `night`, surfaceContainerHigh (0.235, 0.5) = `nightShape`, onSurface (0.95, 0.2) = `title`, secondaryContainer (0.34, 0.6) = `label`, onSecondaryContainer (0.93, 0.35) = `onLabel`; component tones shapeAtRest (0.42, 0.7) = `dimShape`, shapeInFocus (0.73, 1.12) = `solidShape`. Every other role is the neutral scheme's.
- Motion: `LauncherMotion.spring()` → `motionScheme.defaultSpatialSpec()`; colour fades (`COLOR_FADE_MS`, 250 ms) → `defaultEffectsSpec()`; `settle()`, `swell()`, `BACKGROUND_FADE_MS` and the entrance and start-screen choreography stay.
- Spacing: gaps between components a screen lays out on a 16-unit grid; padding and gaps inside a component on an 8-unit grid; ties go to the larger step; 4 and below stay; connected groups (joined setting rows, the toolbar's pair) 4; margins 96 × 54. Component dimensions keep their values.
- No change to what the app does. OLED rules, no gradients, names never touch icons. Lint reports no issues; every test passes.
- Commits in the repository's voice, no AI attribution. Nothing is pushed without Andrian's OK.

## Review Focus

- A neutral grey or white drawn inside an app's `AppTheme` turns into the app's tone (surface, surfaceContainerHigh and onSurface are overridden there). Neutral colours always come from `LauncherTheme.neutral`; tests in Task 3 and Task 5.
- A pill becomes a rounded rectangle when its corner is written as a number instead of half its height. Token tests in Tasks 4 and 5.
- Material 3's phone-sized defaults leak in (a component reads the library's default shapes or type). Test in Task 3 that `LauncherTheme` provides the launcher's.
- Larger interface text no longer fits in a long language. The fit tests (`LanguagesFitTest`, `HomeLanguagesFitTest`, `NameRoomTest`) run in Task 6 and Task 8.
- FigCraft binds a value to a token of the wrong kind (a font size of 32 to the corner token 32). Task 1 binds by property kind and checks the audit.

---

### Task 1: The launcher's design file in the M3E structure

**Files:**
- Modify: `design/lanternfish-launcher.figcraft` (Git LFS)
- Scratch (not committed): a generator in `C:\Users\Andrian\AppData\Local\Temp\claude\s\522635914590\scratchpad\m3e\`; its `gen_scripts.py` already applies the snaps of the comparison and can be extended.

**Interfaces:**
- Produces, in the file: collection **Color** (variables `background`, `surface`, `surfaceContainerLow`, `surfaceContainer`, `surfaceContainerHigh`, `surfaceContainerHighest`, `onSurface`, `onSurfaceVariant`, `inverseSurface`, `inverseOnSurface`, `scrim`, `component/tileIcon`, `component/toolbarIcon`, `component/focusShape`); **App scheme** (today's Tones, one mode per app, variables renamed to the app roles above plus `component/shapeAtRest`, `component/shapeInFocus`); **Shape** (`corner/none` … `corner/extraExtraLarge`, `corner/full` = 999, and today's `radius/*` as component tokens aliasing the scale or holding a pill's half height); **Spacing** (`layout/marginHorizontal` 96, `layout/marginVertical` 54, `connected` 4, today's `space/*` with their snapped values). Text styles renamed `M3E/<Role>` (e.g. `M3E/Body large`) and `Hero/<Name>`. **State** and **Role** stay, re-pointed to the renamed variables.

- [ ] **Step 1:** Write the generator so it emits one CLI script: variable creations and renames, aliases from the old per-use radius tokens to the scale, style renames (`style.update {style, name}`) and the eight size changes (`style.update` with every property, as in the comparison), then the layer snaps of `gen_scripts.py`.
- [ ] **Step 2:** Add the bindings by kind only: `cornerRadius` → Shape variables, layout `gap`/`padding` → Spacing variables, fills and strokes → Color or App scheme variables, where the value equals the variable's in the layer's mode. No font size or position is bound to a number variable.
- [ ] **Step 3:** Run it in place: `figcraft-cli run m3e_final.json --in design/lanternfish-launcher.figcraft --out design/lanternfish-launcher.figcraft`. Expected: every step `"ok": true`.
- [ ] **Step 4:** Check: `design.audit {scope: "document"}` reports no `token.hardcoded-color`, and `token.hardcoded-number` only for positions and font sizes; no layer has a font size bound to a Shape or Spacing variable (`node.find` over text layers, `boundVariables`). Export the 82 screens at 0.5 and compare with the comparison's M3E pictures: under 0.1 % of pixels differ per screen.
- [ ] **Step 5:** Commit: "Give the launcher's design file the token structure of Material 3 Expressive".

### Task 2: The website's file and drawings follow

**Files:**
- Modify: `design/landing.figcraft`
- Create: `site/screens-v2.js` (from `screens-v1.js`, which is removed; live files get a new number)
- Modify: `site/index.html` (script src), `docs/development.md` (file name)

- [ ] **Step 1:** In `landing.figcraft`, apply the corner and text moves to the `TV/*` components only, and bind the file's own unbound values to its own tokens by kind (as Task 1 Step 2). Save in place; `design.audit` shows no `token.hardcoded-color`.
- [ ] **Step 2:** In `screens-v2.js`: stage date 26 → 28 (line 193), chip texts 26 → 28 (lines 199, 295, 431), Blocks date 30 → 32 (line 286), block corner open 60 → 64 (line 385; rest 75 is the pill), board corners `mix(60, small ? 100 : 84)` → `mix(64, 96)` (line 483), screensaver dates 36 → 32 (lines 591, 679), and every `NAME_SIZE.wide` entry capped at 62, the app's size for wide names (line 86).
- [ ] **Step 3:** Build and look: `python -I site/build.py`, serve `build/site` with the launch configuration, check the homes and screensavers at 1440 and 390 wide in the Browser pane.
- [ ] **Step 4:** Commit: "Draw the website's screens and design file with the launcher's M3E values".

**Gate:** show Andrian an overview of both files (one PNG per page). Continue to Task 3 only with his OK.

### Task 3: Theme tokens in code

**Files:**
- Create: `core/designsystem/src/main/kotlin/io/github/andrianleah/lanternfish/designsystem/ColorSchemes.kt`, `Typography.kt`, `Shapes.kt`, `Layout.kt`
- Modify: `…/designsystem/Motion.kt`, `…/designsystem/LauncherTheme.kt`, `…/designsystem/AppTones.kt` → renamed `AppColorScheme.kt`, every file that names `AppTones` or `LocalTones`
- Create: `build-logic/convention/src/test/kotlin/TokenCheckTest.kt`
- Test: `core/designsystem/src/test/kotlin/io/github/andrianleah/lanternfish/designsystem/ThemeTokensTest.kt`

**Interfaces:**
- Produces:
  - `val NeutralColorScheme: ColorScheme`; `object ComponentColors { val TileIcon; val ToolbarIcon; val FocusShape }`.
  - `@Immutable class AppColorScheme(val hue: Hue) { val colors: ColorScheme; val shapeAtRest: Color; val shapeInFocus: Color; companion { val Grey; val Own } }`, with today's field names (`solid`, `ink` …) kept as `@Deprecated` getters onto `colors` until Task 7. `val LocalAppColorScheme = compositionLocalOf<AppColorScheme?> { null }` (replaces `LocalTones`). `@Composable fun AppTheme(scheme: AppColorScheme, content: @Composable () -> Unit)`: provides `LocalAppColorScheme` and Material 3 `MaterialTheme(colorScheme = scheme.colors)`.
  - `object LauncherTheme { val neutral: ColorScheme @Composable get() }`: always the neutral scheme, also inside `AppTheme`.
  - `val LauncherTypography: Typography` (the 11 roles above with the launcher's styles; the other 19 roles at M3E's doubled sizes in Rethink Sans, 500, emphasized 600); `object HeroType { val StageName; val Clock; val BlockName; val TileName; val TileNameWide; val Digits; val NightDigits; const val DIGIT_HEIGHT = 0.67f }`; `fun TextStyle.overBackground()` moves here.
  - `val LauncherShapes: Shapes`; `object CornerTokens { val None; val ExtraSmall; val Small; val Medium; val Large; val LargeIncreased; val ExtraLarge; val ExtraLargeIncreased; val ExtraExtraLarge }` as `Dp`.
  - `val LauncherMotionScheme: MotionScheme = MotionScheme.expressive()`; `LauncherMotion.settle()`, `swell()`, `BACKGROUND_FADE_MS` unchanged.
  - `object LayoutTokens { val MarginHorizontal = 96.dp; val MarginVertical = 54.dp; val ConnectedGap = 4.dp }`.
  - `LauncherTheme { }` wraps the content in `MaterialExpressiveTheme(NeutralColorScheme, LauncherMotionScheme, LauncherShapes, LauncherTypography)` inside today's density provider; tv-material's theme keeps taking its colours from `NeutralColorScheme`.
  - `TokenCheckTest` with `PENDING: Set<String>` of file names not yet migrated.

- [ ] **Step 1: Write the failing tests** in `ThemeTokensTest`:
  - `cornerScaleIsM3eDoubled`: `CornerTokens` equal 0, 8, 16, 24, 32, 40, 56, 64, 96 dp; `LauncherShapes.large == RoundedCornerShape(32.dp)`, `LauncherShapes.extraExtraLarge == RoundedCornerShape(96.dp)`.
  - `typographyTakesTheM3eSizes`: `displayMediumEmphasized` 90 sp, `headlineLargeEmphasized` 64, `titleLargeEmphasized` 44, `titleMedium` 32, `bodyLarge` 32, `bodyMedium` 28, `labelLarge` 28, `labelLargeEmphasized` 28, `bodySmall` 24, `labelMediumEmphasized` 24, `labelSmall` 22.
  - `heroTypeKeepsItsSizes`: 212, 124, 104, 96, 62, 220, 250.
  - `motionIsExpressive`: `LauncherMotionScheme.defaultSpatialSpec<Float>()` is a `SpringSpec` with damping 0.8, stiffness 380.
  - `neutralSchemeKeepsTheLauncherColours`: each neutral role equals its hex above.
  - `appSchemeSetsOnlyItsRoles`: for `AppColorScheme(Hue(0.1f, -0.05f))`, each app role equals `hue.color(l, s)` above, and every other role of `colors` equals `NeutralColorScheme`'s.
  - `themeProvidesTheLaunchersTokens` (Compose test): inside `LauncherTheme`, `MaterialTheme.shapes`, `.typography`, `.motionScheme` are the launcher's; inside `AppTheme(scheme)` in it, `MaterialTheme.colorScheme.primary == scheme.colors.primary` and `LauncherTheme.neutral.onSurface == NeutralColorScheme.onSurface`.
- [ ] **Step 2:** Write `TokenCheckTest`: it scans `core/designsystem/src/main/kotlin` and `feature/*/src/main/kotlin` for `(?<![\w.])\d+(\.\d+)?f?\.(dp|sp)\b` (except `0.dp`), `Color\(0x`, `Color\.(White|Black)`, and `spring(`/`tween(` with a numeric argument; it allows files named `*Tokens.kt`, the theme files (`ColorSchemes.kt`, `Typography.kt`, `Shapes.kt`, `Motion.kt`, `Layout.kt`, `LauncherTheme.kt`) and two drawings (`StylePreviews.kt`, the settings' miniatures of a 1920 screen; `ShapeMesh.kt`, geometry); it fails on an offending file not in `PENDING` and on a `PENDING` file that no longer offends. Fill `PENDING` with today's offenders.
- [ ] **Step 3:** Run `.\gradlew :core:designsystem:testDebugUnitTest --tests "*ThemeTokensTest*"`. Expected: FAIL, the tokens don't exist.
- [ ] **Step 4:** Implement the interfaces above; rename `AppTones` → `AppColorScheme` and `LocalTones` → `LocalAppColorScheme` across the code and tests.
- [ ] **Step 5:** Run `.\gradlew test :app:assembleDebug`. Expected: PASS, lint no issues.
- [ ] **Step 6:** Commit: "Give the design system Material 3 Expressive's colour roles, type scale, shapes and motion".

### Task 4: The home's components on the tokens

**Files:**
- Modify: `…/designsystem/components/BlockCard.kt`, `BoardTile.kt`, `DockItem.kt`, `StageArt.kt`, `Clock.kt`, `Toolbar.kt`, `AppIcon.kt`, `IconArt.kt`, `AppShape.kt`, `StartScreen.kt`, `FlatSurface.kt`, `Fading.kt`, `FittingText.kt`
- Create: a `<Component>Tokens.kt` beside each component that has literals
- Test: `core/designsystem/src/test/kotlin/…/designsystem/components/ComponentTokensTest.kt`

**Interfaces:**
- Consumes: Task 3's tokens.
- Produces: components that take `scheme: AppColorScheme` where they took `tones`, draw inside `AppTheme(scheme)` and read app roles from `MaterialTheme.colorScheme`, neutral ones from `LauncherTheme.neutral`; token objects `BlockCardTokens`, `BoardTileTokens`, `DockItemTokens`, `ToolbarTokens`, `ClockTokens`, `StartScreenTokens` (and others as needed).

- [ ] **Step 1: Write the failing test** `homePillsStayRound` and `homeCornersAreOnTheScale`: `ToolbarTokens.FocusCorner == ToolbarTokens.Height / 2`, `BlockCardTokens.RestCorner == BlockCardTokens.RestWidth / 2`, `BlockCardTokens.OpenCorner == CornerTokens.ExtraLargeIncreased`, `BoardTileTokens.RestCorner == CornerTokens.ExtraLargeIncreased`, `BoardTileTokens.FocusCorner == CornerTokens.ExtraExtraLarge`, `BoardTileTokens.SmallFocusCorner == CornerTokens.ExtraExtraLarge`, `ToolbarTokens.PairGap == LayoutTokens.ConnectedGap`. Remove this task's files from `PENDING`.
- [ ] **Step 2:** Run `.\gradlew :core:designsystem:testDebugUnitTest --tests "*ComponentTokensTest*"`, then `.\gradlew test` (it runs the build-logic checks, `TokenCheckTest` among them). Expected: FAIL in both.
- [ ] **Step 3:** Move every literal of these files into their token objects, on the scales of the Global Constraints; `LauncherColors.*` → `LauncherTheme.neutral` roles or `ComponentColors`; `LauncherType.*` → `MaterialTheme.typography` roles or `HeroType`; `LauncherMotion.spring()` → `MaterialTheme.motionScheme.defaultSpatialSpec()`; `tween(COLOR_FADE_MS)` → `defaultEffectsSpec()`; `Color.Black` shadows and scrims → `LauncherTheme.neutral.scrim`. Where a value and the design file of Task 1 differ, the design file wins.
- [ ] **Step 4:** Run `.\gradlew test :app:assembleDebug`. Expected: PASS, lint no issues.
- [ ] **Step 5:** Commit: "Draw the home's pieces from the design tokens".

### Task 5: Menus, sheets and settings components on the tokens

**Files:**
- Modify: `…/components/AppMenu.kt`, `PickerSheet.kt`, `SheetButton.kt`, `SettingRow.kt`, `LauncherSwitch.kt`, `NavItem.kt`, `PreviewOption.kt`, `PhotoOption.kt`, `IconPreview.kt`, `InfoBox.kt`, `GridTile.kt`, `StylePreviews.kt` (colours and type only)
- Create: their `*Tokens.kt`
- Test: `ComponentTokensTest.kt` (Task 4's file), `ComponentsTest.kt`

**Interfaces:**
- Produces: `MenuItemTokens`, `PickerSheetTokens`, `ChoiceRowTokens`, `SettingRowTokens`, `NavItemTokens`, `PreviewOptionTokens`, `PhotoOptionTokens`, `GridTileTokens`, `SwitchTokens`.

- [ ] **Step 1: Write the failing tests:** `menuPillsStayRound`: `MenuItemTokens.FocusCorner == MenuItemTokens.Height / 2`, the same for `ChoiceRowTokens`, `NavItemTokens`, `SettingRowTokens`; `menuCornersAreOnTheScale`: `MenuItemTokens.RestCorner == CornerTokens.Medium`, `ChoiceRowTokens.RestCorner == CornerTokens.Medium`, `SettingRowTokens.OuterCorner == CornerTokens.LargeIncreased`, `SettingRowTokens.InnerCorner == CornerTokens.Small`, `SettingRowTokens.GroupGap == LayoutTokens.ConnectedGap`, `PreviewOptionTokens.RestCorner == CornerTokens.Medium`, `PreviewOptionTokens.FocusCorner == CornerTokens.Large`, `PickerSheetTokens.Corner == CornerTokens.Large`. In `ComponentsTest`, `settingRowLabelStaysNeutral`: a `SettingRow` inside `AppTheme(AppColorScheme.Own)` draws its label in `NeutralColorScheme.onSurface` (read the text's colour from its `TextLayoutResult`). Remove the files from `PENDING`.
- [ ] **Step 2:** Run the two test classes and the token check. Expected: FAIL.
- [ ] **Step 3:** Migrate as in Task 4 Step 3.
- [ ] **Step 4:** Run `.\gradlew test :app:assembleDebug`. Expected: PASS.
- [ ] **Step 5:** Commit: "Draw the menus, sheets and settings from the design tokens".

### Task 6: The screens on the tokens

**Files:**
- Modify: the main sources of `feature/home`, `feature/apps`, `feature/settings`, `feature/screensaver`, `feature/background` that hold literals or old token names (`TokenCheckTest`'s remaining `PENDING`), and `app/src/main` where it names `LauncherColors`
- Create: `<Screen>Tokens.kt` beside each (e.g. `StageHomeTokens.kt`, `BoardHomeTokens.kt`, `AppGridTokens.kt`, `SettingsScreenTokens.kt`, `AlbumSaverTokens.kt`)

- [ ] **Step 1:** Empty `PENDING` of the feature files. Run the token check. Expected: FAIL, listing them.
- [ ] **Step 2:** Migrate: screen margins → `LayoutTokens`; gaps between components on the 16-unit grid (`Dimens.Gap` 14 → 16); album tiles and portraits 72 → `CornerTokens.ExtraLargeIncreased`; the parts that draw an app inside `AppTheme`; settings sections inside `AppTheme(section scheme)`.
- [ ] **Step 3:** Run `.\gradlew test :app:assembleDebug`. Expected: PASS, including `LanguagesFitTest`, `HomeLanguagesFitTest`, `NameRoomTest`, `ClockRoomTest`.
- [ ] **Step 4:** Commit: "Lay the screens out with the design tokens".

### Task 7: Old names out, the check for good

**Files:**
- Delete: `…/designsystem/LauncherColors.kt`, `LauncherType.kt`, `Dimens.kt`; the deprecated getters of `AppColorScheme`; `LauncherMotion.spring()` and `COLOR_FADE_MS`; `core/domain/…/color/ColorTokens.kt` if nothing else uses it
- Modify: `TokenCheckTest.kt` (no `PENDING`), `docs/development.md` (a paragraph: where tokens live and what the check enforces), `docs/superpowers/specs/2026-12-12-shield-launcher-design.md` ("Design system → code" with the new names)

- [ ] **Step 1:** Remove `PENDING` from the check; delete the old APIs.
- [ ] **Step 2:** Run `.\gradlew test :app:assembleDebug` and `python -I -m unittest discover -s design/tools`. Expected: PASS, lint no issues, no deprecation warnings from the design system.
- [ ] **Step 3:** Commit: "Keep every literal value in the design tokens, and check it".

### Task 8: Side by side with the design file

- [ ] **Step 1:** On the emulator `ShieldLauncherTV` (`-read-only`, stand-in apps as in `plans/lanternfish-launcher-operations.md`), take screenshots of Stage, Blocks, Board, All apps, Settings › Home and › Screensaver, a sheet, the three screensavers and the night clock.
- [ ] **Step 2:** Put each next to the same frame of `design/lanternfish-launcher.figcraft`, at the same scale; write down every difference of size, corner, gap or colour. Fix the code where it differs, or say why the file is wrong.
- [ ] **Step 3:** Run the full checks once more; update the project's memory note; ask Andrian whether to push and open the PR.
