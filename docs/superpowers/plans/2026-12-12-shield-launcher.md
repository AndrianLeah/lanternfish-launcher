# Shield Launcher Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Andrian's own Android TV launcher on his SHIELD: a black OLED home with the apps he chooses, every app and the Shield's settings one step away, animated backgrounds, its own icon set, and a photo screensaver. It ships as a release APK installed over ADB.

**Architecture:** Three Gradle modules. `:core` is pure Kotlin on the JVM: colour rules, home-list edits, the app catalogue, icon choice, settings storage, text formats and slideshow planning, all unit-tested without Android. `:designsystem` is an Android library: the FigCraft tokens, typography and one composable per FigCraft component. `:app` holds the platform data, the screens, the GL backgrounds and the screensaver service.

**Tech Stack:**
- Already installed by the Xtra TV project and already in the Gradle cache: Kotlin 2.4.10, AGP 9.3.1 (built-in Kotlin), Gradle 9.6.0, JDK 21 (Temurin).
- Jetpack Compose (BOM 2026.12.00) with Compose for TV (`androidx.tv:tv-material`).
- DataStore Preferences (core, JVM), AndroidX Palette, OpenGL ES 2.0 (`GLSurfaceView`), `DreamService`.
- Tests: JUnit 4, Robolectric (SDK 30) and Compose UI tests. Python 3 for the icon tool.

**Spec:** [`docs/superpowers/specs/2026-12-12-shield-launcher-design.md`](../specs/2026-12-12-shield-launcher-design.md).
- Design source: `shield-launcher.figcraft` (pages Foundations, Components, Screens), with PNGs in `mockups/`.
- Values below were read from that file. Where a size is not given here, read it from the component or screen frame named in the task with the FigCraft tools (`get_node`).

## Global Constraints

**Identity and build**
- The application ID and root package are `io.github.andrianleah.shieldlauncher`. Module namespaces are `…shieldlauncher.core` and `…shieldlauncher.designsystem`.
- The app label is "Shield Launcher".
- SDK levels: compileSdk 37 (minor 1), targetSdk 37, minSdk 30, JVM toolchain 21.
  - The minimum is 30 because the Shield (Android 11) is the only device.
  - The Shield is 32-bit, so no native libraries.

**Paths**
- `core:/x/Y.kt` means `core/src/main/kotlin/io/github/andrianleah/shieldlauncher/core/x/Y.kt`, and `core:test/…` the same under `src/test/kotlin`.
- `ds:/…` and `app:/…` work the same way. They stand for `designsystem/…/shieldlauncher/designsystem/…` and `app/…/shieldlauncher/…`.

**Design units:** `LauncherTheme` sets `LocalDensity` so that **1 dp = 1 sp = 1 FigCraft px** at any screen size: density = screen width in px / 1920, font scale 1. Every size in this plan is a FigCraft px used directly as `.dp` or `.sp`.

**Look and copy**
- The background is pure black `#000000`. Colour appears only around the focused app.
- No static bright element larger than text: this is the burn-in rule.
- No app is hard-coded. The only third-party package names in the repository are in the icon pack's `packages.json` (and the generated `icon_packages.json`), which only maps packages to icons.
- Interface text is Italian and lives in `strings.xml`, using the typographic apostrophe (’). Code, comments and identifiers are in English.

**Toolchain and devices**
- Builds run with JDK 21 (`JAVA_HOME`).
- The Android SDK path is given in `local.properties`, which is never committed.
- The SDK licences were already accepted for the Xtra project. **No new SDK package is needed.** If a step seems to need one, stop and ask Andrian before installing or accepting anything.
- adb: `adb -s <shield-ip>:5555`. The Shield has about 640 MB free, and the release APK must stay under 15 MB.
- The Xtra TV session may be building or using the Shield at the same time. Never uninstall or stop its app (`io.github.andrianleah.xtratv*`).

**Commits:** subjects are sentence-case and imperative, like "Add home list edits", with no AI attribution.

## Review Focus

1. **A home app is uninstalled, whether the launcher is running or not.** Its card disappears, focus moves to a neighbour, and nothing crashes.
   - Task 3: `pruneDropsUninstalled`.
   - Task 12: `removesCardWhenAppUninstalled`.
2. **Home is pressed in the middle of something:** a menu, Sposta, a picker or another screen. The launcher returns to the home root, and an unfinished Sposta leaves the order unchanged.
   - Task 12: `homeSignalCancelsMoveAndClosesMenu`.
   - Task 14: `homeSignalClosesPicker`.
3. **A permission is missing:** usage access, photos, or system-settings write. The affected line is hidden or explained, the screensaver shows the clock, and nothing crashes.
   - Task 11: `usageEmptyWithoutPermission`.
   - Task 16: `showsClockWhenNoPhotos`.
   - Task 17: `noPermissionShowsServeIlPermesso`, `delayPickerWithoutWriteShowsAdbHint`.
4. **A broken or huge photo is in the folder,** such as a corrupt file or an 8000 × 6000 panorama. The broken one is skipped and the huge one decoded small, and the slideshow carries on.
   - Task 7: `targetSizeCapsLongEdge`.
   - Task 16: `skipsUndecodablePhoto`.
5. **An app has a long name,** such as "Button Mapper: Remap your keys". The focused card keeps its 640 width and the name stays on one line with an ellipsis.
   - Task 10: `longNameStaysOnOneLine`.

## Calls made in this plan (for Andrian to check)

Everything below the spec leaves open was decided here.

**Build and project**
- The three-module layout.
- minSdk 30.
- Label "Shield Launcher".
- The release build is signed with the debug key, since it is sideloaded only.
- A Python tool turns the SVGs into Android drawables; it runs when icons change, and its output is committed.
- The FigCraft "Thumb/*" previews are exported as images, because blur effects need Android 12.

**Backgrounds**
- They render at 30 fps.
- The second and third colours are the brand hue −30° and +25°.
- Intensity gains: Bassa 0.55, Media 0.8, Alta 1.0.
- Intensità and Colore rows are hidden while Sfondo is Nero.

**App list:** "system apps" means pre-installed apps that were never updated from the Play Store. YouTube and the Play Store count as normal apps.

**Picker options**
- Orologio: 24 ore / 12 ore.
- Ordine di Tutte le app: Alfabetico / Usate di recente.
- Stile: Set del launcher / Icone delle app.
- Se manca un’icona: Iniziale del nome / Icona dell’app.
- Ogni foto resta: 10 / 20 / 30 / 60 secondi.
- Ordine (photos): Casuale / Dalla più recente / Dalla più vecchia.
- Foto verticali: Due affiancate / Una alla volta.

**Copy:** the picker descriptions and the Licenze text written in Tasks 14 and 17.

**Screensaver**
- "Avvia ora" opens the screensaver in the launcher's own full-screen activity, not the system dream.
- "Cartella" opens a sheet that rescans the folder after an `adb push`.

**Not in this plan (open decisions in the spec):**
- A runtime icon folder on the Shield.
- Place names in captions: captions show the photo's month and year only.
- Sharing `:designsystem` with Xtra TV: the module is built so it could be.

---

### Task 1: Repository and installable shell

**Files:**
- Create:
  - `.gitignore`: Xtra TV's, plus `.claude/`.
  - `.gitattributes`: `* text=auto eol=lf`, with `*.png *.ttf *.figcraft *.vectorcraft binary`.
  - `README.md`: one paragraph on what it is and how to install it.
  - `local.properties`: `sdk.dir=F\:\\Android\\Sdk`, not committed.
- Create, by copying from `xtra-tv`:
  - `gradle/wrapper/*`, `gradlew`, `gradlew.bat`, `gradle.properties`, `build.gradle.kts`.
  - `settings.gradle.kts` with `rootProject.name = "shield-launcher"` and `include(":app", ":core", ":designsystem")`.
  - `gradle/libs.versions.toml`: Xtra's, without OkHttp, Media3 and serialization, plus the libraries pinned in Step 2.
- Create `build-logic/**`, copied from Xtra TV with these changes:
  - Plugin ids `launcher.android.application`, `launcher.android.library`, `launcher.android.compose`, `launcher.jvm.library`.
  - The object `LauncherBuild` with `MIN_SDK = 30`.
  - `launcherNamespace()` = `"io.github.andrianleah.shieldlauncher"` + the module path with dots, and nothing extra for `:app`.
  - Android library and application modules get `testImplementation` robolectric, androidx-test-core, compose ui-test-junit4; `debugImplementation` ui-test-manifest; and `src/test/resources/robolectric.properties` with `sdk=30`.
- Create `core/build.gradle.kts` (jvm library), `designsystem/build.gradle.kts` (android library + compose, depends on `:core`), `app/build.gradle.kts` (application + compose, depends on both).
- Create the app shell:
  - `app/src/main/AndroidManifest.xml`.
  - `app/src/main/res/values/{strings.xml,themes.xml}`.
  - `app/src/main/res/drawable/banner.xml`: a 320 × 180 vector, black, with the `icons/svg/launcher.svg` path 112 px high, centred, in `#EDEDF0`. It has no text.
  - `app/src/main/res/mipmap-anydpi/ic_launcher.xml`.
  - `app:/MainActivity.kt`, `app:/LauncherApplication.kt`.

**Interfaces:**
- Produces the plugin ids above.
- `:app` has `buildTypes.release` set to `isMinifyEnabled = true`, `isShrinkResources = true`, `proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))` and `signingConfig = signingConfigs.getByName("debug")`.
- `class LauncherApplication : Application` (its `graph` property is added in Task 11).

Steps:
- [ ] **Step 1:** `git init` in `lanternfish-launcher`, write the repository files, and commit the existing design work: `Add launcher design, icons and prototypes`. Verify `git status` is clean and that `local.properties` is ignored.
- [ ] **Step 2:** Pin the new libraries. For each, read `https://dl.google.com/android/maven2/<group path>/<artifact>/maven-metadata.xml` and take the newest version without `alpha|beta|rc`:
  - `androidx.tv:tv-material`
  - `androidx.datastore:datastore-preferences-core`
  - `androidx.palette:palette-ktx`
  - `androidx.lifecycle:lifecycle-viewmodel-compose`
  
  Compose `ui-test-junit4` and `ui-test-manifest` come from the BOM. `coroutines-test` and `junit` are already in Xtra's catalogue.
