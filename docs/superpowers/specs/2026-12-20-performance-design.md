# Lighter at 4K

Andrian, 2026-12-20: the Shield "a volte [la] spegne in background come app e al primo avvio sembra poco responsive", and "l'avvio con l'animazione lagga comunque leggermente". He uses mainly Stremio, SmartTube and Xtra TV, and wants to keep the quality of icons and text ("idealmente vorrei mantenere la qualità visiva di icone e testi"). He asked for an optional lower rendering resolution: a 4K TV can choose 1440p or 1080p, a 1440p display 1080p, and a 1080p display has no option.

## Intent

Make the launcher cheaper to run on a Shield (2 GB, four A57 cores) driving a 4K TV, without losing what 0.5.0 gave: sharp text and icons at the TV's own resolution. It should start smoothly, come back quickly and quietly after Android closes it to make room for a video app, and spend nothing on what nobody can see.

## What the measurements showed (2026-12-20)

The analysis is in `.superpowers/perf/2026-12-20-performance-analysis.md` (local), with its scripts. It used a test emulator set up like the Shield: the Android 11 TV image, 2 GB, four cores, a 3840 × 2160 panel with NVIDIA's 1920 × 1080 window. Its main findings:

- **The start's beams cost CPU in proportion to the pixels.** Confluenza's anti-aliased paths, which change every frame, are rasterised in software by HWUI's worker threads.
  - CPU per 0.7 s phase: formation 870 ms at 4K, 429 at 1440p, 236 at 1080p; reveal 1009, 634 and 377.
  - Late frames (over 25 ms) in a start: 8–19 at 4K, 1 at 1440p, 0 at 1080p, on the emulator with a desktop GPU.
- **Fresh installs and updates run uncompiled code.** The launcher's own code has no profile, and neither adb nor the launcher's updater installs one. Android 11 compiles the code only in its nightly idle job; until then the JIT takes about 400 ms of CPU in the first 0.6 s of a start.
  - Compiled: fully drawn 1.29–1.34 s against 1.46–1.68 s.
- **The idle home is drawn 60 times a second.** Stage's two shapes turn at 0.07 rad/s, and each step redraws the whole 4K layer: 120 frames in 2 s.
  - Turning at 30 fps: 61 frames, and 30 % less CPU.
- **Screen buffers:** 119 MB at 4K, 66 MB at 1440p, 24 MB at 1080p.
- **In the background the launcher uses nothing,** but Android kills it anyway. It already uses 0 % CPU, holds no screen buffers and keeps about 18 MB. Under a video app's memory pressure, lmkd kills the cached apps, then the home (priority 600), whatever its size.
  - Android TV's own launcher (`com.google.android.tvlauncher`) is not persistent either. It was killed the same way, and came back quietly.
- **After a kill, pressing Home is a cold start,** and today every cold start plays the whole Confluenza.

## Goals

1. **Resolution setting:** 4K (the default), 1440p or 1080p, offered only where the display can show more than 1080p. It applies at once to the home, every screen and the screensaver.
2. **Confluenza costs at 4K what it costs at 1080p,** with the name still drawn sharp.
3. **The start plays once per boot.** Any other cold start, for instance after Android killed the launcher, goes from the name on black straight to the home. Any key skips the start.
4. **Compiled code from the first start after an update** made by the launcher's own updater.
5. **Slow motion steps at 30 fps:** the turning shapes on Stage, Blocks, Board and the screensaver, and the Opening screensaver's photo zoom.

## Non-goals

- **Avoiding kills:** no foreground service, persistent flag or other trick to keep the process alive. A home app shares the stock launcher's priority, and that is right.
- **Making the background footprint smaller:** it is already small.
- **The window's 24 MB of buffers** under the 4K layer: there is no way to shrink them from an app.
- **Turning off EmojiCompat's start-up** (70–170 ms of CPU at a start): a separate small change, later.
- **Measuring on the Shield:** that needs Andrian's OK. It is described under Verification, as optional.

## Anti-goals

