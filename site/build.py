"""Assemble the static site using the screenshots and fonts from this repository."""

import argparse
from pathlib import Path
from shutil import copyfile


SITE = Path(__file__).resolve().parent
ROOT = SITE.parent
DESIGN_SYSTEM = ROOT / "core/designsystem/src/main"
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

    for name in ("index.html", "credits.html", "style-v2.css", "app-v2.js"):
        copy(SITE / name, output / name)
    for asset in sorted((SITE / "assets").glob("*.svg")):
        copy(asset, output / "assets" / asset.name)
    for image in sorted((ROOT / "docs/images").glob("*.webp")):
        copy(image, output / "images/v2" / image.name)
    for source, destination in FONTS.items():
        copy(DESIGN_SYSTEM / "res/font" / source, output / "fonts" / destination)
    copy(DESIGN_SYSTEM / "assets/licenses/OFL.txt", output / "fonts/OFL.txt")


if __name__ == "__main__":
    main()
