"""Turn design/icons/*.svg (the launcher's interface icons and app icon) into Android
VectorDrawables in :core:designsystem, and design/marea into the app's icon layers, TV banner and
starting window in :app, and the start's name and the mark in :core:designsystem.

Run from the repository root: python -I design/tools/build_drawables.py
"""
import math
import re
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


# The app icon is Marea: two beams, amber and coral, that cross into one lanternfish, its light where they overlap and
# a dark eye, on Marea's night. The beams come from the full-bleed curves of the start's motion (design/marea), not
# from the outline clipped to marea.svg's sample mask, so their tails run past any mask to the layer's edge. Their
# colours are marea.svg's. The themed icon and the interface's glyph are launcher.svg, the mark in one colour.
NIGHT = "#FF190E1C"
EYE = (74, 32, 5.75)
SVG_NS_ATTR = 'xmlns:aapt="http://schemas.android.com/aapt"'

# The 100-unit drawing fills the adaptive icon's 72 dp visible tile, inside its 108 dp layer, 2 dp further left and
# down than marea.svg's sample mask has it: so the snout stays inside the 66 dp circle every mask keeps. The glyph,
# 24 units, keeps the old logo's 38.4 dp at the layer's centre.
TILE = (0.72, 16, 20)
GLYPH = (1.6, 34.8)
# The banner: the mark on black, a little right of centre, its tails running off the left.
BANNER = (1.35, 162, 22)


def _num(v):
    return f"{float(v):g}"


def marea_curves(js_text):
    """The four full-bleed curves of the mark (confluenza.js's `large`): the amber's top and bottom edges, then the
    coral's. Each is a start point and its segments, [cx, cy, x, y] quadratic or [c1x, c1y, c2x, c2y, x, y] cubic."""
    block = re.search(r"const large=\[(.*?)\]\.map", js_text, re.S)
    if not block:
        raise ValueError("confluenza.js has no `large` curves")
    curves = []
    for args in re.findall(r"chain\(([^)]*)\)", block.group(1)):
        start, _, rest = args.partition("[")
        x, y = (float(v) for v in start.strip(" ,").split(","))
        segments = [[float(v) for v in seg.split(",")] for seg in re.findall(r"\[([^\]]*)\]", "[" + rest)]
        if any(len(seg) not in (4, 6) for seg in segments):
            raise ValueError(f"a segment of chain({args}) is neither quadratic nor cubic")
        curves.append(((x, y), segments))
    if len(curves) != 4:
        raise ValueError(f"confluenza.js has {len(curves)} large curves, not 4")
    return curves


def _segments(start, segments):
    out, (x, y) = [], start
    for seg in segments:
        out.append(("Q" if len(seg) == 4 else "C") + " ".join(_num(v) for v in seg))
        x, y = seg[-2], seg[-1]
    return out, (x, y)


def _reversed(start, segments):
    """The same curve from its end back to its start."""
    points, (x, y) = [], start
    for seg in segments:
        points.append(((x, y), seg))
        x, y = seg[-2], seg[-1]
    out = []
    for (px, py), seg in reversed(points):
        if len(seg) == 4:
            out.append(f"Q{_num(seg[0])} {_num(seg[1])} {_num(px)} {_num(py)}")
        else:
            out.append(f"C{_num(seg[2])} {_num(seg[3])} {_num(seg[0])} {_num(seg[1])} {_num(px)} {_num(py)}")
    return out, (x, y)


def ribbon_path(top, bottom):
    """The area between two curves that start at the same side: along [top], across to [bottom]'s end, back along it."""
    forward, _ = _segments(*top)
    backward, end = _reversed(*bottom)
    return " ".join([f"M{_num(top[0][0])} {_num(top[0][1])}"] + forward + [f"L{_num(end[0])} {_num(end[1])}"] + backward + ["Z"])


def _gradients(marea_svg):
    """marea.svg's linear gradients by id: (x1, y1, x2, y2, [(offset, #AARRGGBB)])."""
    root = ET.fromstring(marea_svg)
    out = {}
    for g in root.iter(f"{{{SVG_NS}}}linearGradient"):
        stops = [(float(s.get("offset")), "#FF" + s.get("stop-color").lstrip("#").upper()) for s in g.iter(f"{{{SVG_NS}}}stop")]
        out[g.get("id")] = tuple(float(g.get(k)) for k in ("x1", "y1", "x2", "y2")) + (stops,)
    return out


def _fills(marea_svg):
    """Which gradient fills each of marea.svg's named paths (Amber, Coral, Light)."""
    root = ET.fromstring(marea_svg)
    return {p.get("id"): p.get("fill")[5:-1] for p in root.iter(f"{{{SVG_NS}}}path") if p.get("fill", "").startswith("url(")}


