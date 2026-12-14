# Localization Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Make Lanternfish English-first with an Italian translation. Add a Language picker, format dates and times in the language shown, add an Automatic clock, rename the photo folder, fix Back for Android 16+, and move the mockups to English first.

**Architecture:**
- **Mockups and copy first:** the English text is written once, into the FigCraft mockups and a copy table. Andrian approves both before any code.
- **Values, not text:** view models and readers pass values (`LastUsed`, `AboutInfo` numbers, dates). One composable helper in `:core:ui`, `LocalizedText`, turns them into text in the language the strings resolved to.
- **Language setting:** the language lives in its own small preferences file. `LanguageContext.wrap` applies it in `attachBaseContext` of the application, both activities and the dream.

**Tech Stack:** Kotlin 2.4.10, AGP 9.3.1, Gradle 9.6.0, JDK 21, Compose for TV, Hilt, activity-compose 1.13.0 (`BackHandler`, `LocalActivity`), Robolectric 4.18.1, JUnit 4.13.2, FigCraft through MCP.

**Spec:** `docs/superpowers/specs/2026-12-14-localization-design.md` (approved 2026-12-14).

## Global Constraints

- **Repos:**
  - launcher: `lanternfish-launcher`, branch `localization`;
  - pack: `lanternfish-icon-pack`, branch `english-mockups`, off `main` at 365c8af.
  - Never push or merge; `main` moves only with Andrian's OK.
- **Commits:** follow each repo's style (an imperative sentence, no prefix) and carry no AI attribution. `.figcraft` files go through LFS.
- **Architecture:** a `:feature:*` module depends only on `:core:*`, and `:core:domain` stays pure JVM.
- **Languages:**
  - English in `values/`, Italian in `values-it/`, and nothing else (`localeFilters` `en`, `it`).
  - Device language is the default.
  - In the Language sheet, the languages are named in their own language: "English" and "Italiano" are `translatable="false"`. "Device language" is translated ("Lingua del dispositivo").
- **English copy:**
  - British spelling, typographic quotes and apostrophes (“ ” ’), sentence case, as in the pack.
  - Key terms: All apps, Add to home, Remove from home, Move, App info, Uninstall, Settings, Home, Background, Icons, Screensaver, About, Device settings, Last used, Start now, Language. Background names: Black, Aurora, Nebula, Matrix.
  - No "Shield" in any interface text: "Device settings" / "Impostazioni del dispositivo"; "on this device" / "su questo dispositivo".
  - adb commands in strings stay word for word, apart from the folder.
- **Photo folder:** `Pictures/Lanternfish` (`RELATIVE_PATH = "Pictures/Lanternfish/"`).
- **Clock:** `ClockFormat` is `AUTO`, `H24` or `H12`; `AUTO` is the default and follows `DateFormat.is24HourFormat`. A stored `H24` or `H12` is kept. No AM/PM marker.
- **Manifest:** `MainActivity`'s `configChanges` must not gain `locale` or `layoutDirection`; a language change has to recreate it.
- **Devices:**
  - only the emulator `ShieldLauncherTV` (Android 11); check `adb -s <serial> emu avd name` first;
  - leave it as found: its language, its home app and "Di notte solo l’orologio" on;
  - never the Shield, never `XtraTV_API30`.
- **Commands:**
  - tests: `.\gradlew test :app:assembleDebug` and `python -I -m unittest discover -s design/tools`;
  - adb: `adb` from the SDK's platform-tools (in Git Bash set `MSYS_NO_PATHCONV=1`).
- **Mockups:** follow `figcraft.md` in the shared memory:
  - pass `document` on every call and save after every batch;
  - edit instances and component properties, never flat copies;
  - call `app_release` when done.

## Review Focus

