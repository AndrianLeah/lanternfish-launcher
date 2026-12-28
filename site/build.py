"""Assemble the static site with its photos, and the fonts and the launcher's own backgrounds from this repository."""

import argparse
import re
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


def swim_in_tones() -> str:
    """Marea settled in its swim (design/marea/swim.svg), framed as confluenza-v1.js frames it in the install window and
    recoloured in the header mark's tones: the swim's beams have the colour mark's three stops at 0, 1/3 and 2/3 of their
    gradients, so each takes the tonal gradient's stops over that first two thirds, and the stylesheet colours them as it
    colours the header's. The eye is cut out, as on the canvas."""
    script = (SITE / "confluenza-v1.js").read_text(encoding="utf-8")
    frame = re.search(r"ctx\.scale\(width / (\d+), height / \1\);\s*ctx\.translate\((-?\d+), (-?\d+)\);", script)
    if not frame:
        raise SystemExit("site/confluenza-v1.js: the install window's frame was not found")
    size, x, y = (int(v) for v in frame.groups())
    box = f'x="{-x}" y="{-y}" width="{size}" height="{size}"'
    stops = dict(re.findall(r'<linearGradient id="(marea-\w+)"[^>]*>(.*?)</linearGradient>',
                            (ROOT / "design/marea/marea-tonal.svg").read_text(encoding="utf-8")))
    drawing = (ROOT / "design/marea/swim.svg").read_text(encoding="utf-8")
    ends = {name: [float(v) for v in values] for name, *values in re.findall(
        r'<linearGradient id="(\w+)" gradientUnits="userSpaceOnUse" x1="([^"]+)" y1="([^"]+)" x2="([^"]+)" y2="([^"]+)"', drawing)}
    shapes = {name: (fill, d) for name, fill, d in re.findall(r'<path id="(\w+)" fill="([^"]+)" d="([^"]+)"', drawing)}
    tones = {"Amber": ("marea-body", 2 / 3), "Coral": ("marea-trail", 2 / 3), "Light": ("marea-light", 1)}
    if set(shapes) != {*tones, "Eye"}:
        raise SystemExit(f"design/marea/swim.svg: expected Amber, Coral, Light and Eye, found {sorted(shapes)}")
    gradients, paths = [], []
    for name, (tone, reach) in tones.items():
        x1, y1, x2, y2 = ends[shapes[name][0][5:-1]]
        end = f'x2="{x1 + (x2 - x1) * reach:.2f}" y2="{y1 + (y2 - y1) * reach:.2f}"'
        gradients.append(f'<linearGradient id="swim-{name.lower()}" gradientUnits="userSpaceOnUse" '
                         f'x1="{x1:.2f}" y1="{y1:.2f}" {end}>{stops[tone]}</linearGradient>')
        paths.append(f'<path fill="url(#swim-{name.lower()})" d="{shapes[name][1]}"/>')
    eye = f'<mask id="swim-eye" maskUnits="userSpaceOnUse" {box}><rect {box} fill="#fff"/><path d="{shapes["Eye"][1]}"/></mask>'
    return (f'<svg class="install__still" viewBox="{-x} {-y} {size} {size}" aria-hidden="true">'
            f'<defs>{"".join(gradients)}{eye}</defs><g mask="url(#swim-eye)">{"".join(paths)}</g></svg>')


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--out", type=Path, default=ROOT / "build/site")
    output = parser.parse_args().out.resolve()

    # Inline the drawings so the gradient stops inherit the page's changing colour in every browser.
    output.mkdir(parents=True, exist_ok=True)
    mark = (ROOT / "design/marea/marea-tonal.svg").read_text(encoding="utf-8").strip()
    mark = mark.replace("<svg ", '<svg class="brand__mark" aria-hidden="true" ', 1)
    pages = {
        "index.html": ("", {'<svg class="install__still"></svg>': swim_in_tones()}),
        "credits.html": ("", {}),
        "404.html": ("/lanternfish-launcher/", {}),
        "report/index.html": ("../", {}),
    }
    for name, (home, drawings) in pages.items():
        page = (SITE / name).read_text(encoding="utf-8")
        for stand_in, drawing in {f'<img class="brand__mark" src="{home}assets/marea-v1.svg" alt="">': mark, **drawings}.items():
            if page.count(stand_in) != 1:
                raise SystemExit(f"site/{name}: {stand_in} was not found once")
            page = page.replace(stand_in, drawing)
        (output / name).parent.mkdir(exist_ok=True)
        (output / name).write_text(page, encoding="utf-8")

    for name in ("style-v7.css", "app-v4.js", "screens-v3.js", "confluenza-v1.js"):
        copy(SITE / name, output / name)
    for file in sorted(f for f in (SITE / "report").rglob("*") if f.suffix in (".css", ".js", ".txt")):
        copy(file, output / file.relative_to(SITE))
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