- [ ] **Step 3:** Write the manifest.
  - Application `android:name=".LauncherApplication"`, `android:banner`, `android:theme="@style/Theme.Launcher"`. The theme's parent is `android:Theme.Material.NoActionBar`, with `android:windowBackground` = `@android:color/black`.
  - `uses-feature` `android.software.leanback` and `android.hardware.touchscreen`, both `required="false"`.
  - `MainActivity` with `launchMode="singleTask"`, `stateNotNeeded="true"`, `clearTaskOnLaunch="true"`, `excludeFromRecents="true"`, `screenOrientation="landscape"`, and the `configChanges` of Xtra's activity.
  - Its intent filters: (MAIN, HOME, DEFAULT) and (MAIN, LEANBACK_LAUNCHER).
- [ ] **Step 4:** `MainActivity` sets Compose content: black, with "Shield Launcher" centred in white.
- [ ] **Step 5:** Run `.\gradlew :app:assembleDebug`. Expected: `BUILD SUCCESSFUL`.
- [ ] **Step 6:** Install the debug APK on the Shield with `adb install -r` and start it with `adb shell am start -n io.github.andrianleah.shieldlauncher/.MainActivity`.
  - Expected: `adb shell dumpsys activity activities` shows it resumed.
  - Expected: `adb shell cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME` lists it.
  - Do **not** change the default home.
- [ ] **Step 7:** Commit `Add Gradle skeleton and launcher shell`.

### Task 2: Colours (`:core`)

**Files:**
- Create: `core:/color/Argb.kt`, `core:/color/ColorTokens.kt`, `core:/color/AppPalette.kt`, `core:/color/BackgroundTint.kt`, `core:/color/ShaderPoint.kt`.
- Test: `core:test/color/AppPaletteTest.kt`, `BackgroundTintTest.kt`, `ShaderPointTest.kt`.

**Interfaces:**
- `@JvmInline value class Argb(val value: Int)`:
  - Fields and helpers: `red`, `green`, `blue`; `fun hex(): String` (`"#RRGGBB"`); `companion fun rgb(r: Int, g: Int, b: Int)`; `companion fun parse(hex: String)`.
  - `fun mixInto(base: Argb, amount: Float): Argb` = amount × this + (1 − amount) × base, per channel, rounded half up (`roundToInt`).
  - `fun lighten(f: Float)` = this + f × (255 − this).
  - `fun darken(f: Float)` = this × (1 − f).
  - `fun toHsl(): FloatArray`, `companion fun fromHsl(h: Float, s: Float, l: Float)`.
- `object ColorTokens`:

  | Token | Value |
  |---|---|
  | `Background` | `#000000` |
  | `SurfaceContainer` | `#121214` |
  | `SurfaceContainerHigh` | `#141416` |
  | `SurfaceShape` | `#26262A` |
  | `ContentPrimary` | `#EDEDF0` |
  | `ContentSecondary` | `#8E8E96` |
  | `ContentIcon` | `#B4B4BC` |
  | `ContentToolbar` | `#A8A8B0` |
  | `FocusSurface` | `#EDEDF0` |
  | `FocusOnSurface` | `#111113` |
  | `FocusMuted` | `#C4C4CA` |

- `data class AppPalette(val brand: Argb, val container: Argb, val shape: Argb, val onShape: Argb, val text: Argb)` with `companion fun from(brand: Argb)`:
  - container = `brand.mixInto(SurfaceContainer, 0.16f)`
  - shape = `lighten(0.25f)`
  - onShape = `darken(0.82f)`
  - text = `lighten(0.88f)`
- `data class BackgroundTint(val c1: Argb, val c2: Argb, val c3: Argb)` with `companion fun from(brand: Argb)`. c1 is the brand; c2 is the brand hue −30°, and c3 the brand hue +25°, both keeping saturation and lightness. Also `companion val Default = from(Argb.parse("#7B5CFF"))`.
- `object ShaderPoint { fun of(x: Float, y: Float, width: Float, height: Float): Pair<Float, Float> }` = ((x − w/2)/h, (h/2 − y)/h).

Steps:
- [ ] **Step 1: Write the failing tests.**
  - `stremioMatchesFigCraft`: `#7B5CFF` gives container `#231E3A`, shape `#9C85FF`, onShape `#16112E`, text `#EFEBFF`.
  - `twitchMatchesFigCraft`: `#9146FF` gives `#261A3A`, `#AD74FF`, `#1A0D2E`, `#F2E9FF`.
  - `tintRotatesHue`: c2's hue is the brand's − 30 ± 1 and c3's is + 25 ± 1, with saturation and lightness within 0.01.
  - `centreIsOrigin`: (960, 540) at 1920 × 1080 gives (0, 0).
  - `topLeftCorner`: (0, 0) gives (−0.8889 ± 1e-4, 0.5).
- [ ] **Step 2:** Run `.\gradlew :core:test`. Expected: FAIL.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Run `.\gradlew :core:test`. Expected: PASS.
- [ ] **Step 5:** Commit `Add colour rules`.

### Task 3: Home list and app catalogue (`:core`)

**Files:**
- Create: `core:/apps/AppEntry.kt`, `core:/apps/HomeList.kt`, `core:/apps/AppCatalog.kt`.
- Test: `core:test/apps/HomeListTest.kt`, `AppCatalogTest.kt`.

**Interfaces:**
- `data class AppEntry(val packageName: String, val activityName: String, val label: String, val isSystem: Boolean, val isUpdatedSystem: Boolean)`
- `object HomeList`:
  - `add(list, pkg)` appends if absent. `remove(list, pkg)`. `move(list, from: Int, to: Int)`.
  - `prune(list, installed: Set<String>)`.
  - `encode(list): String` joins with `\n`. `decode(s: String?): List<String>`: blank gives an empty list; entries are trimmed and de-duplicated, keeping the first.
- `object AppCatalog`:
  - `fun visible(all: List<AppEntry>, ownPackage: String, homeAppPackages: Set<String>, showSystem: Boolean): List<AppEntry>`. It drops the launcher itself, every package that has a HOME activity, and (unless `showSystem`) every app with `isSystem && !isUpdatedSystem`. It keeps one entry per package (the first), sorted by label with `Collator.getInstance(Locale.ITALIAN)` at PRIMARY strength.
  - `fun byRecent(apps, lastUsed: Map<String, Long>)`: most recent first, never-used ones after in alphabetical order.
  - `fun notOnHome(apps, home: List<String>)`.

Steps:
- [ ] **Step 1: Write the failing tests.**
  - `addAppendsOnce`
  - `removeDrops`
  - `moveRight` (`[a,b,c]`, 0→1 gives `[b,a,c]`)
  - `moveToEnd`
  - `pruneDropsUninstalled`
  - `decodeTrimsAndDedups` (`" a\n\nb\na "` gives `[a,b]`)
  - `encodeDecodeRoundTrip`
  - `hidesSelfAndOtherLaunchers`
  - `hidesUnupdatedSystemApps` (updated system apps stay)
  - `showSystemKeepsAll`
  - `sortsItalianIgnoringCase` (`["zeta","Àlfa","beta"]` gives `[Àlfa, beta, zeta]`)
  - `oneEntryPerPackage`
  - `byRecentPutsUnusedLast`
- [ ] **Step 2:** Run `.\gradlew :core:test`. Expected: FAIL.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Run `.\gradlew :core:test`. Expected: PASS.
- [ ] **Step 5:** Commit `Add home list edits and app catalogue`.

### Task 4: Settings (`:core`)

**Files:**
- Create: `core:/settings/Options.kt`, `core:/settings/LauncherSettings.kt`, `core:/settings/SettingsStore.kt`.
- Test: `core:test/settings/SettingsStoreTest.kt`.
- Modify: `core/build.gradle.kts` to add `datastore-preferences-core`, coroutines, and `coroutines-test` for tests.

**Interfaces:**
- Enums:

  | Enum | Values |
  |---|---|
  | `ClockFormat` | `H24`, `H12` |
  | `AllAppsOrder` | `ALPHABETICAL`, `RECENT` |
  | `Background` | `NERO`, `AURORA`, `NEBULOSA`, `MATRICE` |
  | `Intensity(val gain: Float)` | `BASSA(0.55f)`, `MEDIA(0.8f)`, `ALTA(1f)` |
  | `IconStyle` | `LAUNCHER_SET`, `APP_ICONS` |
  | `MissingIcon` | `MONOGRAM`, `APP_ICON` |
  | `PhotoOrder` | `RANDOM`, `NEWEST`, `OLDEST` |
  | `PortraitMode` | `PAIR`, `SINGLE` |

  Also `val PHOTO_SECONDS = listOf(10, 20, 30, 60)`.
- `data class LauncherSettings`, with these defaults:
  - `homeApps: List<String> = emptyList()`
  - `showLastUsed = true`, `clock = H24`, `allAppsOrder = ALPHABETICAL`, `showSystemApps = false`
  - `background = NERO`, `intensity = BASSA`, `tintFromApp = true`
  - `iconStyle = LAUNCHER_SET`, `iconPack: String? = null`, `missingIcon = MONOGRAM`
  - `photoSeconds = 20`, `photoOrder = RANDOM`, `portraits = PAIR`, `captions = true`, `nightClockOnly = true`
- `class SettingsStore(private val dataStore: DataStore<Preferences>)`:
  - `val settings: Flow<LauncherSettings>`
  - `suspend fun update(transform: (LauncherSettings) -> LauncherSettings)`
  - Keys are the property names in snake_case. Enums are stored by `name`; an unknown name falls back to the default. A `photoSeconds` value not in `PHOTO_SECONDS` falls back to 20. `homeApps` is stored with `HomeList.encode`.

Steps:
- [ ] **Step 1: Write the failing tests.** Each uses `PreferenceDataStoreFactory.create(scope = backgroundScope) { tmp.newFile("s.preferences_pb") }` inside `runTest`.
  - `defaultsWhenEmpty`
  - `roundTripsEveryField` (sets every field to a non-default value)
  - `unknownEnumFallsBack` (write `background = "PLASMA"` directly, read `NERO`)
  - `badPhotoSecondsFallsBack` (write 7, read 20)
  - `homeAppsKeepOrder`
