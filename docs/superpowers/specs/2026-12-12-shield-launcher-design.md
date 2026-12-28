# Lanternfish Launcher — design

Andrian's own Android TV launcher for his NVIDIA SHIELD on an OLED TV. This document says how it behaves and how it is built; the look is the FigCraft design system [`design/lanternfish-launcher.figcraft`](../../../design/lanternfish-launcher.figcraft), and the names in backticks below are its frames on the page Screens (the page States holds the edge cases). It was written on 2026-12-12 and brought up to date with version 0.3.0 on 2026-12-15, when the look of 0.3.0 replaced the first design (a row of cards and a grid) and the FigCraft file was redrawn to match.

## Intent

A home screen that is faster and calmer than Projectivy and Nova, made for a TV and its remote: black or dark tones for the OLED, every app in tones of its own colour on its own Material shape, in full Material 3 Expressive, the apps the user chooses in the order they choose, and a screensaver of their photos. Nothing in it is tied to particular apps.

## Goals

- A home with the apps the user adds, removes and reorders, starting empty, in one of three styles.
- Every installed TV app reachable from All apps, and the device's own settings one click away.
- A screensaver of the photos in a folder the user chooses, in one of three styles, and a clock when there are none.
- Icons from an icon pack (Lanternfish Icon Pack, or any Nova or ADW pack), with fallbacks for any app.
- Backgrounds behind the Blocks home, in the focused app's colour.
- Updates from GitHub's releases, from inside the app.
- Light on a 2 GB device: instant to open, smooth focus movement, no work while another app is in front.

## Non-goals

