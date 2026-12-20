package io.github.andrianleah.lanternfish.feature.home

import io.github.andrianleah.lanternfish.core.color.Hue
import io.github.andrianleah.lanternfish.designsystem.AppColorScheme
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.andrianleah.lanternfish.core.color.Argb
import io.github.andrianleah.lanternfish.core.data.BrandColors
import io.github.andrianleah.lanternfish.core.data.CatalogStore
import io.github.andrianleah.lanternfish.core.data.HomeAppsStore
import io.github.andrianleah.lanternfish.core.data.StoredSettings
import io.github.andrianleah.lanternfish.core.navigation.LauncherLifecycle
import io.github.andrianleah.lanternfish.core.settings.ClockFormat
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.testing.FakeAppActions
import io.github.andrianleah.lanternfish.core.testing.FakeAppIcons
import io.github.andrianleah.lanternfish.core.testing.FakeInstalledApps
import io.github.andrianleah.lanternfish.core.testing.FakeLauncherUpdates
import io.github.andrianleah.lanternfish.core.testing.FakeUsageStatsSource
import io.github.andrianleah.lanternfish.core.testing.inMemorySettingsStore
import io.github.andrianleah.lanternfish.core.testing.testApp
import io.github.andrianleah.lanternfish.core.update.Release
import io.github.andrianleah.lanternfish.core.update.UpdateState
import io.github.andrianleah.lanternfish.core.update.Version
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import io.github.andrianleah.lanternfish.core.text.LastUsed
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

private const val A = "app.a"
private const val B = "app.b"
private const val C = "app.c"