1. **A device in a third language** (German) with Device language: every text is English, the dates included. Without care, dates come out German beside English words. Test: Task 4, `germanDeviceFormatsInEnglish`.
2. **The device's language changes while the picker says English.** The recreated launcher stays English. Test: Task 6, `deviceLanguageChangeKeepsTheChosenLanguage`.
3. **A stored language tag the app doesn't know** (from a future version, or an empty file) means Device language, with no crash. Test: Task 6, `unknownStoredTagMeansDevice`.
4. **The system screensaver with the picker on English on an Italian device** shows English captions and dates, because a dream is not an activity. Test: Task 6, `dreamUsesTheChosenLanguage`.
5. **The device's 24-hour setting changes while the home is open with Automatic.** The clock follows at its next minute, without a restart. Test: Task 5, `automaticFollowsTheDeviceSettingLive`.

---

### Task 1: Launcher mockups and the English copy

**Files:**
- Modify: `design/lanternfish-launcher.figcraft` (LFS)
- Create, git-ignored: `.superpowers/sdd/2026-12-14-localization/copy.md`

**Interfaces:**
- Produces: `copy.md`, a table `module | key | Italian (today) | English`, for:
  - every string of the six `strings.xml` files;
  - every new string (Tasks 3–6): `settings_language`, `settings_language_description`, `settings_language_device`, `settings_clock_auto`, `last_used_today`, `last_used_yesterday`, `settings_about_storage_value` ("%1$s of %2$s"), plus `settings_about_version_value` and `settings_about_device_value` (moved from `:core:data`);
  - new Italian where the Italian changes (no "Shield", the new folder, "Automatico", "Lingua").

  Tasks 3–6 copy their text from it.

- [ ] **Step 1: Write `copy.md`.** Write the English for all of the above within the Global Constraints. The language description in English: "The language of the launcher’s text. App names follow the device."
- [ ] **Step 2: Open the file** and list the text nodes of the "Components" and "Screens" pages, with `inspect_document`, `outline: true` and `allPages: true`.
- [ ] **Step 3: Translate the components.** Put the English in each component's text and text-property defaults (toolbar, menu items, setting rows, app card "Last used · …", switch On/Off, add card).
- [ ] **Step 4: Translate the screens.** Translate every instance override and free text on "Screens" from `copy.md`, and rename the frames in English:
  - "Tutte le app" becomes "All apps", "Home · menu della app" becomes "Home · app menu";
  - "Impostazioni · salvaschermo · avvia dopo" becomes "Settings · screensaver · start after", and so on.
- [ ] **Step 5: Show the new choices:**
  - "Settings · home": the Language row between Show “Last used” and Clock format, with the value "Device language"; Clock format shows "Automatic"; "Device settings" in the sidebar.
  - Add "Settings · home · language": the picker sheet over Settings · home, with Device language (selected), English, Italiano. Copy the existing "avvia dopo" sheet frame and set its instances.
  - Add "Settings · home · clock format": the sheet with Automatic (selected), 24-hour, 12-hour.
  - The screensaver frames: the folder reads `Pictures/Lanternfish`; the dates are in English ("Monday, December 14").
- [ ] **Step 6: Check.** Screenshot every changed frame at 0.5 scale, find leftover Italian (`node.find` with `root` per page, for "à", "è", "ò", "ù", "Impostazioni", "Tutte"), and fix it. English that overflows a component: report it, don't resize the component silently.
- [ ] **Step 7: Save, `collab.diff {against: "saved"}`, `app_release`.**
- [ ] **Step 8: Commit:** `Translate the mockups into English and add the Language picker`.

### Task 2: Pack mockups in English

**Files (pack repo, branch `english-mockups`):**
- Modify: `design/lanternfish-icon-pack.figcraft` (LFS)

**Interfaces:**
- Consumes: the pack's English `app/src/main/res/values/strings.xml` is the source of every text.

- [ ] **Step 1: Branch.** Create `english-mockups` from `main` (365c8af) with `git switch -c english-mockups`.
- [ ] **Step 2: Translate.** On page "Icon Pack", translate every text (components and frames) to the pack's English strings: Icons, To draw, Updates, About, Request, the QR sheet and the banner. Rename the frames in English. Text with no string yet (the "1.1 available / Install" state, "Check for updates") gets English in the same voice: list it in the report.
- [ ] **Step 3: Check and save.** Screenshots and the leftover-Italian search as in Task 1, then save and `app_release`.
- [ ] **Step 4: Commit:** `Translate the mockups into English`.
- [ ] **Step 5: Stop for Andrian.** The controller shows him the changed frames of both files and `copy.md`. Tasks 3–8 start only after his OK; apply his changes to the mockups and `copy.md` first.