- **Softer text or icons at the default.** At 4K everything stays exactly as sharp as 0.5.2. Only the beams, which move, may be drawn at a lower resolution.
- **A visible change of speed** in the slow turns, or of any focus, morph or spring motion, all of which stay at 60 fps.
- **A setting that shows options the TV cannot use,** or a row that is there on a 1080p TV.
- **An update that fails because of the new file.** Without the profile file, an update installs exactly as today.

## Constraints

- **Code rules:** every size, colour, spring and timing in token files (`TokenCheckTest`); every string in 13 languages (a test checks it); `.\gradlew test :app:assembleDebug lintDebug` green.
- **Design first:** a look change goes into `design/lanternfish-launcher.figcraft` first. Here that is the new Home settings row.
- **The host:** `FullResolutionHost` (`core:ui`) already handles a new scale at run time: `rescale` sets a new layer size or removes the layer, the content is laid out again, and `BackgroundLayer` makes a new GL view for a new scale. The screensaver (`ScreensaverActivity`, `PhotoDreamService`) uses the same host.
- **Android 11 (API 30)** is the floor and the Shield's version. `Settings.Global.BOOT_COUNT` (API 24) and `PackageInstaller` sessions with a `base.dm` (API 28) are available there.
- **Releases:** the release job builds, verifies and publishes `lanternfish-launcher.apk` (`release.yml`). Older launchers look only for the first `.apk` asset, so new assets don't disturb them.

## Approaches

- **Cheaper beams.**
  - **(A) Draw Confluenza into a smaller layer and scale it up (chosen by Andrian, 2026-12-20).** It is small and self-contained; the beams' edges are a little softer while they move, and the name stays sharp.
  - **(B) Rebuild the beams as triangle meshes** (`drawVertices`), as the turning shapes are drawn. It keeps full sharpness, but rewrites the drawing; the hole and the belly light need new techniques.
- **The resolution.**
  - **(A) Cap the host's scale (chosen).** The content is laid out at the chosen resolution, so text and shapes are made at that resolution, not scaled from a picture.
  - **(B) Keep the 4K layout and give the layer a smaller buffer.** It saves memory but not the drawing work, and every frame is resampled.
  - **(C) An on/off for the 4K layer only.** It doesn't give the 1440p middle ground Andrian asked for.
- **Once per boot.**
  - **(A) The boot count (chosen).** It is simple, and it also covers crashes and updates.
  - **(B) `ApplicationExitInfo`'s reason for the last death.** Kills, crashes and updates each give different reasons, and some can't be told apart from a reboot.

## Design

### 1. Rendering resolution

- **Setting:** a new stored setting, the rendering height: 2160, 1440 or 1080. The default is 2160.
- **What is offered:**
  - The candidates are the standard heights 2160, 1440 and 1080.
  - Offered are those no smaller than the window's height and no larger than the tallest mode the display supports (`display.supportedModes`). The Shield therefore offers 4K even while a video has switched the TV to 1080p.
  - With fewer than two options the row is not shown.
  - A stored height the display cannot offer counts as the tallest one it can.
- **The scale:**
  - The scale the host uses is the smaller of today's display scale (from the current mode) and the chosen height divided by the window's height: 1440 / 1080 = 4/3, 1080 / 1080 = 1.
  - At 1 there is no layer: the launcher draws into its window, as NVIDIA gives every app.
  - The cap goes through the host's `ScaleSource`; the scale rule stays in `DisplayScale`.
- **Applying it:**
  - A change applies while the settings are open: the host rescales, and the settings screen is laid out again at the new scale, with the focus kept on the row.
  - The screensaver reads the setting when it starts.
  - The moving background follows the scale, as it does today: the shapes' buffer is the window times the scale, and the scenes stay at 960 × 540.
- **The row:**
  - In Settings › Home, right after Clock format, a `SegmentRow` with the `ic_set_ui_tv` icon.
  - Its label is "Resolution", translated in every language. The options read "4K", "1440p" and "1080p", untranslated.
  - It goes into the design file first: the Home settings screen with three options, and a state with two.
