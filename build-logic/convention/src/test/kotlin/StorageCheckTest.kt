import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The storage check: every preferences file comes from `preferencesFile` in `:core:data`, which may be read from any thread. */
class StorageCheckTest {
    /** The first parent of the working directory that holds `settings.gradle.kts` and `gradlew` (see LocalizationCheckTest). */
    private val root: File = generateSequence(File("").absoluteFile) { it.parentFile }
        .first { File(it, "settings.gradle.kts").isFile && File(it, "gradlew").isFile }

    /** What makes a DataStore: its factories, and the property delegate of its Android library. */
    private val makers = Regex("""\b(PreferenceDataStoreFactory|DataStoreFactory|MultiProcessDataStoreFactory|preferencesDataStore|dataStore\()""")

    private fun makesAStore(source: String) =
        source.lineSequence().any { line -> !line.trimStart().startsWith("import ") && makers.containsMatchIn(line) }

    @Test
    fun seesEveryWayToMakeAStore() {
        assertTrue(makesAStore("val s = PreferenceDataStoreFactory.create { file }"))
        assertTrue(makesAStore("val Context.s by preferencesDataStore(\"s\")"))
        assertTrue(makesAStore("val Context.s by dataStore(\"s.pb\", S)"))
        assertEquals(false, makesAStore("import androidx.datastore.preferences.core.PreferenceDataStoreFactory\nval s = preferencesFile(context, \"s\", TAG)"))
        assertEquals(false, makesAStore("class S(private val dataStore: DataStore<Preferences>)"))
    }

    @Test
    fun preferencesFilesComeFromOnePlace() {
        val sources = listOf("app", "core", "feature").flatMap { dir ->
            File(root, dir).walkTopDown().onEnter { it.name != "build" }
                .filter { it.isFile && it.extension == "kt" && "/src/main/" in it.invariantSeparatorsPath }
        }
        assertTrue("Only ${sources.size} source files found under $root", sources.size >= 100)
        val makers = sources.filter { makesAStore(it.readText()) }.map { it.name }
        assertEquals("Use preferencesFile, whose stores never hold up their other readers", listOf("PreferencesFile.kt"), makers)
    }
}
