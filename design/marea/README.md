# Marea and Confluenza

The approved design of the launcher's mark and start. The launcher draws the start in [`Confluenza.kt`](../../core/designsystem/src/main/kotlin/io/github/andrianleah/lanternfish/designsystem/components/Confluenza.kt) and the website its swim in [`site/confluenza-v1.js`](../../site/confluenza-v1.js), both from [`confluenza.js`](confluenza.js): change the three together. Open [the timing prototype](preview.html) in a browser. Manual mode holds the name until you signal that Home is ready. The Home underneath is a static project screenshot.

Each drawing has an editable VectorCraft source and a matching SVG, except the name. The SVGs use explicit paths for the overlap.

- `marea` is the coloured launcher mark with a sample rounded mask. Build the Android adaptive layers from the original full-bleed curves, extending the tail past the mask. Keep the eye and head inside the safe area.
- [`marea-tonal`](marea-tonal.vectorcraft) is the tonal mark for the website. The [SVG](marea-tonal.svg) keeps the body, trail and light separate. The site build embeds it in both headers so the gradient stops follow the page colour. Preserve the layer and gradient IDs when exporting.
- `launcher-mask` is the 24-unit mask for single-tint Android icons. Keep its cut-out eye and solid belly in sync with `design/icons/launcher.svg`.
- [`start-name.svg`](start-name.svg) is the start's still: the launcher's name on black, 1920 × 1080, its words outlined. Edit it on the States page of `design/lanternfish-launcher.figcraft` ("Start · the name while the app loads") and export that frame as SVG with its text outlined. The build makes the name's drawable and Android 11's starting window from it, and `StartScreenTokens.NAME_*` must match its box: the drawable test checks both.
- `swim` shows the settled pose at motion time 2.2 s, without the animated glow. Both tail ribbons continue off screen. Without scripts the website shows it in the install window, recoloured with `marea-tonal`'s gradients by the site build: keep its Amber, Coral, Light and Eye paths and its gradients' three colour stops at 0, 1/3 and 2/3.

[Confluenza](confluenza.js) defines the curves, colours, sampled Cookie12 outline and motion. The timing in preview.html supersedes the earlier long film. The name stands still until Home has been drawn and the app is quiet; then it fades over 250 ms as the beams come in from motion time 0.05 s, they form for 950 ms, and the reveal opens Home over 650 ms. Returning to an already loaded Home bypasses the sequence.

Use this as a visual reference. The JS allocates sample points per frame and is unsuitable for a direct port to the 4K rendering path. Keep the drawing clock continuous through the reveal.
