# Marea and Confluenza

Lanternfish Launcher gets a new mark and a new start. Andrian chose them on 2026-12-18 from a round of explorations: **Marea A**, two light beams, amber and coral, that cross into one lanternfish, replaces the anglerfish and its lure; **Confluenza C**, the full-screen start in which the two beams cross, fold into Marea and open the home, replaces the lure's light. He approved the adaptive timing in `design/marea/preview.html`, the landing preview with the new header and install band, and rejected a two-beam version of the landing's icon mosaic.

## Intent

The launcher's first frame should already be the brand: a moving picture on the TV from the moment the home is asked for, never a black screen and never a wait that is only there to be looked at. The start lasts as long as the home takes to load, never less than the beams take to meet, and opens the home the moment both are done.

## Goals

- One mark everywhere the launcher shows itself: the app icon and its themed glyph, the TV banner, the window the system shows while the process starts, the start screen, the website's header, favicon, sprite and install band.
- The start begins with beams already on screen, on the system's own window where Android shows it and in the launcher's first frame.
- From the launcher's first frame to a usable home: max(850 ms, the home's first drawn frame) + 650 ms. Never longer, never cut short.
- As smooth on the Shield at 4K as the home itself: every frame inside 16.67 ms at 60 Hz.

## Non-goals

- The icon pack (`lanternfish.svg` there is a copy of `launcher.svg`): its own chat follows up, noted in its project file.
- The home's icon mosaic on the website (`#icons`): it keeps its single wandering light, pointer, colours, shape morphs and reduced-motion behaviour. No beams there.
- A start on the way back to a home that is already loaded: there is none, as today.
- README pictures and the social card: they show no mark.

## Anti-goals

- A start that waits for its own sake: no splash-screen hold, no fixed duration past what the home needs.
- A start that restarts, jumps or cuts short when the home is ready early.
- Per-frame allocations, video, a WebView or full-screen offscreen layers on the 4K path.

## Sources of truth

`design/marea/` (Git LFS for the `.vectorcraft` files):

| File | What it is | Used for |
|---|---|---|
| `marea.vectorcraft` / `.svg` | The full-colour mark on a sample rounded mask, 100 units | The adaptive icon's colours and the website's favicon |
| `marea-tonal.vectorcraft` / `.svg` | The mark in the tones of one colour, 100 units, its layers and gradients named | The website's headers, inlined by `site/build.py` so the page colour reaches it |
| `launcher-mask.vectorcraft` / `.svg` | The single-colour 24-unit glyph, eye cut out, belly solid | `design/icons/launcher.svg`, themed icon, UI glyph, website sprite |
| `first-frame.vectorcraft` / `.svg` | The start's first frame on black, 1920 × 1080 (motion time 0.23 s) | The window Android 11 shows while the process starts |
| `swim.vectorcraft` / `.svg` | The settled pose, motion time 2.2 s | The design files, and recoloured, the website's install band without scripts |
| `confluenza.js` | Curves, colours, the Cookie12 outline and the motion | The start screen and the install band, as a reference: its allocations are not ported |
| `preview.html` | The approved timing | The timeline below |

`design/icons/launcher.svg` becomes a copy of `design/marea/launcher-mask.svg`; `icons.vectorcraft` and `build-icons.js` draw the same glyph. `build_drawables.py` builds every Android drawable from these files, and its test checks the checked-in ones match.

## Design

### 1. The mark on Android

