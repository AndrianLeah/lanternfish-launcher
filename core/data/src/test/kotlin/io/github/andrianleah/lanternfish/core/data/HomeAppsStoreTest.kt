package io.github.andrianleah.lanternfish.core.data

import io.github.andrianleah.lanternfish.core.testing.FakeAppIcons
import io.github.andrianleah.lanternfish.core.testing.FakeInstalledApps
import io.github.andrianleah.lanternfish.core.testing.FakeUsageStatsSource
import io.github.andrianleah.lanternfish.core.testing.inMemorySettingsStore
import io.github.andrianleah.lanternfish.core.testing.testApp
import io.github.andrianleah.lanternfish.designsystem.components.IconSource
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

private const val A = "app.a"
private const val B = "app.b"
private const val C = "app.c"

/** Icons resolve on a real thread: the tests wait for what they expect instead of advancing virtual time. */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeAppsStoreTest {
    private val installed = FakeInstalledApps(listOf(testApp(A), testApp(B), testApp(C)))
    private val icons = FakeAppIcons()
    private val settings = inMemorySettingsStore()
    private lateinit var catalog: CatalogStore

    private suspend fun TestScope.start(home: List<String>): HomeAppsStore {
        settings.update { it.copy(homeApps = home) }
        catalog = CatalogStore(settings, installed, icons, FakeUsageStatsSource(), "launcher", backgroundScope)
        val store = HomeAppsStore(settings, installed, catalog, backgroundScope)
        // The stores' collectors start listening for package events.
        runCurrent()
        store.awaitShown(home)
        return store
    }

    /** Waits until the row shows [packages], in order. */
    private suspend fun HomeAppsStore.awaitShown(packages: List<String>): HomeApps =
        homeApps.filterNotNull().first { home -> home.apps.map { it.packageName } == packages }

    private suspend fun stored() = settings.settings.first().homeApps

    /** Sends [event] and lets the stores handle it. */
    private fun TestScope.send(event: PackageEvent) {
        installed.send(event)
        runCurrent()
    }

    /** Takes [pkg] out of the installed apps and says it changed, as an app unmounted or disabled for a while. */
    private fun TestScope.hide(pkg: String) {
        installed.apps.value = installed.apps.value.filter { it.packageName != pkg }
        send(PackageEvent(pkg, uninstalled = false))
    }

    @Test
    fun appMissingForAWhileIsHiddenButKept() = runTest {
        val store = start(listOf(A, B, C))

        hide(B)
        store.awaitShown(listOf(A, C))
        assertEquals(listOf(A, B, C), stored())

        // Back in its place once the system lists it again.
        installed.apps.value = listOf(testApp(A), testApp(B), testApp(C))
        store.awaitShown(listOf(A, B, C))
    }

    @Test
    fun onlyRealUninstallLeavesTheHome() = runTest {
        val store = start(listOf(A, B, C))

        // An update removes the old version first: the app comes back, so it stays on the home.
        hide(C)
        store.awaitShown(listOf(A, B))
        assertEquals(listOf(A, B, C), stored())

        send(PackageEvent(C, uninstalled = true))
        assertEquals(listOf(A, B), stored())
    }

    @Test
    fun moveKeepsHiddenAppInItsSlot() = runTest {
        val store = start(listOf(A, B, C))
        hide(B)
        store.awaitShown(listOf(A, C))

        store.moveShown(1, 0)
        store.awaitShown(listOf(C, A))
        assertEquals(listOf(C, B, A), stored())
    }

    @Test
    fun addAndRemoveChangeTheStoredList() = runTest {
        val store = start(listOf(A))

        store.add(C)
        store.add(C)
        store.awaitShown(listOf(A, C))
        store.remove(A)
        store.awaitShown(listOf(C))
        assertEquals(listOf(C), stored())
    }

    @Test
    fun packageChangeResolvesItsIconAgain() = runTest {
        val store = start(listOf(A, B))
        assertEquals(IconSource.Letter("a"), store.homeApps.value!!.icons[A])
        // The catalogue starts after the home and shares its icons: it resolves only the app the home has not.
        catalog.apps.filterNotNull().first()
        assertEquals(listOf(A, B, C), icons.resolved)

        // An update brings a new icon: it shows although the app list stays the same, resolved once for both.
        icons.icons.value = mapOf(B to IconSource.Letter("X"))
        send(PackageEvent(B, uninstalled = false))
        store.homeApps.filterNotNull().first { it.icons[B] == IconSource.Letter("X") }
        assertEquals(listOf(A, B, C, B), icons.resolved)
    }
}
