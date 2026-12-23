package io.github.andrianleah.lanternfish.core.data

import io.github.andrianleah.lanternfish.core.settings.AllAppsOrder
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.testing.FakeAppIcons
import io.github.andrianleah.lanternfish.core.testing.FakeInstalledApps
import io.github.andrianleah.lanternfish.core.testing.FakeUsageStatsSource
import io.github.andrianleah.lanternfish.core.testing.inMemorySettingsStore
import io.github.andrianleah.lanternfish.core.testing.testApp
import io.github.andrianleah.lanternfish.designsystem.components.IconSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

private const val OWN = "launcher"

/**
 * Icons resolve on a real thread, and the tests wait for what they expect, unless a test hands the store the test's
 * dispatcher to run on virtual time.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CatalogStoreTest {
    private val installed = FakeInstalledApps(
        listOf(
            testApp(OWN, "Launcher"),
            testApp("app.zeta", "Zeta"),
            testApp("app.alfa", "alfa"),
            testApp("app.beta", "Beta"),
            testApp("system.app", "Sistema", isSystem = true),
            testApp("other.home", "Altra home"),
        ),
        homeActivityPackages = setOf(OWN, "other.home"),
    )
    private val icons = FakeAppIcons()
    private val usage = FakeUsageStatsSource()

    private fun test(settings: LauncherSettings = LauncherSettings(), body: suspend TestScope.(CatalogStore) -> Unit) =
        runTest {
            val store = CatalogStore(inMemorySettingsStore(settings), installed, icons, usage, OWN, backgroundScope)
            // The store starts listening for package events.
            runCurrent()
            body(store)
        }

    /** The first catalogue that satisfies [condition]. */
    private suspend fun CatalogStore.await(condition: (List<CatalogApp>) -> Boolean = { true }): List<CatalogApp> =
        catalog().first(condition)

    private fun List<CatalogApp>.packages() = map { it.packageName }

    @Test
    fun localeChangeResortsEqualLabels() = test { store ->
        installed.apps.value = listOf(testApp("app.a", "\u00d6ppna"), testApp("app.b", "Zebra"), testApp("app.c", "Orso"))
        installed.locale.value = Locale.forLanguageTag("sv")
        val live = store.catalog().stateIn(backgroundScope)
        assertEquals(listOf("Orso", "Zebra", "\u00d6ppna"), live.value.map { it.label })

        // The same apps, the same list object: only the locale changes, and the running catalogue sorts again.
        installed.locale.value = Locale.GERMAN
        assertEquals(listOf("\u00d6ppna", "Orso", "Zebra"), live.first { it.first().label == "\u00d6ppna" }.map { it.label })
    }

    @Test
    fun visibleAppsInLabelOrder() = test { store ->
        // Not the launcher, not another home, not a system app; labels sorted whatever their case.
        assertEquals(listOf("app.alfa", "app.beta", "app.zeta"), store.await().packages())
    }

    @Test
    fun catalogueHidesLanternfishIconPack() = test { store ->
        // The pack has a launcher entry of its own now, and still stays out of every app grid.
        installed.apps.value = installed.apps.value + testApp(LauncherSettings.DEFAULT_ICON_PACK, "Lanternfish Icon Pack")
        assertEquals(listOf("app.alfa", "app.beta", "app.zeta"), store.await().packages())
    }

    @Test
    fun recentOrderPutsLastUsedFirst() = test(LauncherSettings(allAppsOrder = AllAppsOrder.RECENT)) { store ->
        usage.lastUsed.value = mapOf("app.zeta" to 200L, "app.beta" to 100L)
        assertEquals(listOf("app.zeta", "app.beta", "app.alfa"), store.await().packages())
    }

    @Test
    fun alphabeticalOrderNeverReadsTheUsage() = test { store ->
        // One collection kept open, as the view model keeps it while All apps shows.
        val live = store.catalog().stateIn(backgroundScope)
        assertEquals(listOf("app.alfa", "app.beta", "app.zeta"), live.value.packages())
        // Neither the first list nor a refresh waits for the 30-day usage query.
        store.refreshUsage()
        runCurrent()
        assertEquals(listOf("app.alfa", "app.beta", "app.zeta"), live.value.packages())
        assertEquals(0, usage.reads)
    }

    @Test
    fun switchingToRecentEmitsOnceWithTheUsage() = runTest {
        val settingsStore = inMemorySettingsStore()
        // A usage query that takes its time, as the real one does: the switch's first, stale emission can land.
        val slowUsage = object : UsageStatsSource {
            override fun hasAccess() = true

            override suspend fun lastUsed(): Map<String, Long> {
                delay(300)
                return mapOf("app.zeta" to 200L)
            }
        }
        // Icons on virtual time too: the query's 300 ms and everything after it pass on the test's clock.
        val iconDispatcher = StandardTestDispatcher(testScheduler)
        val store = CatalogStore(settingsStore, installed, icons, slowUsage, OWN, backgroundScope, iconDispatcher)
        val emitted = mutableListOf<List<String>>()
        val collector = launch { store.catalog().collect { emitted += it.packages() } }
        advanceUntilIdle()
        assertEquals(listOf(listOf("app.alfa", "app.beta", "app.zeta")), emitted)

        settingsStore.update { it.copy(allAppsOrder = AllAppsOrder.RECENT) }
        // Until nothing is left to run: a second, stale emission would be here.
        advanceUntilIdle()
        collector.cancel()
        // Not a Recenti list built on an empty usage first: one emission, already with the times.
        assertEquals(
            listOf(listOf("app.alfa", "app.beta", "app.zeta"), listOf("app.zeta", "app.alfa", "app.beta")),
            emitted,
        )
    }

    @Test
    fun refreshUsageReordersTheCatalogue() = test(LauncherSettings(allAppsOrder = AllAppsOrder.RECENT)) { store ->
        // One collection kept open, as the view model keeps it while All apps shows.
        val live = store.catalog().stateIn(backgroundScope)
        assertEquals(listOf("app.alfa", "app.beta", "app.zeta"), live.value.packages())

        // An app used meanwhile: the open catalogue does not read the times again by itself...
        usage.lastUsed.value = mapOf("app.zeta" to 200L)
        val reads = usage.reads
        runCurrent()
        assertEquals(listOf("app.alfa", "app.beta", "app.zeta"), live.value.packages())
        assertEquals(reads, usage.reads)

        // ...only when asked, as on every resume.
        store.refreshUsage()
        live.first { it.packages() == listOf("app.zeta", "app.alfa", "app.beta") }
    }

    @Test
    fun heldCatalogueStartsAfterTheHomeAndIsShared() = runTest {
        val settingsStore =
            inMemorySettingsStore(LauncherSettings(homeApps = listOf("app.zeta"), allAppsOrder = AllAppsOrder.RECENT))
        // Icons on virtual time: what resolves, and in which order, is up to the scheduler alone.
        val iconDispatcher = StandardTestDispatcher(testScheduler)
        val store = CatalogStore(settingsStore, installed, icons, usage, OWN, backgroundScope, iconDispatcher)
        runCurrent()
        // No home yet: nothing is built, and no icon or last-used time is read.
        assertNull(store.apps.value)
        assertEquals(emptyList<String>(), icons.resolved)
        assertEquals(0, usage.reads)

        HomeAppsStore(settingsStore, installed, store, backgroundScope)
        runCurrent()
        // The home's icon first: the catalogue started once the home had its first value.
        assertEquals(listOf("app.zeta", "app.alfa", "app.beta"), icons.resolved)
        assertEquals(listOf("app.alfa", "app.beta", "app.zeta"), store.apps.value?.packages())

        // Read by two screens at once: one pipeline, so the times are not read a second time.
        val screens = List(2) { backgroundScope.launch { store.apps.collect {} } }
        runCurrent()
        assertEquals(1, usage.reads)
        assertEquals(listOf("app.zeta", "app.alfa", "app.beta"), icons.resolved)

        // Held when no screen reads it: an app installed meanwhile is there when a grid opens.
        screens.forEach { it.cancel() }
        installed.apps.value = installed.apps.value + testApp("app.gamma", "Gamma")
        runCurrent()
        assertEquals(listOf("app.alfa", "app.beta", "app.gamma", "app.zeta"), store.apps.value?.packages())
    }

    @Test
    fun homeAppsAreMarked() = test(LauncherSettings(homeApps = listOf("app.beta"))) { store ->
        assertEquals(listOf(false, true, false), store.await().map { it.onHome })
    }

    @Test
    fun packageChangeRefreshesItsIcon() = test { store ->
        val first = store.await()
        assertEquals(IconSource.Letter("B"), first.single { it.packageName == "app.beta" }.icon)

        // An update brings a new icon: what is kept for the app is dropped and resolved again.
        icons.icons.value = mapOf("app.beta" to IconSource.Letter("X"))
        installed.send(PackageEvent("app.beta", uninstalled = false))
        store.await { list -> list.single { it.packageName == "app.beta" }.icon == IconSource.Letter("X") }
        assertEquals(listOf("app.beta"), icons.forgotten)
    }

    @Test
    fun packUpdateRefreshesEveryIcon() = test { store ->
        store.await()
        val resolvedBefore = icons.resolved.size

        // The icon pack in use is reinstalled with new drawables: every app's icon may have changed, not its own.
        icons.icons.value = mapOf(
            "app.alfa" to IconSource.Letter("1"),
            "app.beta" to IconSource.Letter("2"),
            "app.zeta" to IconSource.Letter("3"),
        )
        installed.send(PackageEvent(LauncherSettings.DEFAULT_ICON_PACK, uninstalled = false))
        store.await { list -> list.map { it.icon } == listOf("1", "2", "3").map { IconSource.Letter(it) } }

        // The pack's index and marker are dropped, and each app's icon is resolved once more.
        assertEquals(listOf(LauncherSettings.DEFAULT_ICON_PACK), icons.forgotten)
        assertEquals(listOf("app.alfa", "app.beta", "app.zeta"), icons.resolved.drop(resolvedBefore).sorted())
    }

    @Test
    fun iconPacksAskedAgainWhenAppsChange() = test { store ->
        icons.packs.value = listOf(IconPack("pack.one", "Uno"))
        val packs = store.iconPacks.stateIn(backgroundScope)
        assertEquals(listOf(IconPack("pack.one", "Uno")), packs.value)

        // A pack installed: the apps change, and the packs are asked again.
        icons.packs.value = listOf(IconPack("pack.one", "Uno"), IconPack("pack.two", "Due"))
        installed.apps.value = installed.apps.value + testApp("pack.two", "Due")
        packs.first { it.size == 2 }
    }

    @Test
    fun iconPacksUpdateWhenAPackIsInstalled() = test { store ->
        icons.packs.value = listOf(IconPack("pack.one", "Uno"))
        val packs = store.iconPacks.stateIn(backgroundScope)
        assertEquals(listOf(IconPack("pack.one", "Uno")), packs.value)

        // A pack has no launcher activity: the apps stay the same, and only its package event says it came.
        icons.packs.value = listOf(IconPack("pack.one", "Uno"), IconPack("pack.two", "Due"))
        installed.send(PackageEvent("pack.two", uninstalled = false))
        packs.first { it == listOf(IconPack("pack.one", "Uno"), IconPack("pack.two", "Due")) }
    }

    @Test
    fun iconPacksUpdateWhenAPackIsRemoved() = test { store ->
        icons.packs.value = listOf(IconPack("pack.one", "Uno"), IconPack("pack.two", "Due"))
        val packs = store.iconPacks.stateIn(backgroundScope)
        assertEquals(listOf(IconPack("pack.one", "Uno"), IconPack("pack.two", "Due")), packs.value)

        // Uninstalled while the launcher runs: the apps stay the same, and only its package event says it went.
        icons.packs.value = listOf(IconPack("pack.one", "Uno"))
        installed.send(PackageEvent("pack.two", uninstalled = true))
        packs.first { it == listOf(IconPack("pack.one", "Uno")) }
    }
}