- [ ] **Step 2:** Run `.\gradlew :core:test`. Expected: FAIL.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Run `.\gradlew :core:test`. Expected: PASS.
- [ ] **Step 5:** Commit `Add launcher settings store`.

### Task 5: Icon choice (`:core`)

**Files:**
- Create: `core:/icons/IconChoice.kt`, `core:/icons/IconResolver.kt`, `core:/icons/IconPackIndex.kt`, `core:/icons/Monogram.kt`.
- Test: `core:test/icons/IconResolverTest.kt`, `IconPackIndexTest.kt`, `MonogramTest.kt`.

**Interfaces:**
- Consumes `AppEntry`, `IconStyle` and `MissingIcon`.
- `sealed interface IconChoice { data class SetIcon(val name: String); data class PackIcon(val drawableName: String); data object AppIcon; data class Monogram(val letter: String) }`
- `class IconResolver(private val setNames: Map<String, String>)` (package → set icon name), with `fun resolve(app: AppEntry, style: IconStyle, missing: MissingIcon, pack: IconPackIndex?): IconChoice`. The order is:
  1. `APP_ICONS` gives `AppIcon`.
  2. Otherwise the set name, if there is one.
  3. Otherwise `pack.drawableFor`, if it finds one.
  4. Otherwise `missing`: `APP_ICON` gives `AppIcon`, else `Monogram(Monogram.of(label))`.
- `class IconPackIndex(private val byComponent: Map<String, String>, private val byPackage: Map<String, String>)`:
  - `companion fun fromItems(items: Sequence<Pair<String, String>>)`, taking (component attribute, drawable). It parses `ComponentInfo{pkg/cls}` and expands a class starting with `.` to `pkg + cls`. Malformed entries are skipped; the first entry per package wins `byPackage`.
  - `fun drawableFor(pkg: String, activity: String): String?` tries the exact component, then the package.
- `object Monogram { fun of(label: String): String }`: the first letter or digit, uppercased with `Locale.ITALIAN`; with none, `"?"`.

Steps:
- [ ] **Step 1: Write the failing tests.**
  - `appIconsStyleAlwaysAppIcon`
  - `setWinsOverPack`
  - `packWhenNotInSet`
  - `monogramWhenNothing`
  - `appIconWhenMissingIsAppIcon`
  - `parsesComponentInfo`
  - `expandsRelativeClass`
  - `fallsBackToPackage`
  - `skipsMalformed`
  - `monogramSkipsSymbols` (`"  ¡9GAG"` gives `"9"`)
  - `monogramOfEmptyIsQuestionMark`
- [ ] **Step 2:** Run `.\gradlew :core:test`. Expected: FAIL.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Run `.\gradlew :core:test`. Expected: PASS.
- [ ] **Step 5:** Commit `Add icon resolution order`.

### Task 6: Text formats (`:core`)

**Files:**
- Create: `core:/text/ClockText.kt`, `core:/text/LastUsedText.kt`, `core:/text/ByteText.kt`.
- Test: one test file per object.

**Interfaces:** all use `Locale.ITALIAN`.
- `object ClockText`:
  - `fun time(t: LocalTime, format: ClockFormat): String`: H24 `"21:47"`; H12 `"9:47"`, `"12:05"` at 00:05, with no AM/PM.
  - `fun date(d: LocalDate): String`: `"Sabato 12 dicembre"`, with the first letter capitalised.
- `object LastUsedText { fun format(lastUsed: Instant, now: ZonedDateTime, format: ClockFormat): String }`:
  - same day: `"oggi, 20:15"`
  - previous day: `"ieri, 23:10"`
  - same year: `"3 dicembre"`
  - other years: `"3 dicembre 2025"`
  - a future time is treated as today.
  
  The card adds the prefix "Ultimo uso · ".
- `object ByteText { fun format(bytes: Long): String }` uses binary units. Below 1 GiB it gives whole MB (`"656 MB"`). From 1 GiB it gives GB with one decimal, a decimal comma, and no `,0` (`"5 GB"`, `"1,5 GB"`).

Steps:
- [ ] **Step 1: Write the failing tests.** The cases are the examples above, plus:
  - `ByteText.format(687_865_856) == "656 MB"`
  - `5_368_709_120 → "5 GB"`
  - `1_610_612_736 → "1,5 GB"`
  - `0 → "0 MB"`
  - `time(00:05, H24) == "00:05"`
- [ ] **Step 2:** Run `.\gradlew :core:test`. Expected: FAIL.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Run `.\gradlew :core:test`. Expected: PASS.
- [ ] **Step 5:** Commit `Add clock, last-used and size formats`.

### Task 7: Screensaver logic (`:core`)

**Files:**
- Create: `core:/screensaver/Photo.kt`, `SlideshowPlanner.kt`, `NightWindow.kt`, `BurnInGuard.kt`, `PhotoCaptionText.kt`, `DecodeSize.kt`.
- Test: one test file per object.

**Interfaces:**
- `data class Photo(val id: Long, val uri: String, val width: Int, val height: Int, val takenAtMillis: Long?)` with `val isPortrait get() = height > width`. Width and height are already corrected for rotation.
- `sealed interface Slide { data class Single(val photo: Photo); data class Duo(val left: Photo, val right: Photo) }`
- `object SlideshowPlanner { fun plan(photos: List<Photo>, order: PhotoOrder, portraits: PortraitMode, random: Random): List<Slide> }`:
  1. Order the photos: `RANDOM` = `shuffled(random)`; `NEWEST` by date descending, `OLDEST` ascending, undated last in both.
  2. With `PAIR`, each portrait takes the next unused portrait later in the sequence as its partner; landscapes keep their place. A portrait left over is a `Single`.
- `data class NightWindow(val start: LocalTime = LocalTime.MIDNIGHT, val end: LocalTime = LocalTime.of(7, 0))` with `fun contains(t: LocalTime): Boolean`: start inclusive, end exclusive, and it wraps past midnight when start > end.
- `object BurnInGuard`:
  - `enum class Corner { BOTTOM_START, BOTTOM_END, TOP_END, TOP_START }`
  - `fun cornerFor(slideIndex: Int): Corner` = `entries[slideIndex % 4]`.
  - `fun clockOffset(minuteIndex: Long): Pair<Int, Int>` = the point `minuteIndex % 8` of 8 points evenly spaced on a 32 px circle, starting at (32, 0).
- `object PhotoCaptionText { fun details(today: LocalDate, takenAt: LocalDate?): String }`: `"Sabato 12 dicembre · agosto 2025"`, or the date alone when `takenAt` is null.
- `object DecodeSize { fun target(width: Int, height: Int, maxEdge: Int = 1920): Pair<Int, Int> }` keeps the aspect ratio and never upscales.

Steps:
- [ ] **Step 1: Write the failing tests.**
  - `newestPutsUndatedLast`
  - `randomIsSeeded` (same seed gives the same plan)
  - `pairsPortraits` (L P1 L P2 P3 gives `[L, Duo(P1,P2), L, P3]`)
  - `singleModeNeverPairs`
  - `nightWrapsMidnight` (23:00–02:00 contains 01:00, not 03:00)
  - `nightDefaultExcludesSeven`
  - `cornersCycle`
  - `clockOffsetsStayWithin32AndChangeEveryMinute`
  - `captionWithAndWithoutDate`
  - `targetSizeCapsLongEdge` (8000×6000 gives 1920×1440; 6000×8000 gives 1440×1920; 1000×800 unchanged)
- [ ] **Step 2:** Run `.\gradlew :core:test`. Expected: FAIL.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Run `.\gradlew :core:test`. Expected: PASS.
- [ ] **Step 5:** Commit `Add slideshow planning and burn-in guard`.

### Task 8: Icon set as Android drawables

The icon set belongs to the design system, so its drawables live in `:designsystem`. Components use the `ui_*` icons directly, and `:app` reaches the rest through the merged resources.

**Files:**
- Create: `icons/tools/build_drawables.py`, `icons/tools/test_build_drawables.py`.
- Generated and committed:
  - `designsystem/src/main/res/drawable/ic_set_<name>.xml`, one for each of the 28 SVGs.
  - `designsystem/src/main/res/values/icon_set.xml`.
  - `designsystem/src/main/assets/icon_packages.json`, a copy of `icons/packages.json`.
- Modify: `icons/README.md` (add step 4 of "Adding an icon": run the tool).

**Interfaces (Python):**
- `svg_to_vector(svg_text: str) -> str`. It returns
  `<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24">`
  with one `<path android:fillColor="#FFFFFFFF" android:pathData="…"/>` per SVG `<path>`. It adds `android:fillType="evenOdd"` where the path or the SVG has `fill-rule="evenodd"`. It raises `ValueError` if the viewBox is not `0 0 24 24` or if there is no path.
- `main(svg_dir, res_dir, assets_dir, packages_json)` writes:
  - the drawables;
  - `icon_set.xml`, holding `<string-array name="icon_set_names">` (names sorted) and `<array name="icon_set_drawables">` (`@drawable/ic_set_<name>`, same order);
  - the JSON copy.
  
  It fails if `packages.json` names an icon that has no SVG.
- Run it as `python -I icons/tools/build_drawables.py` from the repository root, with default paths.

Steps:
- [ ] **Step 1: Write the failing tests.**
  - `convertsSinglePath`
  - `evenOddBecomesFillType`
  - `rejectsOtherViewBox`
  - `rejectsNoPath`
  - `realSetHas28AndMatchesPackages`: run `main` into a temp dir on the real `icons/`, and expect 28 drawables, matching names, and every `packages.json` value present.
- [ ] **Step 2:** Run `python -I -m unittest discover -s icons/tools`. Expected: FAIL.
- [ ] **Step 3:** Implement, then run the tool to generate the files.
- [ ] **Step 4:** Run the unittest command (expected: PASS) and `.\gradlew :designsystem:assembleDebug` (expected: SUCCESS, since aapt validates every `pathData`).
- [ ] **Step 5:** Commit `Add icon set drawables and tool`.

### Task 9: Design system foundations (`:designsystem`)

**Files:**
- Create fonts by copying these local files:
  - `ds res/font/bricolage_grotesque.ttf` from the font's `BricolageGrotesque[opsz,wdth,wght].ttf`.
  - `rethink_sans_medium.ttf`, `rethink_sans_semibold.ttf`, `rethink_sans_bold.ttf` from the font's `RethinkSans-{Medium,SemiBold,Bold}.ttf`.
  - `designsystem/src/main/assets/licenses/OFL.txt` from `…\bricolagegrotesque\OFL.txt`.
