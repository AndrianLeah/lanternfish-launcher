# Design

- `lanternfish-launcher.figcraft`: the design system and every screen of the launcher (FigCraft).
- `landing.figcraft`: the website's first design, of version 0.1.0 (FigCraft). Today's is in [`site/`](../site).
- `social-preview.svg`: the 1280 × 640 social card, with live text in the repository's fonts. The website serves its [WebP export](../docs/images/social-preview-v3.webp).
- `icons/`: the launcher's own interface icons (`ui_*.svg`) and its app icon (`launcher.svg`): filled, monochrome, one shape on a 24 × 24 grid, content inside 2–22. The launcher tints them.
  `icons/launcher.svg` and the pack's `svg/lanternfish.svg` are copies of one drawing: change them together.
- `icons/source/`: `icons.vectorcraft` holds the drawings, one artboard per icon named like its SVG, and `build-icons.js` is the script that draws them (VectorCraft `script.run`).
- `tools/build_drawables.py`: turns `icons/*.svg` into the `ic_set_*` VectorDrawables of `:core:designsystem`.

The app icons, their package mapping and their tools live in the [Lanternfish Icon Pack](https://github.com/AndrianLeah/lanternfish-icon-pack), a separate repository built and installed as its own app. The launcher keeps only the interface icons here and `system_icons.json` (its table of system apps) in `:core:designsystem`; Settings › Icons picks which pack draws the app icons. The pack's [ICON-GUIDELINES.md](https://github.com/AndrianLeah/lanternfish-icon-pack/blob/main/ICON-GUIDELINES.md) holds the construction rules every icon, these included, follows. To see these icons beside the pack's on the preview tiles, run `python -I tools/preview.py <this repository>/design/icons` from the pack's root and open `preview.html`.

## Regenerating the interface drawables

After changing an SVG in `icons/`, from the repository root:

```
python -I design/tools/build_drawables.py
python -I -m unittest discover -s design/tools
```

The script writes `core/designsystem/src/main/res/drawable/ic_set_<name>.xml`, and from `launcher.svg` the app's icon layers and TV banner in `app/src/main/res/drawable` (`ic_launcher_foreground`, `ic_launcher_monochrome`, `banner`: the fish white on black, the lure's light amber) and the start screen's logo (`ic_start`, in `:core:designsystem`); commit the generated files. The test also checks that the checked-in drawables match the SVGs.
