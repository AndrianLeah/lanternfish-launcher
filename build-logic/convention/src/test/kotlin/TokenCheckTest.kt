import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The design-token check: the design system's components and the features take their sizes, colours and springs from
 * the tokens, never from numbers of their own. Only the token files, the theme and two drawings hold values.
 */
class TokenCheckTest {
    private val root: File = generateSequence(File("").absoluteFile) { it.parentFile }
        .first { File(it, "settings.gradle.kts").isFile && File(it, "gradlew").isFile }

    /** The theme's own files, which define the tokens. */
    private val theme = setOf(
        "ColorSchemes.kt", "AppColorScheme.kt", "Typography.kt", "Shapes.kt", "Motion.kt", "Layout.kt", "LauncherTheme.kt",
    )

    /**
     * Drawings that keep their numbers: the settings' miniatures of a 1920 screen, and the geometry of the shapes'
     * morph.
     */
    private val drawings = setOf("StylePreviews.kt", "ShapeMesh.kt")

    private val size = Regex("""(?<![\w.])(\(-?\d[\d_]*(\.\d+)?f?\)|\d[\d_]*(\.\d+)?f?)\.(dp|sp)\b""")
    private val zero = Regex("""\(?0(\.0+)?f?\)?\.dp""")
    private val colour = Regex(
        """\bColor\.(?!Transparent\b|Unspecified\b)[A-Z]\w*|\bColor(\.(hsl|hsv))?\s*\(\s*(\w+\s*=\s*)?-?\d""" +
            """|\bHue\s*\(\s*-?\d|\.color\s*\(\s*-?\d""",
    )
    private val motion = Regex("""\b(spring|tween)\s*(<[^>]*>)?\s*\(""")
    private val converted = Regex("""\)\.(dp|sp)\b""")

    /** A number, or a constant of the file's own (in capitals, not taken from a token object). */
    private val literal = Regex("""(?<![\w.])\d[\d_]*(\.\d+)?""")
    private val constant = Regex("""(?<![\w.])[A-Z][A-Z0-9]*(_[A-Z0-9]+)+\b|(?<![\w.])[A-Z]{2,}[0-9]*\b""")

    /** Halving, doubling and the like are arithmetic, not values: 0, 1 and 2 may take part in a size's sum. */
    private fun ownValueIn(sum: String) = constant.containsMatchIn(sum) ||
        literal.findAll(sum).any { it.value.replace("_", "").toDouble() !in setOf(0.0, 1.0, 2.0) }

    /** The text between the parenthesis that opens at [start] and the one that closes it. */
    private fun argumentsFrom(code: String, start: Int): String {
        var depth = 0
        for (i in start until code.length) {
            when (code[i]) {
                '(' -> depth++
                ')' -> if (--depth == 0) return code.substring(start + 1, i)
            }
        }
        return code.substring(start + 1)
    }

    /** The text inside the parentheses that close at [end]. */
    private fun argumentsTo(code: String, end: Int): String {
        var depth = 0
        for (i in end downTo 0) {
            when (code[i]) {
                ')' -> depth++
                '(' -> if (--depth == 0) return code.substring(i + 1, end)
            }
        }
        return code.substring(0, end)
    }

    /**
     * Whether this code holds a size, a colour or a spring of its own: a number or a constant of its own turned into
     * `dp` or `sp`, a colour other than none, or a spring or tween given numbers or constants of its own.
     */
    private fun offends(code: String): Boolean {
        if (colour.containsMatchIn(code)) return true
        if (size.findAll(code).any { !zero.matches(it.value) }) return true
        if (constant.findAll(code).any { code.startsWith(".dp", it.range.last + 1) || code.startsWith(".sp", it.range.last + 1) }) return true
        if (converted.findAll(code).any { ownValueIn(argumentsTo(code, it.range.first)) }) return true
        return motion.findAll(code).any { m ->
            val arguments = argumentsFrom(code, m.range.last)
            literal.containsMatchIn(arguments) || constant.containsMatchIn(arguments)
        }
    }