- Create the thumbnails: `designsystem/src/main/res/drawable-nodpi/thumb_{nero,aurora,nebulosa,matrice}.png`. Export the FigCraft components `Thumb/Nero`, `Thumb/Aurora`, `Thumb/Nebulosa`, `Thumb/Matrice` (248 × 140, Components page) at 1×, with the FigCraft export tool.
- Create: `ds:/LauncherColors.kt`, `ds:/Dimens.kt`, `ds:/LauncherType.kt`, `ds:/LauncherTheme.kt`, `ds:/Motion.kt`.
- Test: `ds:test/LauncherThemeTest.kt`.

**Interfaces:**
- `object LauncherColors`: the `ColorTokens` as Compose `Color`s, with the same names.
- `fun Argb.toColor(): Color`.
- `data class AppColors(val brand: Color, val container: Color, val shape: Color, val onShape: Color, val text: Color)`, with `fun AppPalette.toColors(): AppColors` and `val NeutralAppColors = AppColors(ContentPrimary, SurfaceContainer, SurfaceShape, ContentIcon, ContentPrimary)` for use before the palette loads.
- The State collection as functions of `focused`. Each is `(rest → focus)`:

  | Function | Rest → Focus |
  |---|---|
  | `stateTile(f)` | `SurfaceContainer → FocusSurface` |
  | `stateOnTile(f)` | `ContentSecondary → FocusOnSurface` |
  | `stateLine(f)` | `ContentIcon → FocusOnSurface` |
  | `stateToolbarItem(f)` | `SurfaceContainerHigh → FocusSurface` |
  | `stateOnToolbarItem(f)` | `ContentToolbar → FocusOnSurface` |
  | `stateOnMenu(f)` | `ContentPrimary → FocusOnSurface` |

  The switch colours:

  | Part | Rest | Focus |
  |---|---|---|
  | on track | `ContentPrimary` | `FocusOnSurface` |
  | on thumb | `FocusOnSurface` | `FocusSurface` |
  | off track | `SurfaceShape` | `FocusMuted` |
  | off thumb | `ContentSecondary` | `ContentSecondary` |

- `object Dimens { Margin = 120.dp; Gap = 14.dp; Inset = 8.dp; RadiusCard = 40.dp; RadiusPill = 34.dp; RadiusMenu = 28.dp }`
- `object LauncherType` holds `TextStyle`s with these exact values. "Bricolage" means the variable font with `FontVariation.weight(w)`, and `opsz` = min(size, 96).

  | Style | Font | Weight | Size | Line height | Tracking |
  |---|---|---|---|---|---|
  | `Clock` | Bricolage | 700 | 104 | 104 | −3 |
  | `AppName` | Bricolage | 700 | 76 | 79.8 | −2 |
  | `ScreenTitle` | Bricolage | 700 | 64 | 67.2 | −2 |
  | `SectionTitle` | Bricolage | 700 | 44 | normal | −1 |
  | `ScreensaverTime` | Bricolage | 700 | 72 | 72 | −2 |
  | `AmbientClock` | Bricolage | 600 | 220 | 220 | −8 |
  | `Date` | Rethink Sans | 500 | 26 | normal | 0 |
  | `Secondary` | Rethink Sans | 500 | 24 | normal | 0 |
  | `Menu` | Rethink Sans | 500 | 26 | normal | 0 |
  | `Toolbar` | Rethink Sans | 600 | 23 | normal | 0 |
  | `Tile` | Rethink Sans | 500 | 22 | normal | 0 |

- `@Composable fun LauncherTheme(content: @Composable () -> Unit)` provides `LocalDensity = Density(displayMetrics.widthPixels / 1920f, 1f)`, `LocalContentColor = ContentPrimary` and the tv-material `MaterialTheme` with a black colour scheme.
- `object LauncherMotion`:
  - `fun <T> spring() = spring<T>(dampingRatio = 0.8f, stiffness = 380f)`, a little overshoot like `cubic-bezier(.3,1.12,.6,1)`.
  - `const val COLOR_FADE_MS = 250` (cards) and `BACKGROUND_FADE_MS = 600`.

Steps:
- [ ] **Step 1: Write the failing tests** (Robolectric, `@Config(qualifiers = "w960dp-h540dp-xhdpi")`, which is 1920 × 1080 px):
  - `designUnitIsOnePixel`: `Box(Modifier.size(100.dp))` inside `LauncherTheme` measures 100 px.
  - `clockLineHeightIs104`: the Text layout height of `"21:47"` in `Clock` is 104 px ± 1.
- [ ] **Step 2:** Run `.\gradlew :designsystem:testDebugUnitTest`. Expected: FAIL.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Run `.\gradlew :designsystem:testDebugUnitTest`. Expected: PASS.
- [ ] **Step 5:** Commit `Add design tokens, type and theme`.

### Task 10: Design system components (`:designsystem`)

**Files:**
- Create: `ds:/components/{IconSource.kt, AppIcon.kt, AppCard.kt, AddCard.kt, Clock.kt, Toolbar.kt, GridTile.kt, AppMenu.kt, SettingRow.kt, LauncherSwitch.kt, BackgroundOption.kt, IconPreview.kt, PickerSheet.kt, InfoBox.kt, PhotoCaption.kt, AmbientClock.kt}`.
- Test: `ds:test/components/ComponentsTest.kt`.

**Interfaces.** Every focusable component is built on the tv-material `Surface(onClick, onLongClick, …)`. Each sets `scale = ClickableSurfaceDefaults.scale(focusedScale = 1f)`, no border and no glow, its colours from the State functions, and reads focus from its own interaction source. Sizes are FigCraft px (see the Components page).

- **`IconSource`**: `sealed interface IconSource { data class Glyph(val vector: ImageVector); data class Picture(val bitmap: ImageBitmap); data class Letter(val letter: String) }`.
- **`AppIcon(source, size: Dp, glyphColor: Color, backColor: Color)`**:
  - Glyph is tinted `glyphColor`.
  - Picture is untinted and clipped to a circle.
  - Letter is a disc of `glyphColor` with the letter in `backColor`: Rethink Sans 700, 0.45 × size.
- **`AppCard(name, lastUsed: String?, icon, colors: AppColors, moving: Boolean, onClick, onLongClick, modifier)`**:
  - Height 360, radius 40.
  - Width springs from 172 (rest) to 640 (focused or moving).
  - Fill is `SurfaceContainer` at rest and `colors.container` when focused.
  - The shape morphs between a rest circle of 104 at (34, 128) and a focus squircle of 200 with radius 64 at (52, 80): size and corner radius are animated together. Its colour goes from `SurfaceShape` to `colors.shape`.
  - The glyph is 56 at (58, 152) at rest and 104 at (100, 128) when focused, coloured `ContentIcon` → `colors.onShape`.
  - The name is at (290, 118) in `AppName`, colour `colors.text`, one line, ellipsis, width 330, shown only when focused.
  - Below it, at (290, 212) in `Secondary`: `"Ultimo uso · $lastUsed"` when `lastUsed != null`, or `"← →  Sposta"` when moving.
  - Moving adds a 3 px stroke in `colors.shape` and `Modifier.dropShadow(RoundedCornerShape(40), Shadow(radius = 56.dp, color = colors.brand))`.
- **`AddCard(label, onClick, modifier)`**:
  - Rest: 172 × 360, dashed 2 px stroke in `ContentSecondary` (dash 10/5), plus (`ic_set_ui_plus`) 46 tinted `ContentIcon`.
  - Focus: 360 × 360, fill `FocusSurface`, plus and label (`Toolbar` style) in `FocusOnSurface`, gap 18.
  - Radius 40.
- **`Clock(time, date)`**: a column with gap 12: `Clock` style in primary, then `Date` style in secondary.
- **`Toolbar(content: @Composable RowScope.() -> Unit)`**: radius 42, padding 8, gap 6, fill `SurfaceContainerHigh`.
- **`ToolbarItem(icon: ImageVector, label, onClick)`**:
  - Rest is a 68 × 68 circle with a 30 icon.
  - Focus is a pill (padding 19, 26, 19, 22; gap 12) showing the label in `Toolbar` style.
- **`GridTile(label, icon, onClick, onLongClick)`**:
  - 204 × 196, radius 28, padding top 34 / sides 12 / bottom 24, gap 16.
  - Icon 64 in `stateLine`; label in `Tile` style, `stateOnTile`, at most 2 lines, centred.
- **`AppMenu(title, icon: IconSource, modifier, items: @Composable ColumnScope.() -> Unit)`**:
  - Width 492, radius 32, padding 16, fill `SurfaceContainerHigh`, shadow black at 80 % (y 24, radius 64).
  - Header: 460 × 68, padding 12, 24, 16, 24, icon 40, title in `Menu` style. Items follow with gap 4.
- **`MenuItem(icon: ImageVector, label, selected = false, onClick)`**:
  - 460 × 70, radius 20, padding 18 / 24, gap 18, icon 32.
  - Fill: none at rest, `FocusSurface` when focused, `SurfaceShape` when selected. Content colour is `stateOnMenu`.
- **`enum RowKind { VALUE, SWITCH, INFO }`** and **`SettingRow(label, value: String?, kind, checked = false, onClick = {})`**:
  - 1080 wide, height 74 (76 with a switch), radius 24, padding 20, 28, 20, 32, gap 20.
  - Label in `Menu` style with `stateOnMenu`; value in `Secondary` with `stateOnTile`.
  - VALUE adds a 28 chevron (`R.drawable.ic_set_ui_chevron`); SWITCH adds a `LauncherSwitch`.
  - INFO is **not focusable** and has no chevron.
- **`LauncherSwitch(checked, focused)`**:
  - Track 60 × 36, radius 18.
  - On: thumb 28 at (28, 4). Off: thumb 20 at (8, 8).
  - `semantics { stateDescription = if (checked) "On" else "Off" }`.
