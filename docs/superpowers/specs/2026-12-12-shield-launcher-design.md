# Shield launcher — design

Andrian's own Android TV launcher for his NVIDIA SHIELD on an OLED TV. This document collects what was decided on 2026-12-12 while designing it, so the app can be planned and built from here. The look is specified by the FigCraft design system [`design/lanternfish-launcher.figcraft`](../../../design/lanternfish-launcher.figcraft) (PNG exports in `mockups/` (removed in b0e8bba; see 00b2c7b)); this document says how it behaves and how it is built.

> **Changed 2026-12-14:** the interface and the mockups are English, with an Italian translation; the photo folder is `Pictures/Lanternfish`; see the [localization design](2026-12-14-localization-design.md).

## Intent

A home screen that is faster and calmer than Projectivy and Nova, made for one person and one TV: pure black for the OLED, colour only around the app in focus, a modern style (Material 3 Expressive, toned down), the apps he chooses in the order he chooses, a screensaver of his photos. Nothing in it is tied to particular apps.

## Goals

- A home with the apps Andrian adds, removes and reorders himself, starting empty.
- Every installed TV app reachable from "Tutte le app", and the Shield's own settings one click away.
- A screensaver that shows the photos in a folder on the Shield, and a clock when there are none.
- Its own filled, monochrome icon set, with fallbacks for any app.
- Optional animated backgrounds (Aurora, Nebulosa, Matrice) tinted by the focused app.
- Light on a 2 GB device: instant to open, smooth focus movement, no work while another app is in front.

## Non-goals

- Content rows, recommendations, channels or anything that needs an account or a server.
- Widgets, weather, notifications.
- Distribution on the Play Store: it is sideloaded.
- Replacing the Shield's own settings: the launcher only opens them.

## Anti-goals (a failure even if it works)

- Looking like a 2015 Android TV tile grid, or like Liquid Glass (Andrian hates it).
- Static bright elements that could burn into the OLED.
- Hard-coded apps, names or colours.
- Noticeably slower than Projectivy on the Shield.

## Constraints

