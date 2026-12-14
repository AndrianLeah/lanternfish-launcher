"""Turn design/icons/*.svg (the launcher's interface icons and app icon) into Android
VectorDrawables in :core:designsystem.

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