    /**
     * A file's code, statement by statement: comments and the insides of strings left out, and a line whose
     * parentheses stay open joined to the lines that close them.
     */
    private fun statements(lines: List<String>): List<String> {
        val joined = mutableListOf<String>()
        val open = StringBuilder()
        var depth = 0
        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.startsWith("*") || trimmed.startsWith("//") || trimmed.startsWith("/*")) continue
            val code = trimmed.replace(Regex(""""(\\.|[^"\\])*""""), "\"\"")
                .replace(Regex("""'(\\.|[^'\\])'"""), "''")
                .substringBefore("//")
            open.append(code).append(' ')
            depth += code.count { it == '(' } - code.count { it == ')' }
            if (depth <= 0) {
                joined += open.toString().trim()
                open.clear()
                depth = 0
            }
        }
        if (open.isNotBlank()) joined += open.toString().trim()
        return joined
    }

    /** Every Kotlin file of the design system and of the features, as `<module>/<file>` to the file. */
    private fun sources(): Map<String, File> {
        val modules = listOf(File(root, "core/designsystem")) +
            File(root, "feature").listFiles { f -> f.isDirectory }.orEmpty().sortedBy { it.name }
        return modules.flatMap { module ->
            File(module, "src/main/kotlin").walkTopDown().filter { it.isFile && it.extension == "kt" }
                .map { "${module.relativeTo(root).invariantSeparatorsPath}/${it.name}" to it }.toList()
        }.toMap()
    }

    private fun exempt(name: String) = name.endsWith("Tokens.kt") || name in theme || name in drawings

    @Test
    fun linesWithValuesOfTheirOwnOffend() {
        assertTrue(offends("Modifier.padding(16.dp)"))
        assertTrue(offends("fontSize = 26.sp,"))
        assertTrue(offends("val ink = Color(0xFF111113)"))
        assertTrue(offends("color = Color.White"))
        assertTrue(offends("animateFloatAsState(1f, spring(dampingRatio = 0.8f))"))
        assertTrue(offends("tween<Color>(220)"))
        assertTrue(offends("Modifier.offset(y = (-7).dp)"))
        assertTrue(offends("val far = 2_900.dp"))
        assertTrue(offends("fontSize = CLOCK_SIZE.sp"))
        assertTrue(offends("Modifier.offset((420f + y.value).dp)"))
        assertTrue(offends("IntOffset((lerp(292f, 1628f, side) - 210f).dp.roundToPx(), 0)"))
        assertTrue(offends("spring(stiffness = Spring.StiffnessLow, dampingRatio = 0.5f)"))
        assertTrue(offends("tween(easing = LinearEasing, durationMillis = 300)"))
        assertTrue(offends("tween(FADE_MS, easing = LinearEasing)"))
        assertTrue(offends("color = Color.Gray"))
        assertTrue(offends("Color(0.5f, 0.5f, 0.5f)"))
        assertTrue(offends("Color(red = 12, green = 12, blue = 12)"))
        assertTrue(offends("Color.hsl(210f, 0.1f, 0.5f)"))
        assertTrue(offends("val ember = Hue(0.045f, 0.0779f)"))
        assertTrue(offends("val line = ember.color(0.24f, 0.8f)"))
        assertTrue(statements(listOf("animateFloatAsState(", "    1f,", "    spring(", "        dampingRatio = 0.8f,", "    ),", ")")).any(::offends))
    }

    @Test
    fun linesOnTheTokensPass() {
        assertFalse(offends("Modifier.padding(0.dp)"))
        assertFalse(offends("Modifier.padding(LayoutTokens.ConnectedGap)"))
        assertFalse(offends("animateColorAsState(fill, MaterialTheme.motionScheme.defaultEffectsSpec())"))
        assertFalse(offends("spring(dampingRatio = ratio)"))
        assertFalse(offends("Color.Transparent"))
        assertFalse(offends("Color.Unspecified"))
        assertFalse(offends("GLES20.glClearColor(0f, 0f, 0f, 1f)"))
        assertFalse(offends("val scheme = AppColorScheme(hueOf(photo))"))
        assertFalse(offends("Modifier.offset(top.dp)"))
        assertFalse(offends("(OpeningSaverTokens.BadgeY.value - digits.value * HeroType.DIGIT_HEIGHT / 2).dp"))
        assertFalse(offends("values[4].value.coerceAtLeast(0f).dp"))
        assertFalse(offends("tween(WindowSaverTokens.FADE_MS, easing = LinearEasing)"))
        assertFalse(offends("fontSize = HeroType.Digits.fontSize"))
        assertTrue(statements(listOf(" * A gap of 16.dp, as the tokens say.")).none(::offends))
        assertTrue(statements(listOf("val x = y // 16.dp in the design")).none(::offends))
        assertTrue(statements(listOf("Text(\"Spring (2.dp)\")")).none(::offends))
    }

    @Test
    fun onlyTheTokensHoldValues() {
        val offending = sources().filterKeys { !exempt(it.substringAfterLast('/')) }
            .mapValues { (_, file) -> statements(file.readLines()).filter(::offends).map { it.take(160) } }
            .filterValues { it.isNotEmpty() }
        assertEquals("Sizes, colours or springs of their own: take them from the tokens", emptyMap<String, List<String>>(), offending)
    }
}
