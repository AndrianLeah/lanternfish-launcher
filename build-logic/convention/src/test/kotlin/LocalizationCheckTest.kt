import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/** The translation check: every string of every module has its Italian, and the Italian holds nothing else. */
class LocalizationCheckTest {
    /**
     * The first parent of the working directory that holds `settings.gradle.kts` and `gradlew`: `build-logic` has a
     * settings file of its own, so the wrapper tells the repository root apart.
     */
    private val root: File = generateSequence(File("").absoluteFile) { it.parentFile }
        .first { File(it, "settings.gradle.kts").isFile && File(it, "gradlew").isFile }

    /** The `src/main/res/values/strings.xml` of the app and of every core and feature module. */
    private fun modules(): List<File> {
        val dirs = listOf(File(root, "app")) +
            listOf("core", "feature").flatMap { File(root, it).listFiles { f -> f.isDirectory }.orEmpty().toList() }
        return dirs.filter { File(it, "src/main/res/values/strings.xml").isFile }.sortedBy { it.path }
    }

    /** The `<string>` and `<plurals>` of [file] as name to translatable. */
    private fun entries(file: File): Map<String, Boolean> {
        if (!file.isFile) return emptyMap()
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = doc.documentElement.childNodes
        return (0 until nodes.length).map { nodes.item(it) }
            .filterIsInstance<Element>()
            .filter { it.tagName == "string" || it.tagName == "plurals" }
            .associate { it.getAttribute("name") to (it.getAttribute("translatable") != "false") }
    }

    @Test
    fun everyStringHasItsItalian() {
        val modules = modules()
        assertTrue("Only ${modules.size} string files found under $root", modules.size >= 5)
        val problems = modules.flatMap { module ->
            val name = module.relativeTo(root).path
            val english = entries(File(module, "src/main/res/values/strings.xml"))
            val italian = entries(File(module, "src/main/res/values-it/strings.xml"))
            val translatable = english.filterValues { it }.keys
            buildList {
                (translatable - italian.keys).let { if (it.isNotEmpty()) add("$name: missing from values-it: ${it.sorted()}") }
                (italian.keys - english.keys).let { if (it.isNotEmpty()) add("$name: only in values-it: ${it.sorted()}") }
                italian.filterValues { !it }.keys.let { if (it.isNotEmpty()) add("$name: translatable=false in values-it: ${it.sorted()}") }
                (italian.keys.intersect(english.filterValues { !it }.keys)).let {
                    if (it.isNotEmpty()) add("$name: not translatable but in values-it: ${it.sorted()}")
                }
            }
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    /** The quantities each `<plurals>` of [file] defines, by name. */
    private fun quantities(file: File): Map<String, Set<String>> {
        if (!file.isFile) return emptyMap()
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val plurals = doc.getElementsByTagName("plurals")
        return (0 until plurals.length).map { plurals.item(it) as Element }.associate { plural ->
            val items = plural.getElementsByTagName("item")
            plural.getAttribute("name") to (0 until items.length).map { (items.item(it) as Element).getAttribute("quantity") }.toSet()
        }
    }

    /** How many plurals the modules define in the `values` folder [folder]. */
    private fun pluralCount(folder: String): Int =
        modules().sumOf { quantities(File(it, "src/main/res/$folder/strings.xml")).size }

    /** The modules' plurals in the `values` folder [folder] that lack a quantity of [required]. */
    private fun missingQuantities(folder: String, required: Set<String>): List<String> = modules().flatMap { module ->
        val name = module.relativeTo(root).path
        quantities(File(module, "src/main/res/$folder/strings.xml")).mapNotNull { (plural, defined) ->
            (required - defined).takeIf { it.isNotEmpty() }?.let { "$name: $plural lacks ${it.sorted()}" }
        }
    }

    private fun checkPlurals(folder: String, required: Set<String>) {
        val checked = pluralCount(folder)
        assertTrue("No plurals found in $folder under $root", checked > 0)
        val problems = missingQuantities(folder, required)
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    @Test
    fun italianPluralsDefineOneManyOther() = checkPlurals("values-it", setOf("one", "many", "other"))

    @Test
    fun englishPluralsDefineOneOther() = checkPlurals("values", setOf("one", "other"))

    /** The `*.kt` files under `src/main/kotlin` of every module with code, whether or not it has strings. */
    private fun mainSources(): List<File> {
        val dirs = listOf(File(root, "app")) +
            listOf("core", "feature").flatMap { File(root, it).listFiles { f -> f.isDirectory }.orEmpty().toList() }
        return dirs.map { File(it, "src/main/kotlin") }.filter { it.isDirectory }.sortedBy { it.path }
            .flatMap { src -> src.walkTopDown().filter { it.isFile && it.extension == "kt" }.toList() }
    }

    /**
     * The calls of `ofPattern` in [text] that pass no locale, as the 1-based line of each: `ofPattern("…")` formats
     * with the device's locale, which could put a German date next to English text.
     */
    private fun ofPatternWithoutLocale(text: String): List<Int> {
        val lines = mutableListOf<Int>()
        var from = 0
        while (true) {
            val at = text.indexOf("ofPattern(", from)
            if (at < 0) return lines
            var depth = 0
            var arguments = 1
            var i = at + "ofPattern".length
            do {
                when (text[i]) {
                    '(', '[', '{' -> depth++
                    ')', ']', '}' -> depth--
                    ',' -> if (depth == 1) arguments++
                }
                i++
            } while (depth > 0 && i < text.length)
            // A trailing comma before the closing parenthesis does not add an argument.
            if (text.substring(at, i).trimEnd(')').trimEnd().endsWith(",")) arguments--
            if (arguments < 2) lines += text.substring(0, at).count { it == '\n' } + 1
            from = at + 1
        }
    }

    /**
     * Main code never fixes a language or leaves one to the device: texts follow the language shown and A to Z
     * follows the device's, so a constant such as `Locale.ITALIAN`, a literal tag or an `ofPattern` with no locale
     * would show one language on every device or the wrong one on some. `Locale.ROOT` is allowed: a debug log uses it.
     */
    @Test
    fun noFixedLocaleInMainCode() {
        val sources = mainSources()
        assertTrue("Only ${sources.size} main sources found under $root", sources.size >= 50)
        // The modules without strings are scanned too: the ones that fix a locale most easily.
        for (name in listOf("AppCatalog.kt", "ClockText.kt", "ScreensaverContent.kt", "AppRepository.kt")) {
            assertTrue("$name was not scanned", sources.any { it.name == name })
        }
        val fixed = Regex("""\bLocale\.(?!ROOT\b)[A-Z_]+\b|\bLocale\s*\(\s*"|\bLocale\.forLanguageTag\s*\(\s*"""")
        val problems = sources.flatMap { file ->
            val name = file.relativeTo(root).path
            val text = file.readText()
            file.readLines().mapIndexedNotNull { i, line ->
                if (fixed.containsMatchIn(line)) "$name:${i + 1}: ${line.trim()}" else null
            } + ofPatternWithoutLocale(text).map { "$name:$it: ofPattern with no locale" }
        }
        assertTrue("A fixed or implicit locale in main code:\n" + problems.joinToString("\n"), problems.isEmpty())
    }
}