### Task 3: English strings, Italian translation, folder and the translation check

**Files:**
- Modify: the six `src/main/res/values/strings.xml` (`:app`, `:core:data`, `:core:designsystem`, `:feature:apps`, `:feature:home`, `:feature:settings`)
- Create: the six matching `src/main/res/values-it/strings.xml`
- Modify: `core/data/.../PhotoRepository.kt` (`FOLDER`, `RELATIVE_PATH`, comments), `Photos.kt`, `PhotoDreamService.kt` (comments)
- Modify: `build-logic/convention/src/main/kotlin/AndroidApplicationConventionPlugin.kt` (`localeFilters`)
- Create: `build-logic/convention/src/test/kotlin/LocalizationCheckTest.kt`
- Modify: every test that asserts Italian text, so it expects the English

**Interfaces:**
- Consumes: `copy.md` from Task 1.
- Produces:
  - `LocalizationCheckTest` finds the repository root as the first parent of the working directory that holds `settings.gradle.kts`;
  - Task 4 adds `noFixedLocaleInMainCode` to it.

- [ ] **Step 1: Write the failing check.** In `LocalizationCheckTest`, `everyStringHasItsItalian`:
  - for every `app`, `core/*` and `feature/*` module with `src/main/res/values/strings.xml`, the names of its `<string>` and `<plurals>` without `translatable="false"` equal those in `values-it/strings.xml`;
  - `values-it` holds no name that isn't in `values` and no `translatable="false"` entry;
  - fail with the module and the names;
  - assert at least 5 string files were found.
- [ ] **Step 2: Run** `.\gradlew test`. Expect FAIL: no `values-it`.
- [ ] **Step 3: Move and write the strings:**
  - move today's Italian into `values-it/` and write `copy.md`'s English in `values/`, keeping every key;
  - apply the "Shield" and folder wording in both languages;
  - set `PhotoRepository.FOLDER = "Lanternfish"` and `RELATIVE_PATH = "Pictures/Lanternfish/"`;
  - add `androidResources { localeFilters += listOf("en", "it") }` in the application convention.
- [ ] **Step 4: Update the tests.** Tests that read Italian now get English (Robolectric runs `en-rUS`). Change their expected text, not the code. Add `SettingsScreenTest.italianDeviceShowsItalian` with `@Config(qualifiers = "it-rIT-w960dp-h540dp-xhdpi")`: the sidebar reads "Home", "Sfondo", "Icone", "Salvaschermo", "Informazioni", "Impostazioni del dispositivo".
- [ ] **Step 5: Run** `.\gradlew test :app:assembleDebug`. Expect PASS; the count is 334 plus the new tests.
- [ ] **Step 6: Commit:** `Write the interface in English with an Italian translation`.

### Task 4: Dates, times, sizes and order in the language shown

**Files:**
- Create: `core/domain/.../core/text/LastUsed.kt`, `LastUsedTest.kt` (replaces `LastUsedText.kt` and its test)
- Delete: `core/domain/.../core/screensaver/PhotoCaptionText.kt` and `PhotoCaptionTextTest.kt`
- Modify:
  - in `:core:domain`: `ClockText.kt`, `ByteText.kt`, `AppCatalog.kt`, `Monogram.kt` and their tests;
  - in `:core:data`: `DeviceInfo.kt`, `AboutReader.kt`, `AppRepository.kt`; the `about_*` strings move to `:feature:settings`, and `core/data/src/main/res/values{,-it}/strings.xml` are deleted;
  - `feature/home`: `HomeCard.kt`, `HomeViewModel.kt`, `HomeEntry.kt`, `HomeRow.kt`;
  - `feature/screensaver/ScreensaverContent.kt`;
  - `feature/settings`: `SectionAbout.kt`, `SectionScreensaver.kt`, `SettingsViewModel.kt`.