- **Device:** SHIELD TV 2019 (`sif`), Android 11 (API 30), 2 GB RAM, Tegra X1 (OpenGL ES 3.2), about 650 MB free storage. Remote with D-pad, OK, Back, Home; no touch.
- **Install:** over ADB on the network (port 5555); the stock launcher is already disabled, Projectivy is the current home.
- **Language:** interface in Italian; code, comments and identifiers in English.
- **Assets:** brand logos from Simple Icons (CC0, trademarks stay their owners'), system icons after Material Symbols (Apache 2.0), fonts Bricolage Grotesque and Rethink Sans (OFL).

## Approaches considered (the build)

1. **Kotlin, Jetpack Compose for TV, OpenGL ES backgrounds (chosen).** Compose for TV (`androidx.tv:tv-material`) gives D-pad focus, TV components and spring animations; the shape morph, tonal colours and carousel map directly onto it. Backgrounds are GLSL ES fragment shaders in a `GLSurfaceView` behind the Compose content (AGSL needs Android 13). The Xtra TV session chose the same stack, so the two apps can share the design-system code later.
2. **Leanback (Views).** Native to older Android TV, but its rows and cards are the 2015 look, and the Expressive motion would have to be hand-built.
3. **Flutter or a WebView.** One codebase for the shaders and the UI, but heavier on 2 GB, weaker D-pad focus, and far from Android's own app and icon APIs.

## Experience

Screens and states are in FigCraft (`Screens` page); names below are the frame names.

### Home (`Home · app focused`, `Home · toolbar focused`, `Home · vuota`)
- Clock and date top left (`Clock` component), toolbar top right with **Tutte le app** and **Impostazioni** (`Toolbar`).
- A carousel of the home apps (`App card`): the focused card is wide and takes the app's colours (name, "Ultimo uso"), the others are narrow and neutral; a dashed **+** card (`Add card`) closes the row.
- D-pad: ←/→ move along the row, ↑ to the toolbar, ↓ back; OK opens the app; long press OK opens the app menu.
- First run: the home is empty and the **+** card has focus, with a one-line hint.

### Editing the home (`Home · menu della app`, `Home · sposta`, `Home · aggiungi`, `Aggiungi alla home`)
- Long press OK on a card: menu with **Sposta**, **Rimuovi dalla home**, **Info app**.
- **Sposta:** the card takes the `Move` state; ←/→ move it, OK confirms, Back cancels.
- **+** card: opens **Aggiungi alla home**, a grid of the apps not on the home yet; OK adds the app at the end.
- One term everywhere: "home" (never "preferiti").

### Tutte le app (`Tutte le app`, `Tutte le app · app menu`)
- Grid of every launchable TV app, A–Z (`Grid tile`); other launchers and, by default, system apps are left out.
- Long press OK: menu with **Aggiungi alla home** (or **Rimuovi dalla home**), **Info app**, **Disinstalla**.
- **Info app** opens Android's app details screen (`ACTION_APPLICATION_DETAILS_SETTINGS`); **Disinstalla** Android's uninstall dialog (`ACTION_DELETE`). The launcher draws neither.

### Impostazioni (`Impostazioni · …`)
The toolbar's **Impostazioni** opens these, the launcher's own settings. Sections on the left (`Menu item`, `Selected` for the open one), then a divider and **Impostazioni dello Shield**, which opens the system settings (`com.android.tv.settings`); rows on the right (`Setting row`: Value with chevron, On/Off switch, read-only Info). A row with a chevron opens a picker: a sheet from the right over the dimmed screen (`Picker sheet` + `Choice row`), as in `… · avvia dopo` and `… · icone · pacchetto`.

| Section | Rows (default) |
|---|---|
| Home | App nella home (count) · Mostra «Ultimo uso» (on) · Formato dell'orologio (24 ore) · Ordine di Tutte le app (Alfabetico) · Mostra le app di sistema (off) |
| Sfondo | Nero / Aurora / Nebulosa / Matrice as preview cards (`Background option`; default Nero) · Intensità (Bassa) · Colore dall'app in focus (on) |
| Icone | Preview strip (`Icon preview`) · Stile (Set del launcher) · Pacchetto di icone installato (Nessuno) · Se manca un'icona (Iniziale del nome) |
| Salvaschermo | Cartella (path and photo count) · Avvia dopo (10 minuti) · Ogni foto resta (20 secondi) · Ordine (Casuale) · Foto verticali (Due affiancate) · Ora e didascalia (on) · Di notte solo l'orologio (on, 00:00–07:00) · Avvia ora |
| Informazioni | Versione · Dispositivo · Spazio libero · App installate · Licenze |

Where the Shield's settings sit was settled on 2026-12-12 by the assistant, Andrian being away: one entry in the launcher's settings is easier to find than a long press, and it keeps the toolbar to two buttons.

### Screensaver (`Screensaver · foto`, `· due verticali`, `· orologio`)
- Photos from the Shield folder `Pictures/Salvaschermo`, full screen with a slow pan and zoom, a fade through black between them.
- Portrait photos: two side by side on black, rounded corners; landscape: full bleed.
- Caption: time, date and, when the photo carries them, its date and place (`Photo caption`).
- No photos, or night hours: a large dimmed clock that drifts (`Ambient clock`).
- Burn-in: the caption changes corner with every photo; the clock moves a few pixels every minute.

## Behaviour and data

- **App list:** `PackageManager.queryIntentActivities` for `CATEGORY_LEANBACK_LAUNCHER` (falling back to `CATEGORY_LAUNCHER`), without HOME apps; refreshed on `ACTION_PACKAGE_ADDED/REMOVED/CHANGED`. Labels from the system.
- **Home list:** an ordered list of package names in DataStore; an app that is uninstalled disappears from it.
- **Ultimo uso:** `UsageStatsManager` (permission `PACKAGE_USAGE_STATS`, granted once with `adb shell appops set <package> GET_USAGE_STATS allow`); without it the line is hidden, not faked.
- **App colours:** Palette from the app's own icon or banner (vibrant swatch, else dominant), then the token rules: container = brand mixed 16 % into `surface/container`, shape = brand lightened 25 %, on-shape = brand darkened 82 %, text = brand lightened 88 %. The `App` modes in FigCraft are samples of this.
- **Icons:** in order (1) the launcher's own set: the launcher's own interface icons in [`design/icons`](../../../design/icons) and the app icons of the separate icon pack (`lanternfish-icon-pack`), compiled into VectorDrawables and mapped by the pack's `packages.json`; (2) an installed icon pack (ADW/Nova `appfilter.xml`); (3) a monogram (first letter in a disc). How to add icons: [`design/README.md`](../../../design/README.md) and the icon pack's README.
- **Screensaver:** a `DreamService` in the launcher, made the system screensaver with `adb shell settings put secure screensaver_components <package>/<service>`. Photos through MediaStore (`relative_path = 'Pictures/Salvaschermo/'`, `READ_EXTERNAL_STORAGE`), decoded at most 1920 px. "Avvia dopo" writes the system's screensaver delay (special permission `WRITE_SETTINGS`, granted from the settings screen once).
- **Backgrounds:** the three shaders of `prototypes/backgrounds.html` (removed in b0e8bba; see 00b2c7b) ported to GLSL ES, drawn at half resolution (960 × 540) and stretched; uniforms: time, the focused app's three colours (cross-fade in 0.6 s), the focus point and the time since focus moved (Matrice's ripple). They stop when the launcher is not visible, and when Sfondo is Nero no GL surface exists at all.
- **Motion:** springs with little overshoot (`cubic-bezier(.3, 1.12, .6, 1)` in the prototype): card width, shape morph (circle → squircle), colour cross-fade. `prototypes/expressive.html` (removed in b0e8bba; see 00b2c7b) shows the intended feel.

