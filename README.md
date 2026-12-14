# Lanternfish Launcher

An Android TV launcher made for the NVIDIA SHIELD TV on an OLED TV: a black home you fill yourself, all your apps, settings, a photo screensaver and optional animated backgrounds. It needs Android 11 or later.

- **The home starts empty.** Add the apps you want with the "+" card, then move or remove them with a long press on OK.
- **Made for OLED.** Pure black, colour only as light around the focused app, and static elements dimmed against burn-in.
- **Icons from icon packs.** It draws the [Lanternfish Icon Pack](https://github.com/AndrianLeah/lanternfish-icon-pack) by default, tinted with each app's colour, or any Nova or ADW icon pack you install.
- **Photo screensaver.** It shows the pictures in the device's `Pictures/Lanternfish` folder, and only the clock at night if you want.
- **Your language.** The interface follows the device's language: English, Italian, German, Spanish, French, Portuguese (Brazil), Dutch, Polish, Russian, Turkish, Japanese, Korean or Chinese (Simplified), and English on any other.

## Install

There is no release yet: build the APK with JDK 21 and the Android SDK (its path in `local.properties`), then install it over adb:

```
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Press Home on the TV and pick Lanternfish Launcher when Android TV asks which home to use.

## Checking a change

```
./gradlew test :app:assembleDebug
python -I -m unittest discover -s design/tools
```

`test` also runs Android lint on `:app` and the Android modules it depends on, and compiles the pure-Kotlin `:core:domain` against the Java 8 API only, which Android 11 supports, so a newer Java API fails the build. English lives in `values/` and each translation in its own `values-<language>/`: every string must be in every language with the English placeholders and the language's plural forms, and `test` fails when one is missing.

## Architecture

The launcher is written in Kotlin with Compose for TV and Hilt, in these Gradle modules:

- `:app`: the shell, with `LauncherApplication`, the HOME activity `MainActivity`, and `LauncherRoot`, which draws the background and then the current screen.
- `:core:domain`: plain Kotlin rules for colours, the home list, the app catalogue, icon choice, the settings model and store, clock and size text, the last-used rule and the slideshow.
- `:core:designsystem`: tokens, type, theme, components, icons and fonts.
- `:core:ui`: shared D-pad behaviour (long press on OK, menus, focus wrapping), the clock tickers, the Automatic clock format's read of the device's 24-hour setting, and `LocalizedText`, which turns dates and sizes into text in the language the strings resolved to.
- `:core:data`: the platform behind interfaces (installed apps, launching, usage, icons and icon packs, photos, system screensaver settings, device info), the settings DataStore and the shared stores.
- `:core:navigation`: the screens, `LauncherNavigator`, the `FeatureEntry` contract and `FocusedApp`.
- `:core:testing`: fakes of the core interfaces, for tests.
- `:feature:home`: the home row, its app menu and Move.
- `:feature:apps`: All apps and Add to home.
- `:feature:settings`: the settings sections and pickers.
- `:feature:screensaver`: the photo screensaver, as a dream and as an activity, and its settings link.
- `:feature:background`: the animated backgrounds, GLSL shaders tinted by the focused app.

A `:feature:*` module depends only on `:core:*` modules; `:app` depends on everything. Features reach each other only through core contracts: navigation goes through `LauncherNavigator`, the focused card through `FocusedApp`, and starting the screensaver or opening a settings section through explicit intents. Each feature registers its screens with the shell as a Hilt `@IntoSet FeatureEntry`. The feature convention plugin in `build-logic` fails the build when a feature depends on another feature.

## Design

The `design/` folder holds the FigCraft file and the launcher's own interface icons, with the tool that turns them into drawables (see `design/README.md`). The app icons live in a separate repository, the [Lanternfish Icon Pack](https://github.com/AndrianLeah/lanternfish-icon-pack), installed as its own app (`io.github.andrianleah.lanternfish.iconpack`) and drawn by the launcher as tinted glyphs. The launcher keeps only its interface icons and `system_icons.json`, its table of system apps such as the Android TV settings; Settings › Icons picks the pack, and any installed Nova or ADW icon pack can be chosen instead. Third-party package names live only in the icon pack's `packages.json`. The pack has a screen of its own (its icons, the apps still to draw with a QR code to request them, updates and credits): open it from Settings › Icons, where the "Open Lanternfish Icon Pack" row appears while the pack is installed; the pack is hidden from All apps and Add to home.

## Licence

Free software under the [GNU GPL 3.0](LICENSE). The app ships the licence of its fonts (Bricolage Grotesque, Rethink Sans: SIL OFL 1.1); its system icons are drawn on Material Symbols (Apache 2.0).