- Create: `core/ui/src/main/kotlin/.../core/ui/LocalizedText.kt`, `core/ui/src/main/res/values{,-it}/strings.xml`, `core/ui/src/test/.../LocalizedTextTest.kt`
- Modify: `LocalizationCheckTest.kt`

**Interfaces:**
- Produces:
  - `sealed interface LastUsed { data class Today(val time: LocalTime); data class Yesterday(val time: LocalTime); data class ThisYear(val date: LocalDate); data class Older(val date: LocalDate) }` with `companion object { fun of(at: Instant, now: ZonedDateTime): LastUsed }`. A future instant counts as Today, as today.
  - `ClockText.time(t: LocalTime, h24: Boolean): String`: "15:04" or "3:04". `ClockText.date` is removed.
  - `ByteText.format(bytes: Long, locale: Locale): String`: the decimal separator from `DecimalFormatSymbols.getInstance(locale)`.
  - `AppCatalog.visible(..., locale: Locale = Locale.getDefault())`, `AppCatalog.byRecent(..., locale: Locale = Locale.getDefault())`, `Monogram.of(label: String, locale: Locale = Locale.getDefault())`. App names are in the device's language, so the device locale sorts and capitalises them.
  - `data class AboutInfo(val versionName: String, val updated: LocalDate, val model: String, val androidVersion: String, val freeBytes: Long, val totalBytes: Long, val installedApps: Int)`.
  - `HomeCard.lastUsed: LastUsed?`.
  - In `:core:ui`:
    - `@Composable fun rememberLocalizedText(): LocalizedText`;
    - `class LocalizedText(val locale: Locale, resources: Resources)` with `homeDate(d: LocalDate)`, `monthYear(d: LocalDate)`, `lastUsed(v: LastUsed, h24: Boolean)`, `caption(today: LocalDate, takenAt: LocalDate?)` (date, then " · " and the month and year when known) and `bytes(n: Long)`, all returning `String`.
    - Word order: `DateFormat.getBestDateTimePattern(locale, skeleton)` with skeletons `EEEEdMMMM`, `MMMMy`, `dMMMM`, `dMMMMy`.
    - `homeDate` capitalises its first letter in `locale`.
    - `LocalizedText.locale` is the language the strings resolved to. `ui_language` is a string, `en` in `values` and `it` in `values-it`. When the configuration's locale has that language, `locale` is the configuration's locale; otherwise it is `Locale.forLanguageTag(ui_language)`.
    - Strings: `ui_language`, `last_used_today` ("today, %1$s"), `last_used_yesterday` ("yesterday, %1$s").

- [ ] **Step 1: Write the failing tests:**
  - `LastUsedTest`: `sameDayIsTodayWithTime`, `previousDayIsYesterday`, `earlierThisYearIsADate`, `previousYearIsOlder`, `futureInstantIsToday`; zone `Europe/Rome`, now 2026-12-14T15:04.
  - `ClockTextTest`: `h24PadsTheHour` ("09:05"), `h12HasNoLeadingZero` ("9:05", noon "12:00", midnight "12:00").
  - `ByteTextTest`: `englishUsesAPoint` (1 610 612 736 → "1.5 GB"), `italianUsesAComma` ("1,5 GB"), `belowAGigabyteIsWholeMegabytes` ("512 MB"), `roundsUpToOneGigabyte` (1 073 217 536 → "1 GB").
  - `AppCatalogTest`: `sortsWithTheGivenLocale`: "Öppna", "Zebra", "Orso" sort as Orso, Zebra, Öppna with `sv`, and Öppna, Orso, Zebra with `de`.
  - `MonogramTest`: `capitalisesInTheGivenLocale`: "istanbul" gives "İ" with `tr` and "I" with `en`.
  - `LocalizedTextTest` (Robolectric):
    - `englishTexts`: "Monday, December 14"; "today, 15:04"; "today, 3:04" with h24 false; "March 2"; "December 14, 2025"; "Monday, December 14 · August 2025"; "1.5 GB".
    - `italianTexts` (`qualifiers = "it-rIT"`): "Lunedì 14 dicembre"; "oggi, 15:04"; "2 marzo"; "14 dicembre 2025"; "Lunedì 14 dicembre · agosto 2025"; "1,5 GB".
    - `germanDeviceFormatsInEnglish` (`qualifiers = "de-rDE"`): "Monday, December 14" and "1.5 GB".
  - `AppRepositoryTest`: `localeChangeListsTheAppsAgain`: a sent `ACTION_LOCALE_CHANGED` lists the apps again.
  - `LocalizationCheckTest`: `noFixedLocaleInMainCode`:
    - in `*/src/main/kotlin/**/*.kt`, no `Locale.ITALIAN`, `Locale.ITALY`, `Locale.ENGLISH`, `Locale.US` or `Locale.UK`;
    - no `Locale("…")` or `Locale.forLanguageTag("…")` with a string literal;
    - `Locale.ROOT` is allowed (a debug log uses it).