def _gradient_path(data, gradient, indent):
    x1, y1, x2, y2, stops = gradient
    pad = " " * indent
    items = "\n".join(f'{pad}            <item android:offset="{_num(o)}" android:color="{c}"/>' for o, c in stops)
    return (
        f"{pad}<path android:pathData={quoteattr(data)}>\n"
        f'{pad}    <aapt:attr name="android:fillColor">\n'
        f'{pad}        <gradient android:type="linear" android:startX="{_num(x1)}" android:startY="{_num(y1)}"'
        f' android:endX="{_num(x2)}" android:endY="{_num(y2)}">\n'
        f"{items}\n"
        f"{pad}        </gradient>\n"
        f"{pad}    </aapt:attr>\n"
        f"{pad}</path>\n"
    )


def _mark(marea_svg, js_text, scale, x, y):
    """The colour mark in a group drawn at [scale], its 100-unit origin at ([x], [y])."""
    amber_top, amber_bottom, coral_top, coral_bottom = marea_curves(js_text)
    amber, coral = ribbon_path(amber_top, amber_bottom), ribbon_path(coral_top, coral_bottom)
    gradients, fills = _gradients(marea_svg), _fills(marea_svg)
    eye = quoteattr(_circle(*EYE))
    return (
        f'    <group android:scaleX="{_num(scale)}" android:scaleY="{_num(scale)}" android:translateX="{_num(x)}" android:translateY="{_num(y)}">\n'
        + _gradient_path(amber, gradients[fills["Amber"]], 8)
        + _gradient_path(coral, gradients[fills["Coral"]], 8)
        # Where the beams overlap, the belly's light: the coral beam again, only inside the amber one.
        + "        <group>\n"
        + f"            <clip-path android:pathData={quoteattr(amber)}/>\n"
        + _gradient_path(coral, gradients[fills["Light"]], 12)
        + "        </group>\n"
        + f'        <path android:fillColor="{NIGHT}" android:pathData={eye}/>\n'
        + "    </group>\n"
    )


def _circle(cx, cy, r):
    return f"M{cx - r:g} {cy:g} A{r:g} {r:g} 0 1 0 {cx + r:g} {cy:g} A{r:g} {r:g} 0 1 0 {cx - r:g} {cy:g} Z"


def _glyph(svg_text):
    vector = svg_to_vector(svg_text)
    return vector[vector.index("android:pathData=") + len("android:pathData="):].split("/>")[0]


def _vector(width, height, body, viewport=None, gradients=False):
    vw, vh = viewport or (width, height)
    aapt = f"\n    {SVG_NS_ATTR}" if gradients else ""
    return (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        f'<vector xmlns:android="http://schemas.android.com/apk/res/android"{aapt}\n'
        f'    android:width="{_num(width)}dp"\n    android:height="{_num(height)}dp"\n'
        f'    android:viewportWidth="{_num(vw)}"\n    android:viewportHeight="{_num(vh)}">\n'
        f"{body}</vector>\n"
    )


def _group(scale, x, y, paths):
    lines = [f'    <group android:scaleX="{scale}" android:scaleY="{scale}" android:translateX="{x}" android:translateY="{y}">']
    lines += [f'        <path android:fillColor="{color}" android:pathData={data}/>' for color, data in paths]
    return "\n".join(lines) + "\n    </group>\n"


def app_icon(launcher_svg, marea_svg, js_text):
    """The adaptive icon's foreground (the colour mark, 108 dp) and monochrome layer (the glyph), and the 320 x 180 TV
    banner."""
    glyph = _glyph(launcher_svg)
    return {
        "ic_launcher_foreground": _vector(108, 108, _mark(marea_svg, js_text, *TILE), gradients=True),
        "ic_launcher_monochrome": _vector(108, 108, _group(GLYPH[0], GLYPH[1], GLYPH[1], [("#FFFFFFFF", glyph)])),
        "banner": _vector(
            320, 180,
            '    <path android:fillColor="#FF000000" android:pathData="M0 0 H320 V180 H0 Z"/>\n'
            + _mark(marea_svg, js_text, *BANNER),
            gradients=True,
        ),
    }


def marea_tile(marea_svg, js_text):
    """The colour mark on its night, a 100-unit square: whoever draws it rounds its corners."""
    return _vector(
        100, 100,
        f'    <path android:fillColor="{NIGHT}" android:pathData="M0 0 H100 V100 H0 Z"/>\n' + _mark(marea_svg, js_text, 1, 0, 0),
        gradients=True,
    )


# The start's still: the launcher's name on black, bottom right, which the window shows while the launcher looks
# for a crash to tell of and the start screen until the home is ready (marea/start-name.svg, exported with its text outlined from the States page of
# design/lanternfish-launcher.figcraft). Its words are a drawable as large as they are: a vector drawn over the whole
# screen would be cached at the screen's size. Its picture is 1920 x 1080 units, half as many dp: a TV's 960 x 540.
SCREEN = (1920, 1080)
WORDS = ("Name", "Launcher")
_NUMBER = re.compile(r"-?(?:\d+\.?\d*|\.\d+)")


