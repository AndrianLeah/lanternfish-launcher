# Icon Pack Screen Implementation Plan

> **Changed 2026-12-14:** Andrian made the pack English-primary, with an Italian translation (`values/` English, `values-it/` Italian). The GitHub issue form ("Icon request", title prefix "Icon: ") and the request URL are English only. Wherever this plan gives the pack's text, the form or the title in Italian ("Richiesta di icona", "Icona: ", "interface text is Italian"), the English applies; the Italian is the translation. Lanternfish, the launcher, stays Italian for now.

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Give Lanternfish Icon Pack its own TV screen (Icone, Da disegnare with QR icon requests, Aggiornamenti, Informazioni). Lanternfish hides the pack from its app grids and opens it from Settings › Icone.

**Architecture:**
- **The pack** gains a Compose-for-TV `MainActivity` with the launcher's look, copied in: colours, type and fonts. The generator adds display names to the pack's resources.
- **Pure functions in the pack:** the missing-apps list, the request URL and the QR matrix. The screen renders them and Robolectric tests them.
- **Lanternfish** gets a hidden-packages parameter in its catalogue filter, a `launchPackage` action and one new row in Icone.

**Tech Stack:** Kotlin 2.4.10, AGP 9.3.1, Gradle 9.6.0, JDK 21, Compose BOM 2026.12.00, tv-material 1.1.0, coroutines 1.11.0, activity-compose 1.13.0, Robolectric 4.18.1, JUnit 4.13.2, and Python 3.11+ for the generator.

**Spec:** `docs/superpowers/specs/2026-12-14-pack-screen-design.md` (approved 2026-12-14). Mockups: `lanternfish-icon-pack/design/lanternfish-icon-pack.figcraft`, page "Icon Pack".

## Global Constraints

- **Repos:**
  - Pack: `lanternfish-icon-pack`, branch `main`, local only.
  - Launcher: `lanternfish-launcher`, branch `pack-screen`.
  - Never push or merge.
- **Pack app:**
  - `minSdk 26`, `targetSdk 37`, `compileSdk 37` minor 1.
  - Label "Lanternfish Icon Pack".
  - `ThemeActivity` stays unchanged, for launcher discovery.
  - `MainActivity` carries `LEANBACK_LAUNCHER` and `LAUNCHER` and the banner.
