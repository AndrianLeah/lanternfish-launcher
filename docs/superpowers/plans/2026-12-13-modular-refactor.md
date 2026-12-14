# Modular Refactor Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Split the launcher's `:app` monolith into Hilt-wired core and feature modules, with one view model per feature, without changing behaviour.

**Architecture:**
- The core layer: `:core:domain` (pure JVM), `:core:designsystem`, `:core:ui`, `:core:data`, `:core:navigation` and `:core:testing`.
- Five feature modules, each depending only on core modules: `:feature:home`, `:feature:apps`, `:feature:settings`, `:feature:screensaver`, `:feature:background`.
- A thin `:app` that hosts the activity, the navigation shell and the Hilt graph.
- Features register their screens with the shell through `@IntoSet FeatureEntry` bindings.

**Tech Stack:** Kotlin 2.4.10, AGP 9.3.1, Gradle 9.6.0, JDK 21, Compose BOM 2026.12.00, tv-material 1.1.0. Hilt 2.61 with KSP 2.3.10 and androidx.hilt 1.4.0, the same versions Xtra TV builds with. JUnit 4, Robolectric (SDK 30), Compose UI tests.

**Spec:** [`docs/superpowers/specs/2026-12-13-modular-architecture-design.md`](../specs/2026-12-13-modular-architecture-design.md). The product behaviour stays as in [`2026-12-12-shield-launcher-design.md`](../specs/2026-12-12-shield-launcher-design.md).

## Global Constraints

- **No behaviour change.** Every existing test keeps passing; tests move with their code. Copy, sizes, colours and focus paths are unchanged.
- **Baseline:** start from branch `launcher-v0.1` at the commit that adds this plan, on top of `ce88b1c`, where 196 tests pass. Work on a new branch `refactor-modules` from that commit.
- **Package names:**
  - Moved code keeps its package, except:
    - `…shieldlauncher.data.*` becomes `…shieldlauncher.core.data.*`;
    - `…shieldlauncher.ui.common.*` becomes `…shieldlauncher.core.ui.*`;
    - `…shieldlauncher.ui.{home,apps,settings,background}` becomes `…shieldlauncher.feature.{home,apps,settings,background}`;
    - `…shieldlauncher.screensaver` becomes `…shieldlauncher.feature.screensaver`.
  - `:core:designsystem` keeps namespace `io.github.andrianleah.shieldlauncher.designsystem`, so its `R` class is unchanged. `:core:domain` keeps the packages `io.github.andrianleah.shieldlauncher.core.*`.
- **Application ID** stays `io.github.andrianleah.shieldlauncher`. minSdk 30, compileSdk 37 (minor 1), targetSdk 37, JVM 21.
- **Dependency rule:** a `:feature:*` module depends only on `:core:*` modules. `:app` may depend on everything.
- **No third-party package names** in code; they live only in the icon pack's `packages.json` (and the generated `icon_packages.json`). Interface text is Italian and lives in `strings.xml`. Code and comments are in English.
- **Builds** use JDK 21 (`JAVA_HOME`). No new SDK packages and no licence acceptance. Maven dependencies download through Gradle as usual.
- **Devices:** never touch the Shield. The only emulator to use is AVD `ShieldLauncherTV`, checked with `adb -s <serial> emu avd name` before any command. `XtraTV_API30` belongs to another session.
- **Commits** are sentence-case and imperative, with no AI attribution.

## Review Focus

1. **Hilt in the screensaver.**
   - `PhotoDreamService` and `ScreensaverActivity` must get their dependencies through `@AndroidEntryPoint`, with the dream's lifecycle owner order unchanged.
   - Task 8: `dreamGetsInjectedDependencies` (Robolectric service controller with Hilt test rules).
2. **Back and Home focus behaviour across the new navigator.**
   - Back from any screen keeps the stored `HomeFocus`; Home from any screen resets to `First` and increments `homeSignal`.
   - Task 4: `LauncherNavigatorTest`.
   - Task 9: the existing `MainActivityTest` cases pass unchanged against the Hilt activity.
