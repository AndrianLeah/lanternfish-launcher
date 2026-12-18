# Marea and Confluenza Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** The Marea mark everywhere the launcher shows itself, and the Confluenza start: beams on screen from the first frame, the home open at max(850 ms, home drawn) + 650 ms, smooth at 4K.

**Architecture:** `build_drawables.py` turns `design/marea` into every Android drawable. A pure `StartTimeline` in `:core:designsystem` maps one frame clock to the picture's motion time and the reveal; a `Confluenza` renderer draws the picture on the native canvas from geometry made once; `HomeRoute` owns the clock (`StartClock`) and hands it to `StartScreen` and `Entrance`. The website ports the same picture into its install band.

**Tech Stack:** Kotlin 2.5, Compose (BOM 2026.12.00), Hilt, Robolectric (sdk 30), JUnit 4, Gradle 9.9.4 with JDK 21; Python 3 (`-I`) for the drawables and the site; FigCraft and VectorCraft through MCP.

**Spec:** `docs/superpowers/specs/2026-12-18-marea-confluenza-design.md`

## Global Constraints

- minSdk 30. One activity. No splash hold, no `setKeepOnScreenCondition`.
- A feature depends only on core modules. `TokenCheckTest` stays green: colours, sizes and the picture's coordinates live in `StartScreenTokens.kt`; plain counts are named constants.
- Nothing allocated per frame on the start's draw path after its first frame.
- Existing tests keep passing; the start's tests change where the start changed (`HomeEntryTest`).
- Design files change before the code they describe (`lanternfish-launcher.figcraft` before Tasks 3–5, `landing.figcraft` before Task 7). `.figcraft` and `.vectorcraft` go through Git LFS. Open the FigCraft files with Bricolage Grotesque loaded.
- Gradle from Git Bash with `export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-21.0.13.10002-hotspot"`. Full check: `./gradlew test :app:assembleDebug lintDebug`, `python -I -m unittest discover -s design/tools`, `python -I -m unittest discover -s site`.
- Emulator: only AVD `ShieldLauncherTV`, `-s emulator-5570` on every adb command. The Shield only with Andrian's OK in chat.
- Commit after each task in the repository's style, no attribution. Never push.

## Review Focus

1. **Ready early:** the formation never cuts short; the reveal starts at 850 ms. `StartTimelineTest.readyEarlyWaitsForTheFormation`.
2. **Ready late or never:** the fish keeps swimming with no jump at 850 ms; nothing opens. `StartTimelineTest.motionIsContinuousAcrossTheFormation`, `neverReadyNeverOpens`.
3. **The last frame:** the hole covers the four corners before the start screen leaves, so nothing pops. `ConfluenzaTest.theHoleCoversTheCornersOnTheLastFrame`.
4. **Allocation:** none per frame on the 4K path. `ConfluenzaTest.drawingAFrameAllocatesNothing`.
5. **The way back and motion off:** no start screen on a loaded home; the settled pose and no wait with motion off. `HomeEntryTest`.

---

### Task 1: The mark's sources and Android drawables

**Files:**
- Modify: `design/icons/launcher.svg` (copy of `design/marea/launcher.svg`), `design/icons/source/build-icons.js` (icon 8), `design/icons/source/icons.vectorcraft` (artboard `launcher`)
- Modify: `design/tools/build_drawables.py`, `design/tools/test_build_drawables.py`
- Generate: `app/src/main/res/drawable/{ic_launcher_foreground,ic_launcher_monochrome,banner,start_frame}.xml`, `core/designsystem/src/main/res/drawable/ic_set_launcher.xml`
- Modify: `app/src/main/res/values/colors.xml` (`launcher_background` `#190E1C`), `app/src/main/res/drawable/start_window.xml` (black + `start_frame`, `gravity="fill"`), `app/src/main/res/values-v31/themes.xml` (comment)
- Delete: `core/designsystem/src/main/res/drawable/ic_start.xml`
- Modify: `design/README.md` (the regenerated files)

