# Marea and Confluenza

The approved design of the launcher's mark and start. The launcher draws the start in [`Confluenza.kt`](../../core/designsystem/src/main/kotlin/io/github/andrianleah/lanternfish/designsystem/components/Confluenza.kt) and the website its swim in [`site/confluenza-v1.js`](../../site/confluenza-v1.js), both from [`confluenza.js`](confluenza.js): change the three together. Open [the timing prototype](preview.html) in a browser. Manual mode lets you signal readiness during the crossing, the formation or the swim. The Home underneath is a static project screenshot.

Each drawing has an editable VectorCraft source and a matching SVG. The SVGs use explicit paths for the overlap.

- `marea` is the coloured launcher mark with a sample rounded mask. Build the Android adaptive layers from the original full-bleed curves, extending the tail past the mask. Keep the eye and head inside the safe area.
- `launcher` is the single-colour 24-unit glyph with a cut-out eye and solid belly. Use the same silhouette for themed icons.
- `first-frame` is the visible start on black, 1920 × 1080. Use it as the Android 11 starting-window reference where available.
- `swim` shows the settled pose at motion time 2.2 s, without the animated glow. Both tail ribbons continue off screen.

[Confluenza](confluenza.js) defines the curves, colours, sampled Cookie12 outline and motion. The timing in preview.html supersedes the earlier long film. The first draw starts at motion time 0.23 s. Form for 850 ms, loop only the swim as needed, then reveal over 650 ms once Home has a drawable frame. Returning to an already loaded Home bypasses the sequence.

Use this as a visual reference. The JS allocates sample points per frame and is unsuitable for a direct port to the 4K rendering path. Keep the drawing clock continuous through the reveal.