- [ ] **Step 2: Run** `.\gradlew test`. Expect FAIL.
- [ ] **Step 3: Implement the domain and data changes:**
  - Callers that need a locale in `:core:data` pass `Locale.getDefault()`.
  - `AppRepository` adds `Intent.ACTION_LOCALE_CHANGED` to its `external` filter: its receiver lists the apps again and returns, since the intent has no data. `IconCache` is keyed by `AppEntry`, label included, so new labels resolve new icons.
- [ ] **Step 4: Implement `LocalizedText` and use it in the composables:**
  - `HomeRoute` uses `homeDate`.
  - `HomeRow` formats `card.lastUsed`.
  - `ClockScene` and `SlideScene` use `homeDate` and `caption`.
  - `SectionAbout` builds version, device and storage from `AboutInfo` with the moved strings: `settings_about_version_value` "%1$s · %2$s", `settings_about_device_value` "%1$s · Android %2$s", `settings_about_storage_value` "%1$s of %2$s".

  Until Task 5, `h24` is `clock == ClockFormat.H24`.
- [ ] **Step 5: Run** `.\gradlew test :app:assembleDebug`. Expect PASS.
- [ ] **Step 6: Commit:** `Format dates, times and sizes in the language shown`.

### Task 5: Automatic clock

**Files:**
- Modify:
  - in `:core:domain`: `Options.kt`, `LauncherSettings.kt`, `SettingsStoreTest`;
  - `core/ui/.../LocalizedText.kt`;
  - the `h24` call sites of Task 4: `HomeEntry`, `HomeRow`, `ScreensaverContent`, `SectionScreensaver`;
  - `SectionHome.kt`, the strings (`settings_clock_auto`).
- Test: `OptionsTest` (create), `SettingsStoreTest`, `LocalizedTextTest` or a new `Uses24HourTest` in `:core:ui`, `SectionHomeTest`, `SectionScreensaverTest`

**Interfaces:**
- Consumes: `ClockText.time(t, h24)` and `LocalizedText` from Task 4.
- Produces:
  - `enum class ClockFormat { AUTO, H24, H12 }`, with `LauncherSettings.clock` defaulting to `AUTO`.
  - `fun ClockFormat.uses24Hour(device24Hour: Boolean): Boolean`.
  - `@Composable fun clockUses24Hour(format: ClockFormat): Boolean` in `:core:ui`. It reads `DateFormat.is24HourFormat(LocalContext.current)` on every composition and is not remembered, so the minute ticker picks up a change.

