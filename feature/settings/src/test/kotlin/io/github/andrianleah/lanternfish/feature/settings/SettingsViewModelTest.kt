package io.github.andrianleah.lanternfish.feature.settings

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.andrianleah.lanternfish.core.data.AboutInfo
import io.github.andrianleah.lanternfish.core.data.CatalogStore
import io.github.andrianleah.lanternfish.core.data.HomeAppsStore
import io.github.andrianleah.lanternfish.core.data.IconPack
import io.github.andrianleah.lanternfish.core.data.PackageEvent
import io.github.andrianleah.lanternfish.core.data.StoredSettings
import io.github.andrianleah.lanternfish.core.settings.Background
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.testing.FakeAppActions
import io.github.andrianleah.lanternfish.core.testing.FakeAppIcons
import io.github.andrianleah.lanternfish.core.testing.FakeDeviceInfo
import io.github.andrianleah.lanternfish.core.testing.FakeInstalledApps
import io.github.andrianleah.lanternfish.core.testing.FakeLauncherUpdates
import io.github.andrianleah.lanternfish.core.testing.FakeReports
import io.github.andrianleah.lanternfish.core.testing.FakeUsageStatsSource
import io.github.andrianleah.lanternfish.core.testing.inMemorySettingsStore
import io.github.andrianleah.lanternfish.core.testing.testApp
import io.github.andrianleah.lanternfish.core.icons.IconSource
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/** The settings' state over core data's stores and the fakes, all on virtual time, icons included. */
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    private val store = ViewModelStore()
    private val settingsStore = inMemorySettingsStore()
    private val installedApps = FakeInstalledApps(apps(3))
    private val appIcons = FakeAppIcons()
    private val appActions = FakeAppActions()
    private val usage = FakeUsageStatsSource()
    private val deviceInfo = FakeDeviceInfo(AboutInfo("1.0", LocalDate.of(2026, 12, 1), "Shield", "11", 2_147_483_648, 5_368_709_120, 0))

    /** [count] apps named App 00, App 01 and so on, which sort in that order; each has an icon of its own. */
    private fun apps(count: Int) = (0 until count).map { testApp("app.%02d".format(it), "App %02d".format(it)) }

    private fun icon(pkg: String) = IconSource.Letter(pkg)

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

    private fun TestScope.create(
        home: List<String> = emptyList(),
        stored: LauncherSettings = LauncherSettings(),
    ): SettingsViewModel {
        appIcons.icons.value = installedApps.apps.value.associate { it.packageName to icon(it.packageName) }
        runCurrent()
        val catalogStore = CatalogStore(
            settingsStore, installedApps, appIcons, FakeUsageStatsSource(), "launcher", backgroundScope,
            StandardTestDispatcher(testScheduler),
        )
        val homeAppsStore = HomeAppsStore(settingsStore, installedApps, catalogStore, backgroundScope)
        runBlocking { settingsStore.update { stored.copy(homeApps = home) } }
        // Loaded at app start: long before the settings open.
        val storedSettings = StoredSettings(settingsStore, backgroundScope)
        runCurrent()
        val factory = viewModelFactory {
            initializer {
                SettingsViewModel(settingsStore, storedSettings, homeAppsStore, catalogStore, appActions, deviceInfo, usage, FakeLauncherUpdates(), FakeReports())
            }
        }
        return ViewModelProvider(store, factory)[SettingsViewModel::class.java]
    }

    @Test
    fun usageAccessIsAskedAgainOnTheWayBack() = test {
        usage.access.value = false
        val vm = create()
        assertEquals(false, vm.usageAccess.value)
        vm.openUsageAccess()
        assertEquals(1, appActions.usageAccessOpened)
        usage.access.value = true
        vm.readUsageAccess()
        assertEquals(true, vm.usageAccess.value)
    }

    @Test
    fun settingsFollowTheStore() = test {
        val vm = create()
        assertEquals(LauncherSettings(), vm.settings.value)
        vm.update { it.copy(background = Background.AURORA) }
        assertEquals(Background.AURORA, vm.settings.first { it.background == Background.AURORA }.background)
        assertEquals(Background.AURORA, settingsStore.settings.first().background)
    }

    @Test
    fun settingsAreTheStoredOnesBeforeAnythingRuns() = test {
        val vm = create(stored = LauncherSettings(background = Background.AURORA, showLastUsed = false))
        // Not the defaults for a frame: the settings were loaded long before the screen opened.
        assertEquals(Background.AURORA, vm.settings.value.background)
        assertEquals(false, vm.settings.value.showLastUsed)
    }

    @Test
    fun homeCountIsTheAppsOnTheHome() = test {
        val vm = create(home = listOf("app.01", "app.02"))
        assertEquals(2, vm.homeCount.first { it == 2 })
    }

    @Test
    fun previewShowsTheHomeAppsFirst() = test {
        val vm = create(home = listOf("app.02", "app.00"))
        // The home's order, not the catalogue's; the other apps do not fill it up.
        assertEquals(listOf(icon("app.02"), icon("app.00")), vm.iconPreview.first { it.isNotEmpty() })
    }

    @Test
    fun previewTakesUpToTenIcons() = test {
        installedApps.apps.value = apps(14)
        val vm = create(home = apps(12).map { it.packageName }.reversed())
        val shown = vm.iconPreview.first { it.isNotEmpty() }
        assertEquals((11 downTo 2).map { icon("app.%02d".format(it)) }, shown)
    }

    @Test
    fun previewOfAnEmptyHomeIsTheFirstAppsOfTheCatalogue() = test {
        installedApps.apps.value = apps(14)
        val vm = create()
        assertEquals((0 until 10).map { icon("app.%02d".format(it)) }, vm.iconPreview.first { it.isNotEmpty() })
    }

    @Test
    fun aboutFollowsTheCatalogueSize() = test {
        val vm = create()
        assertEquals(deviceInfo.about.value.copy(installedApps = 3), vm.about.first { it?.installedApps == 3 })
        installedApps.apps.value = apps(5)
        assertEquals(5, vm.about.first { it?.installedApps == 5 }?.installedApps)
    }

    @Test
    fun aboutHoldsNothingBeforeTheFirstRead() = test {
        assertNull(create().about.value)
    }

    @Test
    fun iconPacksAreTheInstalledOnes() = test {
        appIcons.packs.value = listOf(IconPack("pack.a", "Pacchetto A"))
        val vm = create()
        assertEquals(listOf(IconPack("pack.a", "Pacchetto A")), vm.iconPacks.first { it.isNotEmpty() })
    }

    @Test
    fun previewRedrawsAfterPackUpdate() = test {
        // One app on the home, others only in the catalogue: both sources of the preview are covered.
        val vm = create(home = listOf("app.01"))
        assertEquals(listOf(icon("app.01")), vm.iconPreview.first { it.isNotEmpty() })

        // The icon pack in use is reinstalled with new drawables: the preview draws them, with no restart.
        appIcons.icons.value = installedApps.apps.value.associate { it.packageName to IconSource.Letter("new.${it.packageName}") }
        installedApps.send(PackageEvent(LauncherSettings.DEFAULT_ICON_PACK, uninstalled = false))
        assertEquals(listOf(IconSource.Letter("new.app.01")), vm.iconPreview.first { it != listOf(icon("app.01")) })
        assertEquals(listOf(LauncherSettings.DEFAULT_ICON_PACK), appIcons.forgotten)

        // The same with an empty home, where the preview comes from the catalogue.
        vm.update { it.copy(homeApps = emptyList()) }
        appIcons.icons.value = installedApps.apps.value.associate { it.packageName to IconSource.Letter("newer.${it.packageName}") }
        installedApps.send(PackageEvent(LauncherSettings.DEFAULT_ICON_PACK, uninstalled = false))
        assertEquals(
            listOf("app.00", "app.01", "app.02").map { IconSource.Letter("newer.$it") },
            vm.iconPreview.first { it.firstOrNull() == IconSource.Letter("newer.app.00") },
        )
    }

    @Test
    fun openSystemSettingsGoesThroughAppActions() = test {
        create().openSystemSettings()
        assertEquals(1, appActions.systemSettingsOpened)
    }
}