/** The home's cards over core data's stores and the fakes, all on virtual time, icons included. */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private val store = ViewModelStore()
    private val settingsStore = inMemorySettingsStore()
    private val installedApps =
        FakeInstalledApps(listOf(testApp(A, "Alfa"), testApp(B, "Bravo"), testApp(C, "Charlie")))
    private val appIcons = FakeAppIcons()
    private val usage = FakeUsageStatsSource()
    private val appActions = FakeAppActions()
    private val launcherLifecycle = LauncherLifecycle()
    private val updates = FakeLauncherUpdates()

    /** The time the view model reads; a test may move it. */
    private var now = ZonedDateTime.of(2026, 12, 13, 12, 0, 0, 0, ZoneId.of("Europe/Rome"))

    @Before fun setUp() {
        // The view model's scope runs on Main: the test's scheduler drives it, as it drives the stores.
        Dispatchers.setMain(StandardTestDispatcher())
    }

    @After fun tearDown() {
        Dispatchers.resetMain()
    }

    /** Runs [body], then clears the view model: its day ticker must stop before runTest runs what is left. */
    private fun test(body: suspend TestScope.() -> Unit) = runTest {
        try {
            body()
        } finally {
            store.clear()
        }
    }

    /** The view model over the stores, with [home] stored; nothing has run yet. */
    private suspend fun TestScope.create(
        home: List<String>,
        settings: LauncherSettings = LauncherSettings(),
        gate: StartGate = StartGate { true },
    ): HomeViewModel {
        settingsStore.update { settings.copy(homeApps = home) }
        // Loaded at app start: long before the home opens.
        val currentSettings = StoredSettings(settingsStore, backgroundScope)
        runCurrent()
        val icons = StandardTestDispatcher(testScheduler)
        val catalogStore =
            CatalogStore(settingsStore, installedApps, appIcons, usage, "launcher", backgroundScope, icons)
        val homeAppsStore = HomeAppsStore(settingsStore, installedApps, catalogStore, backgroundScope)
        val brandColors = BrandColors(homeAppsStore, appIcons, backgroundScope)
        val factory = viewModelFactory {
            initializer {
                HomeViewModel(homeAppsStore, brandColors, usage, appActions, currentSettings, launcherLifecycle, updates, gate) { now }
            }
        }
        return ViewModelProvider(store, factory)[HomeViewModel::class.java]
    }

    /** The view model once everything that is due has run. */
    private suspend fun TestScope.start(home: List<String>, settings: LauncherSettings = LauncherSettings()) =
        create(home, settings).also { runCurrent() }

    private fun HomeViewModel.shown() = cards.value.map { it.packageName }

    private fun HomeViewModel.card(pkg: String) = cards.value.single { it.packageName == pkg }

    private fun at(hour: Int, minute: Int, daysAgo: Long = 0) =
        now.minusDays(daysAgo).withHour(hour).withMinute(minute).toInstant().toEpochMilli()

    @Test
    fun cardsFollowTheHomeOrder() = test {
        val vm = create(listOf(C, A, B))
        // Not ready until the cards are there: the home never shows itself empty at start.
        assertFalse(vm.ready.value)
        assertEquals(emptyList<HomeCard>(), vm.cards.value)

        runCurrent()
        assertTrue(vm.ready.value)
        assertEquals(listOf(C, A, B), vm.shown())
        assertEquals(listOf("Charlie", "Alfa", "Bravo"), vm.cards.value.map { it.label })
    }

    @Test
    fun lastUsedTextShowsWhenEachAppWasUsed() = test {
        now = now.withHour(23).withMinute(0)
        usage.lastUsed.value = mapOf(A to at(21, 47), B to at(8, 5, daysAgo = 1))
        val vm = start(listOf(A, B, C))
        assertEquals(LastUsed.Today(LocalTime.of(21, 47)), vm.card(A).lastUsed)
        assertEquals(LastUsed.Yesterday(LocalTime.of(8, 5)), vm.card(B).lastUsed)
        assertNull(vm.card(C).lastUsed)

        // With «Last used» off no card shows it.
        settingsStore.update { it.copy(showLastUsed = false) }
        runCurrent()
        assertEquals(listOf(null, null, null), vm.cards.value.map { it.lastUsed })
    }

    @Test
    fun noBrandGivesNeutralColours() = test {
        val red = Argb(0xFFE53935.toInt())
        appIcons.brands.value = mapOf(A to red, B to null)
        appIcons.brokenBrands.value = setOf(C)
        val vm = start(listOf(A, B, C))

        assertEquals(red, vm.card(A).brand)
        assertEquals(AppColorScheme(Hue.of(red)), vm.card(A).tones)
        for (pkg in listOf(B, C)) {
            assertNull(vm.card(pkg).brand)
            assertEquals(AppColorScheme.Grey, vm.card(pkg).tones)
        }
    }

    /** Starts with A on the home, last used at 21:47, and the clock at 23:59 the same day. */
    private suspend fun TestScope.startUsedTonight(): HomeViewModel {
        now = now.withHour(23).withMinute(59).withSecond(0)
        usage.lastUsed.value = mapOf(A to at(21, 47))
        val vm = start(listOf(A))
        assertEquals(LastUsed.Today(LocalTime.of(21, 47)), vm.card(A).lastUsed)
        return vm
    }

    @Test
    fun lastUsedRollsOverAtMidnight() = test {
        val vm = startUsedTonight()

        // Nothing else changes: midnight alone turns today into yesterday.
        now = now.plusMinutes(1)
        advanceTimeBy(60_000)
        runCurrent()
        assertEquals(LastUsed.Yesterday(LocalTime.of(21, 47)), vm.card(A).lastUsed)
    }

    @Test
    fun lastUsedRollsOverOnResume() = test {
        val vm = startUsedTonight()

        // Midnight passed while the device slept, which holds back the ticker: coming back shows the new day.
        now = now.plusHours(9)
        launcherLifecycle.onResume()
        runCurrent()
        assertEquals(LastUsed.Yesterday(LocalTime.of(21, 47)), vm.card(A).lastUsed)
    }

    @Test
    fun resumeRefreshesUsageEvenOffHome() = test {
        val vm = start(listOf(A))
        assertNull(vm.card(A).lastUsed)
        val reads = usage.reads

        // An app launched from All apps: the launcher resumes there, and no home is shown to ask for anything.
        // The resume alone reads the times again, once, so the home is up to date when it shows.
        usage.lastUsed.value = mapOf(A to at(11, 30))
        launcherLifecycle.onResume()
        runCurrent()
        assertEquals(reads + 1, usage.reads)
        assertEquals(LastUsed.Today(LocalTime.of(11, 30)), vm.card(A).lastUsed)
    }

    @Test
    fun moveMapsShownIndices() = test {
        // X is stored but not installed now: it is hidden from the row and keeps its slot.
        val vm = start(listOf(A, "app.x", B, C))
        assertEquals(listOf(A, B, C), vm.shown())

        vm.move(0, 2)
        runCurrent()
        assertEquals(listOf(B, "app.x", C, A), settingsStore.settings.first().homeApps)
        assertEquals(listOf(B, C, A), vm.shown())
    }

    @Test
    fun actionsReachTheAppsAndTheHomeList() = test {
        val vm = start(listOf(A, B, C))

        vm.launch(A)
        vm.openAppInfo(B)
        vm.remove(C)
        runCurrent()
        assertEquals(listOf(A), appActions.launched)
        assertEquals(listOf(B), appActions.appInfoOpened)
        assertEquals(listOf(A, B), settingsStore.settings.first().homeApps)
        assertEquals(listOf(A, B), vm.shown())
    }

    @Test
    fun clockFollowsTheSettings() = test {
        val vm = start(listOf(A), LauncherSettings(clock = ClockFormat.H12))
        assertEquals(ClockFormat.H12, vm.clock.value)

        settingsStore.update { it.copy(clock = ClockFormat.H24) }
        runCurrent()
        assertEquals(ClockFormat.H24, vm.clock.value)
    }

    @Test
    fun aNewViewModelHasTheStoredClockBeforeAnythingRuns() = test {
        val vm = create(listOf(A), LauncherSettings(clock = ClockFormat.H12))
        // Not the default for a frame: the settings were loaded at app start, long before the home opened.
        assertEquals(ClockFormat.H12, vm.clock.value)
    }

    @Test
    fun updateAvailableFollowsTheUpdater() = test {
        val vm = start(listOf(A))
        assertFalse(vm.updateAvailable.value)
        val release = Release(Version(0, 2, 0), emptyList(), "u", 1)
        for (state in listOf(UpdateState.Available(release), UpdateState.Downloading(release, 0, 1), UpdateState.InstallFailed(release))) {
            updates.state.value = state
            runCurrent()
            assertTrue(vm.updateAvailable.value)
        }
        updates.state.value = UpdateState.UpToDate
        runCurrent()
        assertFalse(vm.updateAvailable.value)
    }

    /** The gate is asked once, as the home's view model is made: a new process on the same boot gets no motion. */
    @Test
    fun startMotionComesFromTheGateAskedOnce() = test {
        var asked = 0
        val vm = create(emptyList(), gate = StartGate { asked++; false })
        assertFalse(vm.startMotion)
        assertEquals(1, asked)
    }
}
