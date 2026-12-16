# Sharp at 4K

Andrian's TV is a 4K OLED, and the launcher looks soft on it: "tutta la UI, le immagini ed i testi risultano sfocati" (2026-12-16). He wants it fixed in the launcher itself: "vorrei che il mio launcher si veda nitido sempre, non vorrei dover lanciare comandi adb".

## Intent

The NVIDIA Shield sends 3840 × 2160 to the TV but gives every app a 1920 × 1080 window, and its display hardware enlarges that window twice over. Everything the launcher draws is therefore drawn at 1080p and blown up. The launcher should draw at the TV's own resolution wherever the display is larger than its window: text, shapes, icons and photos as fine as the screen can show them. It must happen by itself, on any device where this applies, with no command, no setting and no change to the device.

## What the tests on the Shield showed (2026-12-16)

A throwaway test app, installed beside the launcher with his OK and removed afterwards, proved the way:

- A layer the app fills at 3840 × 2160 reaches the screen unscaled: the display hardware places it 1:1 (source 3840 × 2160 on a 3840 × 2160 frame). Andrian saw the 4K half of a test card clearly sharper than the 1080p half.
- A whole Compose screen can be drawn into such a layer while it stays in the window for layout, focus and the remote's keys. Andrian: "Sharper and smooth". Ten seconds of moving along a row of tiles each way:

  | | 1080p, as today | 4K layer |
  |---|---|---|
  | Janky frames | 0.63 % | 0.24 % |
  | 95th percentile frame | 11 ms | 8 ms |
  | Drawing into the 4K layer | | 2 ms average, 4 ms at the 95th percentile |
  | Graphics memory | 12 MB | 61 MB |

