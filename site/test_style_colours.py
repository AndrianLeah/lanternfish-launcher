"""Every colour role the website works out from the page's colour is registered as a colour.

The page glides from one colour to the next by transitioning `--a` and `--b` on `:root`. While that runs, Chrome does
not redraw text or shapes whose colour comes from an unregistered custom property built from them: a tab of the index
that becomes current keeps its old, light text on its new, light background until the glide ends. Registered with
`@property` as `<color>`, the roles are redrawn on every frame.
"""
import re
import unittest
from pathlib import Path

SITE = Path(__file__).resolve().parent


def made_from_the_page_colour(css: str) -> list[str]:
    """The custom properties declared with a value that uses `var(--a)` or `var(--b)`."""
    css = re.sub(r"/\*.*?\*/", " ", css, flags=re.S)
    found = re.finditer(r"(--[\w-]+)\s*:\s*([^;{}]*)", css)
    return sorted({m.group(1) for m in found if re.search(r"var\(\s*--[ab]\s*\)", m.group(2))})


def registered_colours(css: str) -> set[str]:
    """The custom properties registered with `@property` as a `<color>`."""
    return set(re.findall(r'@property\s+(--[\w-]+)\s*\{[^}]*syntax:\s*"<color>"', css))


class PageColourRolesTest(unittest.TestCase):
    def test_roles_made_from_the_page_colour_are_found(self):
        css = ':root { --x: oklab(.5 var(--a) calc(var(--b) * 2)); --y: 4px; --z: var(--x); }'
        self.assertEqual(["--x"], made_from_the_page_colour(css))

    def test_registered_colours_are_read(self):
        css = '@property --x { syntax: "<color>"; inherits: true; initial-value: black; } @property --a { syntax: "<number>"; }'
        self.assertEqual({"--x"}, registered_colours(css))

    def test_every_role_made_from_the_page_colour_is_a_registered_colour(self):
        css = (SITE / "style-v6.css").read_text(encoding="utf-8")
        roles = made_from_the_page_colour(css)
        self.assertGreaterEqual(len(roles), 12, "the stylesheet's colour roles were not found")
        self.assertEqual([], [role for role in roles if role not in registered_colours(css)])


if __name__ == "__main__":
    unittest.main()