- [ ] **Step 1: Write the failing tests:**
  - `OptionsTest.autoFollowsTheDevice`: `AUTO` gives the device's value; `H24` and `H12` ignore it.
  - `SettingsStoreTest`: `missingClockMeansAutomatic`, `storedH24StaysH24`.
  - `automaticFollowsTheDeviceSettingLive`: with `AUTO`, put `Settings.System.TIME_12_24 = "12"`, advance the ticker one minute, and the home clock reads "3:04"; set "24" and it reads "15:05".
  - `SectionHomeTest.clockSheetOffersAutomaticFirst`: Automatic, 24-hour, 12-hour.
  - `SectionScreensaverTest.nightHoursFollowTheClock`: with `H12`, "10:00 – 7:00"; with `H24`, "22:00 – 07:00". Use the real `Night` hours if they differ.
- [ ] **Step 2: Run.** Expect FAIL.
- [ ] **Step 3: Implement.** Replace Task 4's stand-in `h24` with `clockUses24Hour(clock)` everywhere, and add the Automatic option to the clock picker.
- [ ] **Step 4: Run** `.\gradlew test :app:assembleDebug`. Expect PASS.
- [ ] **Step 5: Commit:** `Add an Automatic clock that follows the device`.

### Task 6: Language picker

**Files:**
- Create:
  - `core/domain/.../core/settings/AppLanguage.kt`, `AppLanguageTest.kt`;
  - `core/data/.../LanguageContext.kt`, `LanguageContextTest.kt`.
- Modify:
  - `app/.../LauncherApplication.kt`, `MainActivity.kt`;
  - `feature/screensaver/.../ScreensaverActivity.kt`, `PhotoDreamService.kt`;
  - `feature/settings/.../SectionHome.kt`, `SettingsEntry.kt` (or `SettingsScreen.kt`, wherever `SectionHome` is called), the strings.
- Test: `MainActivityTest`, `SectionHomeTest`, `PhotoDreamServiceTest` (create if missing)

**Interfaces:**
- Produces:
  - `enum class AppLanguage(val tag: String?) { DEVICE(null), ENGLISH("en"), ITALIAN("it") }` with `companion object { fun fromTag(tag: String?): AppLanguage }`: an unknown or null tag gives `DEVICE`.
  - `object LanguageContext` in `:core:data`:
    - `fun stored(context: Context): AppLanguage`: reads the preferences file `language`, key `tag`;
    - `fun store(context: Context, language: AppLanguage)`: writes with `commit()`, so a recreate reads it;
    - `fun wrap(base: Context): Context`: `DEVICE` returns `base`; otherwise `base.createConfigurationContext` with the device locale's language replaced by the tag, keeping its region.
  - `SectionHome(..., language: AppLanguage, onLanguage: (AppLanguage) -> Unit)`. The Language `PickerRow` sits between Show “Last used” and Clock format: Device language, English, Italiano; test tag `SettingsTags.LANGUAGE`.
  - The settings route stores the choice, then calls `LocalActivity.current?.recreate()`. The navigator keeps the section; focus returns to the Language row.

- [ ] **Step 1: Write the failing tests:**
  - `AppLanguageTest`: `knownTagsRoundTrip`, `unknownStoredTagMeansDevice` ("de", "", null).
  - `LanguageContextTest`:
    - `deviceLeavesTheContextAlone`;
    - `englishOnAnItalianDevice`: `qualifiers = "it-rIT"`, the wrapped context resolves the design system's `R.string.switch_on` as "On";
    - `storeThenStoredRoundTrips`.
  - `MainActivityTest`:
    - `pickingItalianRecreatesInItalian`: Settings shows "Impostazioni", still on the Home section, with the Language row focused;
    - `deviceLanguageChangeKeepsTheChosenLanguage`: store English, set the qualifiers to `it-rIT` and recreate; "Settings" is shown.
  - `SectionHomeTest.languageRowSitsBeforeClockFormat`.
  - `dreamUsesTheChosenLanguage`: with English stored on an `it-rIT` device, `PhotoDreamService`'s base context resolves `:core:ui`'s `R.string.ui_language` as "en".
