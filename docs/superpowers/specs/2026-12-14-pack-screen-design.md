# Lanternfish Icon Pack — its own screen

Date: 2026-12-14. Status: approved by Andrian on 2026-12-14.

> **Changed 2026-12-14:** Andrian made the pack English-primary, with an Italian translation (`values/` English, `values-it/` Italian). The GitHub issue form ("Icon request", title prefix "Icon: ") and the request URL are English only. Wherever this document gives the pack's text, the form or the title in Italian ("Richiesta di icona", "Icona: ", "interface text is Italian"), the English applies; the Italian is the translation. The launcher is English too, with an Italian translation (see the [localization design](2026-12-14-localization-design.md)).
Mockups: `lanternfish-icon-pack/design/lanternfish-icon-pack.figcraft`, page "Icon Pack" (Git LFS). They have been in English since 2026-12-14 (branch `english-mockups` of the pack repo). The frames are Icons, To draw, To draw with the QR sheet, Updates in two states, About, and the 320×180 banner.

## Intent

The icon pack gets its own TV screen, so it is a complete app for anyone, including people who use other launchers. Andrian also uses it as a workbench, because it shows which of his apps still need an icon. Andrian asked for this on 2026-12-14. It comes before the repos are published, so the pack goes public complete.

What he asked for:
- a screen for the pack;
- icon requests through GitHub issues;
- pack updates from that screen.

## Goals

1. A D-pad TV screen in the pack, titled "Lanternfish Icon Pack", with four sections as in the mockups.
   - **Icone:** the pack's icons in a grid, with their names.
   - **Da disegnare:**
     - lists the installed TV apps that have no icon in the pack;
     - you select one or more and press "Richiedi";
     - a sheet then shows a QR code that opens a prefilled "icon request" issue on GitHub.
   - **Aggiornamenti:** the installed version. The check and the install arrive with the updater project, piece 3; see Non-goals.
   - **Informazioni:**
     - the version and the licence, GPL-3.0;
     - the Simple Icons credit (CC0 1.0), and a note that brand logos remain their owners' trademarks;
     - the repo address, `github.com/AndrianLeah/lanternfish-icon-pack`.
2. The pack appears in the TV's app row, with the banner from the mockups. That way other launchers can open it.
3. Lanternfish hides its own pack from Tutte le app and Aggiungi alla home. It opens the pack from a new "Apri Lanternfish Icon Pack" row in Settings › Icone, shown only when the pack is installed.
4. The pack repo gains a GitHub issue form, "Richiesta di icona", whose fields the QR link fills in.

## Non-goals

- **The update logic itself.** Checking GitHub releases, downloading and installing belong to piece 3, together with the release signing. Piece 3 also adds the "Disponibile la 1.1 / Installa" state and the "Cerca aggiornamenti" row from the mockups, and Lanternfish's note on the Icone row. Until then, Aggiornamenti shows only "Versione installata X".
- **Creating issues from the TV.** No GitHub API call, and no token in the APK: anyone could pull a token out of the APK and spam the repo.
- **Per-app icon choice** ("Cambia icona"). That is a launcher feature, possibly later in Lanternfish.
- **Publishing the repo, LICENSE files and the history rewrite.** These are piece 2.
- **A Lanternfish brand icon.** The ring-with-dot mark in the mockups is a placeholder.

## Anti-goals

- The pack shows up in Lanternfish's app grids.
- Any secret ships in the APK.
- The screen looks or moves differently from Lanternfish's settings.
- A request leaks apps the user did not choose.

## Constraints

- **Pack repo:** `lanternfish-icon-pack` (`main`, local), with the toolchain of the icon pack plan: AGP 9.3.1, Kotlin 2.4.10, Gradle 9.6.0, JDK 21, `minSdk 26`, `targetSdk 37`.
- **Launcher repo:** `lanternfish-launcher`, on branch `pack-screen` off `main`. It keeps the architecture rules: features depend only on `:core:*`, and `:core:domain` stays pure JVM.
- **Text and commits:** interface text is Italian, with typographic apostrophes. Commits carry no AI attribution.
- **Licences:** GPL-3.0 for both repos. Any library added must be GPL-3.0-compatible.
- **Files:** design files go through LFS, and no rendered PNGs go into git.
- **Devices:** the emulator `ShieldLauncherTV` only. The Shield only with Andrian's OK.

## Approaches

1. **Compose for TV with the launcher's look copied in.** *Chosen: the controller's call, stated to Andrian.* The pack copies the needed colours, type styles, fonts (OFL) and component shapes from the launcher's design system, and uses tv-material focus handling. The APK grows to a few MB.
2. **Classic Views or the leanback library.** Rejected: a smaller APK, but it looks different and focus needs more hand-work.
3. **A design-system library shared by both repos.** Rejected for now, as too much machinery for one screen. Revisit if the pack grows.

## Design

### Pack

- **Activities:**
  - A new `MainActivity` with `LEANBACK_LAUNCHER` and `LAUNCHER`, using the banner from the mockups.
  - `ThemeActivity` stays as it is, for launcher discovery.
  - The pack's `PackContentsTest` currently asserts there is no launcher category; it changes to assert `MainActivity` carries both categories and `ThemeActivity` carries neither.
- **Package visibility:** `<queries>` for `MAIN` + `LEANBACK_LAUNCHER` and `MAIN` + `LAUNCHER`, nothing broader. No `QUERY_ALL_PACKAGES`.
- **App names for Icone:** `packages.json` entries gain a `"name"` field, the display name (for example "Stremio").
  - The generator writes a small resource mapping each icon to its display name, taken from the first package in sorted order that uses the icon.
  - Each icon gets one tile, labelled with that name.
  - The generator rejects an entry without a name.
