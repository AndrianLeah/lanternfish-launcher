"""The website's stylesheets take every value from their tokens: the custom properties at their top.

A rule may hold a custom property (`var(--…)`), a percentage, a viewport length, an angle, a bare 0 or a plain
number (a scale, an opacity, a line height); a length in px, rem, em or ch, a time, an easing curve or a colour
written out belongs in a token, so that the page keeps to the design system's steps.
"""
import re
import unittest
from pathlib import Path

SITE = Path(__file__).resolve().parent

# Blocks whose declarations describe something else than the page: a font file, a registered property.
SKIPPED = ("@font-face", "@property")

# A number with a unit that is not the page's own proportion: absolute and font-relative lengths, and times.
UNIT = re.compile(r"(?<![\w.#-])-?(\d+\.?\d*|\.\d+)(px|rem|em|ch|ex|lh|rlh|cap|ic|pt|pc|cm|mm|in|q|ms|s)(?![\w-])", re.I)
CURVE = re.compile(r"\b(cubic-bezier|linear|steps)\(", re.I)
EASING = re.compile(r"(?<![\w-])(ease|ease-in|ease-out|ease-in-out|linear|step-start|step-end)(?![\w(-])", re.I)
COLOUR = re.compile(r"#[0-9a-f]{3,8}\b|\b(rgba?|hsla?|hwb|lab|lch|oklab|oklch|color)\(", re.I)
NAMED = (
    "aliceblue antiquewhite aqua aquamarine azure beige bisque black blanchedalmond blue blueviolet brown burlywood "
    "cadetblue chartreuse chocolate coral cornflowerblue cornsilk crimson cyan darkblue darkcyan darkgoldenrod darkgray "
    "darkgreen darkgrey darkkhaki darkmagenta darkolivegreen darkorange darkorchid darkred darksalmon darkseagreen "
    "darkslateblue darkslategray darkslategrey darkturquoise darkviolet deeppink deepskyblue dimgray dimgrey dodgerblue "
    "firebrick floralwhite forestgreen fuchsia gainsboro ghostwhite gold goldenrod gray green greenyellow grey honeydew "
    "hotpink indianred indigo ivory khaki lavender lavenderblush lawngreen lemonchiffon lightblue lightcoral lightcyan "
    "lightgoldenrodyellow lightgray lightgreen lightgrey lightpink lightsalmon lightseagreen lightskyblue lightslategray "
    "lightslategrey lightsteelblue lightyellow lime limegreen linen magenta maroon mediumaquamarine mediumblue "
    "mediumorchid mediumpurple mediumseagreen mediumslateblue mediumspringgreen mediumturquoise mediumvioletred "
    "midnightblue mintcream mistyrose moccasin navajowhite navy oldlace olive olivedrab orange orangered orchid "
    "palegoldenrod palegreen paleturquoise palevioletred papayawhip peachpuff peru pink plum powderblue purple "
    "rebeccapurple red rosybrown royalblue saddlebrown salmon sandybrown seagreen seashell sienna silver skyblue "
    "slateblue slategray slategrey snow springgreen steelblue tan teal thistle tomato turquoise violet wheat white "
    "whitesmoke yellow yellowgreen"
).split()
NAMED_COLOUR = re.compile(r"(?<![\w-])(" + "|".join(NAMED) + r")(?![\w-])", re.I)


def declarations(css: str) -> list[str]:
    """Every `property: value` inside the rule blocks of a stylesheet, those in at-rules' blocks included;
    comments and the insides of strings are left out, and so are @font-face and @property."""
    # Strings and comments go in one pass, whichever opens first: a "/*" inside a string starts no comment.
    css = re.sub(r'"(?:\\.|[^"\\])*"|\'(?:\\.|[^\'\\])*\'|/\*.*?\*/',
                 lambda m: '""' if m.group()[0] in "\"'" else " ", css, flags=re.S)
    found, preludes, text = [], [], ""

    def take(parts):
        if not preludes or any(p.startswith(SKIPPED) for p in preludes):
            return
        for part in parts:
            prop, colon, value = part.partition(":")
            if colon and re.fullmatch(r"-?-?[\w-]+", prop.strip()):
                found.append(f"{prop.strip()}: {' '.join(value.split())}")

    for ch in css:
        if ch == "{":
            *before, prelude = text.split(";")
            take(before)
            preludes.append(" ".join(prelude.split()))
            text = ""
        elif ch == "}":
            take(text.split(";"))
            if preludes:
                preludes.pop()
            text = ""
        else:
            text += ch
    return found


def offends(declaration: str) -> bool:
    """True when a declaration that is not a custom property holds a value of its own: a length in px, rem, em
    or ch, a time, an easing (a curve or a keyword), or a colour written out or named."""
    prop, _, value = declaration.partition(":")
    if prop.strip().startswith("--"):
        return False
    value = re.sub(r"--[\w-]+", "", value)
    if any(float(m.group(1)) != 0 for m in UNIT.finditer(value)):
        return True
    return bool(CURVE.search(value) or EASING.search(value) or COLOUR.search(value) or NAMED_COLOUR.search(value))


class StyleTokensTest(unittest.TestCase):
    def test_literals_in_rules_offend(self):
        for d in ["padding: 10px 22px", "font-size: 1.25rem", "letter-spacing: -.04em", "max-width: 36ch",
                  "color: #c9c9cf", "background: oklab(.2 0 0)", "color: white",
                  "transition: scale .5s var(--spring)", "transition-delay: 70ms",
                  "transition: rotate var(--d) cubic-bezier(.2, 0, 0, 1)"]:
            self.assertTrue(offends(d), d)

    def test_tokens_and_plain_numbers_pass(self):
        for d in ["--button-height: 48px", "--md-sys-color-primary: oklab(.84 var(--a) var(--b))",
                  "padding: 0", "width: 100%", "gap: clamp(var(--space-8), 1vw, var(--space-16))",
                  "scale: .96", "line-height: 1", "opacity: 0", "color: currentColor", "background: transparent",
                  "border-radius: calc(var(--button-height) / 2)"]:
            self.assertFalse(offends(d), d)

    def test_comments_and_strings_are_not_read(self):
        self.assertEqual([], [d for d in declarations('/* 16px */ .a { content: "2px"; }') if offends(d)])

    def test_every_rule_is_read(self):
        css = '.a { padding: 1px } @media (x) { .b { margin: 2px } } .d { content: "/*"; top: 4px } /* .c { gap: 3px } */'
        self.assertEqual(["padding: 1px", "margin: 2px", 'content: ""', "top: 4px"], declarations(css))

    def test_easing_keywords_offend(self):
        for d in ["animation: turn var(--turn) linear infinite", "transition: opacity var(--d) ease-in-out",
                  "transition-timing-function: ease", "animation-timing-function: step-end"]:
            self.assertTrue(offends(d), d)
        for d in ["background: linear-gradient(var(--x), var(--y))", "animation-name: ease-out-of-view"]:
            self.assertFalse(offends(d), d)

    def test_the_stylesheets_hold_no_values_of_their_own(self):
        for name, most in (("style-v7.css", 500), ("report/report-v1.css", 100)):
            with self.subTest(name):
                found = declarations((SITE / name).read_text(encoding="utf-8"))
                self.assertGreater(len(found), most, "the stylesheet was not read")
                self.assertEqual([], [d for d in found if offends(d)])


if __name__ == "__main__":
    unittest.main()
