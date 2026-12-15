# Development

## Build and install

Use JDK 21 and point `sdk.dir` in `local.properties` to your Android SDK. With ADB connected to your Android TV, run the following from the repository root:

```sh
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

On Windows, use `.\gradlew.bat` in place of `./gradlew`.

Press Home on the remote and choose Lanternfish Launcher when Android TV asks which launcher to use.

The public APK uses a different signing key from development builds. To install it over a debug-signed build of the same app, first uninstall that build. Uninstalling clears its launcher settings.

## Try an update

A debug build can look for launcher updates on your computer instead of GitHub. Give both builds a version, which requires a signing key in the environment (any PKCS12 key with the alias `lanternfish-launcher`; debug builds still use the debug certificate):

```sh
./gradlew :app:assembleDebug -Planternfish.version=0.2.0 -Planternfish.releases=http://127.0.0.1:8765/latest.json
```

Serve a `latest.json` shaped like [GitHub’s latest release](https://docs.github.com/en/rest/releases/releases#get-the-latest-release) (`tag_name`, `body`, and `assets` with `name`, `size` and `browser_download_url`) beside the newer APK, and forward the port with `adb reverse tcp:8765 tcp:8765`.

## Checks

```sh
./gradlew test :app:assembleDebug
python -I -m unittest discover -s design/tools
```

The Gradle checks run Android lint, compile `:core:domain` against the Java 8 API, and validate resource keys, placeholders and plural forms in every supported language.

The app uses Kotlin, Compose for TV and Hilt. Features share only `:core:*` modules and register through `FeatureEntry`. See the [module map](superpowers/specs/2026-12-13-modular-architecture-design.md#module-map) and the [interface design and drawables](../design/README.md).

See [Releasing](../RELEASING.md) to publish a signed APK.

## Landing page

Build the static site and serve it locally from the repository root.

```sh
python -I site/build.py
python -I -m http.server 8000 --bind 127.0.0.1 --directory build/site
```

Open [the local preview](http://127.0.0.1:8000/). The [FigCraft file](../design/landing.figcraft) supplies the layout, and the [PhotoCraft file](../design/social-preview.pcraft) holds the editable social card. The [Pages workflow](../.github/workflows/pages.yml) publishes the build when the repository uses GitHub Actions as its Pages source.