**Interfaces (Python):**
- `marea_curves(js_text) -> list[Chain]`: the four `large` chains parsed from `confluenza.js` (`chain(x, y, [segments…])`, quadratic or cubic).
- `ribbon_path(top, bottom) -> str`: path data of the area between two chains (top forward, bottom reversed, closed).
- `app_icon(launcher_svg, marea_svg, confluenza_js) -> dict[name, xml]`: `ic_launcher_foreground` (amber and coral ribbons with `marea.svg`'s gradients, the light as coral clipped by amber, the eye `#190E1C`, group scale 0.72 at 18 dp), `ic_launcher_monochrome` (the glyph, white, scale 1.6 at 34.8), `banner`.
- `start_frame(first_frame_svg) -> str`: `first-frame.svg` as a 960 × 540 dp vector (viewport 1920 × 1080) with its linear gradients (`aapt:attr`).

- [ ] **Step 1: Tests first.** In `test_build_drawables.py`: the parsed curves match `confluenza.js` (4 chains, first starts at (−220, 92)); the foreground carries both gradients' stops and a `clip-path`; the eye circle is at (74, 32) r 5.75; the monochrome has one path, the glyph's; `start_frame` keeps both gradients and the black; the checked-in drawables match the build (existing test, now including `start_frame`); `ic_start` is gone. Run: `python -I -m unittest discover -s design/tools` → FAIL.
- [ ] **Step 2:** Implement in `build_drawables.py`; copy `launcher.svg`; run the script; run the tests → PASS.
- [ ] **Step 3:** `build-icons.js` icon 8: `fill(<launcher.svg outline>)` minus `fill(circle(18.0405, 5.9202, 1.2464))`, with a comment describing Marea. In VectorCraft (MCP), open `icons.vectorcraft`, replace the `launcher` artboard's art with the same glyph, compare its export with `launcher.svg`, save.
- [ ] **Step 4:** Resources: colour, `start_window`, theme comment; remove `ic_start`. `./gradlew :app:assembleDebug` → BUILD SUCCESSFUL (StartScreen still compiles until Task 4: keep `ic_start` until then if it still references it).
- [ ] **Step 5:** Commit: "Draw the Marea mark in the app icon, banner and starting window".

### Task 2: The launcher's design file

**Files:** `design/lanternfish-launcher.figcraft`

- [ ] Foundations: replace the `component/lure` swatch and its `base/lure` note with Marea's tones (night `#190E1C`, amber `#FFDF8A`/`#FFAB36`/`#FF6229`/`#96123C`, coral `#FF5E7D`/`#EF305F`/`#AB135D`/`#470F41`, light `#FFFDE4`/`#FFCB63`).
- [ ] Components: `Logo` → the Marea glyph (24, `launcher.svg`) and the colour mark; `Start logo` → removed with its notes, or replaced by the start's frame component.
- [ ] Screens: `Start screen` → the first frame (`first-frame.svg`); States: formed (1.54 s), settled (`swim.svg`, 2.2 s), reveal (mid-opening over the Stage home). Notes updated to the timeline.
- [ ] `collab.diff` against saved, screenshot, save. Commit: "Draw Marea and the Confluenza start in the launcher's design file".

### Task 3: The start's timeline

**Files:**
- Create: `core/designsystem/src/main/kotlin/io/github/andrianleah/lanternfish/designsystem/components/StartTimeline.kt`
- Test: `core/designsystem/src/test/kotlin/io/github/andrianleah/lanternfish/designsystem/components/StartTimelineTest.kt`

**Interfaces:**
```kotlin
object StartTimeline {
    const val FORMATION_MILLIS = 850f
    const val REVEAL_MILLIS = 650f
    const val FIRST_MOTION = 0.23f      // the first frame's motion time, seconds
    const val SETTLED_MOTION = 2.2f     // the pose shown with motion off
    const val OPEN = 0.85f              // the picture's opening, fully open
    fun motion(elapsedMillis: Float): Float
    fun revealStart(homeDrawnMillis: Float?): Float?          // max(850, h), null until drawn
    fun opening(elapsedMillis: Float, revealStartMillis: Float?): Float   // 0..OPEN
    fun isOpen(elapsedMillis: Float, revealStartMillis: Float?): Boolean  // t ≥ s + 650
}
```

- [ ] **Step 1: Tests:** `firstFrameIsAlreadyMoving` (0 → 0.23); `formationEndsAt154` (850 → 1.54); `motionIsContinuousAcrossTheFormation` (both sides of 850 within 1e-4, slope 1/s ± 1 %); `motionNeverGoesBack` (0..5000 every ms); `readyEarlyWaitsForTheFormation` (h 100 → s 850); `readyLateRevealsAtOnce` (h 3000 → s 3000); `neverReadyNeverOpens` (s null → opening 0, not open); `openingRunsOverItsTime` (s+0 → 0, s+325 → 0.425, s+650 → 0.85, open); `readyNeverRestarts` (motion is the same with or without ready). Run `./gradlew :core:designsystem:testDebugUnitTest --tests '*StartTimelineTest'` → FAIL.
- [ ] **Step 2:** Implement (formulas in the spec §2). → PASS. Commit: "Time the start from its first frame: formation, wait and reveal".

### Task 4: The Confluenza picture

**Files:**
- Create: `core/designsystem/.../components/Confluenza.kt` (geometry made once + `class ConfluenzaRenderer`)
- Modify: `core/designsystem/.../components/StartScreen.kt` (rewrite), `StartScreenTokens.kt` (the picture's curves, colours and placements)
- Delete: `core/designsystem/src/main/res/drawable/ic_start.xml`, `IconShapes.loading`/`opening` if unused
- Test: `core/designsystem/src/test/kotlin/.../components/ConfluenzaTest.kt`; `design/tools/test_build_drawables.py` (the tokens' curves equal `confluenza.js`)

**Interfaces:**
```kotlin
@Composable fun StartScreen(motion: () -> Float, opening: () -> Float, modifier: Modifier = Modifier)
internal class ConfluenzaRenderer {
    fun draw(canvas: android.graphics.Canvas, width: Float, height: Float, motion: Float, opening: Float)
    internal fun holeContains(x: Float, y: Float): Boolean   // after draw, for tests: the hole's path
}
```

- [ ] **Step 1: Tests:** `theHoleCoversTheCornersOnTheLastFrame` (opening = 0.85 − one 60 Hz frame, 1920 × 1080 and 3840 × 2160, all four corners inside); `nothingIsOpenBeforeTheReveal` (opening 0: no hole); `drawingAFrameAllocatesNothing` (draw once, then `ThreadMXBean.getThreadAllocatedBytes` across 60 frames at varied motion stays under a small bound); `drawsOnANativeCanvas` (Robolectric `GraphicsMode.NATIVE`, a bitmap: black corners at 0.23, the eye black and the belly light at 2.2). Python: `test_startTokensMatchTheReference` reads `StartScreenTokens.kt` and `confluenza.js` and compares the eight chains. → FAIL.
- [ ] **Step 2:** Implement the renderer as spec §3: sample arrays (8 × 201 × 2 floats) and the Cookie12 outline (`ShapeTable` row of `Cookie12Sided`, 512 directions) made once; `Path`s rewound; gradients in unit space with local matrices, the formation's 4-stop gradient cached in 32 steps; one clip; fade by alpha; the hole's final radius `max(1660, farthest corner ÷ the outline's smallest radius)`. `StartScreen` draws it through `drawIntoCanvas`, reading `motion()` and `opening()` in the draw lambda. → PASS.
- [ ] **Step 3:** Commit: "Draw the Confluenza start on the native canvas from geometry made once".

### Task 5: One clock for the start and the home

**Files:**
- Modify: `feature/home/.../HomeEntry.kt` (`StartClock`, `HomeRoute`), `HomeScreenTokens.kt` (`Opening` tween goes; `STARTED` kept), `Entrance.kt` (unchanged API)
- Test: `feature/home/src/test/.../HomeEntryTest.kt`

**Interfaces:**
```kotlin
@Stable internal class StartClock(loaded: Boolean, still: Boolean) {
    val motion: Float; val opening: Float           // snapshot-backed, read in draw
    val showsStart: Boolean; val revealed: Boolean; val entering: Boolean
    val entranceSeconds: Float
    fun onFrame(frameNanos: Long); fun onHomeDrawn(frameNanos: Long)
}
```

- [ ] **Step 1: Tests (rewrite the start's two tests, add):** `theStartScreenShowsUntilTheAppsAreRead`; `readyEarlyTheStartStillFormsFor850ms` (apps ready at once: the start screen exists at 600 ms, gone by 850 + 650 + a frame); `theHomeHasTheFocusBeforeItShows`; `noStartScreenOnTheWayBack`; `withMotionOffTheHomeShowsAsSoonAsItIsDrawn` (`stillAnimations()`); `reportsDrawnWhenTheRevealStarts`. → FAIL.
- [ ] **Step 2:** Implement: one `LaunchedEffect` loop of `withFrameNanos` while the start runs; `LaunchedEffect(ready)` waits two frames and calls `onHomeDrawn`; `StartScreen(motion = clock::motion, opening = clock::opening)` while `showsStart`; `Entrance { clock.entranceSeconds }` while `entering`; `ReportDrawnWhen { clock.revealed }`; motion off from `coroutineContext[MotionDurationScale]`. → PASS.
- [ ] **Step 3:** `./gradlew test :app:assembleDebug lintDebug` → green. Commit: "Run the start and the home's entrance on one clock, from the first frame".

### Task 6: The first frame on the emulator, and startup work

- [ ] Install the debug build on `ShieldLauncherTV`; cold start (`am force-stop`, then HOME): screenshots at the starting window, ~0.1 s, 0.85 s, 1.5 s; compare with `preview.html` frames at the same motion times (headless browser). Fix any mismatch of position, scale or colour.
- [ ] Audit `MainActivity`, `LauncherApplication`, `LauncherRoot`, `FullResolutionHost` for work before the first frame; trace a cold start (`am start -W`, Perfetto on the emulator) before and after, and only move work that shows. Record what was found in the ledger.
- [ ] Commit any fix, each in its own commit.

### Task 7: The landing's design file

**Files:** `design/landing.figcraft`

- [ ] Foundations: logo swatches → Marea; Components: `Logo` → tonal tile (primary, on-primary glyph, 48, padding 6, corner 16), `Glyph=Lanternfish` → `launcher.svg`; the install band's `Light` frames at 1440, 2560, 1440 × 2560 and 390 → the dark Cookie12 with the settled Marea (`swim.svg`), tails cut by the shape.
- [ ] Screenshot every width, save. Commit: "Draw Marea in the landing's design file".

### Task 8: The website

**Files:**
- Create: `site/assets/marea-v1.svg` (favicon, from `marea.svg`), `site/assets/glyphs-v3.svg` (sprite with the new `lanternfish`), `site/confluenza-v1.js` (the picture without the reveal, sample arrays made once), `site/style-v6.css`, `site/app-v4.js`, `site/screens-v3.js` (sprite path only)
- Delete: `site/assets/lanternfish-v1.svg`, `site/assets/glyphs-v2.svg`, `site/style-v5.css`, `site/app-v3.js`, `site/screens-v2.js` (renamed)
- Modify: `site/index.html`, `site/credits.html`, `site/build.py` if it lists files, tests that name files, `docs/development.md` and the operations notes that name `style-v5.css`

- [ ] **Step 1:** Header brand: `<svg class="brand__mark" viewBox="0 0 24 24" aria-hidden="true"><use href="assets/glyphs-v3.svg#lanternfish"/></svg>` in both pages; CSS from tokens (`--brand-mark-size`, `--brand-mark-padding`, corner large, primary/on-primary).
- [ ] **Step 2:** Install band: `.install__art` with a canvas clipped by the band's Cookie12 (`clipPath` objectBoundingBox), background a dark token; `confluenza-v1.js` plays 0.23 → 2.2 s on entering view (≥ 25 %), restarts after leaving, draws 2.2 for reduced motion, `is-still` (Pause motion) or no observer; the eye cut with `destination-out`; sized by device pixels. Remove the old light's code from the app script.
- [ ] **Step 3:** `python -I site/build.py`, `python -I -m unittest discover -s site` → OK. Check in a headless browser at 390, 584, 1320, 1440, 2560 × 1440 and 1440 × 2560: header tint follows the app demo, install art beside / below text, motion paused, keyboard, no JavaScript, the mosaic unchanged, no console errors. Compare with the approved reference.
- [ ] **Step 4:** Commit: "Bring Marea and the Confluenza swim to the website".

### Task 9: Final check, review and notes

- [ ] Full check (Global Constraints). Emulator: cold, fast (cards cached), late (many apps), hot return, motion off.
- [ ] One review of the whole branch by a model at least as strong as the work's; one fix wave.
- [ ] Update `design/README.md`, `docs/development.md` where they describe the start or the logo; the memory notes (project status, the pack's follow-up for `lanternfish.svg`, decisions).
- [ ] Ask Andrian before any Shield measurement (Perfetto on a trial copy), push or PR.
