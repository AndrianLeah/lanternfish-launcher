# Lanternfish Icon Pack — design

Date: 2026-12-14. Status: approved by Andrian on 2026-12-14.

## Intent

Andrian's own icon set leaves the launcher and becomes a **standalone icon pack**: a small Android app, in its own repository, in the standard format other launchers read.

- He can add or redraw an icon and reinstall only the pack, in seconds, without rebuilding or reinstalling the launcher.
- Other people can use the pack in other launchers, and Lanternfish stays clean if it is ever published: it ships no built-in app icons, only its own interface icons.
- On his Shield, nothing visible changes. The home keeps the same glyphs, tinted on each card's colour, exactly as today.

## Goals

1. A pack app, **Lanternfish Icon Pack**, built from the existing SVGs by the existing tool and installable on its own.
2. Lanternfish draws the pack's icons as tinted glyphs, the same look as today's built-in set, because the pack carries a marker saying its icons are glyphs.
3. Lanternfish no longer contains any app or brand icon. Its interface icons (`ui_*`, the launcher icon) and the mapping for the Android TV settings app stay.
4. Updating the pack updates the icons in a running launcher with no restart.

## Non-goals

- **Themed icons:** using an app's monochrome layer. Dropped by Andrian on 2026-12-14, because it needs Android 13 and the Shield runs Android 11.
- A variant with backgrounds for light launchers, an icon-request feature, or a dashboard screen inside the pack.
- The self-updater for the launcher and the pack: queued as a separate project after this one.
- A new app icon for Lanternfish itself, such as a lanternfish drawing: a separate design task.
- **Publishing:** it is a non-goal of this project, but it is planned. Andrian (2026-12-14): the pack will be a public GitHub repository, like the launcher and Xtra TV. Pushing happens later, in the updater project, which needs GitHub releases anyway, and only with his OK at that time. This project makes the pack repo ready for that day:
  - a README with what the pack is, how to build it, the Simple Icons credit (CC0) and a note that brand logos remain their owners' trademarks;
  - nothing private in the repo;
  - the design files in Git LFS.

  The licence is Andrian's choice when the repo goes public. Before the first push, rewriting the older history into LFS (`git lfs migrate`) is also his call.

## Anti-goals (a failure even if it technically works)

- The home or Tutte le app look different from today on the Shield.
- Changing an icon still requires rebuilding the launcher.
- The pack shows up as an app in Tutte le app or in the TV's app row.

## Constraints

- **Repositories:**
  - Pack: `lanternfish-icon-pack` (local git, no remote; it already holds `svg/`, `packages.json`, `source/` and `tools/`).
  - Launcher: `lanternfish-launcher`, on the branch `icon-pack` off `main`.
- **Toolchain** as in the launcher: AGP 9.3, Gradle 9.6, JDK 21, the Android SDK from `local.properties`. No new SDK packages and no licence acceptance.
- **Files:** native design files go through Git LFS, as they already do in both repos. No rendered PNGs in git.
- **Devices:** only the emulator AVD `ShieldLauncherTV`. The real Shield only with Andrian's explicit OK. Never the `XtraTV_API30` emulator.
- **Commits:** no AI attribution of any kind.
- **Text:** interface text is Italian, in `strings.xml`, with typographic apostrophes.

## How it works today (for reference)

- `IconResolver` (`:core:domain`) picks an icon in this order:
  1. the built-in set (`icon_packages.json`, package to set name, drawn as an `IconSource.Glyph` tinted with the card colour);
  2. the chosen pack (`IconPackIndex` from its `appfilter.xml`, matched by component, then by package, drawn as an `IconSource.Picture` in a circle);
  3. the fallback setting: initial in a disc or the app's own icon.
- `IconStyle.APP_ICONS` skips the set and the pack entirely.
- Packs are found through the actions `org.adw.launcher.THEMES` and `com.novalauncher.THEME`.
- A package-changed event already calls `IconRepository.forget(pkg)`, which drops a cached pack index.
- The set has 15 brand SVGs (16 package entries, since SmartTube has two) and 13 interface icons.

## Approaches considered

1. **Standard Nova/ADW icon pack with a Lanternfish marker. Chosen by Andrian (2026-12-14).** It contains vector drawables plus `appfilter.xml`, both generated from the SVGs. Lanternfish already reads the format, and so do most launchers that support packs. The marker gives the tinted look back in Lanternfish; elsewhere the icons appear white on a transparent background.
2. **Lawnicons-style monochrome pack.** Rejected: only Lawnchair, a phone launcher, reads it; no TV launcher does.
3. **Also keeping a built-in copy in the launcher.** Rejected: it defeats the purpose, since the launcher would still need rebuilding when an icon changes.

## The pack app