- **Adaptive icon:** background `#190E1C` (Marea's night). Foreground: the amber and coral beams with the light where they overlap and the dark eye, built from the full-bleed curves of `confluenza.js` (`large`), not from the clipped outline of `marea.svg`, so the tails run past every mask to the layer's edge. The 100-unit drawing fills the 72 dp visible tile (0.72 dp per unit, origin at 16 dp across and 20 dp down, 2 dp left and down of `marea.svg`'s sample mask, so the snout stays inside the safe circle); the head and eye sit inside the 66 dp safe circle. The overlap is the coral beam clipped by the amber one, a `clip-path` in the vector: no boolean geometry to keep in sync. Gradients as in `marea.svg`.
- **Monochrome (themed) layer and UI glyph:** `launcher.svg`, white, at the old glyph's size and place.
- **Banner** (320 × 180): black, Marea in colour, its tails running off the left edge.
- **Starting window, Android 11:** `windowBackground` = black with `first-frame.svg` as a vector stretched to the window (the 1920 × 1080 drawing is 16:9, as a TV is). **Android 12 and later:** the splash's background black and its icon the adaptive foreground. Android may show neither (a TV build may show only a colour, Android 14 may skip it): nothing depends on them, there is no hold.
- `ic_start` goes: nothing draws the old logo.

### 2. The start's timeline

One clock, in milliseconds from the start screen's first frame (`t`), drives the picture, the reveal and the home's entrance. Data readiness (the view model's `ready`) and visual progress are separate inputs.

- **Motion time** (the picture's own clock, in seconds): `motion(t) = 0.23 + 1.31 q + 0.46 q²(1 − q) + max(0, t − 850) / 1000`, `q = min(1, t / 850)`. The first frame is already at 0.23 s, so there is no blank lead-in; at 850 ms it reaches 1.54 s, when the beams have folded into one fish with both tails still off screen, at the speed of real time, and from there it runs on: the fish swims while it waits.
- **Home drawn** (`h`): the frame after the home's first, heaviest frame, as today (two frames after `ready`).
- **Reveal start:** `s = max(850, h)`. **Opening:** `o = clamp((t − s) / 650) × 0.85`, in the picture's units. The start screen leaves at `t = s + 650`, when the hole covers the whole screen.
- **Entrance:** the home's items rise as today, from 0.24 s after `s` (`ENTRANCE_AFTER`), and are at rest 1.64 s after `s` (`STARTED`). The clock stops then.
- **Already loaded:** a home whose cards are ready when it is composed (back from another screen, a recreated activity) shows at once, as today.
- **Motion off** (the system's animator scale 0, read as `MotionDurationScale`): the settled pose (2.2 s), still; the start screen leaves as soon as the home is drawn; no ring, no entrance.
- **Paused and resumed:** the clock is the frame time, so time away counts: a start that should be over is over on return. A home that never gets ready keeps the fish swimming.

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
- Old values reconciled: `START_OPENING_SECONDS` (0.85) and the light's constants go; `ENTRANCE_AFTER` and `Entrance.SECONDS` stay, measured from the reveal's start; the two-frame wait for the home's first frame stays as `h`.
- Startup work is audited (`MainActivity`, `LauncherApplication`, `LauncherRoot`, `FullResolutionHost`) for anything that delays the first frame: nothing new is added before it, and what can wait does. The moving background behind the start is measured before anything is moved for it.

### 5. The website

- **Header:** Marea in tones (`marea-tonal.svg`, the tonal variant B Andrian approved on 2026-12-18), 48 with corner `large` (16), written into both pages by the site build. Its tile and eye mix `primary-container` with `secondary-container`; the body, trail and light take `on-primary-container`, `primary`, `primary-fixed` and the shape colours, so the mark changes colour with the page. The credits page uses the same header. It replaced the single-colour glyph on a `primary` tile.
- **Favicon:** `marea.svg`, full colour.
- **Sprite:** the `lanternfish` symbol becomes `launcher-mask.svg`'s path.
- **Install band** ("Put it on your TV"): the lure's light is replaced by Confluenza inside a large dark Cookie12 (the band's own shape, `data-shape="4"`), on the existing amber band. As it comes into view the ribbons cross, form Marea and settle at 2.2 s, their tails cut by the shape; no home reveal. Reduced motion, "Pause motion" or no intersection observer: the settled pose. Without scripts: the same pose from `swim.svg`, recoloured in the header mark's tones and written in by the site build, so the window looks the same, its tails cut by the shape (Andrian, 2026-12-18). The copy and the download button show at once. Beside the text on wide screens, under it on narrow ones. The dark shape's colour is a token; the eye is cut out of the canvas so the token shows through.
- **Unchanged:** the layout, the app demo, the copy, the mosaic, every real link.
- Files that change get new numbers (style, scripts, sprite), as the site requires; `test_style_tokens.py` and `test_style_colours.py` stay green.

### 6. The design files

- `lanternfish-launcher.figcraft`: the colour swatches (the lure → Marea's tones), the Logo and Start logo components, the Start screen and new states of the start (first frame, formed, settled, reveal), before the code.
- `landing.figcraft`: the Logo component (tonal Marea), the Lanternfish glyph, the install band's Light frames at every width, before the site.

## Testing

- **Timeline (pure):** first frame at 0.23; continuous and increasing; 1.54 at 850 ms with slope 1/s on both sides; ready at 100 ms, 850 ms, 3 s and never (the reveal at 850, 850, 3000, never); never restarts or jumps when ready arrives; done at `s + 650`; motion off; already loaded.
- **Picture:** the four corners are inside the hole on the last frame before the start screen leaves; the renderer allocates nothing per frame after the first (measured on the JVM); draws on a Robolectric native canvas.
- **Home:** the start screen shows until the home is drawn, stays through the formation when the home is ready early, leaves 650 ms after the reveal starts; focus is on the home before it shows; no start on the way back; motion off.
- **Drawables:** `test_build_drawables.py` checks the built resources against the SVGs.
- **On the emulator** (`ShieldLauncherTV`): frames at 0.23, 1.54, 2.2 s and mid-reveal against `preview.html` at the same times; cold, fast and late starts.
- **Measuring:** on a release-like build, Perfetto traces of the start: first visible frame, time to usable home, main and render thread, frame times and dropped frames against 0.5.0. On the Shield only with Andrian's OK in chat.
- **Website:** at 390, 584, 1320, 1440, 2560 × 1440 and 1440 × 2560, with motion paused, by keyboard and without JavaScript; the mosaic unchanged.

## Delivery

Local branch `codex/marea-confluenza` from 0.5.0's `main`, the design reference in 26e2e19. Commits in the repository's style, no attribution. No push, PR or release without Andrian's OK.