- **README:** one bullet under "Made for the couch" says that on a 4K TV the launcher draws at the TV's own resolution, and that Settings › Home › Resolution can lower it to 1440p or 1080p to make it lighter.

### 2. Confluenza at a lower resolution

- **What is drawn smaller:** the beams, the glow, the rim, the flash and the black surround with its hole, drawn by `ConfluenzaRenderer`. They go into a layer whose pixel size is at most a token's worth, 1920 × 1080, so that half the 4K size is enough. The layer is then scaled up with filtering to fill the start screen.
- **What stays sharp:** the name (`StartName`) is drawn on top at full resolution.
- **At other resolutions:** at 1440p the layer is 1920 × 1080 too (a 0.75 factor); at 1080p it is the screen itself, and nothing is scaled.
- **The still:** black with the name, before the motion begins. It is drawn exactly as today, so the starting window still matches it pixel for pixel.
- **The layer:** it exists only while the motion runs (about 1.6 s) and costs about 8 MB. No offscreen layer at full 4K size is added.
- **Its size:** the 1920 × 1080 limit is one token, so the Shield check can tune it.

### 3. The start: once per boot, skippable

- **Once per boot:**
  - The start's motion plays when the device's boot count (`Settings.Global.BOOT_COUNT`) differs from the one stored when it last played; it then stores the new count.
  - Otherwise the start shows the still until the home is ready and the app is quiet, as today (`StartClock`'s calm frames). Then the still fades out over the name's fade time, 250 ms, with the home already drawn and focused under it.
  - There are no beams and no home entrance in that case.
  - The fade must not use an offscreen layer: draw the black and the name with the fading alpha.
- **Where the count is kept:** in the launcher's own preferences, not shown in the settings, and kept across updates.
- **Where the count cannot be read:** the start plays when the device has been up for less than 10 minutes (a token).
- **Device animations turned off:** today's behaviour stays. The name leaves at once, with no motion.
- **Skipping:**
  - While the start screen shows, any key press is taken by it and does nothing else.
  - Pressed during the still, it makes the start leave by the fade as soon as the home is ready.
  - Pressed during the motion, it jumps to the open home: the start screen goes, and the home is shown without its entrance.
  - Focus stays where the home put it.
- **"Fully drawn"** is still reported when the home first shows.

### 4. Compiled code from the first start

- **The profile:**
  - Profile rules for the launcher's own code go into the app (`app/src/main/baseline-prof.txt`), beside the libraries' rules that the build already merges.
  - The rules cover the start, the home, the settings and the screensaver; wildcards over the app's packages are acceptable.
  - They must survive R8: check that the APK's `assets/dexopt/baseline.prof` grows and that the measurement below passes.
- **The release:**
  - The release job also publishes the dex metadata files AGP writes beside the APK (`app/build/outputs/apk/release/baselineProfiles/<n>/app-release.dm`), one per API range, named for that range: for instance `lanternfish-launcher-sdk28-30.dm` and `lanternfish-launcher-sdk31.dm`. Which file covers which range is read from `output-metadata.json`, not from the folder numbers.
  - `RELEASING.md` says so.
- **The updater:**
  - Besides the `.apk`, the updater looks for the `.dm` asset whose range holds the device's API level and downloads it after the APK.
  - It writes the file into the same `PackageInstaller` session as `base.dm`.
  - A missing `.dm`, a failed download or a size mismatch leaves the update as it is today: the APK alone. If Android refuses the session because of the `.dm`, the updater installs the APK alone at once, without asking again.
- **Manual installs:** `docs/development.md` shows how to install the two together, `adb install-multiple app-release.apk app-release.dm`, both renamed to the same base name if the tool asks.

### 5. Slow motion at 30 fps

- **Slow time** (`SlowTime`, `rememberSlowTime`) gives the seconds that have passed and moves on every second frame, by the time those frames took, so whatever follows it keeps its speed.
- **The slow turn** (`rememberSlowTurn`, used by Stage's art, open blocks and board tiles, and the Window and Album screensavers) is an angle read from its own slow time.
- **The Opening screensaver** reads its badge's turn and its photo's zoom and drift from one slow time, so they move on the same frames. Two clocks could move on alternate frames and draw on every one.
- **What stays at 60 fps:** frames that something else draws (a focus spring, a morph, the start, a photo opening over the one before).
- **The step** is a token: two frames.

## Verification

- **Unit tests (JVM):**
  - Resolution options for a display and window: a 4K TV with a 1080 window gives 2160, 1440 and 1080; a 1440 display gives 1440 and 1080; a 1080 display gives none, so the row is hidden; a 4K TV currently at 1080p still gives three.
  - The capped scale: a stored height the display lacks falls back as described.
  - The once-per-boot rule: a new count plays; the same count doesn't; an unreadable count follows the uptime rule.
  - `StartClock`: a key during the still, or during the motion, ends as described.
  - Slow time: one change every two frames, at the same speed; a turn and a zoom read from it change on the same frames.
  - Release parsing: the right `.dm` for API 30 and 31; none present.
- **Robolectric:**
  - The host with a capped scale: a 2560 × 1440 layer at 1440p, and no layer at 1080p.
  - The settings row hidden at 1080p and shown with the right options; choosing an option rescales the host.
  - The start without motion on the same boot count.
  - The Opening screensaver at rest changes on every second frame; a photo opening over it changes on every frame.
  - The updater's session gets `base.dm` when there is one.
  - All existing tests, lint and the token check pass.
- **Emulator** (`LanternfishShield4K`, the scripts in `.superpowers/perf/tools/`, release build, compiled as the nightly job would compile it):
  - At 4K the start's worker threads use no more CPU than at 1080p today (formation plus reveal, the rasteriser threads under about 300 ms), with at most 2 frames over 25 ms.
  - The idle home's 4K layer presents about 30 frames a second.
  - At 1440p and 1080p the screen buffers measure about 66 MB and 24 MB.
  - A cold start on the same boot shows no beams; the home appears after the still's fade.
  - A key during the motion opens the home at once.
  - An update served from the PC with an APK and a `.dm` (as `docs/development.md` describes): in the first start after it, the JIT uses under about 60 ms of CPU in the first 0.6 s (about 400 today).
  - Every screen looks as in 0.5.2 at 4K, and the settings are walked at each resolution.
- **Shield** (optional, only with Andrian's OK, with a trial copy as `plans/lanternfish-launcher-operations.md` describes):
  - The start and the idle home at 4K, 1440p and 1080p, from SurfaceFlinger's frame history.
  - The launcher's memory with Graphics, in front and behind Stremio.

## Delivery

- **Branch:** `performance`.
- **Order:**
  1. The design file (the new row).
  2. The resolution setting.
  3. Confluenza's smaller layer.
  4. Once per boot and the key skip.
  5. The slow turns.
  6. Profile, release and updater.
- **Pull request:** one.
- **Release:** a release (0.6.0) only when Andrian asks for it. The first update to it comes from 0.5.2's updater, without the `.dm`; the updates after it get it.

## Calls made for Andrian (please check)

- **The row's place:** Settings › Home, after Clock format, labelled "Resolution" with "4K · 1440p · 1080p".
- **The screensaver follows the same setting.** It has no setting of its own.
- **On a restart that doesn't play the start,** the name on black fades out over 250 ms, with no home entrance.
- **A key that skips the start does nothing else.**
- **The beams are drawn at no more than 1920 × 1080,** at 4K and at 1440p alike.
- **An unreadable boot count:** the start plays during the first 10 minutes of uptime.
- **Profile rules may be wildcards** over the app's own code, rather than rules recorded on a device. Recording them would need an emulator image the PC doesn't have, API 33 or later, or a rooted one.

## Left to the builder

- Names of the setting, its enum, the tokens and the preferences key.
- How the host learns the chosen height (a flow from the settings or a value passed by each activity), as long as a change applies at once.
- How the smaller layer for Confluenza is made: a `GraphicsLayer` or `RenderNode` drawn scaled, for example.
- The exact profile rules.
- How the updater names, checks and cleans up the `.dm` download.
