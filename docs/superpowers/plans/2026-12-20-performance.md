# Lighter at 4K: implementation plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task by task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** a rendering-resolution setting (4K, 1440p, 1080p), a Confluenza drawn in a smaller layer, a start played once per boot and skippable, compiled code from the first start after an update, and slow turns at 30 fps.

**Architecture:**
- **Resolution:** the host's scale gets a cap from a new stored setting. The activities and the dream pass it to `FullResolutionHost`, which already rescales at run time.
- **Confluenza:** drawn into a `RenderNode` with a compositing layer, at no more than 1920 × 1080, then scaled up. The name stays at full resolution.
- **The start:** `StartClock` gains a quiet mode (a fade, no motion), chosen by a boot-count gate, and a skip.
- **The updater:** it carries an optional `.dm` file from the release into the install session.

**Tech stack:** Kotlin 2.5, Compose (BOM 2026.12), Hilt, DataStore, Robolectric, GitHub Actions.

**Spec:** `docs/superpowers/specs/2026-12-20-performance-design.md` (approved 2026-12-20). The measurements behind it are in `.superpowers/perf/2026-12-20-performance-analysis.md`, with its scripts in `.superpowers/perf/tools/`.

## Global constraints

- **Branch:** work on `performance`; nothing is pushed or merged without Andrian's OK.
- **Commits:**
  - One commit per task, its message in the repository's voice: a plain English sentence saying what changed, as in `git log`.
  - No AI attribution.
- **Build:** JDK 21 (`JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-21.0.13.10002-hotspot"`); `.\gradlew test :app:assembleDebug lintDebug` must pass at the end of every task. Warnings are errors.
- **Tokens:** every dp, sp, colour, spring, tween and design value lives in a `*Tokens.kt` file (`TokenCheckTest`).
- **Strings:** every translatable string exists in `values/` and the 12 `values-xx/` folders of its module (de, es, fr, it, ja, ko, nl, pl, pt, ru, tr, zh-rCN).
- **Platform:** minSdk 30 (Android 11, the Shield). APIs used: `Settings.Global.BOOT_COUNT`, `RenderNode`, `Display.getSupportedModes`, `PackageInstaller` with `base.dm`.
- **Emulator checks:**
  - Use the AVD `LanternfishShield4K` on port 5572 (`emulator -avd LanternfishShield4K -port 5572 -no-snapshot -no-window -no-audio -no-boot-anim`) with the helpers in `.superpowers/perf/tools/m.sh`.
  - Never touch the Shield (192.168.1.142), `ShieldLauncherTV` or `XtraTV_API30` (emulator-5554).
  - Name the device in every adb command (`-s emulator-5572`); in Git Bash set `MSYS_NO_PATHCONV=1` and give adb Windows paths (`F:/…`).

## Review focus

1. **A key pressed to skip the start must not act on the home when it is released.** TV clicks fire on key up, so the matching key up (and repeats) must be swallowed even after the start screen is gone. Test in Task 6.
2. **Changing the resolution with the settings open keeps the focus on the row** and never shows a blank screen. Test in Task 4.
3. **A video switches the TV to 1080p and back:** the stored 4K comes back with the mode. The host must rescale on the display change with the cap applied. Test in Task 3.
4. **A pending update saved by 0.5.2 (no `.dm` fields) still loads and installs.** Test in Task 8.
5. **A `.dm` refused by Android leads to exactly one retry without it,** never a loop. Test in Task 8.

---

### Task 1: The Resolution row in the design file

**Files:**
- Modify: `design/lanternfish-launcher.figcraft` (Git LFS)

**Steps:**

- [ ] **Read the notes:** read the memory notes `figcraft.md` and `projects/lanternfish-launcher.md` (design rules). Work headless (FigCraft MCP), and load Bricolage Grotesque from `core/designsystem/src/main/res/font`.
- [ ] **The row:** in the Settings › Home screen, add a row right after Clock format, as an instance of the same segment-row component: icon `tv`, label "Resolution", options "4K · 1440p · 1080p", with 4K selected.
- [ ] **The 1440p state:** on the States page, add "Settings · Home · Resolution on a 1440p display": the same screen with only "1440p · 1080p", 1440p selected.
- [ ] **Check:** export both frames as PNGs to `.superpowers/perf/resolution-row*.png` (not in Git). Check them against the existing Clock format row: spacing, focus look and type all from the component.
- [ ] **Commit:** "Add the Resolution row to the Home settings in the design file".