- [ ] **Step 2: Run.** Expect FAIL.
- [ ] **Step 3: Implement.** Override `attachBaseContext(base)` with `super.attachBaseContext(LanguageContext.wrap(base))` in `LauncherApplication`, `MainActivity`, `ScreensaverActivity` and `PhotoDreamService`. If Robolectric or Hilt refuses the wrap in the application, report it and keep the activities' and dream's wraps. Add the row, the sheet, the strings and the recreate.
- [ ] **Step 4: Run** `.\gradlew test :app:assembleDebug`. Expect PASS.
- [ ] **Step 5: Commit:** `Add a Language picker`.

### Task 7: Back through the dispatcher

**Files:**
- Modify:
  - `core/designsystem/.../components/PickerSheet.kt`
  - `core/ui/.../MenuFrame.kt`
  - `feature/apps/.../AppGrid.kt`
  - `feature/home/.../HomeState.kt` and the composable that owns it
  - `feature/settings/.../SettingsScreen.kt`
  - the `build.gradle.kts` of each module that lacks `implementation(libs.activity.compose)`
- Test: the existing tests of these five places

**Interfaces:**
- Produces: each of the five registers `androidx.activity.compose.BackHandler`, and none catches `Key.Back` in `onPreviewKeyEvent` any more:
  - `PickerSheet`: always enabled → `onDismiss()`;
  - `MenuFrame`: enabled when `onBack != null`;
  - `AppGrid`: dismiss the menu if open, else `onBack()`;
  - Move: enabled while `move != null` → `move = null`;
  - `SettingsScreen`: enabled when `sheet == null`; in the panel, focus the sidebar, else `onBack()`.
- `MainActivity`'s callback stays the oldest and goes home.

- [ ] **Step 1: Write the failing tests.** For each place, two tests in an activity-hosted compose rule:
  - `…closesOnDispatcherBack`: `activity.onBackPressedDispatcher.onBackPressed()`, the Android 16 path;
  - `…closesOnBackKey`: `activity.dispatchKeyEvent` with `KEYCODE_BACK` down and up.

  Each asserts that only the innermost layer closed: the menu but not the screen, the sheet but not the panel, Move but not the home.
- [ ] **Step 2: Run.** Expect the dispatcher tests to FAIL.
- [ ] **Step 3: Implement.** Remove the `Key.Back` branches and the "both halves are consumed" comments.
- [ ] **Step 4: Run** `.\gradlew test :app:assembleDebug`. Expect PASS.
- [ ] **Step 5: Commit:** `Route Back through the dispatcher for Android 16`.

### Task 8: Docs and the check on the emulator

**Files:**
- Modify:
  - `README.md` and `design/README.md`: English screen names (All apps, Add to home, Move, Settings › Icons);
  - `docs/superpowers/specs/2026-12-12-shield-launcher-design.md` and `2026-12-14-pack-screen-design.md`: a dated note under the status line, "Changed 2026-12-14: the interface and the mockups are English, with an Italian translation; the photo folder is `Pictures/Lanternfish`; see the localization design." It replaces the pack spec's "Lanternfish, the launcher, stays Italian for now".
  - `.superpowers/sdd/2026-12-12-shield-launcher/progress.md` (git-ignored): the Task 18 push goes to `/sdcard/Pictures/Lanternfish`.

- [ ] **Step 1: Write the docs** above. Keep each fact in one place.
- [ ] **Step 2: Install on the emulator:**
  - note its language (`adb shell getprop persist.sys.locale`) and its home app;
  - install `app-debug.apk`;
  - push 3 photos to `/sdcard/Pictures/Lanternfish/`.
- [ ] **Step 3: Walk through it with the picker on English, then Italiano:** the home (clock, date, Last used), All apps with its menu, Add to home, Move, every settings section and sheet, "Start now", and the system screensaver (`adb shell am start -n com.android.systemui/.Somnambulator`). Back closes each menu, sheet and Move first.
- [ ] **Step 4: Change the device language.** With the picker on Device language, change the emulator's language in its Settings and check that the launcher follows. Then put it back.
- [ ] **Step 5: Compare against the mockups.** Put each screen next to its approved mockup at the same scale (FigCraft export at 0.5 beside a 0.5 screenshot), and write down the differences in the report. Fix real differences in the code; report design-system differences.
- [ ] **Step 6: Restore the emulator:**
  - picker back to Device language;
  - delete `/sdcard/Pictures/Lanternfish/`;
  - restore its language and home app;
  - leave "Di notte solo l’orologio" on.
