package io.github.andrianleah.lanternfish.core.data

import io.github.andrianleah.lanternfish.core.color.Argb
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.testing.FakeAppIcons
import io.github.andrianleah.lanternfish.core.testing.FakeInstalledApps
import io.github.andrianleah.lanternfish.core.testing.FakeUsageStatsSource
import io.github.andrianleah.lanternfish.core.testing.inMemorySettingsStore
import io.github.andrianleah.lanternfish.core.testing.testApp
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class BrandColorsTest {
    @Test
    fun brandsLoadForHomeAppsAndBrokenDrawablesStayNeutral() = runTest {
        val installed = FakeInstalledApps(listOf(testApp("app.a"), testApp("app.b"), testApp("app.c")))
        val icons = FakeAppIcons().apply {
            brands.value = mapOf("app.a" to Argb(0xFF112233.toInt()), "app.c" to Argb(0xFF445566.toInt()))
            brokenBrands.value = setOf("app.b")
        }
        val settings = inMemorySettingsStore(LauncherSettings(homeApps = listOf("app.a", "app.b")))
        val catalog = CatalogStore(settings, installed, icons, FakeUsageStatsSource(), "launcher", backgroundScope)
        val home = HomeAppsStore(settings, installed, catalog, backgroundScope)

        val brands = BrandColors(home, icons, backgroundScope).brands
        // Only the home apps; the one whose drawable throws gets no brand, and the others still load.
        val loaded = brands.first { it.size == 2 }
        assertEquals(mapOf("app.a" to Argb(0xFF112233.toInt()), "app.b" to null), loaded)
    }
}
