# Shield launcher — modular architecture

A short design for restructuring the launcher's code, decided on 2026-12-13. It sits alongside the main spec, [`2026-12-12-shield-launcher-design.md`](2026-12-12-shield-launcher-design.md), which still defines what the launcher does. This document changes only how the code is organised.

## Intent

Andrian wants a codebase that is modular and easy to extend, with tests that keep it solid: "not a monolith of slop".

After Tasks 1–17, `:core` and `:designsystem` are well separated. Everything else lives in one `:app` module:
- platform data;
- every screen, the backgrounds and the screensaver;
- a single `LauncherViewModel`, about 340 lines, that serves every screen;
- a hand-written `Graph` that builds all dependencies.

Every feature still to come would grow that module and that view model: the icon pack, weather, ad blocking, pixel shift.

## Goals

- **One module per feature,** each with its own view model and tests. Features never depend on each other.
- **Shared code in core modules,** with interfaces so features can be tested against fakes.
- **Dependency injection with Hilt,** set up as in Xtra TV, which already uses Hilt 2.61 with KSP 2.3.10 on AGP 9.3.1.
- **A thin `:app`:** application, activity, navigation shell and wiring.
- **Every existing test still passes,** moved alongside its code. New view-model tests close the gaps the final review found.

## Non-goals

- No change in behaviour, look or copy. The emulator must show the same launcher before and after.
- No navigation library. The current screen model, where a `Screen` is held in state, stays, so `HomeFocus` and the Home-key reset keep working exactly as they do now.
- No new features. The icon pack and weather come after this refactor.

## Approaches

1. **Feature modules with Hilt (chosen by Andrian).** This is the Android standard and matches Xtra TV, which also makes it easier to share the design system later. Hilt injects into the screensaver service directly (`@AndroidEntryPoint`). The cost is some annotation boilerplate and KSP build time.
2. **Feature modules with manual wiring through interfaces (rejected).** It is lighter, but it means writing by hand what Hilt generates, and it diverges from Xtra TV.

## Module map

| Module | Kind | Holds |
|---|---|---|
| `:core:domain` | JVM | Today's `:core`: colour rules, home list, catalogue, icon choice, settings model and store, text formats, slideshow logic. Package names unchanged. |
| `:core:icons` | Android + Compose | `IconSource`, what an app's icon is drawn from: `:core:data` finds it, `:core:designsystem` draws it. |
| `:core:designsystem` | Android + Compose | Today's `:designsystem`: tokens, type, theme, components, the `ic_set_*` icons, fonts, thumbnails. The namespace stays `io.github.andrianleah.lanternfish.designsystem` (renamed from `…shieldlauncher…` on 2026-12-14), so `R` is unchanged. |
| `:core:ui` | Android + Compose | Shared D-pad behaviour: `LongPressOkGate`, `FocusTrappedMenu`, `MenuOverlay`, `WrapFocus`, `DpadDirections`, `OkKeys`, `keepsDpadFocus`, and the clock tickers. |
| `:core:data` | Android + Hilt | The platform behind interfaces: installed apps and package events, launching, usage, icons and icon packs, photos and decoding, system screensaver settings, device info. The settings `DataStore`. Shared stores lifted out of the view model: the home list (add/remove/move, uninstall pruning), the app catalogue with icons, and brand colours. `CurrentSettings`, the hot copy of the settings that the shell and the screens read from their first frame. |
| `:core:update` | Android + Hilt | The launcher's own updates, and the icon pack's: the releases on GitHub, the download, the installer and the daily check, behind `LauncherUpdates`. The only code that uses the network. |
| `:core:report` | Android | How each run went, how Android says it ended, and the crash report in a link, behind `Reports`; `ScreenWatch`, which the shell and the screensaver tell what shows. |
| `:core:navigation` | Android + Compose + Hilt | `Screen`, `SettingsSection`, `HomeFocus`; the `LauncherNavigator` interface (current screen, home focus, home signal, `navigate`, `back`, `onHomePressed`) and its implementation `LauncherNavigatorImpl`, internal and bound in `NavigationModule`; the `FeatureEntry` contract; and `FocusedApp`, the focused card's brand and centre, which the home writes and the background reads; and `LauncherLifecycle`, the resume signal the shell bumps in `MainActivity.onResume`, which features collect to refresh what changed while another app was in front. |
| `:core:testing` | Android library | Fakes of the `:core:data` interfaces and of the navigator, and the Back keys, for the other modules' tests. |
| `:feature:home` | feature | Home screen and its three styles, app menu, Move, `HomeViewModel`. |
| `:feature:apps` | feature | All apps, Add to home, the shared grid, `AppsViewModel`. |
| `:feature:settings` | feature | Settings screen, sections, pickers, licences, `SettingsViewModel`, `ScreensaverSettingsViewModel`. |
| `:feature:screensaver` | feature | Slideshow content, `PhotoDreamService`, `ScreensaverActivity`, the settings link, and their manifest entries. |
| `:feature:report` | feature | The code of a crash and the way out of a home that keeps closing, which come before the home, and "Report a problem". |
| `:feature:background` | feature | GL renderer, view, layer, focus logic, shaders. |
| `:app` | application | `LauncherApplication` (`@HiltAndroidApp`), `MainActivity` (`@AndroidEntryPoint`), `LauncherRoot` (background plus current destination), the HOME manifest. |

## Rules

- **Feature isolation.** A `:feature:*` module may depend only on `:core:*` modules. A build check fails if one depends on another feature.
- **Cross-feature effects go through core contracts:**
  - **Navigation:** through `LauncherNavigator`.
  - **The background:** reads the focused app from `FocusedApp`.
  - **Starting the screensaver from settings:** an explicit intent action that `ScreensaverActivity` declares.
  - **Opening settings from the screensaver link:** the launcher's own launch intent plus the section extra.
- **Feature registration.** Each feature contributes its destinations to the shell through a Hilt `@IntoSet` `FeatureEntry`. The shell names no feature screen. It does reference the background layer directly, as part of the shell's frame.
- **View models.** Each one depends on `:core:data` interfaces, never on Android classes. Each gets plain unit tests with fakes from `:core:testing`.
- **Where tests live.** Repositories keep their Robolectric tests in `:core:data`. Screens keep their Compose tests in their feature.

## Carried items

The deferred Minor findings M1–M5 from the final review re-review are fixed where their code lands:
- **M1** (one settings read error ends the flow; add retry), **M2** (icon pack `forget` blocks the main thread), **M3** (compare file names, not counts, before a rescan) and **M5** (a manifest receiver for `PACKAGE_FULLY_REMOVED`) go into `:core:data`.
- **M4** (call-site tests) goes into the features that call those repositories.

## Testing

- Every task ends with the full suite green: `:core:*`, `:feature:*` and `:app` unit tests, plus `:app:assembleDebug`.
- The last task installs on the `ShieldLauncherTV` emulator. It walks home, grids, settings, pickers, Sposta, the screensaver and a background with simulated remote presses, and compares screenshots with the pre-refactor build.

## Left to the builder

The exact interface names inside `:core:data`, the Hilt qualifiers (application scope, dispatchers), how the dependency check is implemented, and the internal file split of large composables, as long as the rules above hold.
