import re
import tempfile
import unittest
from pathlib import Path

from build_drawables import (
    EYE, NIGHT, app_icon, main, main_app, marea_curves, marea_tile, ribbon_path, start_name, start_window, svg_to_vector,
)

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
            self.assertEqual(28, len(names))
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


def sources():
    return (
        (ROOT / "design/icons/launcher.svg").read_text("utf-8"),
        (ROOT / "design/marea/marea.svg").read_text("utf-8"),
        (ROOT / "design/marea/confluenza.js").read_text("utf-8"),
    )


class MareaCurvesTest(unittest.TestCase):
    def test_readsTheFourFullBleedCurves(self):
        curves = marea_curves(sources()[2])
        self.assertEqual(4, len(curves))
        self.assertEqual((-220.0, 92.0), curves[0][0])
        # The amber's top edge: five segments, a quadratic one among them, ending at the head's top.
        self.assertEqual(5, len(curves[0][1]))
        self.assertEqual([40.0, 36.0, 36.5, 35.0], curves[0][1][2])
        self.assertEqual([75.0, 15.0, 92.0, 26.0], curves[0][1][-1][-4:])

    def test_aRibbonRunsAlongOneEdgeAndBackAlongTheOther(self):
        top = ((0.0, 0.0), [[1.0, 0.0, 2.0, 0.0, 3.0, 0.0]])
        bottom = ((0.0, 1.0), [[2.0, 1.0, 3.0, 1.0]])
        self.assertEqual("M0 0 C1 0 2 0 3 0 L3 1 Q2 1 0 1 Z", ribbon_path(top, bottom))


class AppIconTest(unittest.TestCase):
    def test_theForegroundIsTheColourMarkWithItsTailsToTheEdge(self):
        fg = app_icon(*sources())["ic_launcher_foreground"]
        for colour in ("#FFFFDC85", "#FFFFAB3D", "#FFFF6626", "#FFFF5E7D", "#FFEF305F", "#FFAB135D", "#FFFFFFE9", "#FFFFCC67"):
            self.assertIn(colour, fg)
        # The light is the coral clipped by the amber; the tails start far outside the layer.
        self.assertIn("<clip-path", fg)
        self.assertIn('android:pathData="M-220 92 ', fg)
        self.assertIn(f'android:fillColor="{NIGHT}"', fg)
        self.assertIn(f"{EYE[0] - EYE[2]:g} {EYE[1]:g}", fg)
        self.assertIn('android:scaleX="0.72"', fg)

    def test_theMonochromeLayerIsTheGlyphAlone(self):
        layers = app_icon(*sources())
        self.assertEqual({"ic_launcher_foreground", "ic_launcher_monochrome", "banner"}, set(layers))
        mono = layers["ic_launcher_monochrome"]
        self.assertEqual(1, mono.count("<path"))
        self.assertIn("M2.5711,17.3323", mono)
        self.assertNotIn("gradient", mono)

    def test_theBannerIsTheColourMarkOnBlack(self):
        banner = app_icon(*sources())["banner"]
        self.assertIn('android:viewportWidth="320"', banner)
        self.assertIn('android:fillColor="#FF000000"', banner)
        self.assertIn("<clip-path", banner)

    def test_theTileIsTheColourMarkOnItsNight(self):
        tile = marea_tile((ROOT / "design/marea/marea.svg").read_text("utf-8"), (ROOT / "design/marea/confluenza.js").read_text("utf-8"))
        self.assertIn('android:viewportWidth="100"', tile)
        self.assertIn(f'android:fillColor="{NIGHT}" android:pathData="M0 0 H100 V100 H0 Z"', tile)
        self.assertIn("#FFFFDC85", tile)

    def test_theNameIsItsTwoWordsAsLargeAsTheyAre(self):
        name, box = start_name((ROOT / "design/marea/start-name.svg").read_text("utf-8"))
        left, top, right, bottom = box
        self.assertEqual(2, name.count("<path"))
        self.assertIn("#FFF6EEEB", name)
        self.assertIn("#FFFFD18B", name)
        self.assertNotIn("#FF000000", name)  # the words alone: the black is the window's
        self.assertIn(f'android:viewportWidth="{right - left}"', name)
        # Bottom right, inside the picture.
        self.assertTrue(1300 < left < right <= 1920 - 100 and 800 < top < bottom <= 1080 - 60, box)

    def test_theStartingWindowPlacesTheNameAsThePictureDoes(self):
        window = start_window((1342, 872, 1770, 983))
        self.assertIn('android:drawable="@drawable/start_name"', window)
        self.assertIn('android:width="214dp"', window)
        self.assertIn('android:right="75dp"', window)
        self.assertIn('android:bottom="48.5dp"', window)

    def test_onlyOutlinedWordsAreRead(self):
        svg_text = f'<svg {NS} viewBox="0 0 1920 1080"><g id="Name"><path d="M0 0C1 1 2 2 3 3Z" fill="#FFFFFF"/></g></svg>'
        with self.assertRaises(ValueError):
            start_name(svg_text)

    def test_matchesTheCheckedInAppIcon(self):
        with tempfile.TemporaryDirectory() as tmp:
            app = Path(tmp) / "app"
            shared = Path(tmp) / "designsystem"
            main_app(ROOT, app, shared)
            checked_in = ROOT / "app/src/main/res/drawable"
            outs = sorted(p.name for p in (app / "drawable").glob("*.xml"))
            self.assertEqual(["banner.xml", "ic_launcher_foreground.xml", "ic_launcher_monochrome.xml", "start_window.xml"], outs)
            for name in outs:
                self.assertEqual((checked_in / name).read_text("utf-8"), (app / "drawable" / name).read_text("utf-8"), name)
            shared_in = ROOT / "core/designsystem/src/main/res/drawable"
            shared_outs = sorted(p.name for p in (shared / "drawable").glob("*.xml"))
            self.assertEqual(["marea.xml", "start_name.xml"], shared_outs)
            for name in shared_outs:
                self.assertEqual((shared_in / name).read_text("utf-8"), (shared / "drawable" / name).read_text("utf-8"), name)

    def test_theOldStartLogoIsGone(self):
        self.assertFalse((ROOT / "core/designsystem/src/main/res/drawable/ic_start.xml").exists())