- On the emulator with its window set to half the display (the Shield's situation at a smaller size): a GL view left inside the redirected Compose tree, as the moving background is today, lands in the wrong place: stretched to twice its size, its centre at the bottom-right corner. The 4K drawing pass reports its position in doubled coordinates. The same GL view placed under the Compose view, outside the redirected tree, lands exactly.
- One detail learned the hard way: the window must still draw the 4K layer's own view (the SurfaceView child), or the layer stays black.

Changing the device instead does not work: `wm size 3840x2160` does not take on the Shield (NVIDIA keeps its 1080p override), and `wm density` only makes everything twice as big. Both were reset.

## Goals

- On a display larger than the launcher's window (the Shield at 4K: 3840 against 1920), the launcher's interface reaches the screen at the display's resolution: text, shapes, the icon pack's glyphs, the shape backgrounds, and photos.
- Everything the launcher shows full screen: the home and all its screens (`MainActivity`), the screensaver started from the launcher (`ScreensaverActivity`) and the system screensaver (`PhotoDreamService`).
- It turns itself on and off: on wherever the display is larger than the window, off on a 1080p TV, on the emulator, and on any device where the two match. It follows the display when its mode changes.
- As smooth as at 1080p.

## Non-goals

- Other apps, video, the system keyboard and system dialogs: not the launcher's to draw.
- Aurora, Nebula and Matrix: soft by design, they keep their 960 × 540 buffer. At 4K they would cost sixteen times the work for no visible gain.
- More detail than a picture holds: an app or an icon pack that ships only a small picture stays as soft as that picture when the home shows it large.
- A setting to turn it off.
- The website. Its own fix rides on the same branch: see Delivery.

## Anti-goals

- A black, frozen or half-drawn home on any device. The home is the one screen that must always work.
- Anything that needs adb, the PC or a device setting.
- A different layout: the launcher keeps its 1920 grid (`LauncherTheme`, 1 dp = window width / 1920) and looks the same, only finer.
- Stutter, or focus and keys behaving differently.

## Constraints

- Android 11 (minSdk 30), the Shield's version. The remote's keys and focus stay in the real window.
- A feature depends only on core modules (`AndroidFeatureConventionPlugin`: navigation, designsystem, ui, data).
- `TokenCheckTest` stays green: sizes in dp and sp live in token files. Plain pixel counts such as 1920, 960 × 540 and 128 are named constants.
- Existing tests run under Robolectric with `createComposeRule`, with no host around the content. They must keep passing unchanged.
- On the Shield: a trial copy with its own id and label and no HOME category, only with Andrian's OK, with him at the TV, removed afterwards with his OK. Never `uiautomator dump` there. The Shield's address never goes in the repository.

## Approaches

1. **The whole interface in a 4K layer** (chosen: Andrian asked for it sharp everywhere, and said "Write the design" after this pick). Each full-screen window keeps its Compose view for layout, focus and keys, but draws it into a layer at the display's resolution stacked on top of the window. The moving background moves under that layer, and photos and icons are made at the display's resolution. Everything the launcher draws gets sharp. Cost: about 50 MB more graphics memory while the launcher is in front, plus larger photos and shape-background buffers.
2. **Only the background and photos at 4K.** A small, safe change, but text and icons, most of what looks soft, would stay soft. Declined.

Ruled out:

- **Changing the device's resolution:** needs adb, and the Shield ignores it.
- **Android's way of embedding one view hierarchy in another** (`SurfaceControlViewHost`, API 30): on Android 11 the remote's keys and focus do not pass into it reliably, and the result would still have to be scaled.

## Design

### 1. The display scale

One number: how many of the display's own pixels one window pixel covers.

- The rule, pure and tested: the display mode's physical size ÷ the window's size, the smaller of the width and height ratios, never below 1. On the Shield at 4K it is 3840 / 1920 = 2. Where the two match it is 1.
- The host (2) reads it for its own window: `display.mode.physicalWidth/Height` against the display's size as the app is given it (its display metrics), the same rule as the icons. That size is known when the host is attached, before its first layout, so the interface is composed and measured once, at the display's size (changed after the final review: read against the host's own size, the scale was 1 until the first layout). It hands the scale to the content as a composition local.
- The icons (5) live outside any window: they read the same rule from the default display, the mode's physical size against the size the app is given.
- Both follow display changes (`DisplayManager.DisplayListener`). The Shield can switch its output mode, for instance to match a video's resolution.

### 2. The full-resolution host (`core:ui`)

A view that every full-screen window of the launcher uses in place of `setContent`. Its children, bottom to top:

1. **The underlay:** a container for views that draw their own surface, i.e. the moving background (3).
2. **The Compose view:** where the content lays out, takes focus and receives the remote's keys. It is laid out at the host's size × the scale (3840 × 2160 on the Shield) and shown in the window at the host's size (a view scale of 1 / the scale from its top-left corner). The launcher's theme takes the scale into its density, so the 1920 grid spans the display's pixels.
3. **The 4K layer:** a `SurfaceView` set on top of the window (`setZOrderOnTop`), translucent, its buffer fixed at the host's size × the scale.

How it behaves:

- **Scale 1:** there is no 4K layer. The Compose view draws into the window exactly as today.
- **Scale above 1, layer ready:** on every draw of the window (`ViewTreeObserver.OnDrawListener`), the host takes the layer's hardware canvas, clears it to transparent, draws the Compose view into it pixel for pixel, and posts it.
- **Changed during verification (Task 8):** the first build scaled the canvas by the scale and drew a Compose view laid out at the window's size. On the emulator at scale 2, shapes and pictures came out sharp but Compose's text and its vector icons (`Icon`, whose painter caches a bitmap at the size it is laid out) stayed as soft as the window's. Text drawn straight into the same scaled canvas was sharp, so the cause lies in how Compose draws, not in the layer. Laying the content out at the display's size removes the scaling altogether, and with it both problems. The window itself draws only the following: its area cleared to transparent, the underlay, and the 4K layer's own view. It does not draw the Compose view.
- **Never black:** until the layer is ready, and from the first failure to take or post its canvas, the window draws the Compose view itself, as today. A failure is logged once, and that host draws in the window until it is recreated. At worst a screen is as soft as today, never empty.
- **The scale changes:** the layer gets a new buffer size, or goes away at scale 1.
- **Behind another app:** Android releases the layer's buffers when the window is hidden, so the extra memory is used only while the launcher is in front.
- **For tests:** the host takes where its scale comes from as a parameter, so a Robolectric test can set 2. Without a host the scale's composition local is 1.

Used by:

- `MainActivity`, `ScreensaverActivity` (through an extension in place of `setContent`);
- `PhotoDreamService` (in place of its `ComposeView` in `setContentView`).

The lifecycle owners still come from the window's decor view, as they do now.

### 3. The moving background under the interface

The background's GL view moves out of the Compose tree into the host's underlay:

- `BackgroundLayer` keeps its parameters and its place in the composition. When a host provides an underlay (a composition local from `core:ui`), it puts its `BackgroundView` there and keeps updating it from composition, as `AndroidView`'s `update` does today: tint, gain, focus, running, focus key. It removes the view when it leaves the composition.
- Without a host (tests, previews) it stays an `AndroidView` in place, as today.
- The root already paints nothing over a running background (`LauncherRoot`), so the 4K layer is transparent there and the background shows through.
- The background fills the root, and the root fills the window, so the card's centre that the home reports keeps meaning the same point.
- Buffer sizes:
  - The shape backgrounds (Mosaic, Badges, Rings, Shape) draw at the window's pixels × the scale, which is the display's own size: 3840 × 2160 on the Shield. (Corrected in Task 8: a fixed 1920 × 1080 × the scale made the buffer twice the display on the emulator's 960 × 540 window, and would on any window not 1920 wide.)
  - Aurora, Nebula and Matrix stay at 960 × 540.
  - Every other frame is drawn, as today.
  - `BackgroundLayer` reads the scale from the host's composition local. A new scale makes a new view, as a new kind does today.

### 4. Photos at the screen's resolution

A photo is decoded at the size it is drawn on the screen, in the display's pixels. `DecodeSize.target` already takes the long edge; its callers pass:

- **Full-screen photos** (the Photo background, the Opening screensaver): 1920 × the scale.
- **Window:** 1920 × the scale as well. Its frame is 1640 × 1120, but a 16:9 photo covering that frame is about 1990 wide, wider than the frame (corrected while planning).
- **Album:** its largest frame's long edge × the scale.
- **The photo picker's thumbnails:** 384 × 216 × the scale.

A full-screen photo at 4K takes 33 MB of graphics memory instead of 8 MB. The decoder's existing fallback for running out of memory stays.

### 5. Icons

The icon pack's glyphs, the system table's glyphs and the letters are drawn as paths and text (`IconArt`): sharp at any size, at no cost.

Icons that come as pictures (an app's own icon, an icon pack made of images) are soft today for two reasons:

- They are loaded at the TV's density (320 on the Shield), so a pack or an app that ships more detail is loaded at half of it.
- `IconRepository` shrinks each one to 128 px, while the home shows the focused app's icon at up to 390 dp: Stage's art is enlarged three times even on a 1080p TV.

The change:

- **Loaded at the screen's real detail:** the density × the scale (640 on the Shield at 4K). Pack pictures through `getDrawableForDensity`; an app's own icon through its activity's icon resource at that density.
- **A small copy for the places that show many icons:** 128 × the scale (256 px on the Shield). The largest of those places is the dock's 68 dp, 136 px at 4K, so it is enough.
- **A large copy for the one app shown large:** Stage's art (390 dp) and the open block (190 dp) show only the focused app. Its icon is made at that size × the scale (780 px on the Shield) when it comes into focus, from the picture loaded above, and released when it leaves. Until it is ready the small copy is drawn.
- **Memory:** for 100 picture icons, about 25 MB of small copies (6 MB today), plus 2.4 MB for the large one. Making every icon at the large size would take about 240 MB: that is why only the focused one gets it.
- The colour sample stays at 96.

### 6. What may stay soft, and when

- A fade can go through an offscreen layer the size of the faded element in window pixels: the home's entrance, and the Opening caption. That layer is enlarged, so the faded element is soft while it fades, for under half a second. That is accepted.
- At rest, nothing may go through such a layer. Today nothing does: `fading` uses `ModulateAlpha`.
- The launcher opens no popup or dialog windows. Any added later would be drawn at 1080p.

## Verification

- **Unit tests (JVM):**
  - The scale rule: 3840 × 2160 on 1920 × 1080 gives 2; equal sizes give 1; a smaller display gives 1; mismatched aspect ratios take the smaller ratio.
  - The decode sizes of each place in 4.
  - The background buffer size for each kind.
  - The icon sizes: the load density, the small copy and the large copy.
- **Robolectric:**
  - The host at scale 1 adds no layer and draws the content in the window.
  - At scale 2 it adds a layer sized at twice its size and draws the content in the window until the layer is ready.
  - `BackgroundLayer` goes into the underlay under a host, and in place without one.
  - All existing tests (667), lint and the token check pass, as do the website's tests.
- **Emulator** (ShieldLauncherTV, read-only):
  - At its own size, everything looks as in 0.4.0.
  - With `wm size 960x540`, the scale is 2. Walk every screen: Stage; Blocks with Mosaic, then Aurora; Board; All apps; the app menu; settings; the screensaver (Start now). Check that the background lines up with the interface.
  - Reset the size afterwards.
- **Shield** (with Andrian's OK, the TV on and him at it): a trial copy started with `am start`.
  - The display hardware shows its 4K layer at 3840 × 2160, placed 1:1, with the background layer under it.
  - Andrian compares each screen with 0.4.0.
  - Ten seconds along the home, as in the test: janky frames at most 1 %, 95th percentile at most 16 ms; the shape background keeps its pace at 4K.
  - Graphics memory in front, compared with 0.4.0: reported, and no more than 160 MB extra; back to today's level when another app is in front.
  - The trial copy is removed afterwards with his OK.
  - The system screensaver uses the same host as Start now. It is seen on the TV once Andrian updates.

## Delivery

- One branch, `sharp-4k`, which already carries the website's repaint fix (dd47f2f): Andrian asked for the two to ship together.
- One pull request.
- A release (0.5.0) only when Andrian asks for it.

## Calls made for Andrian (please check)

- **No on/off setting:** the host falls back to window drawing by itself if the 4K layer fails.
- **Aurora, Nebula and Matrix stay at their soft size.** Only the shape backgrounds go to 4K.
- **Picture icons: a 256 px copy for the small places, and a full-size copy only for the focused app.** Making every icon full size would take about 240 MB for 100 apps.
- **While the 4K layer is not ready yet, the window draws the screen.** On coming back to the home, a first frame may be soft rather than black.
- **The emulator tests the 4K path** by halving its window, since no emulator has the Shield's mismatch.

## Left to the builder

- Names of the host, the composition locals and the scale rule.
- Where the app-wide display reader lives: `core:data` or `core:ui`.
- The Album frame sizes, from its tokens.
- How the focused app's large icon reaches Stage's art and the open block.
- Logging.
- Whether debug builds keep a frame-time log like the test's.
