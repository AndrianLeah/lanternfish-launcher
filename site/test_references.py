"""Every file the pages, the stylesheet and the scripts name is in the built site, with every symbol taken from a sprite,
and every element a page points to within itself is in that page.

A file that changes gets a new number in its name, and every place that names it must follow: the browser shows an empty
space where one was missed, and the preview may still serve the old file from an earlier build.
"""
import re
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

SITE = Path(__file__).resolve().parent

PAGE_REFERENCE = re.compile(r'\b(?:href|src)="([^"]+)"')
STYLE_REFERENCE = re.compile(r'url\(\s*["\']?([^"\')]+)')
# A path in a script's string, up to its end or to the first part filled in when it runs.
SCRIPT_REFERENCE = re.compile(r'["\'`]((?:assets|photos|fonts|shaders|images)/[^"\'`$]*)')
OUTSIDE = re.compile(r"^(?:[a-z][a-z0-9+.-]*:|//|#)", re.I)
# A link or a <use> within the page itself, such as the header's mark that the build writes into both pages.
IN_PAGE = re.compile(r'\bhref="#([^"]+)"')
ID = re.compile(r'\bid="([^"]+)"')


def references(text: str, suffix: str) -> list[str]:
    """The site's own paths a page, stylesheet or script names, with their #fragments."""
    pattern = {".html": PAGE_REFERENCE, ".css": STYLE_REFERENCE, ".js": SCRIPT_REFERENCE}[suffix]
    return [found for found in pattern.findall(text) if not OUTSIDE.match(found)]


def missing(root: Path) -> list[str]:
    """What the built site in [root] names and does not have: files, folders, symbols in its SVGs and ids in its pages."""
    problems = []
    for source in sorted(p for p in root.iterdir() if p.suffix in (".html", ".css", ".js")):
        text = source.read_text(encoding="utf-8")
        for reference in references(text, source.suffix):
            path, _, symbol = reference.partition("#")
            path = path.split("?")[0]
            # A link to the site itself is its home page; a script's folder, filled in when it runs, is the folder.
            target = root / ("index.html" if path in ("", "./") else path)
            if not target.exists():
                problems.append(f"{source.name}: {reference}")
            elif symbol and target.suffix == ".svg" and f'id="{symbol}"' not in target.read_text(encoding="utf-8"):
                problems.append(f"{source.name}: {reference} (no such symbol)")
        if source.suffix == ".html":
            ids = set(ID.findall(text))
            problems += [f"{source.name}: #{name} (no such id)" for name in IN_PAGE.findall(text) if name not in ids]
    return problems


class ReferencesTest(unittest.TestCase):
    def test_paths_are_found_in_pages_styles_and_scripts(self):
        self.assertEqual(references('<use href="assets/a-v1.svg#x"/><a href="https://x.org/assets/b">', ".html"),
                         ["assets/a-v1.svg#x"])
        self.assertEqual(references('src: url("fonts/a-v1.ttf") format("truetype");', ".css"), ["fonts/a-v1.ttf"])
        self.assertEqual(references('read("assets/a-v2.svg"); `photos/${name}.avif`; `assets/a-v2.svg#${id}`', ".js"),
                         ["assets/a-v2.svg", "photos/", "assets/a-v2.svg#"])

    def test_a_missing_file_or_symbol_is_found(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            (root / "assets").mkdir()
            (root / "assets/glyphs-v3.svg").write_text('<symbol id="vlc"/>', encoding="utf-8")
            (root / "index.html").write_text('<use href="assets/glyphs-v2.svg#vlc"/><use href="assets/glyphs-v3.svg#tv"/>'
                                             '<use href="assets/glyphs-v3.svg#vlc"/><a href="./">'
                                             '<g id="mark"/><use href="#mark"/><a href="#gone">', encoding="utf-8")
            self.assertEqual(missing(root), ["index.html: assets/glyphs-v2.svg#vlc",
                                             "index.html: assets/glyphs-v3.svg#tv (no such symbol)",
                                             "index.html: #gone (no such id)"])

    def test_the_built_site_has_everything_it_names(self):
        with tempfile.TemporaryDirectory() as folder:
            subprocess.run([sys.executable, "-I", str(SITE / "build.py"), "--out", folder], check=True)
            self.assertEqual(missing(Path(folder)), [])

    def test_both_headers_embed_the_tonal_mark(self):
        with tempfile.TemporaryDirectory() as folder:
            subprocess.run([sys.executable, "-I", str(SITE / "build.py"), "--out", folder], check=True)
            for name in ("index.html", "credits.html"):
                page = (Path(folder) / name).read_text(encoding="utf-8")
                header = page.split("</header>", 1)[0]
                self.assertIn('<svg class="brand__mark"', header)
                for layer in ("marea-mark", "marea-body", "marea-trail", "marea-light", "Night", "Eye"):
                    self.assertEqual(1, header.count(f'id="{layer}"'), f"{name} missing or duplicate {layer}")

    def test_without_scripts_the_install_window_holds_the_swim_in_the_marks_tones(self):
        with tempfile.TemporaryDirectory() as folder:
            subprocess.run([sys.executable, "-I", str(SITE / "build.py"), "--out", folder], check=True)
            page = (Path(folder) / "index.html").read_text(encoding="utf-8")
        still = re.search(r'<svg class="install__still".*?</svg>', page, re.S).group(0)
        self.assertRegex(still, r'viewBox="-?\d+ -?\d+ (\d+) \1"', "framed as the canvas frames the swim, square")
        css = (SITE / "style-v7.css").read_text(encoding="utf-8")
        for gradient, stops in (("swim-amber", 3), ("swim-coral", 3), ("swim-light", 2)):
            found = re.search(rf'<linearGradient id="{gradient}"[^>]*>(.*?)</linearGradient>', still)
            self.assertIsNotNone(found, gradient)
            self.assertEqual(stops, found.group(1).count("<stop"), gradient)
            self.assertIn(f'fill="url(#{gradient})"', still)
            self.assertIn(f"#{gradient})", css, f"the stylesheet does not colour {gradient}")
        self.assertIn('mask="url(#swim-eye)"', still)


if __name__ == "__main__":
    unittest.main()
