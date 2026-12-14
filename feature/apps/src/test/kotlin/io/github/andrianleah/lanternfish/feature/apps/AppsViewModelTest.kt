package io.github.andrianleah.lanternfish.feature.apps

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.andrianleah.lanternfish.core.data.CatalogStore
import io.github.andrianleah.lanternfish.core.data.HomeAppsStore
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.testing.FakeAppActions
import io.github.andrianleah.lanternfish.core.testing.FakeAppIcons
import io.github.andrianleah.lanternfish.core.testing.FakeInstalledApps
import io.github.andrianleah.lanternfish.core.testing.FakeUsageStatsSource
import io.github.andrianleah.lanternfish.core.testing.inMemorySettingsStore
import io.github.andrianleah.lanternfish.core.testing.testApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test

private const val A = "app.a"
private const val B = "app.b"
private const val C = "app.c"

/** The app grids' state over core data's stores and the fakes, all on virtual time, icons included. */
@OptIn(ExperimentalCoroutinesApi::class)
class AppsViewModelTest {
    private val store = ViewModelStore()
    private val settingsStore = inMemorySettingsStore()
    private val installedApps = FakeInstalledApps(listOf(testApp(A, "Alfa"), testApp(B, "Bravo"), testApp(C, "Charlie")))
    private val usage = FakeUsageStatsSource()
    private val appActions = FakeAppActions()

    @Before fun setUp() {
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @After fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun test(body: suspend TestScope.() -> Unit) = runTest {
        try {
            body()
        } finally {
            store.clear()
        }
    }

    private class Stores(val catalog: CatalogStore, val homeApps: HomeAppsStore)

    /** Core data's stores over the fakes, with [settings] stored; nothing has run yet. */
    private suspend fun TestScope.stores(settings: LauncherSettings = LauncherSettings()): Stores {
        settingsStore.update { settings }
        val icons = StandardTestDispatcher(testScheduler)
        val catalogStore =
            CatalogStore(settingsStore, installedApps, FakeAppIcons(), usage, "launcher", backgroundScope, icons)
        return Stores(catalogStore, HomeAppsStore(settingsStore, installedApps, catalogStore, backgroundScope))
    }

    /** The view model over [stores], as a grid's first open creates it. */
    private fun viewModel(stores: Stores): AppsViewModel {
        val factory = viewModelFactory {
            initializer { AppsViewModel(stores.catalog, stores.homeApps, appActions) }
        }
        return ViewModelProvider(store, factory)[AppsViewModel::class.java]
    }

    /** The view model, with a collector keeping its catalogue live, and everything due run. */
    private suspend fun TestScope.start(settings: LauncherSettings = LauncherSettings()): AppsViewModel {
        val vm = viewModel(stores(settings))
        vm.catalog.onEach { }.launchIn(backgroundScope)
        runCurrent()
        return vm
    }

    private fun AppsViewModel.shown() = catalog.value.map { it.packageName }

    private suspend fun homeApps() = settingsStore.settings.first().homeApps

    @Test
    fun catalogueListsTheApps() = test {
        val vm = start(LauncherSettings(homeApps = listOf(B)))
        assertEquals(listOf(A, B, C), vm.shown())
        assertEquals(listOf(false, true, false), vm.catalog.value.map { it.onHome })
    }

    @Test
    fun aNewViewModelOpensOnTheHeldCatalogue() = test {
        val stores = stores(LauncherSettings(homeApps = listOf(B)))
        // The home has loaded, and the catalogue after it, long before a grid first opens.
        runCurrent()
        assertNotNull(stores.homeApps.homeApps.value)
        val vm = viewModel(stores)
        // Before the scheduler runs again: the grid opens full, never on "0 app" with no tile to focus.
        assertEquals(listOf(A, B, C), vm.shown())
        assertEquals(listOf(false, true, false), vm.catalog.value.map { it.onHome })
    }

    @Test
    fun addGoesThroughTheHomeStore() = test {
        val vm = start()
        vm.addToHome(C)
        vm.addToHome(A)
        runCurrent()
        assertEquals(listOf(C, A), homeApps())
        assertEquals(listOf(true, false, true), vm.catalog.value.map { it.onHome })
    }

    @Test
    fun removeGoesThroughTheHomeStore() = test {
        val vm = start(LauncherSettings(homeApps = listOf(A, B)))
        vm.removeFromHome(A)
        runCurrent()
        assertEquals(listOf(B), homeApps())
    }

    @Test
    fun launchInfoAndUninstallGoThroughTheActions() = test {
        val vm = start()
        vm.launch(A)
        vm.openAppInfo(B)
        vm.uninstall(C)
        assertEquals(listOf(A), appActions.launched)
        assertEquals(listOf(B), appActions.appInfoOpened)
        assertEquals(listOf(C), appActions.uninstalled)
    }
}