- [ ] **Step 7: Run** `.\gradlew test :app:assembleDebug` and `python -I -m unittest discover -s design/tools`. Expect PASS; report the test count and the release APK size (`.\gradlew :app:assembleRelease`).
- [ ] **Step 8: Commit:** `Document the English interface and the Language picker`.

---

## Amendment, 2026-12-14: no Language picker, and lint in the checks

Andrian decided after Task 6 was built: "non voglio il toggle manuale voglio che usi la lingua di sistema", "e se non presente usa l'inglese". The launcher follows the device's language: Italian on an Italian device, English for every other language. Tasks 9 and 10 apply this, and close the gap Task 8 found: `LocalDate.EPOCH` (API 34) crashed Settings on Android 11, and only lint caught it. Review Focus items 2–4 no longer apply. Item 1 still does.

### Task 9: Remove the Language picker

**Files:**
- Delete:
  - `core/domain/.../core/settings/AppLanguage.kt` and its test;
  - `core/data/.../LanguageContext.kt` and its test.
- Modify:
  - `LauncherApplication.kt`, `MainActivity.kt`, `ScreensaverActivity.kt`, `PhotoDreamService.kt`: remove the `attachBaseContext` wraps;
  - `SectionHome.kt` and the settings route: remove the Language row, its sheet and the recreate;
  - `:feature:settings` strings: remove `settings_language`, `settings_language_description`, `settings_language_device`, `settings_language_english`, `settings_language_italian`;
  - tests: `MainActivityTest`, `SectionHomeTest`, `SettingsScreenTest` (D-pad counts), the dream test;
  - `design/lanternfish-launcher.figcraft`: remove the Language row from "Settings · home" and delete the "Settings · home · language" frame;
  - `docs/superpowers/specs/2026-12-14-localization-design.md`: a dated note under the status line. It says the picker is dropped, the device language decides with English as the fallback, and the Goals 2 and "Applying the chosen language" parts no longer apply.

**Interfaces:**
- Produces: no language setting. `LocalizedText`'s `ui_language` rule stays: dates follow the language the strings resolved to.

- [ ] **Step 1: Replace the picker tests** in `MainActivityTest` with `deviceLanguageDecides`:
  - on `it-rIT`, Settings reads "Impostazioni";
  - on `de-rDE`, it reads "Settings";
  - on `en-rUS`, it reads "Settings".
- [ ] **Step 2: Remove** the code, strings, row and wraps. Add the spec note.
- [ ] **Step 3: Update the mockup** (follow `figcraft.md`: `document` on every call, save, `app_release`), and re-export the "Settings · home" shot at 0.5 to `.superpowers/sdd/2026-12-14-localization/shots/task-9/`.
- [ ] **Step 4: Run** `.\gradlew test :app:assembleDebug`. Expect PASS. Grep main and test code for `AppLanguage`, `LanguageContext` and `settings_language`: none left.
- [ ] **Step 5: Commit:** `Drop the Language picker and follow the device language`.

### Task 10: Lint in the checks

**Files:**
- Modify:
  - `build-logic/convention/src/main/kotlin/AndroidApplicationConventionPlugin.kt`: `lint { checkDependencies = true; abortOnError = true }`;
  - root `build.gradle.kts`: the root `test` task also depends on `:app:lintDebug`;
  - `README.md`: the one-line verification command, where the README says how to build.

- [ ] **Step 1: RED.** Temporarily put `java.time.LocalDate.EPOCH` back in any feature module and run `.\gradlew test`. Expect FAIL on NewApi. Revert it.
- [ ] **Step 2: GREEN.** Run `.\gradlew test :app:assembleDebug`. Expect PASS, with lint included. Fix any other lint errors it finds; report warnings, don't fix them.
- [ ] **Step 3: Commit:** `Lint every module in the test task`.