- Content rows, recommendations, channels or anything that needs an account or a server (GitHub's releases aside).
- Widgets and notifications.
- Distribution on the Play Store: it is sideloaded.
- Replacing the device's own settings: the launcher only opens them.

## Anti-goals (a failure even if it works)

- Looking like a 2015 Android TV tile grid, or like Liquid Glass (Andrian hates it), or using gradients that fade one part into another.
- Static bright elements that could burn into the OLED.
- Hard-coded apps, names or colours.
- Noticeably slower than Projectivy on the Shield.

## Constraints

- **Device:** SHIELD TV 2019 (`sif`), Android 11 (API 30, the minimum), 2 GB RAM, Tegra X1 (OpenGL ES 3.2). Remote with D-pad, OK, Back, Home; no touch.
- **Language:** English, with 12 translations ([localization design](2026-12-14-localization-design.md)); code, comments and identifiers in English.
- **Assets:** system icons drawn on Material Symbols (Apache 2.0); fonts Bricolage Grotesque and Rethink Sans (OFL). The app icons live in the [icon pack](2026-12-14-icon-pack-design.md), not here.

## Approaches considered (the build)

1. **Kotlin, Jetpack Compose for TV, OpenGL ES backgrounds (chosen).** Compose for TV (`androidx.tv:tv-material`) gives D-pad focus, TV components and spring animations; the shapes, tonal colours and motion map directly onto it. Backgrounds are GLSL ES fragment shaders in a `GLSurfaceView` behind the Compose content (AGSL needs Android 13). The Xtra TV session chose the same stack, so the two apps can share the design-system code later.
2. **Leanback (Views).** Native to older Android TV, but its rows and cards are the 2015 look, and the Expressive motion would have to be hand-built.
3. **Flutter or a WebView.** One codebase for the shaders and the UI, but heavier on 2 GB, weaker D-pad focus, and far from Android's own app and icon APIs.

## Experience

### Colour and shape

- Everything drawn for an app is a tone of its own colour (`Hue`, in OKLab), from a dark one at rest to a solid block in focus, so that every app is as bright as the others. The launcher's own buttons are grey, and white in focus. Each settings section has its colour too.
- Each app has one of twelve Material shapes, always the same; in focus it turns slowly, so that no light stays in one place on the OLED.
- An app's name is never over its icon's shape, nor against it, in any style: each has its own room, and a name too long for its room is set smaller, never broken in the middle of a word (`NameRoomTest`; States: `Long names · …`).
- Shapes that move are drawn as triangles (`ShapeMesh`), never as paths: Android makes a picture of each new path and keeps it, and on the Shield the stage alone filled 370 MB that way, until the system closed the launcher. Measured there with triangles: 20 to 60 MB on the home, with fewer than 4 frames in 100 late while the focus moves fast.

### Home (`Home · Stage …`, `Home · Blocks …`, `Home · Board …`)

Three styles (`HomeStyle`), chosen in Settings › Home:

- **Stage**, the one a new install has: the app in focus has the whole screen, its name and shape as large as they go, over a dock of all the apps. With focus in the toolbar it stays on stage, and its place in the dock closes.
- **Blocks:** the clock over a row of cards. At rest an app is a narrow dark tile; in focus a wide solid block with its shape cut large, its name and when it was last used. The only style with a background behind it: the others fill the screen.
- **Board:** the clock, All apps, Settings and the apps as tiles, three rows tall (`BoardPlan`). The focused tile grows and the others make room. The first apps are larger, and the app menu's Size changes one (large, wide, small). The last tile and the Add tile take the room that is left, so there are no holes. More apps than fit go on to the right, a screenful at a time (`Home · Board · more apps than fit`).

In every style:

- The clock and the date; All apps and Settings in the toolbar (Board has them as tiles). A dot on Settings says an update is there (`… · update available`).
- Only what has the focus looks focused: with focus in the toolbar, every app is at rest (`… · focus in the toolbar`); ↓ opens the current one again.
- The arrows move between the apps and up to the toolbar; the home doesn't wrap. OK opens the app; holding OK opens its menu.
- An empty home (`… · empty home`) gives the focus to the Add item, with a one-line hint.

### Editing the home (`… · app menu`, `… · move`, `Add to home`)

- Holding OK on an app opens its menu: **Move**, **Size** (Board only: each OK goes on to the next size, and the board shows it at once), **Remove from home**, **App info**.
- **Move:** the arrows move the app, OK confirms, Back cancels.
- The **Add** item opens **Add to home**, a grid of the apps not on the home yet; OK adds the app at the end. When every app is on the home, it says so (`Add to home · every app already on home`).
- After an action the focus stays next to what changed (the next app, or the one before when it was the last), never in the toolbar.
- One term everywhere: "home", never "favourites".

### All apps (`All apps`, `All apps · app menu`)

- A grid of every launchable TV app, A to Z or the recently used first; other launchers and, unless the setting shows them, system apps are left out. Lanternfish Icon Pack is opened from Settings › Icons, not listed.
- Holding OK: **Add to home** (or **Remove from home**), **App info**, **Uninstall**. App info opens Android's app details (`ACTION_APPLICATION_DETAILS_SETTINGS`) and Uninstall its uninstall dialog (`ACTION_DELETE`); the launcher draws neither.

### Settings (`Settings · …`, `Sheet · …`)

The toolbar's Settings opens the launcher's own settings: the sections on the left, then a divider and **Device settings**, which opens Android's (`com.android.tv.settings`). Rows that belong together are joined. A few short values are all on their row: ← and → change them at once, OK goes to the next row, and ← on the first goes back to the sections, as Back always does. Longer lists open a sheet from the right over the dimmed screen. Styles are chosen by small drawings of them, with the time in the clock's own format. A section taller than the screen scrolls; ↑ and ↓ wrap around, and a held key stops at the end.

| Section | Rows (default) |
|---|---|
| Home | Style: Stage, Blocks, Board (Stage) · Show "Last used" (on; usage access first) · Clock format: Automatic, 24-hour, 12-hour (Automatic) · All apps order: Alphabetical, Recently used (Alphabetical) · Apps on home (count) · Show system apps (off) |
| Background, only with Blocks | Black, Mosaic, Badges, Rings, Shape, Photo, Aurora, Nebula, Matrix (Mosaic) · for Photo: its folder, and how long each photo stays or the one photo to keep (1 hour) · Intensity: Low, Medium, High (Low) · Colour from the focused app (on), not for Photo |
| Icons | A strip of icons · Open Lanternfish Icon Pack (when it is installed) · Icon pack (Lanternfish Icon Pack) · If an icon is missing: Initial of the name, App icon (Initial of the name) |
| Screensaver | Style: Window, Opening, Album (Opening) · Folder (none) · Start after (Android's own value) · Each photo stays: 10, 20, 30, 60 s (20 s) · Order: Random, Newest first, Oldest first (Random) · for Opening: Portrait photos (Two side by side) and Time and caption (on) · Clock only at night (on, 00:00–07:00) · Start now, once there is a folder |
| About | Version · Updates · Check for updates automatically (on, once a day) · Report a problem (the last crash) · Device · Free space · Installed apps · Licences |

- **Folder** (`Sheet · Folder · …`): browsed level by level from the storage down, among the folders with photos; Back goes up a level. The same folder on a USB drive is another folder. Without a folder the section says the screensaver shows only the clock.
- **Start after** (`Sheet · Start after`): with the `WRITE_SETTINGS` permission, a sheet of delays; without it, the row leads to Android's own screensaver settings (`Sheet · Start after · no permission`), where the launcher's screensaver is chosen too.
- **Updates** (`Sheet · Updates · …`): up to date, available, downloading, allow installs, installing, download failed; checking, couldn't reach GitHub and install failed are on States. See the [updater design](2026-12-15-updater-design.md).
- Permissions are asked where they are needed, in Android's own lists: usage access for "Last used" and for Recently used, photo access for the folders.

### Screensaver (`Screensaver · …`)

Three styles (`ScreensaverStyle`), all in tones of the photo's own colour:

- **Window:** the photo inside a shape as tall as the screen, beside a huge clock. They change sides with each photo.
- **Opening**, the one a new install has: the photo fills the screen, and the next one opens out of the clock's shape behind a wave of its colour. Two portraits can be side by side, and the clock can be hidden.
- **Album:** three photos and the clock as tiles that rearrange at each change, with three other photos each time: every photo of the folder shows once before any comes back. Portrait photos go in the tall frame, while there are some left.

- The clock's digits never touch each other, nor the edge of the shape they are in, at any time of the day and however the shape is turned (`ClockRoomTest`).
- At night, and with no photos (`Screensaver · night clock`, `· no photos chosen`), the clock alone: warm and dim on black, the seconds going round a shape that becomes another each minute while everything moves a little (`BurnInGuard`).

### Start screen (`Start screen`)

The window's theme draws the lanternfish before the process runs, and `StartScreen` takes over in the same place: its light changes shape until the home's apps are read, then opens over the whole screen onto the home, whose apps spring in. Android 11 cannot animate the part the system draws. `Fully drawn` in the log says how long a start took.

## Behaviour and data

- **App list:** `PackageManager.queryIntentActivities` for `CATEGORY_LEANBACK_LAUNCHER` (falling back to `CATEGORY_LAUNCHER`), without HOME apps; refreshed on `ACTION_PACKAGE_ADDED/REMOVED/CHANGED`. Labels from the system.
- **Home list:** an ordered list of package names in DataStore, with each Board tile's size; an app that is uninstalled leaves it, even while the launcher is not running.
- **Last used:** `UsageStatsManager` (permission `PACKAGE_USAGE_STATS`, allowed in Android's own list, which the settings open); without it the line is hidden, not faked.
- **App colours:** the app's colour (Palette from its own icon or banner: the vibrant swatch, else the dominant one) becomes a `Hue`, and every tone is taken from it (`AppColorScheme`). The App scheme collection in FigCraft holds samples of them.
- **Icons:** in order (1) the chosen icon pack (ADW/Nova `appfilter.xml`; a pack that marks itself as glyphs, as Lanternfish Icon Pack does, is tinted in the app's tones); (2) with a glyph pack, the launcher's table of system apps (`system_icons.json`); (3) by the setting, the initial of the name in a disc or the app's own icon. The launcher makes no icons. How to add interface icons: [`design/README.md`](../../../design/README.md); app icons: the icon pack's README.
- **Screensaver:** a `DreamService` in the launcher, chosen as the system's screensaver in Android's settings. Photos through MediaStore (the chosen folder and its volume; `READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES` from Android 13), decoded at most 1920 px. "Start after" writes the system's screensaver delay with the special permission `WRITE_SETTINGS`, which only `adb` can grant on Android TV.
- **Backgrounds:** GLSL ES fragment shaders (`feature/background/src/main/assets/shaders`), drawn at half resolution and stretched, behind Blocks only. `MOSAIC`, `BADGES`, `RINGS` and `SHAPE` are made of the Material shapes in the focused app's colour, and change in a wave when the focus moves; `AURORA`, `NEBULA` and `MATRIX` are the first three scenes, tinted by the focused app; `PHOTO` shows the pictures of any folder, dimmed and darkest around the clock, changing every 1, 5, 15 or 60 minutes or at midnight, or keeping one; its turn comes from the clock alone (`PhotoRotation`), so a restarted launcher shows the same photo; with `BLACK` no GL surface exists at all. They stop when the launcher is not visible. Mosaic is what a new install starts with; a background already chosen survives updates.
- **No PC needed, nothing fixed:** whatever the launcher can do is set up with the remote. The interface never shows a command, and no photo folder is built in: the user copies photos wherever they like and chooses the folder (Android TV has no folder chooser of its own). Until then the screensaver shows only the clock; it never shows every picture of the device, which could be private ones on a USB drive. New files are found by looking at the disk, with no "scan again". When the device starts, its storage comes after the home: the photos are tried again until they can be read, and an error while reading them never ends the launcher.
- **Updates:** see the [updater design](2026-12-15-updater-design.md).
- **Motion:** Material 3 Expressive's springs (`LauncherMotionScheme`) for moves and colour fades; the launcher's own (`LauncherMotion`) where a shape must not overshoot or swells as it takes the focus.

## Design system → code

The tokens follow Material 3 Expressive's structure, with its values doubled for the 1920-wide grid; `TokenCheckTest` keeps every literal value in them.

- **System** collection: `color/` → `NeutralColorScheme`, the Material 3 colour roles in the launcher's colours, read through `LauncherTheme.neutral`; `component/` → `ComponentColors` and each component's own `<Name>Tokens`; `shape/corner/` → `CornerTokens` and `LauncherShapes` (0, 8, 16, 24, 32, 40, 56, 64, 96, full); `spacing/` and `layout/` → `LayoutTokens` (margins 96 × 54, connected groups 4) and the components' tokens, gaps between components on a 16 grid, inside them on an 8 grid.
- **App scheme** collection, one mode per sample app → `AppColorScheme`, computed per app from its `Hue`: the roles primary, onPrimary, primaryContainer, onPrimaryContainer, primaryFixed, surface, surfaceContainerHigh, onSurface, secondaryContainer and onSecondaryContainer, and the shape's tones at rest and in focus; every other role is the launcher's own. A component draws an app inside `AppTheme(scheme)`, and takes neutral colours from `LauncherTheme.neutral` there too.
- **State** collection (Rest, Focus, Selected) → each component takes `focused` (and `selected`) and picks its roles, as the variables do.
- **Text styles** → `LauncherTypography`, Material 3 Expressive's type scale (displayMediumEmphasized 90 for the titles of the settings, their sections and All apps, headlineLargeEmphasized 64 the stage's clock, titleLargeEmphasized 44 a sheet's title, titleMedium 32 the dates under the clocks, bodyLarge 32 a setting, bodyMedium 28 dates and values, labelLarge 28 menus, labelLargeEmphasized 28 chips, bodySmall 24 secondary lines, labelMediumEmphasized 24 the toolbar, labelSmall 22 a tile's name), and `HeroType` for the launcher's own larger type (Stage name 212, Clock 124, Block name 104, Tile name 96 and 62 when wide, the screensavers' digits).
- **Shape** component set → `ShapeTable` and `IconShapes`: the twelve Material shapes; an app always gets the same one, from its package name.
- **Components** → one composable each: `Clock`, `Toolbar`, `DockItem`, `StageArt`, `BlockCard`, `BoardTile`, `AppMenu` and `MenuItem`, `GridTile`, `NavItem`, `SettingRow` and `SegmentRow`, `LauncherSwitch`, `PreviewOption` and `StylePreviews`, `IconPreview`, `InfoBox`, `PickerSheet` and `SheetButton`, `PhotoOption`, `StartScreen`. The screensavers' pieces are in `:feature:screensaver` (`WindowSaver`, `OpeningSaver`, `AlbumSaver`, `NightClock`).

## Performance budget

- Cold start to a focusable home under 1 s on the Shield; focus movement at 60 fps.
- A background shader at most 4 ms a frame at half resolution; Nebula is the heaviest.
- Memory under 120 MB with a background running.

## Testing

- Unit tests: colours and tones, icon resolution order, home list edits (add, remove, move, uninstall), the board's plan, the screensaver's photo order and layouts.
- Compose UI tests: D-pad paths through the home, the toolbar, the menus, Move, the settings and their sheets; names that fit (`NameRoomTest`), digits that fit (`ClockRoomTest`), every language's settings that fit.
- On the Shield, only with Andrian's OK: a trial copy beside the real home, frame times with `dumpsys gfxinfo` and memory.

## Setting it up on a TV

1. Install the APK from GitHub's releases, then press Home and choose Lanternfish Launcher when Android TV asks which launcher to use.
2. In the launcher's settings: allow usage access for "Last used", choose a folder for the screensaver, and choose Lanternfish Launcher as the screensaver in Android's settings, which Start after opens.

## Open decisions (Andrian's)

- A folder on the device read at runtime for new icons, so adding one needs no new pack.
- Place names in captions: Android's Geocoder needs the network; without it the caption shows only the date.
- Whether the launcher and the Xtra TV app share one design-system module.

## Left to the builder

Module layout, persistence details, the exact Compose for TV components to wrap, shader porting details and the D-pad focus order inside each screen, within the behaviour above.
