"""Turn design/icons/*.svg (the launcher's interface icons and app icon) into Android
VectorDrawables in :core:designsystem, and launcher.svg into the app's icon layers and TV banner
in :app.

Run from the repository root: python -I design/tools/build_drawables.py
"""
import sys
import xml.etree.ElementTree as ET
from pathlib import Path
from xml.sax.saxutils import quoteattr

SVG_NS = "http://www.w3.org/2000/svg"
ROOT = Path(__file__).resolve().parents[2]
PREFIX = "ic_set_"

VECTOR_OPEN = (
    '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
    '    android:width="24dp"\n'
    '    android:height="24dp"\n'
    '    android:viewportWidth="24"\n'
    '    android:viewportHeight="24">'
)


def svg_to_vector(svg_text: str) -> str:
    root = ET.fromstring(svg_text)
    view_box = root.get("viewBox", "").split()
    if view_box != ["0", "0", "24", "24"]:
        raise ValueError(f"viewBox must be 0 0 24 24, got {root.get('viewBox')!r}")
    paths = list(root.iter(f"{{{SVG_NS}}}path"))
    if not paths:
        raise ValueError("SVG has no path")
    root_evenodd = root.get("fill-rule") == "evenodd"
    lines = [VECTOR_OPEN]
    for path in paths:
        evenodd = root_evenodd or path.get("fill-rule") == "evenodd"
        fill_type = ' android:fillType="evenOdd"' if evenodd else ""
        lines.append(
            f'    <path android:fillColor="#FFFFFFFF"{fill_type} '
            f"android:pathData={quoteattr(path.get('d', ''))}/>"
        )
    lines.append("</vector>\n")
    return "\n".join(lines)


# The app icon: the launcher glyph in white on black, its lure's light in amber. The light is the
# circle at the end of the lure in launcher.svg (build-icons.js draws it at 19.4, 9.0, radius 2.6).
FISH = "#FFEDEDF0"
LIGHT = "#FFFFD27A"
LURE = (19.4, 9.0, 2.6)
# The start screen's logo, in dp: the size Android 12's own splash screen gives ic_launcher_foreground (288 dp for the
# 108 dp layer, so 102.4 for the 24-unit glyph), so that nothing jumps from one to the other.
START = 102.4


def _circle(cx, cy, r):
    return f"M{cx - r:g} {cy:g} A{r:g} {r:g} 0 1 0 {cx + r:g} {cy:g} A{r:g} {r:g} 0 1 0 {cx - r:g} {cy:g} Z"


def _glyph(svg_text):
    vector = svg_to_vector(svg_text)
    return vector[vector.index("android:pathData=") + len("android:pathData="):].split("/>")[0]


def _vector(width, height, body):
    return (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
        f'    android:width="{width}dp"\n    android:height="{height}dp"\n'
        f'    android:viewportWidth="{width}"\n    android:viewportHeight="{height}">\n'
        f"{body}</vector>\n"
    )


def _group(scale, x, y, paths):
    lines = [f'    <group android:scaleX="{scale}" android:scaleY="{scale}" android:translateX="{x}" android:translateY="{y}">']
    lines += [f'        <path android:fillColor="{color}" android:pathData={data}/>' for color, data in paths]
    return "\n".join(lines) + "\n    </group>\n"


def app_icon(svg_text):
    """The adaptive icon's foreground and monochrome layers (108 dp, the glyph 32 dp across: 44 % of the
    72 dp visible tile, as in the design), the start screen's logo and the 320 x 180 TV banner, from launcher.svg."""
    glyph = _glyph(svg_text)
    if f"{LURE[0]:g} {LURE[1] + LURE[2]:g}" not in glyph:
        raise ValueError("launcher.svg has no lure light at LURE: update LURE to match the drawing")
    light = quoteattr(_circle(*LURE))
    colored = [(FISH, glyph), (LIGHT, light)]
    return {
        "ic_launcher_foreground": _vector(108, 108, _group(1.6, 34.8, 34.8, colored)),
        "ic_launcher_monochrome": _vector(108, 108, _group(1.6, 34.8, 34.8, [("#FFFFFFFF", glyph)])),
        "ic_start": _vector(START, START, _group(f"{START / 24:g}", 0, 0, colored)),
        "banner": _vector(320, 180, '    <path android:fillColor="#FF000000" android:pathData="M0 0 H320 V180 H0 Z"/>\n'
                          + _group(4.6667, 104, 34, colored)),
    }


def main_app(svg, res_dir, start_res_dir):
    drawable_dir = Path(res_dir) / "drawable"
    start_dir = Path(start_res_dir) / "drawable"
    for d in (drawable_dir, start_dir):
        d.mkdir(parents=True, exist_ok=True)
    try:
        layers = app_icon(Path(svg).read_text(encoding="utf-8"))
    except ValueError as e:
        raise SystemExit(f"{svg}: {e}")
    for name, xml in layers.items():
        # The start screen's logo is drawn by the window's theme and by Compose, both in the design system.
        out = start_dir if name == "ic_start" else drawable_dir
        (out / f"{name}.xml").write_text(xml, encoding="utf-8", newline="\n")


def main(svg_dir, res_dir):
    svg_dir, res_dir = Path(svg_dir), Path(res_dir)
    drawable_dir = res_dir / "drawable"
    drawable_dir.mkdir(parents=True, exist_ok=True)
    for svg in sorted(svg_dir.glob("*.svg")):
        try:
            vector = svg_to_vector(svg.read_text(encoding="utf-8"))
        except ValueError as e:
            raise SystemExit(f"{svg}: {e}")
        (drawable_dir / f"{PREFIX}{svg.stem}.xml").write_text(vector, encoding="utf-8", newline="\n")


if __name__ == "__main__":
    if len(sys.argv) != 1:
        raise SystemExit("usage: python -I design/tools/build_drawables.py (from the repository root)")
    main(ROOT / "design/icons", ROOT / "core/designsystem/src/main/res")
    main_app(ROOT / "design/icons/launcher.svg", ROOT / "app/src/main/res", ROOT / "core/designsystem/src/main/res")
