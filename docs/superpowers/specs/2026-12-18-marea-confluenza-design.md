# Marea and Confluenza

Lanternfish Launcher gets a new mark and a new start. Andrian chose them on 2026-12-18 from a round of explorations: **Marea A**, two light beams, amber and coral, that cross into one lanternfish, replaces the anglerfish and its lure; **Confluenza C**, the full-screen start in which the two beams cross, fold into Marea and open the home, replaces the lure's light. He approved the adaptive timing in `design/marea/preview.html`, the landing preview with the new header and install band, and rejected a two-beam version of the landing's icon mosaic.

**Changed on 2026-12-19, the still (D):** on the Shield the motion stuttered, because it ran while the app loaded: every long frame of the start-up (the home's first composition, the 4K layer's first frame, the first shaders) made the beams jump, and the starting window's first frame looked frozen. Andrian chose, from a demo of four versions, black with the launcher's name while the app loads, then the whole Confluenza at once. The sections below describe the start as it is now.

## Intent

The launcher's first frame should already be the brand: its name on black from the moment the home is asked for, on the system's window and in the launcher's own first frame, a picture that looks finished while it stands. Nothing moves while the app loads, so nothing stutters; once the home is drawn and the app is quiet, Confluenza plays whole and opens it.

## Goals

- One mark everywhere the launcher shows itself: the app icon and its themed glyph, the TV banner, the window the system shows while the process starts, the start screen, the website's header, favicon, sprite and install band.
- The start begins with the name on black, on the system's own window where Android shows it and in the launcher's first frame: the same picture, so the one becomes the other unseen.
- From the home's first drawn frame to a usable home: the calm frames (about 70 ms, at most 1 s) + 950 ms + 650 ms.
- As smooth on the Shield at 4K as the home itself: every frame inside 16.67 ms at 60 Hz.

## Non-goals

- The icon pack (`lanternfish.svg` there is a copy of `launcher.svg`): its own chat follows up, noted in its project file.
- The home's icon mosaic on the website (`#icons`): it keeps its single wandering light, pointer, colours, shape morphs and reduced-motion behaviour. No beams there.
- A start on the way back to a home that is already loaded: there is none, as today.
- README pictures and the social card: they show no mark.

## Anti-goals

- A start that waits for its own sake: the still stands only while the app is busy, never for a fixed time.
- Motion while the app is busy: a frame that comes late slows the motion, never makes it jump.
- A start that restarts, jumps or cuts short when the home is ready early.
- Per-frame allocations, video, a WebView or full-screen offscreen layers on the 4K path.

## Sources of truth

`design/marea/` (Git LFS for the `.vectorcraft` files):

| File | What it is | Used for |
|---|---|---|
| `marea.vectorcraft` / `.svg` | The full-colour mark on a sample rounded mask, 100 units | The adaptive icon's colours and the website's favicon |
| `marea-tonal.vectorcraft` / `.svg` | The mark in the tones of one colour, 100 units, its layers and gradients named | The website's headers, inlined by `site/build.py` so the page colour reaches it |
| `launcher-mask.vectorcraft` / `.svg` | The single-colour 24-unit glyph, eye cut out, belly solid | `design/icons/launcher.svg`, themed icon, UI glyph, website sprite |
| `start-name.svg` | The launcher's name on black, 1920 × 1080, its words outlined; exported from the States page of `lanternfish-launcher.figcraft` | The window Android 11 shows while the process starts, and the start screen's still (`start_name`) |
| `swim.vectorcraft` / `.svg` | The settled pose, motion time 2.2 s | The design files, and recoloured, the website's install band without scripts |
| `confluenza.js` | Curves, colours, the Cookie12 outline and the motion | The start screen and the install band, as a reference: its allocations are not ported |
| `preview.html` | The approved timing | The timeline below |

`design/icons/launcher.svg` becomes a copy of `design/marea/launcher-mask.svg`; `icons.vectorcraft` and `build-icons.js` draw the same glyph. `build_drawables.py` builds every Android drawable from these files, and its test checks the checked-in ones match.

## Design

### 1. The mark on Android