### Task 2: The stored resolution and the scale rule

**Files:**
- Create: `core/domain/src/main/kotlin/io/github/andrianleah/lanternfish/core/settings/RenderResolution.kt`
- Modify:
  - `core/domain/src/main/kotlin/io/github/andrianleah/lanternfish/core/settings/LauncherSettings.kt`
  - `core/domain/src/main/kotlin/io/github/andrianleah/lanternfish/core/settings/SettingsStore.kt`
  - `core/designsystem/src/main/kotlin/io/github/andrianleah/lanternfish/designsystem/DisplayScale.kt`
- Test:
  - `core/domain/src/test/kotlin/io/github/andrianleah/lanternfish/core/settings/SettingsStoreTest.kt`
  - `core/designsystem/src/test/kotlin/io/github/andrianleah/lanternfish/designsystem/DisplayScaleTest.kt`

**Interfaces:**
- **Produces:**
  - `enum class RenderResolution(val height: Int) { UHD(2160), QHD(1440), FHD(1080) }`.
  - `LauncherSettings.renderResolution: RenderResolution = RenderResolution.UHD`.
  - `DisplayScale.capped(displayScale: Float, renderHeight: Int, windowHeight: Int): Float`.
  - `DisplayScale.renderHeights(candidates: List<Int>, tallestModeHeight: Int, windowHeight: Int): List<Int>`.

**Steps:**