- **Da disegnare:**
  - The list holds the TV-launchable apps, minus the pack itself, minus every package the pack maps.
  - Each row shows the app's own icon, its label and its package; rows are sorted by label.
  - Pressing OK on a row toggles a check mark.
  - "Richiedi" works only with at least one app checked. At most 10 apps go in one request, to keep the QR readable; with more checked, the sheet says so and lists the first 10. *(Controller's call.)*
  - When every app has an icon, the empty state reads "Tutte le tue app hanno un’icona."
- **The QR link:**
  - It encodes `https://github.com/AndrianLeah/lanternfish-icon-pack/issues/new?template=icon-request.yml&title=…&apps=…`, URL-encoded.
  - `apps` holds one line per chosen app: `Name — package/activity`.
  - The QR code is drawn by a small GPL-compatible encoder, with no network use.
- **Issue form:** `.github/ISSUE_TEMPLATE/icon-request.yml` has:
  - a title prefix "Icona: ";
  - a required `apps` textarea;
  - an optional "Note" field;
  - a label `icon request`.
- **Aggiornamenti for now:** only "Versione installata X", with X the `versionName`.
- **Banner and app icon:** the banner follows the mockup. The adaptive app icon uses the same ring-with-dot mark, replacing the current foreground.

### Lanternfish

- **Hiding the pack:** the catalogue behind Tutte le app and Aggiungi alla home leaves out `LauncherSettings.DEFAULT_ICON_PACK`. That is Lanternfish's own pack, so this is not a third-party package name in code.
- **Opening the pack:**
  - Settings › Icone gets an "Apri Lanternfish Icon Pack" row, shown only when the pack is installed, above "Pacchetto di icone".
  - OK starts the pack's leanback launch intent, falling back to its plain launch intent.
  - Back from the pack returns to Icone. That comes from the system, which needs a check on the emulator.

### Decisions from the builder check *(controller's calls)*

- **Which apps Da disegnare lists:** the same rule as Lanternfish's catalogue.
  - Apps with a `LEANBACK_LAUNCHER` activity, plus `LAUNCHER`-only apps whose package has no leanback activity.
  - One row per package.
  - System apps that were never updated (`FLAG_SYSTEM` without `FLAG_UPDATED_SYSTEM_APP`) are left out, as in Lanternfish's default, so the Shield's built-in apps don't flood the list.
  - Excluded: the pack itself, plus every package that appears in the pack's `appfilter.xml`, at component or package level. The pack reads that file from its own resources at runtime. A package match is enough.
- **Display names in `packages.json`:** Analiti, Artemis, Button Mapper, Downloader, GeForce NOW, Just Player, Play Store, Prime Video, SmartTube (both SmartTube packages), Spotify, Stremio, Twitch, VLC, Xtra, YouTube.
- **Request lines:** one line per app: `Label — package/activity`.
  - The label is the app's own label.
  - The activity is the leanback one, otherwise the first launcher activity.
- **Cap:** at most 10 apps can be checked. Checking an 11th shows the hint "Al massimo 10 app per richiesta" and doesn't check it. The sheet always matches what is checked.
- **Verifying the link before the repo is public:**
  - Before publishing, tests check that the URL's query parameters match the issue form's field ids (GitHub fills fields by id), plus the template name and the encoding.
  - The live check (the form opening prefilled) moves to piece 2, right after the first push.
- **Banner and icon as shipped assets:**
  - The banner is a vector drawable, with the lettering converted to outlines in FigCraft and exported as paths.
  - If that proves impractical, a lossless WebP is used. No PNG.
  - The adaptive icon foreground is a vector.
- **Dependencies:** new Maven dependencies are allowed and resolve through Gradle as usual. The Compose, tv-material and coroutines versions match the launcher's version catalogue. The QR encoder, plus a decoder used only in tests, must be GPL-3.0-compatible.
- **Lanternfish wiring:**
  - The pack is hidden in the pure-domain catalogue filter: it takes a set of hidden packages, holding Lanternfish's own pack id and nothing else.
  - The pack is opened through a new `AppActions.launchPackage(pkg)` in `:core:data`. It tries the leanback launch intent first, then the plain one.
  - Settings › Icone knows the pack is installed from the existing installed-packs list.
- **Pack entry:** `ThemeActivity` is unchanged. Other launchers show the label "Lanternfish Icon Pack".

## Verification

- **Tests:** pack (JVM and Python) and launcher (`gradlew test :app:assembleDebug`) are all green. New tests cover:
  - the name mapping;
  - the request URL: the chosen apps only, the encoding, and the 10-app cap;
  - the QR encoding, decoded back in a test;
  - the manifest categories and `<queries>`;
  - the launcher's filtering of the pack and its Icone row.
- **On `ShieldLauncherTV`:**
  - Install the pack and the launcher.
  - The pack is absent from Tutte le app and Aggiungi alla home, and the Icone row opens it.
  - Walk the four sections and compare each one with its mockup.
  - Select two apps, press Richiedi, and decode the QR from a screenshot. The decoded URL must match the expected link. The live form check comes in piece 2.
  - Back returns to Icone.
  - Leave the emulator as found.

## Left to the builder

- **Copy:** exact wording beyond the mockups and this document.
- **Screen code:** the layout inside the Compose screen, how theme tokens are copied, and how the names resource is generated.
- **QR library:** which QR encoder to use, within the licence constraint.
- **Tests:** test names.
