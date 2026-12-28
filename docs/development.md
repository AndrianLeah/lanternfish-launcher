# Development

## Build and install

Use JDK 21 and point `sdk.dir` in `local.properties` to your Android SDK. With ADB connected to your Android TV, run the following from the repository root:

```sh
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

On Windows, use `.\gradlew.bat` in place of `./gradlew`.

Press Home on the remote and choose Lanternfish Launcher when Android TV asks which launcher to use.

A release build comes with its start-up profile, the rules in `app/src/main/baseline-prof.txt` and the libraries’ own, compiled for each range of Android into `app/build/outputs/apk/release/baselineProfiles/<n>/app-release.dm` (`output-metadata.json` says which range each is for). Install the APK with the one for the TV’s Android, so Android compiles it as it installs it, as an update from the launcher does:

```sh
adb install-multiple app/build/outputs/apk/release/app-release.apk app/build/outputs/apk/release/baselineProfiles/1/app-release.dm
```

The two files must share their name before the extension, as they do there.

The public APK uses a different signing key from development builds. To install it over a debug-signed build of the same app, first uninstall that build. Uninstalling clears its launcher settings.

## Try an update

A debug build can look for launcher updates on your computer instead of GitHub. Give both builds a version, which requires a signing key in the environment (any PKCS12 key with the alias `lanternfish-launcher`; debug builds still use the debug certificate):

```sh
./gradlew :app:assembleDebug -Planternfish.version=0.2.0 -Planternfish.releases=http://127.0.0.1:8765/latest.json
```

Serve a `latest.json` shaped like [GitHub’s latest release](https://docs.github.com/en/rest/releases/releases#get-the-latest-release) (`tag_name`, `body`, and `assets` with `name`, `size` and `browser_download_url`) beside the newer APK, and forward the port with `adb reverse tcp:8765 tcp:8765`. A debug build gets no start-up profile, and a release build asks only GitHub: try a profile with `adb install-multiple`, as above.

## Checks

```sh
./gradlew test :app:assembleDebug
python -I -m unittest discover -s design/tools
python -I -m unittest discover -s site
node --test "site/tests/*.test.mjs"
```

`.\scripts\read-report.tests.ps1` tests the script that [reads a crash report](../RELEASING.md#read-a-crash-report), on Windows and once the launcher has been built.

The Gradle checks run Android lint, compile `:core:domain` against the Java 8 API, and validate resource keys, placeholders and plural forms in every supported language.

Every size, colour and spring lives in a design token, structured as Material 3 Expressive's and doubled for the 1920-wide grid. The theme's own are in `:core:designsystem`: `NeutralColorScheme` and `ComponentColors`, `AppColorScheme` (an app's colour roles, drawn inside `AppTheme`), `LauncherTypography` and `HeroType`, `CornerTokens` and `LauncherShapes`, `LauncherMotionScheme` and `LayoutTokens`. Each component and screen keeps its own in a `<Name>Tokens.kt` beside it, on those scales. `TokenCheckTest` reads the design system and the features statement by statement, and fails on a number or a file's own constant turned into `dp` or `sp`, a colour with numbers (`Color(…)`, `Hue(…)`, an app colour) or named (anything but `Color.Transparent` and `Color.Unspecified`), or a `spring` or `tween` given numbers or a file's own constants; only the token files, the theme and two drawings (`StylePreviews.kt`, `ShapeMesh.kt`) hold values. It cannot see a plain number that becomes a size further on, such as a drawing's own coordinates (the album's arrangements, the start screen's light): positions on a screen go in its tokens all the same.

Every preferences file is made by `preferencesFile` in `:core:data`, which does its work on the IO threads. The first to read a DataStore starts it while every other reader waits, so a store read on the busy main thread would hold up the whole launcher. `StorageCheckTest` fails on a store made anywhere else.

The app uses Kotlin, Compose for TV and Hilt. Features share only `:core:*` modules and register through `FeatureEntry`. See the [module map](superpowers/specs/2026-12-13-modular-architecture-design.md#module-map) and the [interface design and drawables](../design/README.md).

## Where to add things

- **A setting:** a value of `LauncherSettings` and its line in `STORED_SETTINGS`; `SettingsStoreTest` fails while the line is missing. Its row goes in its section of `:feature:settings`, and a section takes what it needs from `SectionScope`.
- **A choice** of a setting, a home style, a background or a screensaver: a value of its enum. The compiler then asks for its label, its preview and its screen, as every `when` on these has no `else`: keep it so.
- **A home style's screen:** a composable on `HomeScene`, which holds the apps, the clock and the actions.
- **Something that takes the focus** and changes colour and corner with it: `FocusSurface`, or `FlatSurface` below it.
- **A feature:** a module on the `launcher.android.feature` plugin, in `settings.gradle.kts` and in `:app`, with its `FeatureEntry` bound into the set.

## Crash reports

After a crash the next start shows a QR code whose link carries the whole report to [`site/report`](../site/report), and nothing leaves the TV by itself. [Its design](superpowers/specs/2026-12-28-crash-reports-design.md) says when, and what a report never holds. What to keep in mind elsewhere:

- **Nothing of the launcher is made before the code shows,** or what crashed would crash again before it: `LauncherApplication` and `MainActivity` inject everything but the reports as `dagger.Lazy`, and their tests fail on anything else.
- **A new screen** gets its name in `ScreenNames.kt`, from the closed list of its kinds: never what it shows. A screensaver tells its own through `ScreenWatch`.
- **A new sentence for an error** of the launcher’s own reaches a report only once its exact shape is in `Sentences.kt`.
- **`site/report/words/words-1.txt`** packs the reports and unpacks them on the site. A TV with an old version goes on writing with the list it was built with, so a list that was released never changes: better words are a new file with a new number, beside the old one.

See [Releasing](../RELEASING.md) to publish a signed APK.

## Landing page

Build the static site and serve it locally from the repository root.

```sh
python -I site/build.py
python -I -m http.server 8000 --bind 127.0.0.1 --directory build/site
```

Open [the local preview](http://127.0.0.1:8000/). The page is written by hand in [`site/`](../site), with no build tools or libraries, on the same design system as the launcher: Material 3 Expressive at the web’s size (one CSS pixel is one of its units), with the launcher’s tones of each app (`AppColorScheme`) and its shapes (`ShapeTable`). The custom properties at the top of the stylesheet are its tokens, named as M3E’s roles and steps (`--md-sys-color-primary`, `--md-sys-typescale-body-large-size`, `--md-sys-shape-corner-large`, `--space-16`, `--md-sys-motion-duration-medium2`) or after the component they belong to (`--button-height`); the rules take every value from them. `python -I -m unittest discover -s site` checks it: outside the custom properties, a length in px, rem, em or ch, a time, an easing curve or a colour written out fails, while percentages, viewport lengths, angles and plain numbers pass. So the page can’t drift off the design system’s steps one value at a time. The screens in it are not pictures: `screens-v3.js` draws them with the launcher’s measures and springs, and runs its shaders (`feature/background/src/main/assets/shaders`) for the backgrounds, so change them there when the launcher’s look changes. `confluenza-v1.js` draws the start's beams folding into Marea at the end of the page, from the same curves as [`design/marea/confluenza.js`](../design/marea/confluenza.js) and the launcher's `Confluenza.kt`: change the three together. The build writes the tonal Marea ([`design/marea/marea-tonal.svg`](../design/marea/marea-tonal.svg)) into the header of every page, and, for a browser without scripts, the swim at rest ([`swim.svg`](../design/marea/swim.svg)) recoloured in the same tones into the install window, framed as `confluenza-v1.js` frames it; the stylesheet gives their gradients the page's colours. The pages in `site/` hold stand-ins in their place, so look at the build. `404.html` also mends the links of reports whose `#` an app rewrote as `%23`; Python’s server doesn’t show it, GitHub Pages does. Only the photos in `site/photos` are pictures, from [Unsplash](../site/credits.html). When you change its style or its script, give the file a new number: browsers keep the old one. Its design is [`landing.figcraft`](../design/landing.figcraft): change the two together.

The social card is [a PhotoCraft file](../design/social-preview.pcraft), 1280 × 640, with live type in Bricolage Grotesque and Rethink Sans (load them from `core/designsystem/src/main/res/font` where they aren't installed). Export it as a lossless WebP with a new number, `docs/images/social-preview-v4.webp` now, and point the page's `og:image` at it; GitHub has its own copy, a PNG export uploaded under Settings › Social preview.

The [Pages workflow](../.github/workflows/pages.yml) publishes the build when the repository uses GitHub Actions as its Pages source.