3. **Cross-module intents.**
   - "Avvia ora" starts the screensaver activity, and the system's screensaver settings button opens Salvaschermo. Both now work through intents instead of class references.
   - Task 7: `startNowSendsScreensaverAction`.
   - Task 8: `screensaverActivityAnswersItsAction`, plus the existing `ScreensaverSettingsLinkTest` adapted to the launch intent.
4. **Resources after moving modules.**
   - Icons, fonts, thumbnails, strings and shader assets must resolve from their new modules: no missing `R` fields, no empty shaders.
   - Each moving task ends with `:app:assembleDebug`.
   - Task 9: `shadersPresent` passes in `:feature:background`.
5. **Feature isolation can't silently erode.**
   - Task 9: the dependency check fails the build when a feature depends on a feature, shown by a temporary violation in the check's own test.

---

### Task 1: Build plumbing and core renames

**Files:**
- Modify:
  - `gradle/libs.versions.toml`: add `ksp = "2.3.10"`, `hilt = "2.61"`, `androidxHilt = "1.4.0"`; the libraries `hilt-android`, `hilt-compiler`, `hilt-android-testing`, `hilt-navigation-compose`; the plugins `ksp` and `hilt`.
  - `build.gradle.kts`: add both plugins with `apply false`.
  - `settings.gradle.kts`.
- Create in `build-logic/convention/src/main/kotlin/`:
  - `HiltConventionPlugin.kt`, id `launcher.hilt`: applies KSP and the Hilt plugin, adds `hilt-android` and `ksp(hilt-compiler)`.
  - `AndroidFeatureConventionPlugin.kt`, id `launcher.android.feature`: library + compose + hilt, plus `:core:navigation`, `:core:designsystem`, `:core:ui`, `:core:data` (implementation), `hilt-navigation-compose`, the lifecycle libraries, and test dependencies on `:core:testing`, `coroutines-test` and Compose UI test.
  - Register both in `build-logic/convention/build.gradle.kts`.
  - Copy the pattern from `xtra-tv/build-logic`, read-only.
- Move with `git mv`: `core/` → `core/domain/`, `designsystem/` → `core/designsystem/`.
  - Set `namespace = "io.github.andrianleah.shieldlauncher.designsystem"` explicitly in `core/designsystem/build.gradle.kts`.
  - Update the project references to `:core:domain` and `:core:designsystem` in `app/build.gradle.kts` and `core/designsystem/build.gradle.kts`.
  - `icons/tools/build_drawables.py` writes into `designsystem/src/main/...`. Change its default output paths to `core/designsystem/src/main/...`, and update its test and `icons/README.md`.

**Interfaces:** produces the plugin ids `launcher.hilt` and `launcher.android.feature`, and the module paths `:core:domain` and `:core:designsystem`.

- [ ] **Step 1:** Create branch `refactor-modules` from the current `launcher-v0.1` head (the plan commit).
- [ ] **Step 2:** Make the catalogue and plugin changes and the module moves.
- [ ] **Step 3:** Run `.\gradlew :core:domain:test :core:designsystem:testDebugUnitTest :app:testDebugUnitTest :app:assembleDebug` and `python -I -m unittest discover -s icons/tools`. Expected: all green, with the same test counts as before (79 / 13 / 104), and the Python tests pass.
- [ ] **Step 4:** Commit `Add Hilt and feature conventions, move core modules`.

### Task 2: `:core:ui`

**Files:**
- Create `core/ui/build.gradle.kts`: an Android library with compose, depending on `:core:designsystem`. Its namespace is `…shieldlauncher.core.ui`.
- Move to `core/ui/src/main/kotlin/io/github/andrianleah/shieldlauncher/core/ui/`, changing the package to `…core.ui`:
  - from `app:/ui/common/`: `LongPressOkGate.kt`, `MenuFrame.kt`, `WrapFocus.kt`, and `DpadDirections` (wherever it lives);
  - `app:/ui/ClockTicker.kt`.
