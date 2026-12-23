# Code audit and refactor

An audit of every module's main code at `d810a47`, and the work that follows from it. The aim: modular, tested, typed code that is easy to extend, with nothing changed in how the launcher looks or behaves beyond the bugs fixed here.

## Bugs

| # | Where | What goes wrong |
| --- | --- | --- |
| B1 | `PackageRemovedReceiver` | An app uninstalled while the launcher is not running leaves its tile size stored. Installed and added again, it comes back at the old size. The home store's own two removals drop both. |
| B2 | `AppRepository.refresh` | Every package broadcast starts its own query, side by side. An app update sends two at once: the older query can end last and put back a list without the app, until the next broadcast. |
| B3 | Preferences files | The first to read a DataStore starts it, holding a lock that every other reader waits for, and goes on in its own coroutine between the steps. `StoredSettings` moved its read off the main thread for that; the home store, the catalogue, the screensaver and the updater still read on it. When one of them comes first and the main thread is busy, as it is at every start, all the readers wait for it. |
| B4 | `PhotoRepository.mediaScan` | Asked to scan no files, as when they go away between the look and the scan, it waits for an answer that never comes, until its timeout. |
| B5 | `IconRepository.loadPack` | The icon pack's `appfilter.xml`, and its parser, are never closed. |
| B6 | `SettingsStore.settings` | The wait before reading again after an error grows over the whole life of the process: a second failure hours later starts from the last wait, not from one second. |

## Duplication and weak types

| # | What | Becomes |
| --- | --- | --- |
| R1 | A setting is written in four places: the data class, its key, its read and its write | One entry per setting, which knows how to read and write it |
| R2 | `Pair` for an icon pack, a folder's volume and path, a point, a size and an offset | Named types |
| R3 | The options of a row or a picker are lists of pairs, so a new choice can be left out in silence | The values, and a `when` that gives each its label: the compiler asks for the new one |
| R4 | Four of the five settings sections take the same focus targets and sheet opener one by one, the fifth takes them as a scope | Every section takes the scope |
| R5 | Four loops wait for the next second, minute or day | One |
| R6 | OK's keys and "focus stays inside" are written again in several features, and the tests' Back keys in five modules | `:core:ui` and `:core:testing` |
| R7 | Six components set up focus, corner and colours around `FlatSurface` in the same lines | `FocusSurface` |
| R8 | The home's three styles take the same nine parameters | One value |
| R9 | The stage and the screensaver each fade an app's colours | One helper in the design system |
| R10 | The screen's width, the background's fade, the display's scale and the moving ring are defined more than once | Once each |
| R11 | Two HTTP connections, and two copy loops in the APK download | One of each |
| R12 | The screensaver's two slide sources decode a photo in the same lines, and its two hosts are given the same four parts | One loader, one `DeviceScreensaver` |
| R13 | `AppActions.launchPackage` does what `launch` does; `MenuItem` has a selected state and a dot that nothing uses; `Argb.hex` is unused | Removed |
| R14 | `:core:data` hands Material 3 on to every module that uses it, for `IconSource` | `IconSource` in a module of its own |
| R15 | The Android application and library plugins repeat the same setup | One function |

## Order of work

1. The bugs, each with a test that fails first. B3 is a class of bug: a build check and a rule in [`docs/development.md`](../../development.md) go with it.
2. The refactors, from the core modules out to the features, with the module's tests after each.
3. The full build, lint and tests, then a comparison of the screens before and after on the emulator.

## Progress

Work is on the branch `code-audit`, one commit for each piece that passes its tests. To pick it up again, start from the first open box.

- [x] B1 to B6, each with a test that failed before the fix, and the build check for B3 (`StorageCheckTest`)
- [x] The rule for B3 in `docs/development.md`
- [x] R1 settings
- [x] R2 named types
- [x] R3 options
- [x] R4 settings sections
- [x] R5 tickers
- [x] R6 focus helpers
- [x] R7 `FocusSurface`
- [x] R8 home styles
- [x] R9 animated colours
- [x] R10 repeated constants
- [x] R11 updates over HTTP
- [x] R12 screensaver photo loader
- [x] R13 unused code
- [x] R14 `IconSource` module
- [x] R15 build plugins
- [x] Full build, lint and tests, and the release build; the screens compared before and after on the emulator: 63 pictures of the home's styles, the apps, every settings section, the screensavers and two backgrounds, none different

## Left as they are

- `PhotoFolderRow` writes "USB" for a drive in every language, while the folder picker writes the translated "USB drive". The short form fits the row, so changing it is a decision about the interface.
- Settings opened on Background by an intent, on a cold start, show Home: the stored home style is not read yet, and only Blocks has that section. Nothing opens it that way.
- A Move whose save fails shows the new order until the list next changes. The storage has to fail for that, and the next start shows the stored order.