- [ ] **Write the failing tests:**
  - `SettingsStoreTest`: `render resolution is stored and read back` (QHD survives a write and a new store), `a missing or unknown render resolution reads as 4K` (UHD).
  - `DisplayScaleTest`:
    - `capped` returns 2.0 for (2f, 2160, 1080), 4/3 for (2f, 1440, 1080), 1.0 for (2f, 1080, 1080), 4/3 for (4/3, 2160, 1080) (the display's lower scale wins), and the display scale for a window height of 0.
    - `renderHeights(listOf(2160, 1440, 1080), …)` returns `[2160, 1440, 1080]` for (2160, 1080), `[1440, 1080]` for (1440, 1080), `[]` for (1080, 1080) and `[]` for (0, 1080).
- [ ] **Run:** `./gradlew :core:domain:test :core:designsystem:testDebugUnitTest --tests "*DisplayScaleTest*" --tests "*SettingsStoreTest*"` and expect FAIL (unresolved references).
- [ ] **Implement:**
  - The enum.
  - The setting, with the store key `render_resolution`, read through `enumOr`.
  - `capped`: the display scale, lowered to no less than 1 by `renderHeight / windowHeight`.
  - `renderHeights`: the candidates between the window's height and the tallest mode, inclusive, and empty when fewer than two remain.
- [ ] **Run the same command:** PASS. Then run the full check.
- [ ] **Commit:** "Store a rendering resolution and cap the display scale by it".

### Task 3: The host draws at the chosen resolution

**Files:**
- Create: `core/ui/src/main/kotlin/io/github/andrianleah/lanternfish/core/ui/fullres/RenderHeights.kt`
- Modify:
  - `core/ui/src/main/kotlin/io/github/andrianleah/lanternfish/core/ui/fullres/FullResolutionHost.kt`
  - `core/ui/src/main/kotlin/io/github/andrianleah/lanternfish/core/ui/fullres/FullResolutionContent.kt`
  - `app/src/main/kotlin/io/github/andrianleah/lanternfish/MainActivity.kt`
  - `feature/screensaver/src/main/kotlin/io/github/andrianleah/lanternfish/feature/screensaver/ScreensaverActivity.kt`
  - `feature/screensaver/src/main/kotlin/io/github/andrianleah/lanternfish/feature/screensaver/PhotoDreamService.kt`
- Test: `core/ui/src/test/kotlin/io/github/andrianleah/lanternfish/core/ui/fullres/FullResolutionHostTest.kt`

**Interfaces:**
- **Consumes:** `DisplayScale.capped`, `DisplayScale.renderHeights`, `RenderResolution` (Task 2).
- **Produces:**
  - `var FullResolutionHost.renderHeight: Int` (default `Int.MAX_VALUE`; setting it rescales when attached).
  - `fun ComponentActivity.setFullResolutionContent(content: @Composable () -> Unit): FullResolutionHost`, which now returns the host.
  - `fun View.renderHeights(candidates: List<Int>): List<Int>`: the tallest of `display.supportedModes` by physical height, and `resources.displayMetrics.heightPixels`.

**Steps:**

- [ ] **Write the failing tests** in `FullResolutionHostTest`, with the window at 1920 × 1080 px (`@Config(qualifiers = "w960dp-h540dp-xhdpi")` on the new tests):
  - `a 1440 render height gives a 2560 x 1440 layer` (`ScaleSource { 2f }`).
  - `a 1080 render height adds no layer and draws in the window`.
  - `a new render height while attached resizes the layer`.
  - `the display falling to 1080p and back brings the capped layer back`: the source returns 2, then 1, then 2, with `rescale()` between; at a render height of 2160 the layer is 3840 × 2160 again.
- [ ] **Run:** `./gradlew :core:ui:testDebugUnitTest --tests "*FullResolutionHostTest*"` and expect FAIL.
- [ ] **Implement:**
  - In `rescale()`, use `DisplayScale.capped(scaleSource.scaleOf(this), renderHeight, resources.displayMetrics.heightPixels)`.
  - `renderHeight`'s setter calls `rescale()` when `isAttachedToWindow`.
  - `setFullResolutionContent` returns the host.
- [ ] **Wire it up:**
  - `MainActivity`: `lifecycleScope.launch { currentSettings.settings.map { it.renderResolution.height }.distinctUntilChanged().collect { host.renderHeight = it } }`.
  - `ScreensaverActivity` and `PhotoDreamService`: inject `CurrentSettings` and set `host.renderHeight = currentSettings.settings.value.renderResolution.height` before the content is set. The spec has the screensaver read the setting once, when it starts.
- [ ] **Run the test:** PASS. Then run the full check.
- [ ] **Commit:** "Draw the launcher and the screensaver at the chosen resolution".

### Task 4: The Resolution row in the settings

**Files:**
- Modify:
  - `feature/settings/src/main/kotlin/io/github/andrianleah/lanternfish/feature/settings/SectionHome.kt`
  - `feature/settings/src/main/kotlin/io/github/andrianleah/lanternfish/feature/settings/SettingsScreen.kt` (`SettingsTags.RESOLUTION = "settings.resolution"`)
  - `feature/settings/src/main/res/values*/strings.xml` (13 files)
  - `README.md`
- Test: `feature/settings/src/test/kotlin/io/github/andrianleah/lanternfish/feature/settings/SectionHomeTest.kt`

**Interfaces:**
- **Consumes:** `View.renderHeights` (Task 3), `RenderResolution` (Task 2).
- **Produces:** strings `settings_resolution` (translated) and, in `values/` only with `translatable="false"`, `settings_resolution_uhd` "4K", `settings_resolution_qhd` "1440p", `settings_resolution_fhd` "1080p". If the strings test refuses untranslatable strings in a feature module, put the three labels in `SettingsScreenTokens` instead.

**Steps:**

- [ ] **Write the failing tests** in `SectionHomeTest`. The heights come from an injectable parameter of `SectionHome` (`renderHeights: List<Int>`, defaulting to `LocalView.current.renderHeights(…)`):
  - `resolution row is hidden when the display offers one height` (`[]`).
  - `resolution row offers 4K, 1440p and 1080p on a 4K TV`.
  - `resolution row offers 1440p and 1080p on a 1440p display, with 1440p selected for a stored 4K`.
  - `choosing 1080p stores FHD and keeps the focus on the row`.
- [ ] **Run:** `./gradlew :feature:settings:testDebugUnitTest --tests "*SectionHomeTest*"` and expect FAIL.
- [ ] **Implement:** a `SegmentRow` right after Clock format, with icon `DsR.drawable.ic_set_ui_tv`, label `settings_resolution` and the options from `renderHeights` mapped to `RenderResolution`. It is selected at the stored value, or at the tallest offered option when the stored one is not offered. It writes `onUpdate { it.copy(renderResolution = r) }`.
- [ ] **Translations:** add `settings_resolution` in all 13 languages (de Auflösung, es Resolución, fr Résolution, it Risoluzione, ja 解像度, ko 해상도, nl Resolutie, pl Rozdzielczość, pt Resolução, ru Разрешение, tr Çözünürlük, zh-CN 分辨率).
- [ ] **README:** one bullet under "Made for the couch": **Sharp, or lighter.** On a 4K TV it draws at the TV's own resolution; **Settings › Home › Resolution** lowers it to 1440p or 1080p to make it lighter.
- [ ] **Run the test, then the full check** (strings, the languages-fit tests, lint): PASS.
- [ ] **Check on the emulator:** on `LanternfishShield4K` (debug build is enough), choose 1080p, 1440p, then 4K in the row. The screen relays out at once, the focus stays on the row, and `mem` in `m.sh` shows about 24, 66 and 119 MB of buffers.
- [ ] **Commit:** "Choose the rendering resolution in Settings › Home".

### Task 5: Confluenza in a smaller layer

**Files:**
- Create: `core/designsystem/src/main/kotlin/io/github/andrianleah/lanternfish/designsystem/components/FishLayer.kt`
- Modify:
  - `core/designsystem/src/main/kotlin/io/github/andrianleah/lanternfish/designsystem/components/StartScreen.kt`
  - `core/designsystem/src/main/kotlin/io/github/andrianleah/lanternfish/designsystem/components/StartScreenTokens.kt` (`FISH_MAX_WIDTH = 1920`, `FISH_MAX_HEIGHT = 1080`, in pixels)
- Test: `core/designsystem/src/test/kotlin/io/github/andrianleah/lanternfish/designsystem/components/FishLayerTest.kt`

**Interfaces:**
- **Produces:**
  - `internal class FishLayer` with `fun draw(canvas: android.graphics.Canvas, width: Float, height: Float, renderer: ConfluenzaRenderer, motion: Float, opening: Float)`.
  - `fun release()`.
  - `companion fun size(width: Int, height: Int, maxWidth: Int, maxHeight: Int): IntSize`.

**Steps:**

- [ ] **Write the failing tests:**
  - `size` gives 1920 × 1080 for 3840 × 2160, 1920 × 1080 for 2560 × 1440, 1920 × 1080 for 1920 × 1080, and 1280 × 720 for 1280 × 720 (it never enlarges).
  - `a software canvas gets the picture drawn directly at full size`: draw into a `Bitmap` canvas and compare with `renderer.draw` on another, pixel for pixel.
- [ ] **Run:** `./gradlew :core:designsystem:testDebugUnitTest --tests "*FishLayerTest*"` and expect FAIL.
- [ ] **Implement:**
  - On a hardware canvas: record `renderer.draw(node canvas, w', h', motion, opening)` into one `RenderNode` kept by the layer, sized by `size(...)`, with `setUseCompositingLayer(true, null)`. Then `canvas.save(); canvas.scale(width / w', height / h'); canvas.drawRenderNode(node); canvas.restore()`.
  - On any other canvas: draw directly.
  - No allocation per frame.
- [ ] **Wire it into `StartScreen`:** when `frame.begun`, call `fish.draw(...)` in place of `renderer.draw(...)`. The name is drawn after it, as today. `DisposableEffect` calls `release()`. The still path is unchanged.
- [ ] **Run the test and the full check:** PASS.
- [ ] **Check on the emulator:**
  1. Build `assembleRelease` and install it on `LanternfishShield4K` (`variant` in `m.sh`).
  2. Compile it as the nightly job would: `cmd package compile -m speed-profile -f`.
  3. Run `tracestart`: during formation and reveal the hwuiTask threads take ≤ about 300 ms in total.
  4. Run `startline` three times: at most 2 frames over 25 ms after the first 100 ms.
  5. Look at a screenshot taken mid-formation; the beams are soft-edged but whole.
- [ ] **Commit:** "Draw Confluenza's beams at no more than 1920 x 1080 and scale them up".

### Task 6: The start once per boot, and skippable

**Files:**
- Create: `feature/home/src/main/kotlin/io/github/andrianleah/lanternfish/feature/home/StartGate.kt`
- Modify:
  - `feature/home/src/main/kotlin/io/github/andrianleah/lanternfish/feature/home/StartClock.kt`
  - `feature/home/src/main/kotlin/io/github/andrianleah/lanternfish/feature/home/HomeEntry.kt`
  - `feature/home/src/main/kotlin/io/github/andrianleah/lanternfish/feature/home/HomeViewModel.kt`
  - `feature/home/src/main/kotlin/io/github/andrianleah/lanternfish/feature/home/HomeScreenTokens.kt` (`START_UPTIME_LIMIT_MILLIS = 600_000L`)
  - `core/designsystem/src/main/kotlin/io/github/andrianleah/lanternfish/designsystem/components/StartScreen.kt` (`StartFrame.cover`)
- Test:
  - `feature/home/src/test/kotlin/io/github/andrianleah/lanternfish/feature/home/StartGateTest.kt`
  - `StartClockTest.kt`
  - `HomeEntryTest.kt`
  - `HomeViewModelTest.kt`

**Interfaces:**
- **Produces:**
  - `internal object StartRule { fun playsMotion(bootCount: Int?, lastPlayedBoot: Int?, uptimeMillis: Long): Boolean }`.
  - `internal class StartGate @Inject constructor(@ApplicationContext context: Context) { fun take(): Boolean }`. It reads `Settings.Global.BOOT_COUNT` (absent: null), the SharedPreferences `start` key `played_boot`, and `SystemClock.elapsedRealtime()`. When it plays with a known count, it stores that count.
  - `HomeViewModel.startMotion: Boolean`: the `@Inject` constructor passes `startGate.take()`, the internal one takes `startMotion: Boolean = true`.
  - `StartClock(loaded: Boolean, still: Boolean, motion: Boolean = true)`, `fun skip()`.
  - `StartFrame.cover: Float`: the alpha of the still's black, which is 1 except in the quiet fade.

**Steps:**

- [ ] **Write the failing tests:**
  - `StartGateTest` (pure `StartRule`): (5, 4, any) plays; (5, 5, any) doesn't; (5, null, any) plays; (null, any, 9 min) plays; (null, any, 11 min) doesn't.
  - `StartClockTest`:
    - `a quiet start waits for calm frames, then fades the still over 250 ms with no motion and no entrance`: `begun` is never true, `cover` and `name` go 1 → 0, `revealed` is true from the fade's start, `entering` is always false.
    - `skip during the motion ends the start and the entrance at once`.
    - `skip during the still makes a motion start leave by the fade`.
    - `skip with animations off changes nothing`.
  - `HomeEntryTest`:
    - `an OK pressed during the start skips it and its release does not open the focused app`: down during motion, then advance past the start, then up. `vm.launch` is never called.
    - `a key during the still is taken by the start screen`.
    - `same boot: the home appears after the still's fade, with no beams`.
  - `HomeViewModelTest`: `startMotion comes from the gate`.
- [ ] **Run:** `./gradlew :feature:home:testDebugUnitTest` and expect FAIL.
- [ ] **Implement:**
  - `StartClock`'s quiet mode: once calm, its `elapsed` runs to `NAME_FADE_MILLIS`, with `cover = name = StartTimeline.name(elapsed)`. The mode applies when `motion = false`, or after a skip before start.
  - `skip()` during the motion sets a skipped state: `showsStart` and `entering` are false, and `revealed` is true.
  - `HomeRoute`:
    - Pass `motion = vm.startMotion`.
    - While `starting`, the start screen is focusable and requests focus until the home is ready.
    - The `Box` has `onPreviewKeyEvent`. While `starting`, every event is consumed and a key down calls `clock.skip()`. Each key pressed during the start is remembered, and its repeats and its key up are consumed even after the start ends; it is forgotten on key up.
  - `StartScreen` draws the still's black with `frame.cover` as alpha, through the paint's alpha, not a layer. The name's drawable alpha is today's `frame.name`.
- [ ] **Run the tests and the full check:** PASS.
- [ ] **Check on the emulator:**
  - `startline` twice. The first run after `adb reboot` shows beams, the second doesn't: the still fades into the home.
  - With `logcat`: `Fully drawn` is still reported.
  - Press OK during the motion (`input keyevent 23` sent right after Home): the home opens and no app is launched.
- [ ] **Commit:** "Play the start once per boot, and let any key skip it".

### Task 7: Slow turns at 30 fps

**Files:**
- Modify:
  - `core/designsystem/src/main/kotlin/io/github/andrianleah/lanternfish/designsystem/components/AppShape.kt`
  - `AppShapeTokens.kt` (`SLOW_TURN_FRAMES = 2`)
- Test: `core/designsystem/src/test/kotlin/io/github/andrianleah/lanternfish/designsystem/components/SlowTurnClockTest.kt`

**Interfaces:**
- **Produces:** `internal class SlowTurnClock(speed: Float, frames: Int) { val angle: Float; fun onFrame(nanos: Long): Boolean }`. It returns true when the angle changed.

**Steps:**

- [ ] **Write the failing tests:**
  - With frames at 16.67 ms, the angle changes on frames 2, 4, 6…
  - After 61 frames (1 s) the angle is `speed × 1 s` within one step.
  - A 300 ms stall moves it by at most `speed × 0.1 s` (the per-change cap: `SLOW_TURN_FRAMES × 0.05 s`).
  - The angle wraps at 2π.
- [ ] **Run:** `./gradlew :core:designsystem:testDebugUnitTest --tests "*SlowTurnClockTest*"` and expect FAIL.
- [ ] **Implement:** move the angle logic of `rememberSlowTurn` into `SlowTurnClock`. `rememberSlowTurn` writes the state only when `onFrame` returns true. Callers (Stage, blocks, board tiles, the three screensavers) are unchanged.
- [ ] **Run the test and the full check:** PASS.
- [ ] **Check on the emulator:** idle home, `frames` reports about 60 frames in 2 s for the 4K layer.
- [ ] **Commit:** "Step the slow turns every second frame".

### Task 8: Compiled code from the first start after an update

**Files:**
- Create: `app/src/main/baseline-prof.txt`
- Modify:
  - `core/update/src/main/kotlin/io/github/andrianleah/lanternfish/core/update/Release.kt`
  - `GitHubReleases.kt`
  - `UpdateStore.kt`
  - `ApkDownloader.kt`
  - `UpdateParts.kt`
  - `UpdateInstaller.kt`
  - `Updater.kt`
  - `.github/workflows/release.yml`
  - `RELEASING.md`
  - `docs/development.md`
- Test: `GitHubReleasesTest`, `UpdateStoreTest`, `ApkDownloaderTest`, `UpdateInstallerTest` and `UpdaterTest` in `core/update/src/test/...`

**Interfaces:**
- **Produces:**
  - `data class ReleaseFile(val url: String, val size: Long)`.
  - `Release(…, val dexMetadata: ReleaseFile? = null)`.
  - `GitHubReleases(userAgent, url, sdk: Int = Build.VERSION.SDK_INT)`, with `parseLatest(code, body)` picking the asset named `lanternfish-launcher-sdk<min>[-<max>].dm` whose range holds `sdk`, 1 to 1 048 576 bytes.
  - `Download.Done(file: File, dexMetadata: File? = null)`.
  - `ApkInstaller.install(apk: File, dexMetadata: File? = null): InstallResult`.

**Steps:**

- [ ] **Profile:** add rules for the app's own code: `HSPLio/github/andrianleah/lanternfish/**->**(**)**` and `Lio/github/andrianleah/lanternfish/**;`.
  1. Build `:app:assembleRelease`.
  2. Check that `assets/dexopt/baseline.prof` in the APK is now well above today's 6 861 bytes. If R8 drops the wildcards, write explicit class rules for the start, home, settings and screensaver packages.
- [ ] **Write the failing tests:**
  - `GitHubReleasesTest`:
    - With assets `lanternfish-launcher.apk`, `…-sdk28-30.dm` and `…-sdk31.dm`, API 30 picks sdk28-30 and API 34 picks sdk31.
    - With no `.dm` there is no dex metadata.
    - A `.dm` of 0 bytes, or of more than 1 MiB, is ignored.
  - `UpdateStoreTest`: the dex metadata round-trips (`dm_url`, `dm_size`), and a record written without those keys loads with `dexMetadata = null`.
  - `ApkDownloaderTest`: `Done` carries the `.dm` when served; a `.dm` answering 404, or with the wrong size, gives `Done` with null and leaves no `.dm` file; `clean()` removes `.dm` files too.
  - `UpdateInstallerTest`: the session is written `base.apk`, then `base.dm`, when given one; both files are deleted afterwards.
  - `UpdaterTest`:
    - A `Finished` failure after a hand-over with a `.dm` starts one new download without it.
    - A second failure ends in `InstallFailed`.
    - `STATUS_FAILURE_ABORTED` never retries.
- [ ] **Run:** `./gradlew :core:update:testDebugUnitTest` and expect FAIL.
- [ ] **Implement** what the interfaces and tests say. The `.dm` is downloaded after the APK, into `lanternfish-launcher-<version>.dm`. The retry flag lives in memory, so the next launch tries the `.dm` again.
- [ ] **Release job:** after `cp "$apk" lanternfish-launcher.apk`, read `app/build/outputs/apk/release/output-metadata.json`. For each `baselineProfiles` entry, copy its `.dm` as `lanternfish-launcher-sdk<minApi>-<maxApi>.dm`, or `-sdk<minApi>.dm` when `maxApi` ≥ 1000; fail when none is found. Publish them with the APK (`gh release create … lanternfish-launcher.apk lanternfish-launcher-sdk*.dm`).
- [ ] **Docs:**
  - `RELEASING.md`: the release carries the APK and its `.dm` files.
  - `docs/development.md`: install by hand with `adb install-multiple app-release.apk app-release.dm`, from `baselineProfiles/<n>/`, renamed to a shared base name if adb asks. "Try an update" serves the `.dm` as an asset too.
- [ ] **Run the tests and the full check:** PASS.
- [ ] **Check on the emulator:**
  1. Build two versions: `-Planternfish.version=0.6.0` and `0.6.1`, signed with a local PKCS12 test key as `docs/development.md` describes, with `-Planternfish.releases=http://127.0.0.1:8765/latest.json`.
  2. Install 0.6.0.
  3. Serve 0.6.1's APK and `sdk28-30.dm` with a `latest.json`, and `adb reverse tcp:8765 tcp:8765`.
  4. Update through Settings › About › Updates.
  5. On the first start after it, `tracestart`: the JIT threads take ≤ about 60 ms in the first 0.6 s. `dumpsys package dexopt` shows the launcher compiled.
  6. Then serve a deliberately corrupt `.dm`: the update still installs (one retry without it).
- [ ] **Commit:** "Ship a start-up profile and install it with each update".

### Task 9: Measure the whole branch

**Files:**
- Modify: `.superpowers/perf/2026-12-20-performance-analysis.md` (local): add an "After" section.

**Steps:**

- [ ] **Measure:** on `LanternfishShield4K`, fast setup, release build compiled with `speed-profile`, measure as the analysis did, for 4K, 1440p and 1080p chosen in the settings:
  - `startline` ×3 (on a new boot, then on the same boot);
  - `tracestart`;
  - idle `cpu 10`, `frames` and `mem`.
  Then the weak setup (`-cores 2 -gpu swiftshader_indirect`) at 4K only.
- [ ] **Compare with the spec:**
  - 4K start: worker threads ≤ about 300 ms, at most 2 late frames.
  - Idle: about 30 fps.
  - Buffers: about 119, 66 and 24 MB.
  - Same-boot start: no beams.
  - JIT after an update: ≤ about 60 ms.
- [ ] **Walk the screens:** every screen at each resolution (home styles, All apps, the app menu, settings, the screensaver via Start now) looks as in 0.5.2 at 4K; at 1440p and 1080p it is laid out the same, only softer.
- [ ] **Run the full check** once more, plus `python -I -m unittest discover -s design/tools`.
- [ ] **Commit:** none (the analysis is local). Report the numbers to Andrian. The pull request waits for his OK.