- Move their tests (`LongPressOkGateTest`, `ClockTickerTest`, and any wrap or menu tests that test only these helpers) to `core/ui/src/test/...`.
- `:app` depends on `:core:ui`; update imports.

**Interfaces:** produces `…core.ui.{LongPressOkGate, FocusTrappedMenu, MenuOverlay, WrapFocus/wrapFocus, DpadDirections, minuteTicker, dayTicker}`, with signatures unchanged.

- [ ] **Step 1:** Move the files and their tests, then fix the imports.
- [ ] **Step 2:** Run `.\gradlew :core:ui:testDebugUnitTest :app:testDebugUnitTest :app:assembleDebug`. Expected: green, with the total test count unchanged.
- [ ] **Step 3:** Commit `Extract shared D-pad helpers into core ui`.

### Task 3: `:core:data` and `:core:testing`

**Files:**
- Create `core/data/build.gradle.kts`: an Android library with `launcher.hilt`, depending on `:core:domain` (api), `:core:designsystem` (for `IconSource` and `R.array.icon_set_*`), DataStore, palette and coroutines-android. Its namespace is `…core.data`.
- Move `app:/data/*` and `app:/screensaver/{PhotoRepository, PhotoDecoder}.kt` to `core/data/src/main/kotlin/…/core/data/`, with their tests.
- Create, behind interfaces, the implementations bound with `@Binds` in `core/data/.../di/DataModule.kt` (`@InstallIn(SingletonComponent)`):

  | Interface | Members (same names as the current classes) |
  |---|---|
  | `InstalledApps` | `apps: StateFlow<List<AppEntry>>`, `homeActivityPackages: StateFlow<Set<String>>`, `packageEvents: Flow<PackageEvent>`, `refresh()` |
  | `AppActions` | `launch(pkg): Boolean`, `openAppInfo(pkg)`, `uninstall(pkg)`, `openSystemSettings()`, `startScreensaver()` |
  | `UsageStatsSource` | `suspend lastUsed(): Map<String, Long>` |
  | `AppIcons` | `source(app, settings): IconSource`, `suspend brand(app): Argb?`, `installedPacks(): List<Pair<String,String>>`, `suspend forget(pkg)` |
  | `Photos` | `hasPermission(): Boolean`, `suspend photos()`, `suspend freshPhotos()`, `suspend rescan(): Int` |
  | `PhotoDecoder` | `suspend decode(uri): ImageBitmap?` (already an interface) |
  | `SystemScreensaver` | `canWrite()`, `startDelayMs(): Long?`, `setStartDelayMs(ms): Boolean` |
  | `DeviceInfo` | `suspend read(installedApps: Int): AboutInfo` |

- Provide in `DataModule`:
  - `@Singleton SettingsStore`, with the DataStore file, corruption handler and error logging that `Graph` has today;
  - `@ApplicationScope CoroutineScope` (`SupervisorJob + Dispatchers.Main.immediate`), with its qualifier in `core/data/.../di/`.
