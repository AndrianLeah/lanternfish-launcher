"""Assemble the static site with its photos, and the fonts and the launcher's own backgrounds from this repository."""

import argparse
from pathlib import Path
from shutil import copyfile


SITE = Path(__file__).resolve().parent
ROOT = SITE.parent
DESIGN_SYSTEM = ROOT / "core/designsystem/src/main"
SHADERS = ROOT / "feature/background/src/main/assets/shaders"
FONTS = {
    "bricolage_grotesque.ttf": "bricolage-grotesque-v1.ttf",
    "rethink_sans_medium.ttf": "rethink-sans-medium-v1.ttf",
    "rethink_sans_semibold.ttf": "rethink-sans-semibold-v1.ttf",
}


def copy(source: Path, destination: Path) -> None:
    destination.parent.mkdir(parents=True, exist_ok=True)
    copyfile(source, destination)


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--out", type=Path, default=ROOT / "build/site")
    output = parser.parse_args().out.resolve()

    # Inline the drawing so the gradient stops inherit the page's changing colour in every browser.
    output.mkdir(parents=True, exist_ok=True)
    mark = (ROOT / "design/marea/marea-tonal.svg").read_text(encoding="utf-8").strip()
    mark = mark.replace("<svg ", '<svg class="brand__mark" aria-hidden="true" ', 1)
    fallback = '<img class="brand__mark" src="assets/marea-v1.svg" alt="">'
    for name in ("index.html", "credits.html"):
        page = (SITE / name).read_text(encoding="utf-8")
        if page.count(fallback) != 1:
            raise SystemExit(f"site/{name}: the header's mark to replace was not found once")
        (output / name).write_text(page.replace(fallback, mark), encoding="utf-8")

    for name in ("style-v7.css", "app-v4.js", "screens-v3.js", "confluenza-v1.js"):
        copy(SITE / name, output / name)
    for asset in sorted((SITE / "assets").glob("*.svg")):
        copy(asset, output / "assets" / asset.name)
    for photo in sorted((SITE / "photos").glob("*.avif")):
        copy(photo, output / "photos" / photo.name)
    for card in sorted((ROOT / "docs/images").glob("social-preview-*.webp")):
        copy(card, output / "images/v2" / card.name)
    for shader in sorted(SHADERS.iterdir()):
        copy(shader, output / "shaders" / shader.name)
    for source, destination in FONTS.items():
        copy(DESIGN_SYSTEM / "res/font" / source, output / "fonts" / destination)
    copy(DESIGN_SYSTEM / "assets/licenses/OFL.txt", output / "fonts/OFL.txt")


if __name__ == "__main__":
    main()