## Design system → code

- **Color** collection → a `LauncherColors` object of fixed tokens (`surface/*`, `content/*`, `focus/*`).
- **App** collection → an `AppPalette` computed per app as above.
- **State** collection (Rest / Focus) → each component takes `focused: Boolean` and picks the token, as the variables do.
- **Size** collection → spacing and radius constants (margin 120, gap 14, radius card 40 / pill 34 / menu 28).
- **Text styles** → a Compose `Typography` (Display/Clock 104, Display/App name 76, Display/Screen title 64, Title/Section 44, Body/Date 26, Body/Secondary 24, Label/Menu 26, Label/Toolbar 23, Label/Tile 22, Display/Screensaver time 72, Display/Ambient clock 220).
- **Components** → one composable each: `AppCard`, `AddCard`, `Clock`, `Toolbar`/`ToolbarItem`, `GridTile`, `AppMenu` (slot for items)/`MenuItem`, `SettingRow`, `Switch`, `BackgroundOption`, `IconPreview`, `PickerSheet`/`ChoiceRow`, `PhotoCaption`, `AmbientClock`.

## Performance budget

- Cold start to a focusable home under 1 s on the Shield; focus movement at 60 fps.
- A background shader at most 4 ms a frame at 960 × 540; Nebulosa is the heaviest and is measured first.
- Memory under 120 MB with a background running.

## Testing

- Unit tests: colour mixing, icon resolution order, home list edits (add, remove, move, uninstall), photo layout choice (landscape vs a pair of portraits).
- Compose UI tests: D-pad paths through home, toolbar, menus, Sposta, pickers.
- On the Shield over ADB: install, set as home, the screensaver with the three placeholders, frame times with `dumpsys gfxinfo`.

## Setting it up on the Shield

1. `adb install` the APK; press Home and pick it (Android TV asks when two HOME apps exist).
2. Grant usage access and screensaver settings as above; set the screensaver component.
3. Projectivy stays installed until Andrian decides to remove it.

## Open decisions (Andrian's)

- A folder on the Shield read at runtime for new icons, so adding one needs no rebuild.
- Place names in captions: Android's Geocoder needs the network; without it the caption shows only the date.
- Whether the launcher and the Xtra TV app share one design-system module.

## Left to the builder

Module layout, persistence details, the exact Compose for TV components to wrap, shader porting details and the D-pad focus order inside each screen, within the behaviour above.
