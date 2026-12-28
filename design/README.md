# Design

- `lanternfish-launcher.figcraft`: the launcher's design system (FigCraft) and every screen and state of it, as the app draws them; the [design spec](../docs/superpowers/specs/2026-12-12-shield-launcher-design.md) names its frames.
- `landing.figcraft`: the website in [`site/`](../site) as a design system, at 1440, 2560 × 1440, 1440 × 2560 and 390 wide, with the page a crash report opens (`site/report`) at 1440 and 390. Its variables are the tokens at the top of `site/style-v7.css`: Material 3 Expressive's colour roles, corner scale and spacing grid at the web's size, and the text styles of its type roles; the Viewport collection holds what follows the window.
- Both have the pages Foundations, Components, Screens and States, and use Bricolage Grotesque and Rethink Sans: install the fonts in `core/designsystem/src/main/res/font`, or load them in FigCraft, before opening them. When the look changes, change the file before the code.
- `social-preview.pcraft`: the 1280 × 640 social card, in PhotoCraft: live type in the repository's fonts, the shapes as shape layers, and two pictures as smart objects, Marea settled at 2.2 s (drawn by `site/confluenza-v1.js`) in its window and the row of apps. The website serves its [WebP export](../docs/images/social-preview-v4.webp).
- `marea/`: the launcher's mark, Marea, and its start, Confluenza (see its [README](marea/README.md)): the colour mark, the tonal mark for the website, the single-tint mask, the start's first frame and settled pose, each a VectorCraft file with its SVG, the start's curves and motion (`confluenza.js`) and the approved timing (`preview.html`).
- `icons/`: the launcher's own interface icons (`ui_*.svg`) and its app icon (`launcher.svg`, a copy of `marea/launcher-mask.svg`): filled, monochrome, one shape on a 24 × 24 grid, content inside 2–22. The launcher tints them.
  `icons/launcher.svg` and the pack's `svg/lanternfish.svg` are copies of one drawing: change them together.
- `icons/source/`: `icons.vectorcraft` holds the drawings, one artboard per icon named like its SVG, and `build-icons.js` is the script that draws them (VectorCraft `script.run`).
- `tools/build_drawables.py`: turns `icons/*.svg` into the `ic_set_*` VectorDrawables of `:core:designsystem`.

The app icons, their package mapping and their tools live in the [Lanternfish Icon Pack](https://github.com/AndrianLeah/lanternfish-icon-pack), a separate repository built and installed as its own app. The launcher keeps only the interface icons here and `system_icons.json` (its table of system apps) in `:core:designsystem`; Settings › Icons picks which pack draws the app icons. The pack's [ICON-GUIDELINES.md](https://github.com/AndrianLeah/lanternfish-icon-pack/blob/main/ICON-GUIDELINES.md) holds the construction rules every icon, these included, follows. To see these icons beside the pack's on the preview tiles, run `python -I tools/preview.py <this repository>/design/icons` from the pack's root and open `preview.html`.

## Regenerating the interface drawables

After changing an SVG in `icons/` or `marea/`, from the repository root:

```
python -I design/tools/build_drawables.py
python -I -m unittest discover -s design/tools
```

The script writes `core/designsystem/src/main/res/drawable/ic_set_<name>.xml`, and into `app/src/main/res/drawable` the app icon and what Android shows before the launcher draws: `ic_launcher_foreground` (Marea in colour, its beams built from the full-bleed curves of `marea/confluenza.js` so their tails reach past any mask, its colours from `marea/marea.svg`), `ic_launcher_monochrome` (`launcher.svg`, for themed icons), `banner` (Marea on black) and `start_window` (the window Android 11 shows while the process starts: black with `start_name`, which it writes into `core/designsystem` from `marea/start-name.svg`, for the start screen to draw too), and into `core/designsystem` also `marea`, the colour mark on its night, for a report's page; commit the generated files. The test also checks that the checked-in drawables match their sources.