- **Adaptive icon:** background `#190E1C` (Marea's night). Foreground: the amber and coral beams with the light where they overlap and the dark eye, built from the full-bleed curves of `confluenza.js` (`large`), not from the clipped outline of `marea.svg`, so the tails run past every mask to the layer's edge. The 100-unit drawing fills the 72 dp visible tile (0.72 dp per unit, origin at 16 dp across and 20 dp down, 2 dp left and down of `marea.svg`'s sample mask, so the snout stays inside the safe circle); the head and eye sit inside the 66 dp safe circle. The overlap is the coral beam clipped by the amber one, a `clip-path` in the vector: no boolean geometry to keep in sync. Gradients as in `marea.svg`.
- **Monochrome (themed) layer and UI glyph:** `launcher.svg`, white, at the old glyph's size and place.
- **Banner** (320 × 180): black, Marea in colour, its tails running off the left edge.
- **Starting window, Android 11:** `windowBackground` = black with the name, `start_name`, a vector as large as its words (a vector over the whole window would be cached at the window's size), placed bottom right in dp as the start screen places it on the picture. **Android 12 and later:** the splash's background black and its icon the adaptive foreground. Android may show neither (a TV build may show only a colour, Android 14 may skip it): nothing depends on them, there is no hold.
- `ic_start` goes: nothing draws the old logo.

### 2. The start's timeline

The start screen first shows the still: black, with the name bottom right ("Lanternfish" in Bricolage Grotesque 800 at 76, "Launcher" in 600 at 34, amber; their box 1342, 872 to 1770, 983 on the picture). Nothing moves, and the clock hears of no frame, until the home is ready (the view model's `ready`). From the home's first frame `StartClock` is given every frame, and waits for the app to be quiet: four frames in a row, each within 25 ms of the one before (calm at 60 and at 50 Hz), and after 1 s it goes on all the same. Then the motion begins, and one clock, in milliseconds from then (`t`), drives the picture, the reveal and the home's entrance.

- **Name:** fades over the motion's first 250 ms, before the beams reach its corner.
- **Motion time** (the picture's own clock, in seconds): `motion(t) = 0.05 + 1.49 q + 0.54 q²(1 − q) + max(0, t − 950) / 1000`, `q = min(1, t / 950)`. At 950 ms it reaches 1.54 s, when the beams have folded into one fish with both tails still off screen, at the speed of real time.
- **Reveal start:** `s = 950`: the home is drawn by then. **Opening:** `o = clamp((t − s) / 650) × 0.85`, in the picture's units. The start screen leaves at `t = 1600`, when the hole covers the whole screen.
- **Entrance:** the home's items rise from 0.24 s after `s` (`ENTRANCE_AFTER`) and are at rest 1.64 s after `s`. The clock stops then.
- **Late frames:** a frame moves the clock by at most 50 ms: a late frame slows the motion a little and never makes it jump. Time away (paused and resumed) does not count: the motion goes on where it was.
- **Already loaded:** a home whose cards are ready when it is composed (back from another screen, a recreated activity) shows at once, as today.
- **Motion off** (the system's animator scale 0, read as `MotionDurationScale`): the name stays until the app is quiet, then the start screen leaves; no beams, no ring, no entrance.

### 3. The picture

What `confluenza.js` draws for `frame(motion, motion − o)`, in a 1920 × 1080 design space scaled to cover the screen (×2 on the Shield's 4K layer):

1. Black.
2. Behind the fish, a radial glow that pulses in once and breathes with the swim.
3. Two ribbons, amber (`large` 0–1) and coral (2–3), each the area between two sampled curves (201 points each): they grow from the left along crossing curves (`cross`), then fold into the fish's curves (`form`), with a rolling wave, a meeting of their heads, and the coral tail's curl. Linear gradients from three to four tones as they form.
4. Where they overlap, the belly's light (a pale-to-amber gradient), its glow and a single white flash at the meeting.
5. The eye, black, as the fish forms.
6. **Reveal** (`o > 0`): the fish fades; a Cookie12 shape (Material's `Cookie12Sided`, from `ShapeTable`) grows from the belly's light (`X(43, 58)`), turning as it grows, with an amber rim that comes and goes; the home shows through it. The start screen draws black everywhere but that hole, so the home under it needs no layer.

Rendering rules for the 4K path:

- Native canvas (`drawIntoCanvas`), hardware-accelerated, from one renderer object made once: precomputed sample arrays for the eight curves and the shape's outline, reused `Path`s rewound each frame, `Paint`s and `Matrix`es kept, gradient shaders made in unit space and placed with a local matrix; the formation's changing gradient stops are cached by step, so nothing is allocated per frame.
- Time is read only while drawing: the composable reads the clock inside its draw lambda, so a frame redraws without recomposing.
- One clip (the coral beam, for the overlap) while the beams form and swim. During the reveal, until the fish has faded (about 350 ms), the hole is clipped out around it as well: two path clips, whose cost at 4K is the first thing to read in the Shield's trace. No `saveLayer`, no full-screen offscreen layer. The fish's fade is each paint's alpha.

### 4. The home behind it

- `HomeRoute` keeps one `StartClock` (the timeline above) instead of the `Animatable` and the start screen's own clock. It hands `motion` and `o` to `StartScreen`, and `Entrance` its seconds.
- The home has the focus as soon as it is drawn, under the start screen, as today: the first key press is never lost.
- `ReportDrawnWhen` reports when the reveal starts, when the home first shows.
- Old values reconciled: `START_OPENING_SECONDS` (0.85) and the light's constants go; `ENTRANCE_AFTER` and `Entrance.SECONDS` stay, measured from the reveal's start. Since 2026-12-19 the calm frames replace the two-frame wait for the home's first frame.
- Startup work is audited (`MainActivity`, `LauncherApplication`, `LauncherRoot`, `FullResolutionHost`) for anything that delays the first frame: nothing new is added before it, and what can wait does. The moving background behind the start is measured before anything is moved for it.

### 5. The website

- **Header:** Marea in tones (`marea-tonal.svg`, the tonal variant B Andrian approved on 2026-12-18), 48 with corner `large` (16), written into both pages by the site build. Its tile and eye mix `primary-container` with `secondary-container`; the body, trail and light take `on-primary-container`, `primary`, `primary-fixed` and the shape colours, so the mark changes colour with the page. The credits page uses the same header. It replaced the single-colour glyph on a `primary` tile.
- **Favicon:** `marea.svg`, full colour.
- **Sprite:** the `lanternfish` symbol becomes `launcher-mask.svg`'s path.
- **Install band** ("Put it on your TV"): the lure's light is replaced by Confluenza inside a large dark Cookie12 (the band's own shape, `data-shape="4"`), on the existing amber band. As it comes into view the ribbons cross, form Marea and settle at 2.2 s, their tails cut by the shape; no home reveal. Reduced motion, "Pause motion" or no intersection observer: the settled pose. Without scripts: the same pose from `swim.svg`, recoloured in the header mark's tones and written in by the site build, so the window looks the same, its tails cut by the shape (Andrian, 2026-12-18). The copy and the download button show at once. Beside the text on wide screens, under it on narrow ones. The dark shape's colour is a token; the eye is cut out of the canvas so the token shows through.
- **Unchanged:** the layout, the app demo, the copy, the mosaic, every real link.
- Files that change get new numbers (style, scripts, sprite), as the site requires; `test_style_tokens.py` and `test_style_colours.py` stay green.

### 6. The design files

- `lanternfish-launcher.figcraft`: the colour swatches (the lure → Marea's tones), the Logo and Start logo components, the Start screen and new states of the start (the name while the app loads, formed, reveal, almost open), before the code.
- `landing.figcraft`: the Logo component (tonal Marea), the Lanternfish glyph, the install band's Light frames at every width, before the site.

## Testing

- **Timeline (pure):** the motion begins at 0.05; continuous and increasing; 1.54 at 950 ms with slope 1/s on both sides; the name gone at 250 ms; the reveal from 950 ms, done at 1600.
- **Clock:** still until calm frames; a slow frame starts the count again; a busy app starts after 1 s; a late frame moves the clock by 50 ms at most; motion off; already loaded.
- **Picture:** the four corners are inside the hole on the last frame before the start screen leaves; the renderer allocates nothing per frame after the first (measured on the JVM); draws on a Robolectric native canvas.
- **Home:** the start screen stands still however long the apps take, then plays whole and leaves; focus is on the home before it shows; no start on the way back; motion off.
- **Name:** drawn bottom right at 1× and 2×, nowhere else, gone once faded; the starting window places it where the start screen does (`test_build_drawables.py`).
- **Drawables:** `test_build_drawables.py` checks the built resources against the SVGs.
- **On the emulator** (`ShieldLauncherTV`): a cold start from the starting window through the still, the formation and the reveal; the hot return has no start.
- **Measuring:** on a release-like build, Perfetto traces of the start: first visible frame, time to usable home, main and render thread, frame times and dropped frames against 0.5.0. On the Shield only with Andrian's OK in chat.
- **Website:** at 390, 584, 1320, 1440, 2560 × 1440 and 1440 × 2560, with motion paused, by keyboard and without JavaScript; the mosaic unchanged.

## Delivery

Local branch `codex/marea-confluenza` from 0.5.0's `main`, the design reference in 26e2e19. Commits in the repository's style, no attribution. No push, PR or release without Andrian's OK.
