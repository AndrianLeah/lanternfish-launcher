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
    private val theme = setOf("ColorSchemes.kt", "Typography.kt", "Shapes.kt", "Motion.kt", "Layout.kt", "LauncherTheme.kt")

    /**
     * Drawings that keep their numbers: the settings' miniatures of a 1920 screen, and the geometry of the shapes'
     * morph.
     */
    private val drawings = setOf("StylePreviews.kt", "ShapeMesh.kt")

    /** Files not moved onto the tokens yet, as `<module>/<file>`; each task that moves one takes it off. */
    private val pending = setOf(
        "core/designsystem/AppMenu.kt",
        "core/designsystem/AppShape.kt",
        "core/designsystem/BlockCard.kt",
        "core/designsystem/BoardTile.kt",
        "core/designsystem/Clock.kt",
        "core/designsystem/Dimens.kt",
        "core/designsystem/DockItem.kt",
        "core/designsystem/FittingText.kt",
        "core/designsystem/GridTile.kt",
        "core/designsystem/IconPreview.kt",
        "core/designsystem/InfoBox.kt",
        "core/designsystem/LauncherSwitch.kt",
        "core/designsystem/NavItem.kt",
        "core/designsystem/PhotoOption.kt",
        "core/designsystem/PickerSheet.kt",
        "core/designsystem/PreviewOption.kt",
        "core/designsystem/SettingRow.kt",
        "core/designsystem/SheetButton.kt",
        "core/designsystem/StageArt.kt",
        "core/designsystem/StartScreen.kt",
        "core/designsystem/Toolbar.kt",
        "feature/apps/AppGrid.kt",
        "feature/home/BoardHome.kt",
        "feature/home/Entrance.kt",
        "feature/home/HomeMenu.kt",
        "feature/home/HomeRow.kt",
        "feature/home/HomeScreen.kt",
        "feature/home/StageHome.kt",
        "feature/screensaver/AlbumSaver.kt",
        "feature/screensaver/OpeningSaver.kt",
        "feature/screensaver/WindowSaver.kt",
        "feature/settings/PhotoPicker.kt",
        "feature/settings/Picker.kt",
        "feature/settings/SectionIcons.kt",
        "feature/settings/SettingsScreen.kt",
        "feature/settings/UpdatesSheet.kt",
    )

    private val size = Regex("""(?<![\w.])\d+(\.\d+)?f?\.(dp|sp)\b""")
    private val zero = Regex("""0(\.0+)?f?\.dp""")
    private val colour = Regex("""Color\(0x|Color\.(White|Black)\b""")
    private val motion = Regex("""\b(spring|tween)\s*(<[^>]*>)?\s*\(\s*(\d|\w+\s*=\s*\d)""")

    /** Whether this line of code holds a size, a colour or a spring of its own. */
    private fun offends(line: String): Boolean {
        val code = line.trim()
        if (code.startsWith("*") || code.startsWith("//") || code.startsWith("/*")) return false
        val text = code.substringBefore("//")
        return colour.containsMatchIn(text) || motion.containsMatchIn(text) ||
            size.findAll(text).any { !zero.matches(it.value) }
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
    }

    @Test
    fun linesOnTheTokensPass() {
        assertFalse(offends("Modifier.padding(0.dp)"))
        assertFalse(offends("Modifier.padding(LayoutTokens.ConnectedGap)"))
        assertFalse(offends("tween<Color>(LauncherMotion.COLOR_FADE_MS)"))
        assertFalse(offends("spring(dampingRatio = ratio)"))
        assertFalse(offends("Color.Transparent"))
        assertFalse(offends(" * A gap of 16.dp, as the tokens say."))
        assertFalse(offends("val x = y // 16.dp in the design"))
    }

    @Test
    fun onlyTheTokensHoldValues() {
        val offending = sources().filter { (name, file) ->
            !exempt(file.name) && name !in pending && file.readLines().any(::offends)
        }.keys
        assertEquals("Files with sizes, colours or springs of their own: take them from the tokens", emptySet<String>(), offending)
    }

    @Test
    fun pendingFilesStillOffend() {
        val files = sources()
        val done = pending.filter { name -> files[name]?.readLines()?.none(::offends) ?: true }
        assertEquals("Files on the tokens now, or gone: take them off the pending list", emptyList<String>(), done)
    }
}
