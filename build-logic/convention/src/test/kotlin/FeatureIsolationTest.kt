import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.testfixtures.ProjectBuilder
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** The feature convention's isolation check, on projects that Gradle's ProjectBuilder builds in memory. */
class FeatureIsolationTest {
    private val root = ProjectBuilder.builder().withName("launcher").build()

    /** The project at [path], such as `:feature:a`, with an `implementation` configuration as a module has. */
    private fun module(path: String): Project {
        val (group, name) = path.removePrefix(":").split(':')
        val parent = root.findProject(":$group") ?: ProjectBuilder.builder().withName(group).withParent(root).build()
        return ProjectBuilder.builder().withName(name).withParent(parent).build()
            .also { it.configurations.create("implementation") }
    }

    private fun Project.implementation(path: String) {
        dependencies.add("implementation", dependencies.project(mapOf("path" to path)))
    }

    @Test
    fun featureDependingOnFeatureFails() {
        val a = module(":feature:a")
        module(":feature:b")
        a.implementation(":feature:b")

        val error = assertThrows(GradleException::class.java) { a.checkNoFeatureDependencies() }
        assertTrue(error.message, "Feature :feature:a depends on feature :feature:b" in error.message.orEmpty())
    }

    @Test
    fun featureDependingOnCoreModulesPasses() {
        val a = module(":feature:a")
        module(":core:data")
        module(":core:navigation")
        a.implementation(":core:data")
        a.implementation(":core:navigation")

        a.checkNoFeatureDependencies()
    }
}
