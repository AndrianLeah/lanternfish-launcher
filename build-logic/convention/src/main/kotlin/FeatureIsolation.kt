import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.artifacts.ProjectDependency

/** A feature depends only on `:core:*` modules: fails the build on any dependency on another feature. */
internal fun Project.checkNoFeatureDependencies() {
    val found = configurations.flatMap { configuration ->
        configuration.dependencies.withType(ProjectDependency::class.java)
            .filter { it.path.startsWith(":feature:") && it.path != path }
            .map { "Feature $path depends on feature ${it.path} (${configuration.name})." }
    }
    if (found.isNotEmpty()) {
        throw GradleException(
            found.distinct().joinToString("\n") +
                "\nA feature depends only on :core:* modules. Features reach each other through LauncherNavigator, " +
                "FocusedApp and explicit intents, and register with the app through @IntoSet FeatureEntry.",
        )
    }
}
