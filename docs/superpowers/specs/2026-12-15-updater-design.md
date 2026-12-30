# Lanternfish Launcher: updates from inside the app

Date: 2026-12-15. Status: approved by Andrian on 2026-12-15 and built the same day.

Mockups: `design/lanternfish-launcher.figcraft`, page Screens, the frames "Home · Stage · update available" (and the same in Blocks and Board), "Settings · About", "Settings · Icons · pack update" and "Sheet · Updates · …"; page States, "Sheet · Updates · checking", "· couldn’t reach GitHub" and "· install failed".

## Intent

Version 0.1.0 is public, and each new one has to be downloaded and installed by hand. The launcher should notice a new version, say so quietly, and install it with the remote. Versions without the updater need one last manual install, so it ships early.

## Goals

1. **Notice:** when a newer release is on GitHub, a dot appears on the gear at home and on About in Settings. Nothing pops up over the home.
2. **Install:** Settings › About › Updates opens a sheet with the version, its notes and Install. The first time, Android asks to allow installs; after that, each update needs one confirmation.
3. **Check:** once a day by itself, and at any time with "Check for updates". A switch in About, "Check for updates automatically", turns the daily check off. It is on by default.
4. **Icon pack:** when the pack has a newer release, the "Open Lanternfish Icon Pack" row in Settings › Icons shows its version ("1.1.4 available"). The pack installs its own updates. It puts no dot on the gear: pack releases are frequent, and the dot means the launcher.
5. **Languages:** the new texts ship in all 13 languages.

## Non-goals

- Silent installs: Android 11 allows them only with root or device owner.
- Choosing older versions, or pre-releases.
- Installing the pack's updates from the launcher.

## Anti-goals

- A failed check or download that shows at home, slows it or crashes it: the launcher is the home screen.
- Losing the home list or the settings in an update.
- An offer that disappears when Android restarts the launcher.

## Constraints

- **Network:** the launcher has no network access today. It gets `INTERNET` and `REQUEST_INSTALL_PACKAGES`, and talks only to GitHub: the releases of the launcher and of the pack, and the APK. The README says so.
- **Android closes the app when "Install unknown apps" is allowed** (seen on the Shield with Xtra TV). The launcher then starts again at home, so the found release is stored, and the dot and the offer are still there.
- **Same signing key:** Android refuses an update signed with another key. The debug build on the Shield can't update to a release; it has to be uninstalled once.
- Android 11 to 17, remote only, no new library.

## Approaches

1. **Adapt the icon pack's updater into a module of its own, `:core:update`.** *Recommended.* Its check, download and install are already released, with their tests; the launcher adds the stored release, the daily check and an app-wide life. All network code and both permissions stay in one module.
2. **Adapt Xtra TV's.** Similar parts, but built around a dialog that opens at launch, which a home screen shouldn't do.
3. **A library shared by the three apps.** One copy instead of three, but three repositories would depend on a published artifact for about 450 lines.

## Design

- **`:core:update`** (Android library, depends on `:core:data` for the settings and the process's scope): `Version`, `Release`, `GitHubReleases` (the repository is a parameter: launcher or pack), `ApkDownloader`, `UpdateInstaller`, `UpdateInstallReceiver`, `Updater`, `UpdateStore`.
- **`Updater`** is one per app, in the application's scope, so a download goes on when the sheet or Settings closes. Its states are the pack's: not checked, checking, up to date, check failed, available, downloading, download failed, needs permission, installing, install failed.
- **When it checks:** each time the launcher comes to the front, if the switch is on and the last successful check is a day old. After a failed check it waits an hour. A failed automatic check stays silent; only a check asked for in the sheet shows "Couldn't reach GitHub".
- **`UpdateStore`** keeps the time of the last check and the newest release of the launcher and of the pack. A stored release that is no longer newer than the installed version is ignored.
- **The pack** is checked at the same time, only while it is installed.
- **The sheet** reuses `PickerSheet`. Its one button follows the state: Install, Allow, Try again or Check for updates; while downloading or installing there is none. Back closes it without stopping the download.
- **Design system:** a dot on `ToolbarItem` and on the sidebar's `MenuItem`, a `SheetButton` and a `ProgressBar`.
- **Release notes** are the annotated tag's message, as today, up to six lines, in English. `RELEASING.md` says to write them as short bullets, because people now read them on the TV.

## Verification

- **Unit tests:** versions, GitHub's answers, notes, when a check is due, the stored release after a restart, every state, a cancelled install, a download cut short, and focus when the button leaves.
- **On `ShieldLauncherTV`:** two local builds with the same key, the second offered by a local server through a debug-only address. Allow installs, update, and check that:
  - the home comes back by itself;
  - it is still the default home;
  - the home list and the settings are kept.
- **The real path** is the first update between two published versions (0.2.0 to the next one), because only GitHub has the release key.

## Found while building

- **The home doesn't come back by itself on Android 11.** When the launcher is replaced, Android shows the app that was open before it, and Android 11 doesn't let an app in the background open a screen. From Android 12 the home app may (AOSP, `isHomeApp`). So the new version asks to come back after an update the user confirmed (`UpdatedReceiver`), and the sheet says to press Home if another app shows up. An update installed from a PC never takes the screen.
- **Android TV's permission screen is a list**, with the icon pack above the launcher when both can install. The sheet says which one to turn on.
- **Android's question never opens over another app.** If the launcher isn't in front when the download ends, the offer stays for later.
- **Android's installer closes before the install ends**, so the launcher is back in front when a refusal arrives. The sheet says "Installing" for up to 20 seconds and then offers the update again; a failure is told whenever it comes.
- **An update of the only home hung a Shield** (0.5.4 to 0.6.0, 2026-12-30, fixed in 0.6.1). Android 11 freezes the launcher while it installs the update. With no other app open behind it, Android opens the home at once, can't start it, stops it and opens it again until the install ends: 224 times in 15 seconds. For each it put up the theme's start window, 8 MB, faster than it took them down. The memory ran out, the TV's composer failed and the screen turned green, and Android restarted itself after five minutes. The home's theme now asks for no start window (`StartWindowTest`). Android goes on opening the home, at no cost.
  - The first update to 0.6.1 still has the windows: Android reads the theme that it kept of the version before. There are none with another app open behind the home, or with the TV asleep.
  - To see it on an emulator, turn off every other home, close every app, and count `Splash Screen` in `dumpsys SurfaceFlinger --list` while a release build installs over itself.
- **Install asks GitHub again first.** The stored offer may be a day old; the newest release is the one installed.
- **The download names the launcher, not the device.** The platform's own User-Agent holds the device's model.

## Left to the builder

- The exact English of the less common states, within the mockups' tone.
- Where the resume hook sits (`MainActivity` or the application).
- The translations are made by one Haiku agent per language and reviewed side by side, as on 2026-12-14.
