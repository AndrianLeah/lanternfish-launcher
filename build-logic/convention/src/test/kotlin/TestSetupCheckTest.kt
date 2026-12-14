import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/** The test setup check: Robolectric runs on Android 11's framework in every module that uses it. */
class TestSetupCheckTest {
    /** The first parent of the working directory that holds `settings.gradle.kts` and `gradlew` (see LocalizationCheckTest). */
    private val root: File = generateSequence(File("").absoluteFile) { it.parentFile }
        .first { File(it, "settings.gradle.kts").isFile && File(it, "gradlew").isFile }

    private fun modules(): List<File> {
        val dirs = listOf(File(root, "app")) +
            listOf("core", "feature").flatMap { File(root, it).listFiles { f -> f.isDirectory }.orEmpty().toList() }
        return dirs.filter { File(it, "src/test").isDirectory }.sortedBy { it.path }
    }

    private fun File.usesRobolectric(): Boolean = File(this, "src/test").walkTopDown()
        .any { it.isFile && it.extension == "kt" && it.readLines().any { line -> line.trim().startsWith("import org.robolectric") } }

    /**
     * Without `sdk=30` Robolectric runs on its newest SDK, so a test passes against a framework and ICU that Android 11
     * (the minSdk) does not have. Every module whose tests use Robolectric pins it.
     */
    @Test
    fun everyRobolectricModulePinsSdk30() {
        val modules = modules()
        val users = modules.filter { it.usesRobolectric() }
        assertTrue("Only ${users.size} Robolectric modules found under $root", users.size >= 8)
        val problems = users.mapNotNull { module ->
            val file = File(module, "src/test/resources/robolectric.properties")
            val sdk = file.takeIf { it.isFile }?.readLines()?.map { it.trim() }?.any { it == "sdk=30" } == true
            if (sdk) null else "${module.relativeTo(root).path}: src/test/resources/robolectric.properties must contain sdk=30"
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }
}