class StartTokensTest(unittest.TestCase):
    """The start screen draws the reference's curves: StartScreenTokens.kt keeps a copy of confluenza.js's."""

    TOKENS = ROOT / "core/designsystem/src/main/kotlin/io/github/andrianleah/lanternfish/designsystem/components/StartScreenTokens.kt"

    @staticmethod
    def kotlin_chains(text, name):
        block = re.search(rf"val {name} = listOf\((.*?)\n    \)", text, re.S).group(1)
        chains = []
        for args in re.findall(r"Chain\((.*?)\),?(?:\n|$)", block):
            numbers = [float(v) for v in re.findall(r"-?\d+(?:\.\d+)?(?=f)", args)]
            head, segments = numbers[:2], re.findall(r"floatArrayOf\(([^)]*)\)", args)
            chains.append(((head[0], head[1]), [[float(v.strip().rstrip("f")) for v in s.split(",")] for s in segments]))
        return chains

    @staticmethod
    def js_chains(js, name):
        block = re.search(rf"const {name}=\[(.*?)\]\.map", js, re.S).group(1)
        return marea_curves(f"const large=[{block}].map")

    def test_theStartScreenPlacesTheNameAsTheStartingWindowDoes(self):
        text = self.TOKENS.read_text("utf-8")
        _, box = start_name((ROOT / "design/marea/start-name.svg").read_text("utf-8"))
        kotlin = tuple(float(re.search(rf"const val NAME_{side} = (-?[\d.]+)f", text).group(1)) for side in ("LEFT", "TOP", "RIGHT", "BOTTOM"))
        self.assertEqual(tuple(float(v) for v in box), kotlin)

    def test_startTokensMatchTheReference(self):
        text = self.TOKENS.read_text("utf-8")
        js = (ROOT / "design/marea/confluenza.js").read_text("utf-8")
        for name, kotlin in (("large", "Large"), ("cross", "Cross")):
            self.assertEqual(self.js_chains(js, name), self.kotlin_chains(text, kotlin), name)


if __name__ == "__main__":
    unittest.main()