- **`BackgroundOption(label, preview: Painter, selected, onClick)`**:
  - 268 × 203, radius 26, padding 10, gap 12.
  - Preview 248 × 140, radius 18, 1.5 px `SurfaceShape` stroke.
  - Label in `Secondary`.
  - Fill: none at rest, `SurfaceShape` when selected, `FocusSurface` when focused.
- **`IconPreview(icon: IconSource)`**: an 88 disc of `SurfaceShape` with a 44 icon in `ContentIcon`.
- **`PickerSheet(title, description, onDismiss, content: @Composable ColumnScope.() -> Unit)`**:
  - A full-screen overlay. The scrim is black at 60 %.
  - The sheet is 620 × 1080 at x 1300, radius 32 on the left corners only, padding 96, 40, 40, 40, gap 8, fill `SurfaceContainerHigh`, shadow black at 80 % (x −24, radius 80).
  - It springs in from x 1920.
  - Title in `SectionTitle`, description in `Secondary` (secondary colour), then a 20 gap, then the content.
  - Back calls `onDismiss`.
- **`ChoiceRow(label, checked, onClick)`**:
  - 540 × 74, radius 20, padding 20 / 24, gap 18.
  - Radio 28: a 2.5 ring, plus a 12 dot when checked.
  - Fill `stateToolbarItem`, content `stateOnMenu`.
- **`InfoBox(icon: ImageVector, text)`**: 1080 wide, padding 22 / 28, gap 20, radius 24, fill `SurfaceContainer`, icon 32 and text in `Secondary`, both in `ContentSecondary`.
- **`PhotoCaption(time, details)`**: a column with gap 8: `ScreensaverTime`, then `Secondary`, both in `ContentPrimary`.
- **`AmbientClock(time, date)`**: a column with gap 4: `AmbientClock` in primary, then `Date` in secondary.

Steps:
- [ ] **Step 1: Write the failing tests** (Robolectric, 1920 × 1080 qualifiers as in Task 9):
  - `appCardGrowsWhenFocused`: width 172, then 640 after `requestFocus` and idle.
  - `appCardLongClick`: `performSemanticsAction(SemanticsActions.OnLongClick)` calls `onLongClick`.
  - `longNameStaysOnOneLine`: a 60-character name, focused; the card width stays 640 and the name node is at most 80 high.
  - `addCardShowsLabelOnlyWhenFocused`
  - `infoRowIsNotFocusable`: a VALUE row above an INFO row; after D-pad down, the VALUE row still has focus.
  - `switchStateDescription`
  - `pickerBackCallsDismiss`: `pressKey(Key.Back)`.
- [ ] **Step 2:** Run `.\gradlew :designsystem:testDebugUnitTest`. Expected: FAIL.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Run `.\gradlew :designsystem:testDebugUnitTest`. Expected: PASS.
- [ ] **Step 5:** Commit `Add design system components`.

### Task 11: Platform data (`:app`)

**Files:**
- Create: `app:/data/{AppRepository.kt, AppLauncher.kt, UsageRepository.kt, IconSet.kt, AppFilterParser.kt, IconRepository.kt, Graph.kt}`.
- Modify `app/src/main/AndroidManifest.xml`:
  - `<queries>`: intents MAIN + LEANBACK_LAUNCHER, MAIN + LAUNCHER, MAIN + HOME, and actions `org.adw.launcher.THEMES` and `com.novalauncher.THEME`.
  - `uses-permission` `PACKAGE_USAGE_STATS` (`tools:ignore="ProtectedPermissions"`) and `REQUEST_DELETE_PACKAGES`.
- Modify `app:/LauncherApplication.kt` to add `val graph by lazy { Graph(this) }`.
- Test: `app:test/data/{AppRepositoryTest.kt, AppLauncherTest.kt, UsageRepositoryTest.kt, IconSetTest.kt, AppFilterParserTest.kt}`.

**Interfaces:**
- Consumes `AppEntry`, `IconResolver`, `IconPackIndex`, `IconChoice`, `LauncherSettings`, `SettingsStore`, `Argb`, `AppPalette`, `IconSource`.
- `class AppRepository(context: Context, scope: CoroutineScope)`:
  - `val apps: StateFlow<List<AppEntry>>` (every launchable app, unfiltered).
  - `val homeActivityPackages: StateFlow<Set<String>>`.
  - `fun refresh()`, `fun close()`.
  - It queries MAIN + LEANBACK_LAUNCHER, then MAIN + LAUNCHER for packages with no leanback activity, with labels from `loadLabel`.
  - It refreshes on a dynamic receiver for `PACKAGE_ADDED`, `PACKAGE_REMOVED` and `PACKAGE_CHANGED` (data scheme `package`).
- `class AppLauncher(context: Context)`:
  - `fun launch(pkg: String): Boolean` uses the leanback launch intent, else the launch intent, with `FLAG_ACTIVITY_NEW_TASK`. It returns false when there is no intent or on `ActivityNotFoundException`.
  - `fun openAppInfo(pkg)` uses `ACTION_APPLICATION_DETAILS_SETTINGS`; `fun uninstall(pkg)` uses `ACTION_DELETE` with `package:` URI; `fun openSystemSettings()` uses `Settings.ACTION_SETTINGS`.
- `class UsageRepository(context: Context) { suspend fun lastUsed(): Map<String, Long> }`: `queryAndAggregateUsageStats` over the last 30 days on IO. It returns empty when the `GET_USAGE_STATS` appop is not allowed or on `SecurityException`.
- `object IconSet`:
  - `fun drawables(res: Resources): Map<String, Int>`, from the two arrays in `:designsystem`'s resources (merged into the app).
  - `fun packages(assets: AssetManager): Map<String, String>`, from `icon_packages.json` via `org.json`.
- `object AppFilterParser { fun items(parser: XmlPullParser): Sequence<Pair<String, String>> }`: `<item component=… drawable=…>`.
- `class IconRepository(context: Context, setDrawables: Map<String, Int>, resolver: IconResolver)`:
  - `fun installedPacks(): List<Pair<String, String>>` gives (package, label) for the two theme actions.
  - `fun pack(pkg: String?): IconPackIndex?` reads `res/xml/appfilter` from the pack's resources, else `assets/appfilter.xml`; it is cached per package and returns null on error.
  - `fun source(app: AppEntry, settings: LauncherSettings): IconSource`:
    - `SetIcon` → `Glyph(ImageVector.vectorResource(null, res, id))`.
    - `PackIcon` → `Picture`, from the pack drawable at 128 px.
    - `AppIcon` → `Picture`, from the activity icon at 128 px.
    - `Monogram` → `Letter`.
  - `suspend fun brand(app: AppEntry): Argb?`: Palette from the activity banner, else the application banner, else the activity icon, scaled to at most 96 px; `vibrantSwatch ?: dominantSwatch`. Cached per package and `lastUpdateTime`; returns null when there is no swatch.
- `class Graph(context: Context)` holds:
  - `settingsStore` (DataStore file `launcher.preferences_pb` via `PreferenceDataStoreFactory`)
  - `apps`, `launcher`, `usage`, `icons`
  - `appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)`

