package io.github.andrianleah.lanternfish.core.data

import io.github.andrianleah.lanternfish.core.apps.AppEntry
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.designsystem.components.IconSource
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class IconCacheTest {
    private fun app(pkg: String) = AppEntry(pkg, "$pkg.Main", pkg, isSystem = false, isUpdatedSystem = false)

    private val a = app("app.a")
    private val b = app("app.b")
    private val resolved = mutableListOf<String>()
    private val cache = IconCache { app, _, _ ->
        resolved += app.packageName
        IconSource.Letter(app.label.take(1))
    }

    @Test
    fun resolvesEachAppOnce() = runTest {
        cache.forApps(listOf(a, b), LauncherSettings(), Locale.ITALIAN)
        cache.forApps(listOf(a, b), LauncherSettings(), Locale.ITALIAN)
        assertEquals(listOf("app.a", "app.b"), resolved)
    }

    @Test
    fun forgetResolvesThatAppAgain() = runTest {
        cache.forApps(listOf(a, b), LauncherSettings(), Locale.ITALIAN)
        cache.forget("app.b")
        cache.forApps(listOf(a, b), LauncherSettings(), Locale.ITALIAN)
        assertEquals(listOf("app.a", "app.b", "app.b"), resolved)
    }

    @Test
    fun aNewLocaleResolvesEveryAppAgain() = runTest {
        cache.forApps(listOf(a, b), LauncherSettings(), Locale.ITALIAN)
        cache.forApps(listOf(a, b), LauncherSettings(), Locale.GERMAN)
        assertEquals(listOf("app.a", "app.b", "app.a", "app.b"), resolved)
    }

    @Test
    fun forgetCurrentPackResolvesEveryApp() = runTest {
        val withPack = LauncherSettings(iconPack = "pack.x")
        cache.forApps(listOf(a, b), withPack, Locale.ITALIAN)
        cache.forget("pack.x")
        cache.forApps(listOf(a, b), withPack, Locale.ITALIAN)
        assertEquals(listOf("app.a", "app.b", "app.a", "app.b"), resolved)
    }
}