def _translation(transform):
    match = re.fullmatch(r"matrix\(1 0 0 1 (-?[\d.]+) (-?[\d.]+)\)", transform or "matrix(1 0 0 1 0 0)")
    if not match:
        raise ValueError(f"a word may only be moved, not {transform!r}")
    return float(match.group(1)), float(match.group(2))


def start_name(name_svg):
    """The name's words as one vector as large as they are, and where they sit on the picture: (left, top, right,
    bottom), rounded out to whole units."""
    root = ET.fromstring(name_svg)
    words = []
    for group in root.iter(f"{{{SVG_NS}}}g"):
        if group.get("id") not in WORDS:
            continue
        (path,) = group.findall(f"{{{SVG_NS}}}path")
        data = path.get("d")
        # Outlined text: straight lines and quadratic curves in absolute points, so every number is a point's x or y.
        if set(re.findall(r"[A-Za-z]", data)) - set("MLQZ"):
            raise ValueError(f"{group.get('id')}: only absolute M, L, Q and Z are read")
        x, y = _translation(path.get("transform"))
        values = [float(v) for v in _NUMBER.findall(data)]
        words.append((path.get("fill"), data, x, y, min(values[0::2]) + x, min(values[1::2]) + y, max(values[0::2]) + x, max(values[1::2]) + y))
    if len(words) != len(WORDS):
        raise ValueError(f"expected the words {WORDS}, found {len(words)}")
    left, top = math.floor(min(w[4] for w in words)), math.floor(min(w[5] for w in words))
    right, bottom = math.ceil(max(w[6] for w in words)), math.ceil(max(w[7] for w in words))
    body = "".join(
        f'    <group android:translateX="{_num(round(x - left, 3))}" android:translateY="{_num(round(y - top, 3))}">\n'
        f'        <path android:fillColor="#FF{fill.lstrip("#").upper()}" android:pathData={quoteattr(data)}/>\n'
        "    </group>\n"
        for fill, data, x, y, *_ in words
    )
    return _vector((right - left) / 2, (bottom - top) / 2, body, viewport=(right - left, bottom - top)), (left, top, right, bottom)


def start_window(box):
    """What the window shows while the launcher looks for a crash to tell of: black, with the name where the start screen
    draws it, so the two look like one."""
    left, top, right, bottom = box
    width, height = SCREEN
    return (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        "<!-- What the window shows while the launcher looks for a crash to tell of: black, with the name where the start\n"
        "     screen draws it, so the two look like one. Written by design/tools/build_drawables.py. -->\n"
        '<layer-list xmlns:android="http://schemas.android.com/apk/res/android">\n'
        '    <item android:drawable="@android:color/black" />\n'
        "    <item\n"
        '        android:drawable="@drawable/start_name"\n'
        f'        android:width="{_num((right - left) / 2)}dp"\n'
        f'        android:height="{_num((bottom - top) / 2)}dp"\n'
        '        android:gravity="bottom|right"\n'
        f'        android:right="{_num((width - right) / 2)}dp"\n'
        f'        android:bottom="{_num((height - bottom) / 2)}dp" />\n'
        "</layer-list>\n"
    )


def main_app(root, res_dir, designsystem_res_dir):
    """Writes the app icon's layers, the banner and the starting window into [res_dir]'s drawable folder, and the
    name the starting window and the start screen share, and the mark for a page, into [designsystem_res_dir]'s."""
    root, drawable_dir = Path(root), Path(res_dir) / "drawable"
    shared_dir = Path(designsystem_res_dir) / "drawable"
    drawable_dir.mkdir(parents=True, exist_ok=True)
    shared_dir.mkdir(parents=True, exist_ok=True)
    marea = root / "design/marea"
    try:
        mark, curves = (marea / "marea.svg").read_text(encoding="utf-8"), (marea / "confluenza.js").read_text(encoding="utf-8")
        layers = app_icon((root / "design/icons/launcher.svg").read_text(encoding="utf-8"), mark, curves)
        tile = marea_tile(mark, curves)
        name, box = start_name((marea / "start-name.svg").read_text(encoding="utf-8"))
        layers["start_window"] = start_window(box)
    except ValueError as e:
        raise SystemExit(f"{marea}: {e}")
    for file, xml in layers.items():
        (drawable_dir / f"{file}.xml").write_text(xml, encoding="utf-8", newline="\n")
    (shared_dir / "start_name.xml").write_text(name, encoding="utf-8", newline="\n")
    (shared_dir / "marea.xml").write_text(tile, encoding="utf-8", newline="\n")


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
    main_app(ROOT, ROOT / "app/src/main/res", ROOT / "core/designsystem/src/main/res")
