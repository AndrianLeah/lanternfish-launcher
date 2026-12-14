import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/**
 * The translation check: every string of every module has its translation in each language the launcher ships, the
 * translations hold nothing else, keep the English placeholders and define the plural forms their language uses.
 */
class LocalizationCheckTest {
    /**
     * The languages the launcher ships besides English, as their `values` folder to the plural quantities that
     * language uses (CLDR, as lint checks them). English is `values` with one and other.
     */
    private val languages = mapOf(
        "values-it" to setOf("one", "many", "other"),
        "values-de" to setOf("one", "other"),
        "values-es" to setOf("one", "many", "other"),
        "values-fr" to setOf("one", "many", "other"),
        "values-pt" to setOf("one", "many", "other"),
        "values-nl" to setOf("one", "other"),
        "values-pl" to setOf("one", "few", "many", "other"),
        "values-ru" to setOf("one", "few", "many", "other"),
        "values-tr" to setOf("one", "other"),
        "values-ja" to setOf("other"),
        "values-ko" to setOf("other"),
        "values-zh-rCN" to setOf("other"),
    )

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

    private fun elements(file: File): List<Element> {
        if (!file.isFile) return emptyList()
        val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
        val nodes = doc.documentElement.childNodes
        return (0 until nodes.length).map { nodes.item(it) }
            .filterIsInstance<Element>()
            .filter { it.tagName == "string" || it.tagName == "plurals" }
    }

    /** The `<string>` and `<plurals>` of [file] as name to translatable. */
    private fun entries(file: File): Map<String, Boolean> =
        elements(file).associate { it.getAttribute("name") to (it.getAttribute("translatable") != "false") }

    private fun strings(module: File, folder: String) = File(module, "src/main/res/$folder/strings.xml")

    @Test
    fun everyStringHasItsTranslation() {
        val modules = modules()
        assertTrue("Only ${modules.size} string files found under $root", modules.size >= 5)
        val problems = modules.flatMap { module ->
            val name = module.relativeTo(root).path
            val english = entries(strings(module, "values"))
            val translatable = english.filterValues { it }.keys
            languages.keys.flatMap { folder ->
                val translated = entries(strings(module, folder))
                buildList {
                    (translatable - translated.keys).let { if (it.isNotEmpty()) add("$name: missing from $folder: ${it.sorted()}") }
                    (translated.keys - english.keys).let { if (it.isNotEmpty()) add("$name: only in $folder: ${it.sorted()}") }
                    translated.filterValues { !it }.keys.let {
                        if (it.isNotEmpty()) add("$name: translatable=false in $folder: ${it.sorted()}")
                    }
                    (translated.keys.intersect(english.filterValues { !it }.keys)).let {
                        if (it.isNotEmpty()) add("$name: not translatable but in $folder: ${it.sorted()}")
                    }
                }
            }
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    /** No module has strings in a language the launcher doesn't ship: it would show on some devices only. */
    @Test
    fun noOtherLanguage() {
        val problems = modules().flatMap { module ->
            File(module, "src/main/res").listFiles { f -> f.isDirectory && f.name.startsWith("values-") }.orEmpty()
                .filter { File(it, "strings.xml").isFile && it.name !in languages }
                .map { "${module.relativeTo(root).path}: ${it.name} is not one of the languages" }
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    /** The build keeps exactly English and the languages: other translations from libraries stay out. */
    @Test
    fun localeFiltersAreTheLanguages() {
        val plugin = File(root, "build-logic/convention/src/main/kotlin/AndroidApplicationConventionPlugin.kt").readText()
        val list = Regex("""localeFilters\s*\+=\s*listOf\(([^)]*)\)""").find(plugin)
        assertTrue("No localeFilters += listOf(…) in the application plugin", list != null)
        val filters = Regex("\"([^\"]+)\"").findAll(list!!.groupValues[1]).map { it.groupValues[1] }.toSet()
        assertEquals(setOf("en") + languages.keys.map { it.removePrefix("values-") }, filters)
    }

    /** Each language's `ui_language` names that language, so dates and sizes are written in it. */
    @Test
    fun uiLanguageNamesEachLanguage() {
        val ui = File(root, "core/ui")
        for (folder in languages.keys) {
            val value = elements(strings(ui, folder)).single { it.getAttribute("name") == "ui_language" }.textContent
            assertEquals(folder, folder.removePrefix("values-").substringBefore("-r"), value)
        }
    }

    /** The format placeholders of [text], sorted: `%1${'$'}s`, `%d`. */
    private fun placeholders(text: String): List<String> =
        Regex("""%(\d+\$)?[sdf]""").findAll(text).map { it.value }.sorted().toList()

    /** Every translation keeps its English placeholders, in every plural form: a lost `%d` would hide the count. */
    @Test
    fun translationsKeepThePlaceholders() {
        val problems = modules().flatMap { module ->
            val name = module.relativeTo(root).path
            val english = elements(strings(module, "values")).associateBy { it.getAttribute("name") }
            languages.keys.flatMap { folder ->
                elements(strings(module, folder)).flatMap { element ->
                    val key = element.getAttribute("name")
                    val source = english[key] ?: return@flatMap emptyList()
                    val expected = if (source.tagName == "plurals") {
                        val items = source.getElementsByTagName("item")
                        val other = (0 until items.length).map { items.item(it) as Element }
                            .single { it.getAttribute("quantity") == "other" }
                        placeholders(other.textContent)
                    } else {
                        placeholders(source.textContent)
                    }
                    val texts = if (element.tagName == "plurals") {
                        val items = element.getElementsByTagName("item")
                        (0 until items.length).map { items.item(it) as Element }
                            .map { "$key[${it.getAttribute("quantity")}]" to it.textContent }
                    } else {
                        listOf(key to element.textContent)
                    }
                    texts.mapNotNull { (where, text) ->
                        val found = placeholders(text)
                        if (found != expected) "$name $folder $where: $found, English has $expected" else null
                    }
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

    /** The plurals of [folder] whose quantities are not exactly [required]: missing ones fall back, extra ones are unused. */
    private fun checkPlurals(folder: String, required: Set<String>) {
        val plurals = modules().map { it.relativeTo(root).path to quantities(strings(it, folder)) }
        assertTrue("No plurals found in $folder under $root", plurals.sumOf { it.second.size } > 0)
        val problems = plurals.flatMap { (name, found) ->
            found.mapNotNull { (plural, defined) ->
                if (defined != required) "$name $folder: $plural has ${defined.sorted()}, the language uses ${required.sorted()}" else null
            }
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    @Test
    fun pluralsDefineTheirLanguagesForms() = languages.forEach { (folder, required) -> checkPlurals(folder, required) }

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