- Lift these out of `LauncherViewModel` and `Graph` into new `@Singleton` stores in `core/data/.../`:
  - `HomeAppsStore`:
    - `homeApps: StateFlow<HomeApps?>`, the installed home apps in order with their icons and the settings (today's `homeApps` flow, including `iconChanges`);
    - `add(pkg)`, `remove(pkg)`, `moveShown(from, to)`;
    - the uninstall pruning from `Graph.init`.
  - `CatalogStore`:
    - `catalog(): Flow<List<CatalogApp>>`, the visible apps in the chosen order with icons and an `onHome` flag. `CatalogApp` replaces `GridItem` and has the same fields.
    - `iconPacks`;
    - the `IconCache` (moved from the view model, with its test);
    - the `forget` handling of package events (fix 6).
  - `BrandColors`: `brands: StateFlow<Map<String, Argb?>>`, loaded for the home apps (today's `loadBrands`, keeping its `runCatching`).
- Fix the carried Minor findings here, each with a test:
  - **M1:** `SettingsStore` retries reading after an `IOException` (re-collects with a backoff of 1, 2, 4 … up to 30 s) instead of completing. The `readErrorGivesDefaults` test still holds. Add `recoversAfterTransientReadError`.
  - **M2:** `IconRepository.forget` must not block on a pack parse. Move the cache to a `ConcurrentHashMap`, or do the parse outside the lock, and call `forget` off the main thread. Add `forgetDoesNotWaitForParse`.
  - **M3:** `Photos.isStale` compares file names with MediaStore display names, not counts. A file MediaStore will not index (for example `._x.jpg`) is ignored. Add `nameMismatchTriggersRescanOnce`.
  - **M5:** a manifest receiver for `ACTION_PACKAGE_FULLY_REMOVED` in `core/data/src/main/AndroidManifest.xml` removes the package from the stored home list. Add `fullyRemovedWhileClosedLeavesHome`.
- Create `core/testing/` (Android library, depending on `:core:data` and `:core:domain`) with `FakeInstalledApps`, `FakeAppActions` (records calls), `FakeUsageStatsSource`, `FakeAppIcons`, `FakePhotos`, `FakeSystemScreensaver`, `FakeDeviceInfo` and an in-memory `SettingsStore` factory.
- Keep `Graph` temporarily: it gets the instances from Hilt, or is replaced by an `@EntryPoint`, so that `LauncherViewModel` keeps working until Task 9.

**Interfaces:** produces everything above.
- `HomeApps(apps: List<AppEntry>, icons: Map<String, IconSource>, settings: LauncherSettings)` becomes public in `…core.data`.
- `CatalogApp(packageName, label, icon: IconSource, onHome: Boolean)`.
- `AboutInfo` moves to `…core.data`.

- [ ] **Step 1:** Write the failing tests: the four M-findings above, plus `HomeAppsStoreTest` (moved and adapted from `LauncherViewModelTest`'s home-list cases) and `CatalogStoreTest` (ordering, `onHome`, refreshing icons on a package change). Run them and capture RED.
- [ ] **Step 2:** Implement the module, interfaces, stores and fakes. Move the repository tests.
- [ ] **Step 3:** Run `.\gradlew :core:domain:test :core:data:testDebugUnitTest :core:ui:testDebugUnitTest :app:testDebugUnitTest :app:assembleDebug`. Expected: green.
- [ ] **Step 4:** Commit `Move platform data into core data behind interfaces` (or split into two commits: move, then the M-fixes).

### Task 4: `:core:navigation` and Hilt in the app

**Files:**
- Create `core/navigation/build.gradle.kts`: Android + compose + hilt, depending on `:core:domain`.
- Move to `core/navigation/.../core/navigation/`: `Screen`, `SettingsSection`, `HomeFocus` (from `app:/ui/Navigation.kt`).
- Create:
  - `LauncherNavigator`, an interface with `screen: StateFlow<Screen>`, `homeFocus: StateFlow<HomeFocus>`, `homeSignal: StateFlow<Int>`, `navigate(to: Screen, focus: HomeFocus = HomeFocus.First)`, `back()`, `onHomePressed()`. The semantics are exactly today's `LauncherViewModel` methods.
  - `FeatureEntry`, an interface with `fun handles(screen: Screen): Boolean` and `@Composable fun Content(screen: Screen)`.
  - `FocusedApp`, a `@Singleton` holder with `state: StateFlow<FocusedAppState?>`. `FocusedAppState(packageName: String?, brand: Argb?, centre: Offset?)`; a null package means the Add card.
- In `:app`:
  - `LauncherApplication` becomes `@HiltAndroidApp`.
  - `MainActivity` becomes `@AndroidEntryPoint`.
  - Add `LauncherNavigatorImpl` (`@Singleton`, bound with `@Binds`).
  - `LauncherViewModel` now delegates navigation to the injected navigator and becomes `@HiltViewModel`.
  - `MainActivity` uses `by viewModels()`, and keeps Back → `navigator.back()`, the HOME intent → `onHomePressed()`, and the settings-section extra → `navigate(...)`.
- Test: `core/navigation/src/test/.../LauncherNavigatorTest.kt`, using the real implementation, which lives in `:app` or a small `internal` default in `:core:navigation`.

**Interfaces:** produces `LauncherNavigator`, `FeatureEntry`, `FocusedApp`, `FocusedAppState`; `Screen`, `SettingsSection` and `HomeFocus` move to `…core.navigation`.

- [ ] **Step 1: Write the failing tests:**
  - `backKeepsStoredFocus`
  - `backOnHomeDoesNothing`
  - `homePressedResetsAndBumpsSignal`
  - `navigateSetsFocusAndScreen`

  The existing `MainActivityTest` must also pass with `@HiltAndroidTest`, `HiltAndroidRule` and the Hilt test application (Robolectric `@Config(application = HiltTestApplication::class)`).
- [ ] **Step 2:** Run the tests. Expected: FAIL.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Run `.\gradlew test :app:assembleDebug`. Expected: all green.
- [ ] **Step 5:** Commit `Add the navigator and Hilt to the app`.

### Task 5: `:feature:home`

**Files:**
- Create the `feature/home` module with plugin `launcher.android.feature`.
- Move to `feature/home/src/main/kotlin/…/feature/home/`: `HomeScreen.kt`, `HomeMenu.kt`, `HomeCard.kt`, together with the home strings.
- While moving, split `HomeScreen.kt`, about 430 lines, into focused files: a `HomeState` holder for focus requests, Sposta and the key gate, plus the composables. The behaviour stays identical.
- Create:
  - `HomeViewModel` (`@HiltViewModel`):
    - `cards: StateFlow<List<HomeCard>>`, `ready: StateFlow<Boolean>`, `clock: StateFlow<ClockFormat>`;
    - `launch`, `move(from, to)`, `remove`, `openAppInfo`, `onResume`;
    - built from `HomeAppsStore`, `BrandColors`, `UsageStatsSource`, `AppActions`, `SettingsStore` and the day ticker, as in today's cards logic.
  - `HomeEntry : FeatureEntry`, bound with `@IntoSet`, which handles `Screen.Home`. It reads the navigator for focus and signal, calls `navigate` for Tutte le app, Impostazioni and Add, and writes `FocusedApp` on focus changes.
- Tests:
  - move `HomeScreenTest` and the home cases of `LauncherViewModelTest`;
  - add `HomeViewModelTest` with the fakes: cards order, last-used text, neutral colours when there is no brand, the midnight rollover, `move` maps shown indices.

**Interfaces:**
- Consumes `HomeAppsStore`, `BrandColors`, `UsageStatsSource`, `AppActions`, `SettingsStore`, `LauncherNavigator`, `FocusedApp`, and `core.ui`'s `minuteTicker` and `dayTicker`.
- `HomeScreen`'s public signature is unchanged apart from its package.

- [ ] **Step 1:** Write `HomeViewModelTest` and see it fail.
- [ ] **Step 2:** Move and split the code, implement the view model and the entry, and remove the home parts from `LauncherViewModel` and `LauncherRoot`.
- [ ] **Step 3:** Run `.\gradlew test :app:assembleDebug`. Expected: green, with `HomeScreenTest`'s 20-plus cases unchanged.
- [ ] **Step 4:** Commit `Move the home into its feature module`.

### Task 6: `:feature:apps`

**Files:**
- Create the `feature/apps` module. Move in `AppGrid.kt`, `AllAppsScreen.kt` and `AddToHomeScreen.kt` with their strings.
- Create:
  - `AppsViewModel`: `catalog: StateFlow<List<CatalogApp>>`, `addToHome`, `removeFromHome`, `launch`, `openAppInfo`, `uninstall`.
  - `AppsEntry`, handling `Screen.AllApps` and `Screen.AddToHome`, with the same return targets as today: `HomeFocus.AllAppsButton`, `HomeFocus.Card(lastAdded)` or `HomeFocus.AddCard`.
- Tests:
  - move `AppsScreensTest`;
  - add `AppsViewModelTest`: add and remove go through `HomeAppsStore`, and uninstall goes through `AppActions`.

- [ ] **Step 1:** Write `AppsViewModelTest` and see it fail.
- [ ] **Step 2:** Move the code and implement the view model and the entry.
- [ ] **Step 3:** Run `.\gradlew test :app:assembleDebug`. Expected: green.
- [ ] **Step 4:** Commit `Move the app grids into their feature module`.

### Task 7: `:feature:settings`

**Files:**
- Create the `feature/settings` module. Move in `SettingsScreen.kt`, `Section*.kt`, `Picker.kt` and `LicensesSheet.kt` with their strings.
- Create:
  - `SettingsViewModel`: `settings`, `iconPacks`, `about`, `iconPreview`, `homeCount`, `update`, `openSystemSettings`.
  - `ScreensaverSettingsViewModel`: `photoFolder`, `startDelay`, `canWriteSystem`, `rescan`, `onPermissionResult`, `setStartDelay`, `startNow`. These come from today's `LauncherViewModel`. `photoFolder` keeps `freshPhotos()` (fix P1).
  - `SettingsEntry`, handling `Screen.Settings(section)`. It hosts the storage permission launcher, and Back returns with `HomeFocus.SettingsButton`.
- `AppActions.startScreensaver()` sends the explicit intent `Intent("io.github.andrianleah.shieldlauncher.action.START_SCREENSAVER").setPackage(packageName)` with `FLAG_ACTIVITY_NEW_TASK`, instead of naming `ScreensaverActivity`.
- Tests:
  - move `SettingsScreenTest` and `SectionScreensaverTest`;
  - add `SettingsViewModelTest` (the preview takes up to 10 icons, home apps first; `about` follows the catalogue size);
  - add `ScreensaverSettingsViewModelTest`, including `photoFolderUsesFreshPhotos` (M4) and `startNowSendsScreensaverAction` through the fake `AppActions`;
  - in `:core:data`, `AppLauncherTest.startScreensaverSendsAction` checks the intent.

- [ ] **Step 1:** Write the new tests and see them fail.
- [ ] **Step 2:** Move the code and implement.
- [ ] **Step 3:** Run `.\gradlew test :app:assembleDebug`. Expected: green.
- [ ] **Step 4:** Commit `Move the settings into their feature module`.

### Task 8: `:feature:screensaver`

**Files:**
- Create the `feature/screensaver` module. Move in `ScreensaverContent.kt`, `DreamLifecycleOwner.kt`, `PhotoDreamService.kt`, `ScreensaverActivity.kt` and `ScreensaverSettingsLink.kt`.
- Split `SlideSource` out of `ScreensaverContent.kt`, about 430 lines, into its own file with its own unit test (`SlideSourceTest`: re-plans only after a failure, skips failed photos, gives null when every photo has failed).
- Move the service, activity and link entries, plus `res/xml/dream.xml`, to `feature/screensaver/src/main/AndroidManifest.xml`. The merged manifest must be unchanged.
- `ScreensaverActivity` gains an intent-filter for the action `io.github.andrianleah.shieldlauncher.action.START_SCREENSAVER` with category `DEFAULT`. It stays `exported="false"`, and the explicit package keeps the intent internal.
- `PhotoDreamService` and `ScreensaverActivity` become `@AndroidEntryPoint` and inject `Photos`, `PhotoDecoder` and `SettingsStore`, replacing `LauncherApplication.graph`. The lifecycle owner order is unchanged.
- `ScreensaverSettingsLink` starts `packageManager.getLeanbackLaunchIntentForPackage(packageName)`, or the plain launch intent, plus the section extra and `NEW_TASK | CLEAR_TOP`. It no longer names `MainActivity`. Move the constant `EXTRA_SETTINGS_SECTION` to `:core:navigation`.
- Tests:
  - move `ScreensaverContentTest`, `ScreensaverActivityTest` and `ScreensaverSettingsLinkTest`, adapted to the launch intent;
  - add `dreamGetsInjectedDependencies` (Hilt test with a Robolectric service controller; the injected fakes are used);
  - add `screensaverActivityAnswersItsAction` (the package manager resolves the action to the activity);
  - add `freshPhotosUsedAtStart` (M4: the dream asks `freshPhotos()`).

- [ ] **Step 1:** Write the new tests and see them fail.
- [ ] **Step 2:** Move the code and implement.
- [ ] **Step 3:** Run `.\gradlew test :app:assembleDebug`, then check the merged manifest with `.\gradlew :app:processDebugMainManifest` and look in `app/build/intermediates/merged_manifests/debug/.../AndroidManifest.xml`. Expected: green; the dream service, activity, link and permissions are present once each.
- [ ] **Step 4:** Commit `Move the screensaver into its feature module`.

### Task 9: `:feature:background`, the thin shell and the dependency check

**Files:**
- Create the `feature/background` module. Move in `BackgroundRenderer.kt`, `BackgroundView.kt`, `BackgroundLayer.kt`, `BackgroundFocus.kt` and `assets/shaders/*`, with their tests.
- Expose `@Composable fun LauncherBackground(settings: LauncherSettings, running: Boolean)`, which reads `FocusedApp` itself. Its tint and pulse rules are unchanged.
- `:app` becomes:
  - `LauncherRoot(entries: Set<FeatureEntry>, navigator: LauncherNavigator, settings: StateFlow<LauncherSettings>)`: the background layer first, then the first entry that handles the current screen, keeping the saveable state holder for the home;
  - `MainActivity`;
  - `LauncherApplication`;
  - `LauncherNavigatorImpl`;
  - the manifest.
- Delete `LauncherViewModel`, `Graph` and their leftovers. Move any remaining test cases to the features or `:core:data`.
- Add the dependency check in `build-logic`: in `AndroidFeatureConventionPlugin`, after evaluation, fail with a clear message if any configuration of a `:feature:*` project has a `ProjectDependency` on another `:feature:*` path. Test it with Gradle TestKit in `build-logic/convention/src/test` (`featureDependingOnFeatureFails`), or with a documented one-off check in the report if TestKit is not practical offline.
- `README.md`: add an "Architecture" section with the module map (one line per module) and the dependency rule.

- [ ] **Step 1:** Write the failing tests: `featureDependingOnFeatureFails`; the moved `BackgroundLayerTest`, `BackgroundFocusTest` and `shadersPresent` in their new module.
- [ ] **Step 2:** Implement, then delete the old classes.
- [ ] **Step 3:** Run `.\gradlew test :app:assembleDebug`. Expected: green. In the report, give the test count per module and confirm the total is at least 196 plus the new tests.
- [ ] **Step 4:** Commit `Make the app a thin shell over feature modules`.

### Task 10: Verification on the emulator

**Files:** none in the repository. Screenshots go to `.superpowers/sdd/2026-12-13-modular-refactor/screens/`.

- [ ] **Step 1:** Run `.\gradlew test :app:assembleDebug`. Expected: green.
- [ ] **Step 2:** Start the `ShieldLauncherTV` emulator if it isn't running: `emulator -avd ShieldLauncherTV -gpu host -no-boot-anim`, in the background. Find its serial by AVD name and wait for boot. Then `adb install -r` the debug APK.
- [ ] **Step 3:** With `adb shell input keyevent` presses and `screencap`, walk through:
  - the home row and toolbar;
  - the app menu, including wrap-around, and Sposta;
  - Tutte le app with its menu;
  - Aggiungi alla home;
  - every settings section, including a picker with wrap-around;
  - Salvaschermo, then "Avvia ora": photos show, any key closes it;
  - Sfondo set to Aurora on the home, then back to the user's previous setting;
  - the Home key from Settings.

  Compare each screen with the pre-refactor screenshots in `.superpowers/demo/emu-*.png`. Expected: identical layout and behaviour.
- [ ] **Step 4:** Leave the emulator's settings and home list as you found them. Report any difference with a screenshot.
