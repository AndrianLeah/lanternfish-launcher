import tempfile
import unittest
from pathlib import Path

from build_drawables import LIGHT, app_icon, main, main_app, svg_to_vector

NS = 'xmlns="http://www.w3.org/2000/svg"'
ROOT = Path(__file__).resolve().parents[2]


def svg(body, view_box="0 0 24 24", attrs=""):
    return f'<svg {NS} width="24" height="24" viewBox="{view_box}" {attrs}><title>t</title><g id="Layer_1">{body}</g></svg>'


class SvgToVectorTest(unittest.TestCase):
    def test_convertsSinglePath(self):
        out = svg_to_vector(svg('<path d="M0 0h24v24H0z" fill="#000000"/>'))
        self.assertIn('android:width="24dp"', out)
        self.assertIn('android:viewportHeight="24"', out)
        self.assertIn('<path android:fillColor="#FFFFFFFF" android:pathData="M0 0h24v24H0z"/>', out)
        self.assertNotIn("fillType", out)

    def test_evenOddBecomesFillType(self):
        on_path = svg_to_vector(svg('<path d="M0 0z" fill-rule="evenodd"/>'))
        self.assertIn('android:fillType="evenOdd"', on_path)
        on_svg = svg_to_vector(svg('<path d="M0 0z"/>', attrs='fill-rule="evenodd"'))
        self.assertIn('android:fillType="evenOdd"', on_svg)

    def test_rejectsOtherViewBox(self):
        with self.assertRaises(ValueError):
            svg_to_vector(svg('<path d="M0 0z"/>', view_box="0 0 32 32"))

    def test_rejectsNoPath(self):
        with self.assertRaises(ValueError):
            svg_to_vector(svg(""))

    def test_realSetBecomesOneDrawablePerSvg(self):
        with tempfile.TemporaryDirectory() as tmp:
            res = Path(tmp) / "res"
            main(ROOT / "design/icons", res)
            drawables = sorted(p.stem for p in (res / "drawable").glob("ic_set_*.xml"))
            names = sorted(p.stem for p in (ROOT / "design/icons").glob("*.svg"))
            self.assertEqual(27, len(names))
            self.assertEqual([f"ic_set_{n}" for n in names], drawables)
            self.assertTrue(all(n == "launcher" or n.startswith("ui_") for n in names))
            self.assertFalse((res / "values").exists())

    def test_matchesTheCheckedInDrawables(self):
        with tempfile.TemporaryDirectory() as tmp:
            res = Path(tmp) / "res"
            main(ROOT / "design/icons", res)
            checked_in = ROOT / "core/designsystem/src/main/res/drawable"
            for out in (res / "drawable").glob("ic_set_*.xml"):
                self.assertEqual((checked_in / out.name).read_text("utf-8"), out.read_text("utf-8"), out.name)


class AppIconTest(unittest.TestCase):
    def test_layersAndBannerCarryTheGlyphAndItsLight(self):
        layers = app_icon((ROOT / "design/icons/launcher.svg").read_text("utf-8"))
        self.assertEqual({"ic_launcher_foreground", "ic_launcher_monochrome", "ic_start", "banner"}, set(layers))
        self.assertIn(LIGHT, layers["ic_launcher_foreground"])
        self.assertIn(LIGHT, layers["banner"])
        self.assertIn(LIGHT, layers["ic_start"])
        self.assertNotIn(LIGHT, layers["ic_launcher_monochrome"])
        self.assertEqual(1, layers["ic_launcher_monochrome"].count("<path"))

    def test_rejectsAGlyphWithoutTheLight(self):
        with self.assertRaises(ValueError):
            app_icon(svg('<path d="M0 0h24v24H0z"/>'))

    def test_matchesTheCheckedInAppIcon(self):
        with tempfile.TemporaryDirectory() as tmp:
            app, start = Path(tmp) / "app", Path(tmp) / "start"
            main_app(ROOT / "design/icons/launcher.svg", app, start)
            for res, module in ((app, "app"), (start, "core/designsystem")):
                checked_in = ROOT / module / "src/main/res/drawable"
                outs = list((res / "drawable").glob("*.xml"))
                self.assertTrue(outs)
                for out in outs:
                    self.assertEqual((checked_in / out.name).read_text("utf-8"), out.read_text("utf-8"), out.name)


if __name__ == "__main__":
    unittest.main()