- **Package visibility:** `<queries>` for `MAIN` + `LEANBACK_LAUNCHER` and `MAIN` + `LAUNCHER` only. No `QUERY_ALL_PACKAGES`, and no `INTERNET` permission in this plan.
- **Da disegnare rule (spec, controller's call):**
  - The apps listed: `LEANBACK_LAUNCHER` apps, plus `LAUNCHER`-only apps whose package has no leanback activity.
  - One row per package, sorted by label.
  - Left out: never-updated system apps (`FLAG_SYSTEM` without `FLAG_UPDATED_SYSTEM_APP`), the pack itself, and every package in the pack's own `appfilter.xml`.
- **Request URL:**
  - Form: `https://github.com/AndrianLeah/lanternfish-icon-pack/issues/new?template=icon-request.yml&title=<enc>&apps=<enc>`.
  - `title` is `Icona: ` followed by the labels joined with `, `.
  - `apps` has one line per app, `Label — package/activity`, where the activity is the leanback one, otherwise the first launcher activity.
  - At most **10** apps per request.
- **Issue form:** `.github/ISSUE_TEMPLATE/icon-request.yml`.
  - Name "Richiesta di icona", title `Icona: `, label `icon request`.
  - A required textarea with id `apps`, and an optional textarea with id `note`.
- **Display names (exact):** Analiti, Artemis, Button Mapper, Downloader, GeForce NOW, Just Player, Play Store, Prime Video, SmartTube (both SmartTube packages), Spotify, Stremio, Twitch, VLC, Xtra, YouTube.
- **Assets:** the banner (320×180) and the app icon are vector drawables. A lossless WebP is allowed only if vector lettering proves impractical. No PNG.
- **Licences:** GPL-3.0 for both repos. New Maven dependencies are allowed through Gradle, and must be GPL-3.0-compatible. Compose versions match the launcher's catalogue.
- **Launcher rules:**
  - Features depend only on `:core:*`, and `:core:domain` stays pure JVM.
  - The only package hidden is Lanternfish's own pack, `LauncherSettings.DEFAULT_ICON_PACK`.
- **Text and commits:** interface text is Italian, with typographic apostrophes. Code and comments are in English. Commits carry no AI attribution.
- **Toolchain:** JDK 21 (`JAVA_HOME`), the Android SDK from `local.properties`. Run Python with `python -I`.
- **Devices:** only the AVD `ShieldLauncherTV`; check `adb -s <serial> emu avd name` first. Never the Shield, and never `XtraTV_API30`.

## Review Focus

1. **A user who has checked 10 apps presses OK on an 11th.** It stays unchecked, the hint appears, and the sheet still shows exactly the 10. Test: Task 4, `eleventhAppIsNotChecked`.
2. **An app whose label has characters special in URLs** (`&`, `+`, `#`, a long dash, accents) must survive the round trip into GitHub's fields intact. Test: Task 4, `requestUrlEncodesSpecialCharacters`.
3. **An app that has only a `LAUNCHER` activity while another package has both** appears once, with the right activity. Test: Task 3, `phoneOnlyAppListedOnceWithItsActivity`.
4. **An app mapped at package level only** (`ComponentInfo{pkg/}`, for example Twitch) is treated as covered, not as "to draw". Test: Task 3, `packageLevelEntryCountsAsCovered`.
5. **Lanternfish with the pack not installed** shows no "Apri" row and crashes nowhere. If the pack is uninstalled while Settings is open, the row disappears. Test: Task 5, `openPackRowFollowsInstalledPacks`.

---

### Task 1: Display names in the generator

**Files (pack):**
- Modify: `packages.json`, `tools/build_drawables.py`, `tools/test_build_drawables.py`
- Generated (committed): `app/src/main/res/values/icon_names.xml`

**Interfaces:**
- Produces:
  - Each `packages.json` entry is `{"icon", "name", "components"}`, and `name` is required: a non-empty string with no newlines.
  - `icon_names.xml` holds two `string-array`s, `icon_set` (the SVG stems, sorted) and `icon_names` (their display names, in the same order). A name comes from the first package, in sorted order, that uses the icon.
  - `main(...)` also writes that file. The generator owns only that file in `res/values/`.

- [ ] **Step 1:** Wait until the icon-guidelines commit, `Write the icon guidelines and check them in the generator`, is on `main`, and start from it.
- [ ] **Step 2: Write the failing tests:**
  - `test_nameIsRequired`: a missing or empty name exits non-zero.
  - `test_iconNamesListEveryIconOnce`: 15 stems and 15 names; `smarttube` appears once, as "SmartTube".
  - `test_namesFollowStemOrder`.
  - `test_committedNamesMatchAFreshBuild`: extend the existing byte-for-byte check.
- [ ] **Step 3: Run** `python -I -m unittest discover -s tools`. Expect FAIL.
- [ ] **Step 4: Implement.** Add the names (exact list in Global Constraints) to `packages.json`, generate the file, and commit it.
- [ ] **Step 5: Run** the Python tests and `.\gradlew test`. Expect PASS.
- [ ] **Step 6: Commit:** `Give every icon a display name`.

### Task 2: Pack app shell — MainActivity, look, Informazioni and Aggiornamenti

**Files (pack):**
- Modify:
  - `gradle/libs.versions.toml`
  - `app/build.gradle.kts`: Kotlin Compose plugin, Compose BOM, tv-material, activity-compose, lifecycle-runtime-compose, and in tests Robolectric and compose ui-test
  - `app/src/main/AndroidManifest.xml`
  - `app/src/test/.../PackContentsTest.kt`
- Create:
  - `app/src/main/kotlin/io/github/andrianleah/lanternfish/iconpack/MainActivity.kt`
  - `ui/PackTheme.kt`: colours, type and fonts copied from the launcher's `:core:designsystem` (`LauncherColors`, `LauncherType`, and fonts under OFL with their licence file)
  - `ui/PackScreen.kt`: title, sidebar and section host
  - `ui/SectionInfo.kt`, `ui/SectionUpdates.kt`
  - `res/values/strings.xml` entries
  - `res/drawable-anydpi/banner.xml`, plus the updated `ic_launcher` foreground: the ring with a dot, as in the mockup
  - `app/src/test/.../PackScreenTest.kt`
- Reference: the launcher's `feature/settings` (`SettingsScreen`, `MenuFrame`, `SettingsPanel`) for the sidebar and panel layout and the focus handling. Copy the patterns, not the modules.

**Interfaces:**
- Produces:
  - `enum class PackSection { ICONS, TO_DRAW, UPDATES, INFO }`.
  - `@Composable fun PackScreen(section: PackSection, onSection: (PackSection) -> Unit, content: @Composable (PackSection) -> Unit)` lays out the title "Lanternfish Icon Pack", the sidebar in the order Icone, Da disegnare, Aggiornamenti, Informazioni, and the panel. It uses the launcher's settings geometry: title at 120,92, sidebar at 104,220 with a gap of 6, panel at 660,212, 1080 wide.
  - Task 3 and Task 4 fill `ICONS` and `TO_DRAW`.

- [ ] **Step 1: Write the failing tests.**
  - `PackContentsTest` (update):
    - `mainActivityIsLaunchable`: both categories, exported, carries a banner.
    - `themeActivityHasNoLauncherCategory`.
    - `queriesAskOnlyForLaunchers`: exactly the two intents, and no `QUERY_ALL_PACKAGES`.
    - `manifestRequestsNoPermissions`: unchanged.
  - `PackScreenTest` (Robolectric with `@Config(qualifiers = "w960dp-h540dp-xhdpi")` and `@GraphicsMode(NATIVE)`, as the launcher's tests do):
    - `sidebarListsFourSectionsInOrder`.
    - `infoShowsLicenceCreditsAndRepo`: these texts are present, "Licenza: GPL-3.0", "Icone dei marchi: Simple Icons, CC0 1.0. I marchi restano dei loro proprietari." and "Codice sorgente e richieste: github.com/AndrianLeah/lanternfish-icon-pack".
    - `updatesShowInstalledVersion`: "Versione installata 1.0".
    - `downMovesThroughTheSidebar`.
- [ ] **Step 2: Run** `.\gradlew test`. Expect FAIL.
- [ ] **Step 3: Implement.** The copy comes from the mockups. Descriptions:
  - Icone: "Le icone del pacchetto. Le app che non ne hanno una sono in «Da disegnare»."
  - Aggiornamenti: "Le nuove versioni arrivano dalle release su GitHub."
  - Informazioni: "Il pacchetto, la licenza e i crediti."

  The banner is a vector with its lettering as outlines, exported from the mockup's banner frame.
- [ ] **Step 4: Run** `.\gradlew test assembleDebug`. Expect PASS. Report the APK size.
- [ ] **Step 5: Commit:** `Give the pack its own screen`.

### Task 3: Icone and the missing-apps list

**Files (pack):**
- Create:
  - `data/PackIndex.kt`: reads the pack's own `appfilter.xml` and `icon_names.xml`
  - `data/InstalledApps.kt`: queries the system with the rule above
  - `data/MissingApps.kt`: a pure function
  - `ui/SectionIcons.kt`, `ui/SectionToDraw.kt` (the list part)
  - tests for each
- Modify: `MainActivity.kt`, to wire the sections.

**Interfaces:**
- Produces:
  - `data class LaunchableApp(val packageName: String, val label: String, val activity: String, val isSystem: Boolean, val isUpdatedSystem: Boolean)`.
  - `fun missingApps(installed: List<LaunchableApp>, covered: Set<String>, ownPackage: String): List<LaunchableApp>`. It drops system apps that were never updated, `ownPackage` and `covered`, then sorts by label with an Italian `Collator`, the same as Lanternfish.
  - `fun coveredPackages(appfilterItems: Sequence<String>): Set<String>` takes the `ComponentInfo{…}` strings and returns their packages, including `pkg/` package-level entries.
  - `InstalledApps.query(pm): List<LaunchableApp>` applies the leanback-first, one-per-package rule.
  - `SectionToDraw` exposes `checked: Set<String>` and `onToggle(pkg)` for Task 4.

- [ ] **Step 1: Write the failing tests:**
  - `packageLevelEntryCountsAsCovered`;
  - `componentEntriesCoverTheirPackage`;
  - `neverUpdatedSystemAppsAreLeftOut`, alongside `updatedSystemAppsStay`;
  - `ownPackageIsLeftOut`;
  - `phoneOnlyAppListedOnceWithItsActivity`, run with Robolectric's `ShadowPackageManager`: a leanback app, a launcher-only app, and a package with both;
  - `iconsGridShowsEveryIconWithItsName`: 15 tiles, including "GeForce NOW" and "SmartTube";
  - `toDrawEmptyState`: the text "Tutte le tue app hanno un’icona.";
  - `toDrawRowsShowLabelAndPackage`.
- [ ] **Step 2: Run** `.\gradlew test`. Expect FAIL.
- [ ] **Step 3: Implement.** The grid tiles follow the mockup: white glyph, name, focus state. The rows show the app's own icon, label, package, and a check mark when checked. Pressing OK on a row toggles it.
- [ ] **Step 4: Run** `.\gradlew test assembleDebug`. Expect PASS.
- [ ] **Step 5: Commit:** `Show the pack's icons and the apps still to draw`.

### Task 4: Requests — URL, cap, QR sheet and issue form

**Files (pack):**
- Create:
  - `data/IconRequest.kt`: a pure function
  - `ui/QrCode.kt`: renders a `BitMatrix`-like boolean grid as a Compose `Canvas`
  - `ui/RequestSheet.kt`
  - `.github/ISSUE_TEMPLATE/icon-request.yml`
  - tests
- Modify:
  - `ui/SectionToDraw.kt`: "Richiedi", the cap hint, the sheet
  - `app/build.gradle.kts`: a QR encoder, GPL-compatible (for example ZXing `core`, Apache-2.0, or Nayuki's qrcodegen, MIT), plus a decoder in test scope only

**Interfaces:**
- Consumes: `LaunchableApp` from Task 3.
- Produces:
  - `const val MAX_REQUEST = 10`.
  - `fun requestUrl(apps: List<LaunchableApp>): String`, in the URL format given in Global Constraints.
  - `fun qrMatrix(text: String): List<BooleanArray>`, with error correction level M and a quiet zone of 4.

- [ ] **Step 1: Write the failing tests:**
  - `requestUrlNamesTheTemplateAndFields`: the parameters `template=icon-request.yml`, `title` and `apps`, whose names match the ids in the issue form. The test parses `icon-request.yml` to read the ids.
  - `requestUrlListsOnlyTheChosenApps`.
  - `requestUrlEncodesSpecialCharacters`: the labels `A&B`, `C+D #1`, `Più — Già` decode back exactly.
  - `requestUsesTheLeanbackActivity`.
  - `qrDecodesBackToTheUrl`: decode with the test-scope decoder.
  - `eleventhAppIsNotChecked`: with 10 checked, OK on an 11th leaves it unchecked and shows "Al massimo 10 app per richiesta".
  - `richiediNeedsAChoice`: disabled with 0 apps.
  - `sheetTitleCountsApps`: "Richiedi 1 icona" and "Richiedi 2 icone".
  - `chiudiClosesTheSheet`: Back closes it too.
- [ ] **Step 2: Run.** Expect FAIL.
- [ ] **Step 3: Implement.**
  - The sheet follows the mockup, with the text "Inquadra con il telefono: GitHub apre la richiesta già compilata. Serve un account GitHub."
  - The `Da disegnare` description is "Scegli le app e inquadra il codice con il telefono: si apre la richiesta su GitHub."
  - The issue form follows Global Constraints. Its field labels are "App" and "Note".
- [ ] **Step 4: Run** `.\gradlew test assembleDebug` and the Python tests. Expect PASS.
- [ ] **Step 5: Commit:** `Request icons through a QR code to GitHub`.

### Task 5: Lanternfish — hide the pack, open it from Icone

**Files (launcher, branch `pack-screen`):**
- Modify:
  - `core/domain/.../apps/AppCatalog.kt`
  - `core/data/.../CatalogStore.kt`
  - `core/data/.../AppActions.kt` and `AppLauncher.kt`
  - `core/testing/.../FakeAppActions.kt`
  - `feature/settings/.../SectionIcons.kt`, `SettingsViewModel.kt` (or `SettingsEntry.kt`), `strings.xml`
  - tests in each module

**Interfaces:**
- Produces:
  - `AppCatalog.visible(all, ownPackage, homeAppPackages, showSystem, hidden: Set<String> = emptySet())`. `CatalogStore` passes `setOf(LauncherSettings.DEFAULT_ICON_PACK)`.
  - `AppActions.launchPackage(pkg: String): Boolean` starts the leanback launch intent, otherwise the plain launch intent, and returns false when neither exists.
  - The Icone row "Apri Lanternfish Icon Pack" with the description "Le icone, quelle da disegnare e le richieste." It sits above "Pacchetto di icone" and is shown only when `iconPacks` contains `DEFAULT_ICON_PACK`.

- [ ] **Step 1: Write the failing tests:**
  - `hiddenPackagesAreLeftOut` (domain);
  - `catalogueHidesLanternfishIconPack` (CatalogStoreTest, so the pack is absent from the apps list);
  - `launchPackagePrefersLeanback` (AppLauncherTest);
  - `openPackRowFollowsInstalledPacks`: the row is hidden when the pack is absent, appears when it is installed, and disappears when it is removed, through `iconPacks`;
  - `openPackRowLaunchesThePack`: the fake records `launchPackage(DEFAULT_ICON_PACK)`.
- [ ] **Step 2: Run** `.\gradlew test`. Expect FAIL.
- [ ] **Step 3: Implement the interfaces above.**
- [ ] **Step 4: Run** `.\gradlew test :app:assembleDebug`. Expect PASS. Report the total.
- [ ] **Step 5: Commit:** `Open the icon pack from Icone and hide it from the grids`.

### Task 6: Verification and docs

**Files:**
- Pack: `README.md`, with a section on the screen and requests.
- Launcher: `README.md`, one line on opening the pack.
- Screenshots go to the git-ignored `.superpowers/sdd/2026-12-14-pack-screen/screens/`.

- [ ] **Step 1: Run every suite in both repos.** Expect green.
- [ ] **Step 2:** On `ShieldLauncherTV`, install the pack and the `pack-screen` launcher. Start the launcher with `am start -n io.github.andrianleah.lanternfish/.MainActivity`.
- [ ] **Step 3: Check the launcher side.**
  - The pack is absent from Tutte le app and Aggiungi alla home.
  - Settings › Icone shows the "Apri" row, and OK opens the pack.
  - Back returns to Icone.
- [ ] **Step 4: Check the pack's sections.**
  - Walk the four sections and screenshot each one.
  - Compare each with its mockup frame (`01`…`05`), exported from the mockup file.
  - List the differences.
- [ ] **Step 5: Check a request.**
  - In Da disegnare, check two apps and press Richiedi.
  - Screenshot the sheet, decode the QR from the screenshot with the test-scope decoder, or a small script using it, and compare it with the expected URL.
- [ ] **Step 6: Update the READMEs and commit** in both repos: `Document the pack's screen`.
- [ ] **Step 7: Leave the emulator as you found it.**
  - Uninstall the pack and `io.github.andrianleah.lanternfish`. The old `shieldlauncher` install stays.
  - Kill only `ShieldLauncherTV`.
