# Lanternfish Launcher — English, with Italian as a translation

Date: 2026-12-14. Status: approved by Andrian on 2026-12-14.

**Update 2026-12-14, later:** Andrian asked for the most common languages too. Besides Italian, the launcher now ships German, Spanish, French, Brazilian Portuguese (`values-pt`), Dutch, Polish, Russian, Turkish, Japanese, Korean and Simplified Chinese (`values-zh-rCN`), translated from the English by one agent per language and reviewed side by side. Right-to-left languages (Arabic, Hebrew) stay out: the home's scrolling is laid out for left-to-right. `localeFilters` and the translation check cover every language, with each language's plural forms and the English placeholders. Cyrillic, Japanese, Korean and Chinese letters are not in Bricolage Grotesque or Rethink Sans, so Android draws them with the system font. The non-goal “Languages other than English and Italian” below no longer holds.

**Update 2026-12-14:** the Language picker is dropped. The launcher follows the device's language only: Italian on an Italian device, English on every other language, as the resources resolve. `LocalizedText` keeps its `ui_language` rule, so dates follow the language the strings resolved to. The spec was brought in line on 2026-12-14: the picker is gone from the Intent, the goals, the key terms, the approaches, the design, the builder's choices and the verification.

## Intent

Lanternfish goes public on GitHub. Like the icon pack, it will have English as its main language and Italian as a translation, as Andrian decided on 2026-12-14. Today it is Italian-only. This comes before publishing, so the public repo ships translated. The mockups move to English too, because they are the specification for the screens. The same work fixes Back on Android 16 and later, a problem found while building the pack screen.

## Goals

1. **Strings:** every interface text is in English in `values/`, and the current Italian moves to `values-it/`. That is 107 strings across `:app`, `:core:data`, `:core:designsystem`, `:feature:apps`, `:feature:home` and `:feature:settings`.
2. **Language:** the device's language decides, with no picker. The strings resolve to Italian on an Italian device and to English on any other, everywhere: the home, every screen, the "Start now" screensaver and the system screensaver.
3. **Formats:**
   - App names come from the apps themselves, in the device's language, so their A–Z order in All apps and the monogram's capital letter follow the device's locale.
   - Everything else follows the language the strings resolved to, so a German device shows English text with English dates:
     - the date on the home and in the screensaver;
     - "Last used";
     - the month in photo captions;
     - the version month in About;
     - the decimal separator in storage sizes.
4. **Language changes:** when the device's language changes, every screen updates without a restart, app names included.
5. **Clock:** the clock format gets an "Automatic" choice, which follows the device's 24-hour setting. It becomes the default. "24-hour" and "12-hour" stay, and a stored choice is kept. The night hours in Screensaver follow the clock format; today they are always 24-hour.
6. **Photo folder:** the screensaver reads `Pictures/Lanternfish`, which replaces `Pictures/Salvaschermo`.
7. **No "Shield" in the interface:**
   - "Impostazioni dello Shield" becomes "Device settings" ("Impostazioni del dispositivo");
   - "on the Shield" becomes "on this device";
   - the folder text names no device.
8. **Back:** Back closes menus, pickers, Move and the settings panel on Android 16 and later too. With targetSdk 37, Android may deliver Back there as a callback instead of a key.
9. **Mockups in English:**
   - every screen, sheet and component text in `design/lanternfish-launcher.figcraft` is in English, with the Italian kept only in the translation;
   - the file shows the new choices (Automatic in the clock sheet, Device settings, the new folder);
   - the pack's `design/lanternfish-icon-pack.figcraft` gets the same pass in English, in the pack repo.

   Andrian approves the mockups before any interface code changes.
10. **Automatic check:** a check stops this coming back. It fails when:
    - a string in `values/` has no Italian in `values-it/`, or the reverse;
    - main code formats display text with a fixed language (`Locale.ITALIAN`, `Locale.ITALY`, `Locale.ENGLISH`, `Locale.US`).

## Non-goals

- Languages other than English and Italian.
- Syncing with Android 13's own per-app language setting.
- Translating app names.
- AM/PM in 12-hour mode: the time stays as it is today, with no marker. One exception, decided by Andrian on 2026-12-14: the night-hours row in Screensaver shows AM/PM on a 12-hour clock ("12:00 AM – 7:00 AM"), because "12:00 – 7:00" alone is ambiguous.
- Moving photos on the Shield: Task 18 pushes them straight to the new folder.

## Anti-goals

- A screen that mixes languages, or keeps the old language after a change.
- A screen that starts in one language and flips to another.
- English that reads like a translation.
- Back that skips a menu, a sheet or Move and jumps to the home.
- Losing stored settings.

## Constraints

- **Git:**
  - work on branch `localization`, off `main` at b8ec574, and do the pack's mockup pass on a branch of the pack repo;
  - `main` fast-forwards only with Andrian's OK;
  - commits follow each repo's style and carry no AI attribution;
  - `.figcraft` files go through Git LFS.