- **Name:** label "Lanternfish Icon Pack", package `io.github.andrianleah.lanternfish.iconpack`. *(Controller's call.)*
- **Build:** a single-module Gradle Android app with its own wrapper, `minSdk 26`, `targetSdk 37`, `versionCode` and `versionName` starting at 1 and "1.0". Debug-signed for now, like the launcher; real release signing comes with the updater project. *(Controller's call: `minSdk 26` costs nothing and widens use on other devices.)*
- **Contents:**
  - `res/drawable/<name>.xml`: one VectorDrawable per SVG in `svg/`, filled white `#FFFFFFFF`, on the 24 × 24 grid the SVGs already use. Generated by the tool and committed, as the launcher does today.
  - `res/xml/appfilter.xml`: one `<item component="ComponentInfo{package/activity}" drawable="name"/>` per mapped app, generated from `packages.json`.
  - An exported activity with intent filters for `org.adw.launcher.THEMES` and `com.novalauncher.THEME` (category `DEFAULT`), so launchers can find the pack. It has no `LAUNCHER` or `LEANBACK_LAUNCHER` category, so the pack never appears among the apps. If something opens it, it shows nothing and closes at once.
  - **Marker:** in the application element, `<meta-data android:name="io.github.andrianleah.lanternfish.ICON_GLYPHS" android:value="true"/>`. It means: these icons are single-colour glyphs; tint them.
- **Component names:** `appfilter.xml` needs each app's launch activity, and `packages.json` today maps only package to icon name.
  - `packages.json` grows to package → `{ "icon": name, "components": [activity, …] }`.
  - The activities come from one adb query on the Shield, listing its `LEANBACK_LAUNCHER` and `LAUNCHER` activities. That query needs Andrian's OK. Until it is made, the tool writes the package's main activity where it is known, from the emulator, and leaves the others out.
  - Lanternfish matches by package as well, so it works even without exact activities. Exact activities matter only for other launchers.
- **Tests:**
  - The tool's Python tests cover the new JSON shape, the white fill and the appfilter output.
  - A JVM test in the pack checks that every `appfilter.xml` drawable exists, every SVG is mapped by at least one package, and the manifest carries the marker and both actions.

## Changes in Lanternfish

- **Icon order:** chosen pack → fallback (initial or app icon). The built-in set step goes, and so does the separate "Stile" choice. *(Controller's call. With no built-in set, "Stile" would only duplicate "Pacchetto: Nessuno" plus "Se manca un'icona: Icona dell'app".)* Stored settings that say `APP_ICONS` map to pack "Nessuno" with fallback "Icona dell'app", so a user who chose app icons keeps them.
- **Default pack:** `iconPack` defaults to `io.github.andrianleah.lanternfish.iconpack`. When that pack is not installed, it counts as none, with the existing logic, so a fresh launcher without the pack shows initials. *(Controller's call.)*
  - **"Default" versus "Nessuno":** today `iconPack = null` covers both "never set" and "Nessuno", because the store removes the key. From now on:
    - an **absent key** means the default pack;
    - an explicit **"Nessuno"** is stored as its own value, the empty string `""`;
    - the picker's "Nessuno" option writes `""` and shows as selected for `""`.

    No migration is needed for real devices: the launcher has never been installed anywhere except the emulator, whose stored values may change. *(Controller's call.)*
  - **Drawable names:** the pack's drawables are named exactly after the SVG file (`play_store`, `youtube`, …), without the `ic_set_` prefix the launcher used. *(Controller's call.)*
- **Glyph packs:** when the chosen pack's application carries the marker, its icons come back as `IconSource.Glyph`, read as vectors from the pack's resources, so `AppIcon` tints them with the card's glyph colour exactly as the set does today. Without the marker, `IconSource.Picture`, as today. If a marked pack's drawable is not a vector, fall back to `Picture`.
- **Interface icons stay:** `ui_*` and `launcher` in `:core:designsystem`. The one system mapping (Android TV settings app → `ui_settings`) moves from `icon_packages.json` into a small launcher-owned table for system apps, still outside Kotlin code. The 15 brand drawables, their array entries and `icon_packages.json` are deleted.
  - **Where the system table sits:** the order is chosen pack → system table → fallback. The table applies only while a **glyph pack** (one with the marker) is in use, because it completes a glyph set. With a colour pack, or with no pack, the Android TV settings app gets the same treatment as any other app: the pack's icon, the initial, or its own icon. *(Controller's call. On the Shield, with the default glyph pack, this is the same as today.)*
- **Settings › Icone:**
  - The preview strip stays. The rows become "Pacchetto di icone" (Nessuno + installed packs; the marked pack is listed like any other) and "Se manca un'icona".
  - Descriptions are updated, and the empty case suggests installing Lanternfish Icon Pack. That suggestion is **text only**, with no link or install intent: the pack is not published, and installing it is done from the PC or, later, by the updater. *(Controller's call.)* With no pack, the preview strip simply shows what the home would show: initials or the apps' own icons.
  - The Licenze sheet no longer credits Simple Icons, since the launcher no longer ships brand logos; the pack's README carries that credit (the pack has no about screen).
- **Live update:** reinstalling the pack (`PACKAGE_REPLACED`/`CHANGED` for the pack's package) drops the cached pack index, the cached icons from that pack and the preview. Icons redraw with no restart. This needs a test.

## Verification

- Python tests, the pack's JVM tests and the launcher's full `gradlew test :app:assembleDebug` are green.
- On `ShieldLauncherTV`:
  1. Screenshots of the home, Tutte le app and Icone with the current `main` build.
  2. Install the pack and the new launcher and take the same screenshots. The Play Store card, whose glyph is in the pack, looks the same.
  3. Uninstall the pack: icons fall back to initials, and Icone offers to install it. Reinstall it: icons return without restarting the launcher.
  4. The pack does not appear in Tutte le app.
- Leave the emulator as found.

## Left to the builder

- How `appfilter.xml` and the drawables are generated: extend the existing tool.
- Whether the glyph path reads vectors with `ImageVector.vectorResource` on the pack's `Resources` or tints the drawable some other way, provided the look is identical.
- Where the system-apps table lives: an asset or a resource.
- Test names, and module-level code organisation within the existing architecture rules (features depend only on `:core:*`).