Steps:
- [ ] **Step 1: Write the failing tests** (Robolectric SDK 30):
  - `listsLeanbackAndLauncherApps`: `ShadowPackageManager` resolve infos of both kinds both appear (filtering is `AppCatalog`'s job).
  - `refreshesOnPackageRemoved`
  - `launchReturnsFalseWhenNoIntent`
  - `usageEmptyWithoutPermission`
  - `iconSetLoadsAll28`
  - `appFilterParserReadsItems`: `Xml.newPullParser()` on a string with three items, one malformed, which is still returned and filtered later by `IconPackIndex`.
- [ ] **Step 2:** Run `.\gradlew :app:testDebugUnitTest`. Expected: FAIL.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Run `.\gradlew :app:testDebugUnitTest`. Expected: PASS.
- [ ] **Step 5:** Commit `Add app, usage and icon data`.

### Task 12: Home screen

**Files:**
- Create:
  - `app:/ui/LauncherViewModel.kt`, `app:/ui/Navigation.kt`, `app:/ui/LauncherRoot.kt`, `app:/ui/ClockTicker.kt`
  - `app:/ui/home/{HomeScreen.kt, HomeCard.kt, HomeMenu.kt}`
  - `app/src/main/res/values/strings.xml` entries for the home.
- Modify: `app:/MainActivity.kt`. It does `setContent { LauncherTheme { LauncherRoot(vm) } }`; `onNewIntent` with `CATEGORY_HOME` calls `vm.onHomePressed()`; `onResume` calls `vm.onResume()`.
- Test: `app:test/ui/home/HomeScreenTest.kt`.

**Interfaces:**
- Consumes `Graph` and the Task 10 components.
- `data class HomeCard(val packageName: String, val label: String, val icon: IconSource, val colors: AppColors, val brand: Argb?, val lastUsed: String?)`
- `data class GridItem(val packageName: String, val label: String, val icon: IconSource, val onHome: Boolean)`
- `sealed interface Screen { data object Home; data object AllApps; data object AddToHome; data class Settings(val section: SettingsSection) }` and `enum class SettingsSection { HOME, BACKGROUND, ICONS, SCREENSAVER, ABOUT }`.
- `sealed interface HomeFocus { data object First; data class Card(val packageName: String); data object AddCard; data object AllAppsButton; data object SettingsButton }`: where focus lands when the home appears.
- `class LauncherViewModel(graph: Graph) : ViewModel`:
  - `val screen: StateFlow<Screen>`, `val homeFocus: StateFlow<HomeFocus>`, and `fun navigate(to: Screen, focus: HomeFocus = HomeFocus.First)`. Navigation state lives here so that intents (Home, the screensaver settings link) can drive it.
  - `val settings: StateFlow<LauncherSettings>`
  - `val homeCards: StateFlow<List<HomeCard>>`: home apps that are installed. Uninstalled ones are pruned with `HomeList.prune` and the pruned list is written back.
  - `val catalog: StateFlow<List<GridItem>>`: `AppCatalog.visible`, ordered by `allAppsOrder`.
  - `val homeSignal: StateFlow<Int>`
  - `fun onHomePressed()`, `fun onResume()`, `fun launch(pkg)`, `fun addToHome(pkg)`, `fun removeFromHome(pkg)`, `fun moveHome(from: Int, to: Int)`, `fun openAppInfo(pkg)`, `fun uninstall(pkg)`, `fun openSystemSettings()`, `fun updateSettings(transform: (LauncherSettings) -> LauncherSettings)`.
  - `onHomePressed()` navigates to `Home` with `HomeFocus.First` and increments `homeSignal`.
  - `lastUsed` is formatted with `LastUsedText`, and is null when `showLastUsed` is off or there is no data.
  - `colors` is `AppPalette.from(brand).toColors()`, or `NeutralAppColors` while the brand is unknown or null.
- `fun minuteTicker(): Flow<ZonedDateTime>` emits now, then on every minute boundary.
- `@Composable fun HomeScreen(cards: List<HomeCard>, time: String, date: String, initialFocus: HomeFocus, homeSignal: Int, onLaunch: (String) -> Unit, onAdd: () -> Unit, onAllApps: () -> Unit, onSettings: () -> Unit, onMove: (from: Int, to: Int) -> Unit, onRemove: (String) -> Unit, onAppInfo: (String) -> Unit, onFocusChanged: (HomeCard?, centre: Offset?) -> Unit)`
- `LauncherRoot` shows `vm.screen`. Task 15 adds the background layer under it.

**Behaviour** (frames `Home · app focused`, `· toolbar focused`, `· menu della app`, `· sposta`, `· vuota`):
- **Layout**
  - `Clock` at (116, 84).
  - `Toolbar` right-aligned to x 1804 at y 96, with Tutte le app (`ui_apps`) and Impostazioni (`ui_settings`).
  - The row at (120, 580): `LazyRow`, gap 14, the cards, then the `AddCard` labelled "Aggiungi un’app".
- **First focus** follows `initialFocus`. `First` is the first card, or the Add card when the home is empty. A `Card` whose app is gone falls back to `First`. When the home is empty, the hint "Aggiungi le app che usi di più: le trovi qui, nell’ordine che preferisci." sits at (120, 500) in `Secondary`. Opening another screen from the home stores the focused card as `HomeFocus.Card` for the way back.
- **D-pad:** ↑ from the row goes to the toolbar (its last focused item, by default Tutte le app). ↓ from the toolbar returns to the row. OK launches.
- **Menu:** a long press opens the `AppMenu`. Its left edge is at the card's x and its bottom 32 px above the row, as at (306, 226) in the frame. Items: Sposta (`ui_move`), Rimuovi dalla home (`ui_remove`), Info app (`ui_info`). Back closes it.
- **Sposta:** the card is `moving`. ←/→ swap it with its neighbour, but never past the Add card. OK calls `onMove(start, end)` once; Back restores the original order. The hint "← → sposta   ·   OK conferma   ·   Indietro annulla" sits at (120, 970).
- **Home signal:** a change closes the menu, cancels Sposta and focuses the first card.

Steps:
- [ ] **Step 1: Write the failing tests** (Robolectric, `HomeScreen` with fake cards and recording callbacks):
  - `firstRunFocusesAddCard`
  - `rightMovesFocusAlongRow`
  - `upGoesToToolbarAndDownReturns`
  - `okLaunchesFocusedApp`
  - `longPressOpensMenuWithThreeItems`
  - `moveThenOkReorders`: card 1, Sposta, → then OK gives `onMove(1, 2)`.
  - `moveThenBackKeepsOrder`: no `onMove`.
  - `removesCardWhenAppUninstalled`: recompose without the focused card; focus is on a neighbour.
  - `homeSignalCancelsMoveAndClosesMenu`
- [ ] **Step 2:** Run `.\gradlew :app:testDebugUnitTest`. Expected: FAIL.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Run `.\gradlew :app:testDebugUnitTest`. Expected: PASS. Also install the debug build, start it with `am start`, and take a screenshot with `adb exec-out screencap -p > %TEMP%\home-empty.png`. Compare it with `mockups/home-empty.png`.
- [ ] **Step 5:** Commit `Add home screen`.

### Task 13: Tutte le app and Aggiungi alla home

**Files:**
- Create: `app:/ui/apps/{AppGrid.kt, AllAppsScreen.kt, AddToHomeScreen.kt}` and their strings.
- Modify: `app:/ui/LauncherRoot.kt` to add the routes.
- Test: `app:test/ui/apps/AppsScreensTest.kt`.

**Interfaces:**
- Consumes `GridItem` and the `LauncherViewModel` actions.
- `@Composable fun AllAppsScreen(items: List<GridItem>, onLaunch, onAddToHome, onRemoveFromHome, onAppInfo, onUninstall, onBack)`
- `@Composable fun AddToHomeScreen(items: List<GridItem>, onAdd: (String) -> Unit, onBack: (lastAdded: String?) -> Unit)`

**Behaviour** (frames `Tutte le app`, `· app menu`, `Aggiungi alla home`):
- **Shared layout:** title at (120, 92) in `ScreenTitle`; subtitle at (122, 178) in `Secondary`, secondary colour. The grid at (120, 260) has 7 fixed columns of 204, gaps of 14, and rows 210 apart.
- **Tutte le app**
  - Subtitle "%d app".
  - OK launches.
  - Long press opens the `AppMenu` at the tile's right + 24 and top − 40, as at (566, 430). If it would pass x 1800, it goes to the tile's left instead.
  - Menu items: Aggiungi alla home (`ui_star`) or Rimuovi dalla home (`ui_remove`), then Info app (`ui_info`), then Disinstalla (`ui_trash`).
  - Back returns to the home with `HomeFocus.AllAppsButton`.
- **Aggiungi alla home**
  - Only apps not on the home. Subtitle "%d app non ancora in home · OK per aggiungere".
  - OK adds the app to the end of the home. Its tile leaves the grid and focus moves to the next tile, or the previous one if it was last.
  - When the grid empties, or on Back, it returns to the home with `HomeFocus.Card(lastAdded)`, or `HomeFocus.AddCard` if none was added.

Steps:
- [ ] **Step 1: Write the failing tests:**
  - `gridMovesFourWays`
  - `subtitleCountsApps`
  - `menuOffersRemoveForHomeApp`
  - `menuOffersAddForOtherApp`
  - `addRemovesTileAndKeepsFocusInGrid`
  - `addingLastAppReturnsHome`
- [ ] **Step 2:** Run `.\gradlew :app:testDebugUnitTest`. Expected: FAIL.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Run `.\gradlew :app:testDebugUnitTest`. Expected: PASS. On the Shield, with the debug build, add four or five apps through the + card. Screenshot the home, Tutte le app with its menu, and Aggiungi alla home, and compare them with `mockups/home.png`, `all-apps-menu.png` and `add-to-home.png`.
- [ ] **Step 5:** Commit `Add all-apps and add-to-home grids`.

### Task 14: Impostazioni (Home, Sfondo, Icone, Informazioni)

**Files:**
- Create: `app:/ui/settings/{SettingsScreen.kt, SectionHome.kt, SectionBackground.kt, SectionIcons.kt, SectionAbout.kt, Picker.kt, LicensesSheet.kt}` and their strings.
- Modify: `LauncherViewModel`, adding the members below.
- Test: `app:test/ui/settings/SettingsScreenTest.kt`.

**Interfaces:**
- `data class AboutInfo(val version: String, val device: String, val storage: String, val installedApps: Int)`:
  - version is `"<versionName> · <month year of lastUpdateTime>"`.
  - device is `"<Build.MODEL> · Android <release>"`.
  - storage is `"<free> su <total>"` via `ByteText` on `StatFs(Environment.getDataDirectory())`.
- New `LauncherViewModel` members: `val iconPacks: StateFlow<List<Pair<String, String>>>`, `val about: StateFlow<AboutInfo>`, `val iconPreview: StateFlow<List<IconSource>>`. The preview is up to 10 icons: the home apps, else the first catalogue apps, resolved with the current settings.
- `@Composable fun SettingsScreen(section: SettingsSection, state: SettingsUiState, homeSignal: Int, onSection: (SettingsSection) -> Unit, onUpdate: ((LauncherSettings) -> LauncherSettings) -> Unit, onShieldSettings: () -> Unit, onBack: () -> Unit, screensaver: @Composable () -> Unit)`. The `screensaver` slot is filled by Task 17. `SettingsUiState` bundles settings, `iconPacks`, `about`, `iconPreview` and the home count.
- `@Composable fun <T> Picker(title, description, options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, onDismiss: () -> Unit)`: a `PickerSheet` of `ChoiceRow`s. It focuses the selected option first; OK selects and closes; Back closes.

**Layout** (frames `Impostazioni · home|sfondo|icone|informazioni`, `· icone · pacchetto`):
- Title "Impostazioni" at (120, 92).
- Sidebar at (104, 220), width 460, gap 6, holding `MenuItem`s: Home (`ui_home`), Sfondo (`ui_sparkle`), Icone (`ui_apps`), Salvaschermo (`ui_image`), Informazioni (`ui_info`).
- Then a 25-high divider (a 1 px line in `SurfaceShape`, centred, inset 24), then Impostazioni dello Shield (`ui_settings`).
- The open section's item is `selected`.
- Panel at (660, 212), width 1080: section title (`SectionTitle`), description (`Secondary`, secondary colour), a gap of 12, then rows with gap 8.

**Focus:**
- Settings open on the sidebar item of `section`.
- Moving focus in the sidebar switches the section.
- → enters the first focusable row; ← returns to the selected sidebar item.
- Back from a row goes to the sidebar; Back from the sidebar closes settings, back to the home with `HomeFocus.SettingsButton`.
- A change of `homeSignal` closes any picker.

**Rows** (exact text):
- **Home.** Description: "Le app le aggiungi, togli e sposti dalla home: tieni premuto OK su una app."
  - App nella home: INFO, the count.
  - Mostra «Ultimo uso»: SWITCH.
  - Formato dell’orologio: VALUE. Picker "24 ore" / "12 ore", with "Come appare l’ora nella home e nel salvaschermo."
  - Ordine di Tutte le app: VALUE. Picker "Alfabetico" / "Usate di recente", with "Come sono ordinate le app in Tutte le app."
  - Mostra le app di sistema: SWITCH.
- **Sfondo.** Description: "Si muove dietro la home e prende il colore dell’app in focus. Si ferma quando apri un’app."
  - Four `BackgroundOption`s in a row: Nero, Aurora, Nebulosa, Matrice. OK selects.
  - Intensità: VALUE. Picker "Bassa" / "Media" / "Alta", with "Quanto è luminoso lo sfondo."
  - Colore dall’app in focus: SWITCH.
  - Both rows are hidden while Nero is selected.
- **Icone.** Description: "Prima il set del launcher, poi un pacchetto di icone installato, poi l’iniziale del nome."
  - A preview strip: a 1080 × 120 frame, padding 16, gap 14, radius 28, fill `SurfaceContainer`, of `IconPreview`s.
  - Stile: picker "Set del launcher" / "Icone delle app", with "Le icone del launcher sono monocromatiche e uniformi; quelle delle app sono le originali."
  - Pacchetto di icone installato: picker "Nessuno" plus the installed packs. Its description is "Pacchetti installati sullo Shield, nel formato di Nova e ADW." When there are none, it adds " Per ora non ce n’è nessuno: puoi installarne uno dal Play Store."
  - Se manca un’icona: picker "Iniziale del nome" / "Icona dell’app", with "Cosa mostrare per un’app senza icona nel set né nel pacchetto."
- **Informazioni.** Description: "Il launcher e lo Shield."
  - INFO rows: Versione, Dispositivo, Spazio libero, App installate.
  - Licenze: VALUE "Icone, font, codice". It opens `LicensesSheet`, a `PickerSheet` titled "Licenze" with four text paragraphs in `Secondary`:
    1. "Icone delle app: Simple Icons, CC0 1.0. I marchi restano dei loro proprietari."
    2. "Icone di sistema: disegnate su Material Symbols, Apache 2.0."
    3. "Font: Bricolage Grotesque e Rethink Sans, SIL Open Font License 1.1."
    4. "Codice: AndroidX e Kotlin, Apache 2.0."
- **Impostazioni dello Shield** calls `onShieldSettings`.

Steps:
- [ ] **Step 1: Write the failing tests:**
  - `sidebarFocusSwitchesSection`
  - `rightEntersRowsLeftReturns`
  - `pickerSelectsAndCloses`: Formato, then "12 ore", gives `clock == H12`.
  - `backFromPickerKeepsValue`
  - `backgroundRowsHiddenWhenNero`
  - `shieldSettingsEntryCallsCallback`
  - `homeSignalClosesPicker`
  - `backFromSidebarCallsOnBack`
- [ ] **Step 2:** Run `.\gradlew :app:testDebugUnitTest`. Expected: FAIL.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Run `.\gradlew :app:testDebugUnitTest`. Expected: PASS.
- [ ] **Step 5:** Commit `Add launcher settings screens`.

### Task 15: Animated backgrounds

**Files:**
- Create the shaders `app/src/main/assets/shaders/{common.glsl, aurora.frag, nebulosa.frag, matrice.frag}`. Port them verbatim from `prototypes/backgrounds.html`: `common` from lines 91–125, and the bodies from lines 128–183 (Aurora includes `AURORA`). Then:
  - add `uniform float uGain;` to `common.glsl`;
  - multiply the colour by `uGain` before `finish(…)` in each `main`.
- Create: `app:/ui/background/{BackgroundRenderer.kt, BackgroundView.kt, BackgroundLayer.kt}`, `core:/color/ColorFade.kt`.
- Modify:
  - the manifest: `<uses-feature android:glEsVersion="0x00020000" android:required="true"/>`;
  - `LauncherRoot`: the layer goes under the screens, and the root becomes transparent while a background runs;
  - `HomeScreen` callers, to feed the tint and focus point.
- Test: `core:test/color/ColorFadeTest.kt`, `app:test/ui/background/BackgroundLayerTest.kt`.

**Interfaces:**
- `class ColorFade(private val durationMs: Long = 600)` with `fun target(tint: BackgroundTint, nowMs: Long)` and `fun current(nowMs: Long): BackgroundTint`. It is linear per channel, and a retarget starts from the current mix.
- `class BackgroundRenderer(assets: AssetManager, kind: Background) : GLSurfaceView.Renderer`:
  - ES 2.0, a full-screen two-triangle quad, and the vertex shader from the prototype (line 214).
  - Uniforms: `uRes` = (960, 540); `uTime` = seconds since start + 40; `uC1..3` from `ColorFade`; `uFocus`; `uPulse` = seconds since the focus last moved; `uGain`.
  - `fun setTint(t: BackgroundTint)`, `fun setFocus(x: Float, y: Float)` (shader space, via `ShaderPoint`), `fun setGain(g: Float)`. All are safe to call from the main thread.
- `class BackgroundView(context: Context, kind: Background) : GLSurfaceView`:
  - `setEGLContextClientVersion(2)`, `holder.setFixedSize(960, 540)`, `RENDERMODE_WHEN_DIRTY`.
  - A `Choreographer` callback requests a render on every second vsync (30 fps) while resumed.
  - In debug builds, every 120 frames it logs the average frame ms (timed around draw + `glFinish`) with tag `LauncherBg`.
- `@Composable fun BackgroundLayer(kind: Background, tint: BackgroundTint, focus: Pair<Float, Float>?, gain: Float, running: Boolean)`:
  - It composes nothing for `NERO`; otherwise an `AndroidView` of `BackgroundView`.
  - `running` is false off the home screen or when the activity is not resumed. That pauses the view, makes it invisible and shows black.
- **Tint:** the focused card's `BackgroundTint.from(brand)` when `tintFromApp` is on and a brand exists, else `BackgroundTint.Default`. Toolbar focus keeps the last tint and point.

Steps:
- [ ] **Step 1: Write the failing tests:**
  - `fadeStartsAtOldColour`
  - `fadeMidpointIsHalfway`
  - `fadeEndsAtTarget`
  - `retargetStartsFromCurrent`
  - `noViewForNero`: no `AndroidView` node, checked with a `testTag` on the view.
  - `shadersPresent`: each `.frag` in assets contains `void main` and `uGain`.
- [ ] **Step 2:** Run `.\gradlew :core:test :app:testDebugUnitTest`. Expected: FAIL.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Run the tests. Expected: PASS. Then on the Shield (debug build), check each background:
  - Select Aurora, Nebulosa and Matrice in turn, move along the home row, and check by screenshot that each looks like the prototype (open `prototypes/backgrounds.html` side by side).
  - Read `adb logcat -s LauncherBg`: the average must be ≤ 4 ms for each, Nebulosa first. If it is over, lower the fbm octaves in Nebulosa from 4 to 3 and measure again.
- [ ] **Step 5:** Commit `Add animated backgrounds`.

### Task 16: Screensaver

**Files:**
- Create: `app:/screensaver/{PhotoRepository.kt, PhotoDecoder.kt, ScreensaverContent.kt, DreamLifecycleOwner.kt, PhotoDreamService.kt, ScreensaverActivity.kt}`, `app/src/main/res/xml/dream.xml`.
- Modify the manifest. Since the modular refactor (2026-12-13) these components live in `:feature:screensaver`, package `io.github.andrianleah.shieldlauncher.feature.screensaver`; the names below are the current ones.
  - `READ_EXTERNAL_STORAGE` with `maxSdkVersion="32"`, and `READ_MEDIA_IMAGES`.
  - The service `.feature.screensaver.PhotoDreamService`: `exported="true"`, `permission="android.permission.BIND_DREAM_SERVICE"`, an intent-filter for `android.service.dreams.DreamService`, and meta-data `android.service.dream` → `@xml/dream`. `dream.xml` sets `android:settingsActivity` to `io.github.andrianleah.shieldlauncher/.feature.screensaver.ScreensaverSettingsLink`, which Task 17 creates.
  - The activity `.feature.screensaver.ScreensaverActivity`: `exported="false"`, theme `Theme.Launcher`, `excludeFromRecents`.
- Test: `app:test/screensaver/ScreensaverContentTest.kt`.

**Interfaces:**
- Consumes `Photo`, `Slide`, `SlideshowPlanner`, `NightWindow`, `BurnInGuard`, `PhotoCaptionText`, `DecodeSize`, `ClockText` and `LauncherSettings`.
- `class PhotoRepository(context: Context)`:
  - `companion const val RELATIVE_PATH = "Pictures/Salvaschermo/"`.
  - `fun hasPermission(): Boolean`.
  - `suspend fun photos(): List<Photo>`: the MediaStore images where `RELATIVE_PATH = ?`. Width and height are swapped for `ORIENTATION` 90 or 270; a `DATE_TAKEN` of 0 becomes null.
  - `suspend fun rescan(): Int`: lists `Environment.getExternalStoragePublicDirectory(DIRECTORY_PICTURES)/Salvaschermo`, runs `MediaScannerConnection.scanFile` on all files, waits for every callback (10 s timeout) and returns `photos().size`.
- `fun interface PhotoDecoder { suspend fun decode(uri: String): ImageBitmap? }`, implemented by `ImageDecoderPhotoDecoder(contentResolver)`. It uses `ImageDecoder` with `setTargetSize` from `DecodeSize.target` on `Dispatchers.IO`, and returns null on any exception (logged).
- `@Composable fun ScreensaverContent(photos: List<Photo>?, settings: LauncherSettings, decoder: PhotoDecoder, now: () -> ZonedDateTime, random: Random)`. A `photos` value of null means no permission.
- `class DreamLifecycleOwner : LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner` with `fun attachTo(view: View)` and `fun handle(event: Lifecycle.Event)`.
- `class PhotoDreamService : DreamService`:
  - `onAttachedToWindow`: `isInteractive = false`, `isFullscreen = true`, a `ComposeView` with `LauncherTheme { ScreensaverContent(…) }`.
  - Settings come from `graph.settingsStore` and photos from `PhotoRepository`, loaded once at start.
  - Lifecycle events are forwarded in `onDreamingStarted` and `onDreamingStopped`.
- `class ScreensaverActivity : ComponentActivity` shows the same content and finishes on any key.

**Behaviour** (frames `Screensaver · foto`, `· due verticali`, `· orologio`):
- **Clock only** when `photos` is null or empty, when every photo fails to decode, or when `nightClockOnly` and `NightWindow().contains(now)`.
  - `AmbientClock` at (560, 330) plus `BurnInGuard.clockOffset(minute)`.
  - Behind it, a 1100 × 760 radial glow (`SurfaceShape` → transparent) at (900, 120) that moves with the clock.
- **Otherwise slides** from `SlideshowPlanner.plan`, each for `photoSeconds`, with a fade through black: 500 ms out, then 500 ms in.
  - **Landscape:** full screen with `ContentScale.Crop`. Over the slide's duration it scales from 1.0 to 1.08 and drifts 2 %, in a direction that alternates every slide.
  - **`Duo`:** two 720 × 960 photos at (220, 60) and (980, 60), radius 40, Crop.
  - **Single portrait:** one 720 × 960 at (600, 60).
  - **Caption,** when `captions` is on: `PhotoCaption(time, PhotoCaptionText.details(…))` at the corner `BurnInGuard.cornerFor(index)`, 120 from the sides; bottoms at y 1080 − 120, tops at y 96. A 440-high black gradient (0 → 60 %) runs under the caption's edge.
  - **A photo that fails to decode** is skipped at once.
- Photos are tagged `testTag("photo")` and the clock `testTag("ambientClock")`.

Steps:
- [ ] **Step 1: Write the failing tests** (fake decoder, `mainClock` control):
  - `showsClockWhenNoPhotos` (null and empty)
  - `showsClockAtNight` (02:00, `nightClockOnly`)
  - `showsPhotoByDay`
  - `skipsUndecodablePhoto`: the first decode returns null and the second a bitmap; one "photo" node is shown right away.
  - `duoShowsTwoPhotos`
  - `captionHiddenWhenOff`
- [ ] **Step 2:** Run `.\gradlew :app:testDebugUnitTest`. Expected: FAIL.
- [ ] **Step 3:** Implement.
- [ ] **Step 4:** Run `.\gradlew :app:testDebugUnitTest`. Expected: PASS.
- [ ] **Step 5:** Commit `Add photo screensaver`.

### Task 17: Salvaschermo settings and the system delay

**Files:**
- Create:
  - `app:/data/ScreensaverSystemSettings.kt`, `app:/ui/settings/SectionScreensaver.kt` and their strings.
  - `app:/screensaver/ScreensaverSettingsLink.kt`: an activity with no UI, `exported="true"`. It starts `MainActivity` with `EXTRA_SETTINGS_SECTION = "SCREENSAVER"` and finishes. This is what the system's screensaver settings open.
- Modify:
  - the manifest: `WRITE_SETTINGS` (`tools:ignore="ProtectedPermissions"`) and the link activity;
  - `LauncherViewModel`: the members below;
  - `SettingsScreen` callers: fill the `screensaver` slot;
  - `MainActivity`: in `onCreate` and `onNewIntent`, an `EXTRA_SETTINGS_SECTION` calls `vm.navigate(Screen.Settings(SettingsSection.valueOf(it)))`.
- Test: `app:test/ui/settings/SectionScreensaverTest.kt`.

**Interfaces:**
- `class ScreensaverSystemSettings(context: Context)` with `fun canWrite(): Boolean`, `fun startDelayMs(): Long?` and `fun setStartDelayMs(ms: Long): Boolean`. It uses `Settings.System.SCREEN_OFF_TIMEOUT` unless Step 1 finds another key.
  - `val DELAYS` = 5, 10, 15 and 30 minutes and 1 hour, plus "Mai" = `Int.MAX_VALUE`.
- `sealed interface PhotoFolder { data object NoPermission; data object Empty; data class Ready(val count: Int) }`.
- New `LauncherViewModel` members:
  - `val photoFolder: StateFlow<PhotoFolder>`
  - `fun rescanPhotos()`, `fun onPhotoPermissionResult()`
  - `val startDelay: StateFlow<Long?>`, `val canWriteSystem: StateFlow<Boolean>`, `fun setStartDelay(ms: Long)`
  - `fun startScreensaverNow()`
- `@Composable fun SectionScreensaver(state: ScreensaverSectionState, onUpdate, onRequestPermission, onRescan, onSetDelay, onStartNow)`

**Rows** (exact text, frames `Impostazioni · salvaschermo`, `· cartella vuota`, `· avvia dopo`):
- **Description:** "Le foto vengono dalla cartella Pictures/Salvaschermo dello Shield."
- **When `Empty`,** an `InfoBox` (`ui_info`) replaces the description: "La cartella Pictures/Salvaschermo dello Shield è vuota: finché non aggiungi foto, il salvaschermo mostra solo l’orologio. Dal PC: adb push <cartella> /sdcard/Pictures/Salvaschermo". The rows Foto verticali and Avvia ora are hidden.
- **Cartella:** VALUE. Its value is "Pictures/Salvaschermo · %d foto", or "Vuota", or "Serve il permesso".
  - With `NoPermission`, OK requests the storage permission.
  - Otherwise OK opens a `PickerSheet` titled "Cartella", with the description "Le foto si aggiungono dal PC: adb push <cartella> /sdcard/Pictures/Salvaschermo" and one `ChoiceRow`-styled action, "Cerca di nuovo le foto". The action runs `rescanPhotos()` and closes the sheet.
- **Avvia dopo:** VALUE showing the current delay ("%d minuti", "1 ora", "Mai").
  - Picker "5 minuti" / "10 minuti" / "15 minuti" / "30 minuti" / "1 ora" / "Mai", with "Dopo quanto tempo senza usare il telecomando."
  - When `!canWriteSystem`, the sheet shows only the description plus " Per cambiarlo serve un permesso: dal PC, adb shell appops set io.github.andrianleah.shieldlauncher WRITE_SETTINGS allow", and no options.
- **Ogni foto resta:** picker "10 secondi" / "20 secondi" / "30 secondi" / "60 secondi", with "Quanto resta ogni foto prima della successiva."
- **Ordine:** picker "Casuale" / "Dalla più recente" / "Dalla più vecchia", with "In che ordine passano le foto."
- **Foto verticali:** picker "Due affiancate" / "Una alla volta", with "Le foto verticali da sole lasciano molto nero ai lati: affiancate ne mostrano due."
- **Ora e didascalia:** SWITCH.
- **Di notte solo l’orologio:** SWITCH, value "00:00 – 07:00".
- **Avvia ora:** VALUE with no value, which starts `ScreensaverActivity`.

Steps:
- [ ] **Step 1:** Check the delay key on the Shield before coding.
  1. Run `adb shell settings get system screen_off_timeout`.
  2. Change the Shield's own screensaver "when to start" (Impostazioni dello Shield → Preferenze del dispositivo → Salvaschermo), then read the value again.
  3. Expected: it changed to the chosen minutes in ms.
  4. If it did not, run `settings list system`, `secure` and `global` before and after, diff them, and use the key that changed.
  5. Put the Shield's setting back as it was.
- [ ] **Step 2: Write the failing tests:**
  - `emptyFolderShowsInfoAndHidesRows`
  - `noPermissionShowsServeIlPermesso`
  - `okOnCartellaWithoutPermissionRequestsIt`
  - `delayPickerWithoutWriteShowsAdbHint`
  - `delayPickerSetsDelay`
  - `avviaOraCallsStartNow`
- [ ] **Step 3:** Run `.\gradlew :app:testDebugUnitTest`. Expected: FAIL.
- [ ] **Step 4:** Implement.
- [ ] **Step 5:** Run `.\gradlew :app:testDebugUnitTest`. Expected: PASS.
- [ ] **Step 6:** Commit `Add screensaver settings`.

### Task 18: On the Shield: release build, setup and budgets

**Files:**
- Modify: `README.md` (an "Install on the Shield" section with the commands below).
- Create: `docs/screens/*.png` (screenshots of the real app).

Steps:
- [ ] **Step 1:** Run `.\gradlew test :app:assembleRelease`. Expected: every test passes, and `app/build/outputs/apk/release/app-release.apk` is under 15 MB.
- [ ] **Step 2:** Install and grant:
  - `adb install -r app-release.apk`. The release build is signed with the same debug key, so it replaces the debug build in place and keeps its settings.
  - `adb shell appops set io.github.andrianleah.lanternfish GET_USAGE_STATS allow`
  - `adb shell appops set io.github.andrianleah.lanternfish WRITE_SETTINGS allow`
  - `adb shell pm grant io.github.andrianleah.lanternfish android.permission.READ_EXTERNAL_STORAGE`
- [ ] **Step 3:** Set up the screensaver:
  - `adb shell settings put secure screensaver_components io.github.andrianleah.lanternfish/.feature.screensaver.PhotoDreamService`
  - `adb shell settings put secure screensaver_enabled 1`
  - Check: `adb shell dumpsys dreams` names the component.
  - Test the real start: read `screen_off_timeout`, set it to `60000`, wait 75 s, `adb exec-out screencap -p` (expected: a placeholder photo with caption), press a key, then restore the old value.
- [ ] **Step 4:** Cold start. Run `adb shell am force-stop io.github.andrianleah.lanternfish` then `adb shell am start -W -n io.github.andrianleah.lanternfish/.MainActivity`, three times. Expected: median `TotalTime` < 1000 ms.
- [ ] **Step 5:** Smoothness, with Sfondo set to Nebulosa and 6 apps on the home.
  - `adb shell dumpsys gfxinfo io.github.andrianleah.lanternfish reset`, then 30 × `adb shell input keyevent KEYCODE_DPAD_RIGHT` and LEFT, then `dumpsys gfxinfo`.
  - Expected: janky frames < 5 % and 90th percentile ≤ 16 ms.
- [ ] **Step 6:** Memory. `adb shell dumpsys meminfo io.github.andrianleah.lanternfish`. Expected: TOTAL PSS < 120 MB with the background running.
- [ ] **Step 7:** Screenshots. Capture with `adb exec-out screencap -p > docs/screens/<name>.png`:
  - home, toolbar, menu, Sposta, Tutte le app, Aggiungi alla home;
  - each settings section and both pickers;
  - the screensaver (through Avvia ora).
  
  Compare each with its mockup and fix visible differences in spacing, colour or type before going on.
- [ ] **Step 8:** Report Steps 4–7 to Andrian with the screenshots. **Ask him** before making it the default home. With his yes, run `adb shell cmd package set-home-activity io.github.andrianleah.lanternfish/.MainActivity`. Projectivy stays installed; to go back, run `set-home-activity` with Projectivy's component, found with `cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME`.
- [ ] **Step 9:** Commit `Add Shield install guide and screenshots`, then tag `v0.1`.