- **Architecture:** features depend only on `:core:*`, and `:core:domain` stays pure JVM.
- **English:**
  - British spelling and typographic quotes and apostrophes, as in the pack ("Licence", “All apps”).
  - Key terms: All apps, Add to home, Remove from home, Move, App info, Uninstall, Settings, Home, Background, Icons, Screensaver, About, Device settings, Last used, Start now.
  - Background names: Black, Aurora, Nebula, Matrix.
- **adb commands** inside strings stay word for word, apart from the new folder.
- **Mockups:** follow `figcraft.md` in the shared memory. Pass the document on every call, save after every batch, and edit the design system's instances and component properties, never flat copies.
- **Devices:**
  - only the emulator `ShieldLauncherTV`, which runs Android 11, so the Android 16 Back path is covered by tests only;
  - leave the emulator as it was found, its language included;
  - never the Shield.
- **Tests:** `.\gradlew test :app:assembleDebug` and `python -I -m unittest discover -s design/tools` stay green.

## Approaches

### Turning dates and times into text

1. **Format in the screens.** *Chosen by Andrian.* View models and readers pass on values, not text, and the composables turn them into text in the current language. A language change redraws every screen, so all text updates at once. The domain keeps the rules, tested on the JVM.
2. **Pass the language into the current formatters.** *Rejected.* "Last used" is built in the home's view model, and the view model outlives a language change. It would stay in the old language until a restart, and the word order would still need a pattern per language.
3. **Android's relative dates** (`DateUtils`, ICU). *Rejected.* The wording is Android's own and varies between versions, and it is harder to test.

### Applying the language

The resources decide. The launcher stores and applies nothing: Android resolves `values/` or `values-it/` for each entry point, the system screensaver included.

## Design

- **Dates and times:**
  - `HomeCard.lastUsed` becomes a value: a small sealed type in `:core:domain` with four cases (today with a time, yesterday with a time, a date this year, an older date). Its rule is tested on the JVM.
  - `DeviceInfo` returns the version name, the update date and the byte counts, so `AboutReader` stops building text.
  - Composables format through one helper in `:core:ui`. The helper:
    - takes the locale from the language the strings resolved to (`ui_language`), not the device's;
    - takes the word order from `DateFormat.getBestDateTimePattern(locale, skeleton)`, with these skeletons: home date `EEEEdMMMM`, last used `dMMMM` and `dMMMMy`, months `MMMMy`;
    - capitalises the first letter in that locale;
    - takes "today, %s", "yesterday, %s" and the storage text "%1$s of %2$s" from string resources.
  - `ClockText.time` stays in the domain; "Automatic" is resolved with `DateFormat.is24HourFormat` before it is called.
- **Sizes:** `ByteText` takes a locale for its decimal separator.
- **A–Z order and monogram:**
  - `AppCatalog` and `Monogram` take the device's locale instead of `Locale.ITALIAN`.
  - The catalogue reloads when the device's language changes, so app names and their order follow it.
- **Clock format:**
  - `ClockFormat` gains `AUTO`, the default in `LauncherSettings`; a stored value wins.
  - The picker offers Automatic, 24-hour and 12-hour.
- **Back:**
  - The five Back handlers that read keys (`PickerSheet`, `MenuFrame`, the menu in `AppGrid`, Move in `HomeState`, the settings panel in `SettingsScreen`) become `BackHandler(enabled = …)`, as in the pack.
  - `MainActivity`'s dispatcher callback stays the last one and goes to the home.
- **Folder:** `PhotoRepository` (`FOLDER`, `RELATIVE_PATH`), the strings, the comments and the docs say `Pictures/Lanternfish`.
- **Build:** `localeFilters` is set to `en` and `it`, so libraries' other translations don't mix in.
- **Docs:**
  - README and `design/README.md` use the English screen names;
  - the launcher design spec and the pack screen spec get a dated note that the mockups and the interface are English, with an Italian translation;
  - the Task 18 brief and the shared memory get the new folder.

## Order of work

1. The mockups, in both files. Andrian approves them.
2. The code: the strings, formats, clock, folder and Back.
3. The docs, then a side-by-side check of the screens against the approved mockups.

## Left to the builder

- The English text itself, within the constraints above. Andrian reads it with the mockups.
- Where "today" and "yesterday" live: a new `res/` in `:core:ui`, or `:core:designsystem`.
- How the check is built: a JVM test like the feature-entry check, or a Gradle task that `test` runs.
- How the catalogue hears about language changes.

## Verification

- **Unit tests:**
  - in English (Robolectric's default) and in Italian (`qualifiers = "it"`), for every date, time and size text and for the Automatic clock;
  - dates and sizes follow the language the strings resolved to, also where the device's locale differs.
- **Back tests:** for each of the five places, through the dispatcher.
- **On the emulator, in English and in Italian:**
  - walk through the home, All apps, Add to home, every settings section, the "Start now" screensaver and the system screensaver;
  - check that the English fits;
  - change the device's language with the launcher open; every screen must update;
  - then restore the emulator's language.
