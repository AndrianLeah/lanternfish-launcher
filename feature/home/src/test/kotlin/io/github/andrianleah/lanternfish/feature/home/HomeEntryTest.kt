package io.github.andrianleah.lanternfish.feature.home

import android.content.Context
import android.provider.Settings
import androidx.activity.FullyDrawnReporter
import androidx.activity.FullyDrawnReporterOwner
import androidx.activity.compose.LocalFullyDrawnReporterOwner
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.designsystem.components.START_SCREEN_TAG
import io.github.andrianleah.lanternfish.core.color.Argb
import io.github.andrianleah.lanternfish.core.data.BrandColors
import io.github.andrianleah.lanternfish.core.data.CatalogStore
import io.github.andrianleah.lanternfish.core.data.HomeAppsStore
import io.github.andrianleah.lanternfish.core.data.StoredSettings
import io.github.andrianleah.lanternfish.core.navigation.FocusedApp
import io.github.andrianleah.lanternfish.core.navigation.FocusedAppState
import io.github.andrianleah.lanternfish.core.navigation.HomeFocus
import io.github.andrianleah.lanternfish.core.navigation.LauncherLifecycle
import io.github.andrianleah.lanternfish.core.navigation.Screen
import io.github.andrianleah.lanternfish.core.navigation.SettingsSection
import io.github.andrianleah.lanternfish.core.settings.ClockFormat
import io.github.andrianleah.lanternfish.core.testing.FakeAppActions
import io.github.andrianleah.lanternfish.core.testing.FakeAppIcons
import io.github.andrianleah.lanternfish.core.testing.FakeInstalledApps
import io.github.andrianleah.lanternfish.core.testing.FakeLauncherUpdates
import io.github.andrianleah.lanternfish.core.testing.FakeLauncherNavigator
import io.github.andrianleah.lanternfish.core.testing.FakeUsageStatsSource
import io.github.andrianleah.lanternfish.core.testing.inMemorySettingsStore
import io.github.andrianleah.lanternfish.core.testing.testApp
import io.github.andrianleah.lanternfish.core.ui.minuteTicker
import io.github.andrianleah.lanternfish.core.update.Release
import io.github.andrianleah.lanternfish.core.update.UpdateState
import io.github.andrianleah.lanternfish.core.update.Version
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import io.github.andrianleah.lanternfish.designsystem.components.DOT_TAG
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.ZoneId
import java.time.ZonedDateTime

private const val A = "app.a"
private const val B = "app.b"
private const val C = "app.c"

/** The home as its entry shows it: where the toolbar and the Add card lead, and the focus it reports. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class HomeEntryTest {
    /** The device's animation scale, as the effects see it: the test's host does not follow the setting. */
    private val animations = object : MotionDurationScale {
        override var scaleFactor = 1f
    }

    @get:Rule
    val rule = createComposeRule(animations)

    private val navigator = FakeLauncherNavigator()
    private val focusedApp = FocusedApp()
    private val store = ViewModelStore()

    /** The stores' scope, on the main looper as the app's is; icons resolve there too. */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val settingsStore = inMemorySettingsStore()
    private val installedApps = FakeInstalledApps(listOf(testApp(A, "Alfa"), testApp(B, "Bravo"), testApp(C, "Charlie")))
    private val appIcons = FakeAppIcons()
    private val updates = FakeLauncherUpdates()
    private val appActions = FakeAppActions()

    /** Whether the home has told the system it is fully drawn. */
    private var fullyDrawn = false
    private val reporter = object : FullyDrawnReporterOwner {
        override val fullyDrawnReporter = FullyDrawnReporter(Runnable::run) { fullyDrawn = true }
    }

    @After fun tearDown() {
        store.clear()
        scope.cancel()
    }

    /** Shows the home over [home]; [asTheShell] composes it as the shell does, only while it is the screen, keeping its state. */
    private fun show(
        home: List<String>,
        asTheShell: Boolean = false,
        minutes: Flow<ZonedDateTime> = minuteTicker(),
        motion: Boolean = true,
    ) {
        runBlocking { settingsStore.update { it.copy(homeApps = home) } }
        val usage = FakeUsageStatsSource()
        val catalogStore =
            CatalogStore(settingsStore, installedApps, appIcons, usage, "launcher", scope, Dispatchers.Main.immediate)
        val homeAppsStore = HomeAppsStore(settingsStore, installedApps, catalogStore, scope)
        val brandColors = BrandColors(homeAppsStore, appIcons, scope)
        val factory = viewModelFactory {
            initializer {
                HomeViewModel(
                    homeAppsStore, brandColors, usage, appActions, StoredSettings(settingsStore, scope), LauncherLifecycle(),
                    updates, StartGate { motion },
                )
            }
        }
        val vm = ViewModelProvider(store, factory)[HomeViewModel::class.java]
        rule.setContent {
            CompositionLocalProvider(LocalFullyDrawnReporterOwner provides reporter) {
                LauncherTheme {
                    if (asTheShell) {
                        val states = rememberSaveableStateHolder()
                        val screen by navigator.screen.collectAsState()
                        if (screen == Screen.Home) states.SaveableStateProvider("home") { HomeRoute(vm, navigator, focusedApp, minutes) }
                    } else {
                        HomeRoute(vm, navigator, focusedApp, minutes)
                    }
                }
            }
        }
        rule.waitForIdle()
    }

    private fun press(key: Key) {
        rule.onRoot().performKeyInput { pressKey(key) }
        rule.waitForIdle()
    }

    private fun focused(tag: String) = rule.onNodeWithTag(tag).assertIsFocused()

    /** From the apps being read to the motion's start: the home's first frame, then calm ones. */
    private val quiet = (StartClock.CALM_FRAMES + 2) * 16L

    private fun at(hour: Int, minute: Int) =
        ZonedDateTime.of(2026, 12, 14, hour, minute, 0, 0, ZoneId.of("UTC"))

    private fun device(setting: String) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        Settings.System.putString(context.contentResolver, Settings.System.TIME_12_24, setting)
    }

    /** The clock reads the device's 12/24 setting on every tick, never once and kept. */
    @Test
    fun automaticFollowsTheDeviceSettingLive() {
        runBlocking { settingsStore.update { it.copy(clock = ClockFormat.AUTO) } }
        device("24")
        val ticker = MutableStateFlow(at(15, 4))
        show(listOf(A), minutes = ticker)
        rule.onNodeWithText("15:04").assertExists()

        device("12")
        ticker.value = at(15, 4).withSecond(1) // the same minute, a later tick
        rule.waitForIdle()
        rule.onNodeWithText("3:04").assertExists()
        rule.onNodeWithText("15:04").assertDoesNotExist()
        rule.onNodeWithText("3:04 PM").assertDoesNotExist()

        device("24")
        ticker.value = at(15, 5)
        rule.waitForIdle()
        rule.onNodeWithText("15:05").assertExists()
    }

    /** Until the apps are read the home has nothing to show: the start screen says it is coming, never a black screen. */
    @Test
    fun theStartScreenShowsUntilTheAppsAreRead() {
        val apps = installedApps.apps.value
        installedApps.apps.value = emptyList()
        show(listOf(A, B))
        rule.onNodeWithTag(START_SCREEN_TAG).assertIsDisplayed()
        rule.onNodeWithTag(HomeTags.ALL_APPS).assertDoesNotExist()

        installedApps.apps.value = apps
        rule.waitForIdle()
        rule.onNodeWithTag(START_SCREEN_TAG).assertDoesNotExist()
        focused(HomeTags.card(A))
    }

    /** Once the apps are read and the app is quiet, the beams form the fish and it opens the home: 1.6 s in all. */
    @Test
    fun onceReadyTheMotionPlaysWhole() {
        val apps = installedApps.apps.value
        installedApps.apps.value = emptyList()
        show(listOf(A, B))
        rule.mainClock.autoAdvance = false
        rule.mainClock.advanceTimeBy(3000)
        // However long the apps take, nothing moves until they are read.
        rule.onNodeWithTag(START_SCREEN_TAG).assertIsDisplayed()
        installedApps.apps.value = apps
        rule.mainClock.advanceTimeBy(quiet + 1500)
        rule.onNodeWithTag(START_SCREEN_TAG).assertExists()
        rule.mainClock.advanceTimeBy(200)
        rule.onNodeWithTag(START_SCREEN_TAG).assertDoesNotExist()
    }

    /**
     * The home has the focus as soon as it is drawn, under the start screen. A key pressed then skips the start and does
     * nothing else: the home shows at once, the focus where it put it.
     */
    @Test
    fun theHomeHasTheFocusBeforeItShowsAndAKeySkipsTheStart() {
        val apps = installedApps.apps.value
        installedApps.apps.value = emptyList()
        show(listOf(A, B))
        rule.mainClock.autoAdvance = false
        installedApps.apps.value = apps
        rule.mainClock.advanceTimeBy(300)
        rule.onNodeWithTag(START_SCREEN_TAG).assertExists()
        focused(HomeTags.card(A))
        rule.onRoot().performKeyInput { pressKey(Key.DirectionRight) }
        rule.mainClock.advanceTimeByFrame()
        rule.onNodeWithTag(START_SCREEN_TAG).assertDoesNotExist()
        focused(HomeTags.card(A))
    }

    /** TV clicks happen as OK is released: the release of an OK that skipped the start must not open the focused app. */
    @Test
    fun anOkPressedDuringTheStartSkipsItAndItsReleaseDoesNotOpenTheFocusedApp() {
        val apps = installedApps.apps.value
        installedApps.apps.value = emptyList()
        show(listOf(A, B))
        rule.mainClock.autoAdvance = false
        installedApps.apps.value = apps
        rule.mainClock.advanceTimeBy(quiet + 300)
        rule.onNodeWithTag(START_SCREEN_TAG).assertExists()
        rule.onRoot().performKeyInput { keyDown(Key.DirectionCenter) }
        rule.mainClock.advanceTimeByFrame()
        rule.onNodeWithTag(START_SCREEN_TAG).assertDoesNotExist()
        rule.mainClock.advanceTimeBy(800)
        rule.onRoot().performKeyInput { keyUp(Key.DirectionCenter) }
        rule.mainClock.advanceTimeBy(100)
        assertEquals(emptyList<String>(), appActions.launched)
        focused(HomeTags.card(A))
    }

    /** A key while the apps are still being read is the start screen's: the start then leaves by the fade, not the beams. */
    @Test
    fun aKeyDuringTheStillIsTakenByTheStartScreen() {
        val apps = installedApps.apps.value
        installedApps.apps.value = emptyList()
        show(listOf(A, B))
        rule.mainClock.autoAdvance = false
        rule.mainClock.advanceTimeBy(100)
        rule.onRoot().performKeyInput { pressKey(Key.DirectionRight) }
        rule.mainClock.advanceTimeByFrame()
        rule.onNodeWithTag(START_SCREEN_TAG).assertIsDisplayed()
        installedApps.apps.value = apps
        rule.mainClock.advanceTimeBy(400)
        rule.onNodeWithTag(START_SCREEN_TAG).assertDoesNotExist()
        focused(HomeTags.card(A))
    }

    /** On the same boot the start has no beams: once the home is drawn and the app quiet, the name fades over it. */
    @Test
    fun onTheSameBootTheHomeAppearsAfterTheStillsFade() {
        val apps = installedApps.apps.value
        installedApps.apps.value = emptyList()
        show(listOf(A, B), motion = false)
        rule.mainClock.autoAdvance = false
        installedApps.apps.value = apps
        rule.mainClock.advanceTimeBy(quiet + 100)
        rule.onNodeWithTag(START_SCREEN_TAG).assertExists()
        assertTrue(fullyDrawn)
        rule.mainClock.advanceTimeBy(250)
        rule.onNodeWithTag(START_SCREEN_TAG).assertDoesNotExist()
        focused(HomeTags.card(A))
    }

    /** Back from another screen the home is there at once: the start screen is only for the start. */
    @Test
    fun noStartScreenOnTheWayBack() {
        show(listOf(A, B), asTheShell = true)
        navigator.navigate(Screen.AllApps, HomeFocus.Card(A))
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        navigator.navigate(Screen.Home, HomeFocus.AllAppsButton)
        rule.mainClock.advanceTimeByFrame()
        rule.onNodeWithTag(START_SCREEN_TAG).assertDoesNotExist()
        rule.onNodeWithTag(HomeTags.ALL_APPS).assertExists()
    }

    /** With the device's animations off the name stays until the home is drawn and the app quiet, then the home shows. */
    @Test
    fun withMotionOffTheHomeShowsOnceTheAppIsQuiet() {
        animations.scaleFactor = 0f
        val apps = installedApps.apps.value
        installedApps.apps.value = emptyList()
        show(listOf(A, B))
        rule.onNodeWithTag(START_SCREEN_TAG).assertIsDisplayed()
        rule.mainClock.autoAdvance = false
        installedApps.apps.value = apps
        rule.mainClock.advanceTimeBy(quiet)
        rule.onNodeWithTag(START_SCREEN_TAG).assertDoesNotExist()
        focused(HomeTags.card(A))
    }

    /** The system hears the launcher is fully drawn when the home first shows, as the reveal starts. */
    @Test
    fun reportsDrawnWhenTheRevealStarts() {
        val apps = installedApps.apps.value
        installedApps.apps.value = emptyList()
        show(listOf(A, B))
        rule.mainClock.autoAdvance = false
        installedApps.apps.value = apps
        rule.mainClock.advanceTimeBy(quiet + 850)
        assertFalse(fullyDrawn)
        rule.mainClock.advanceTimeBy(200)
        assertTrue(fullyDrawn)
        rule.onNodeWithTag(START_SCREEN_TAG).assertExists()
    }

    @Test
    fun anExplicitClockIgnoresTheDevice() {
        runBlocking { settingsStore.update { it.copy(clock = ClockFormat.H24) } }
        device("12")
        show(listOf(A), minutes = MutableStateFlow(at(15, 4)))
        rule.onNodeWithText("15:04").assertExists()
    }

    @Test
    fun entryHandlesOnlyTheHome() {
        val entry = HomeEntry(navigator, focusedApp)
        assertTrue(entry.handles(Screen.Home))
        for (screen in listOf(Screen.AllApps, Screen.AddToHome, Screen.Settings(SettingsSection.HOME))) {
            assertFalse(entry.handles(screen))
        }
    }

    @Test
    fun allAppsKeepsTheFocusedCardForTheWayBack() {
        show(listOf(A, B))
        press(Key.DirectionRight)
        press(Key.DirectionUp)
        focused(HomeTags.ALL_APPS)
        press(Key.DirectionCenter)
        assertEquals(Screen.AllApps, navigator.screen.value)
        assertEquals(HomeFocus.Card(B), navigator.homeFocus.value)
    }

    @Test
    fun aRoundTripKeepsTheCurrentCard() {
        show(listOf(A, B), asTheShell = true)
        press(Key.DirectionRight)
        press(Key.DirectionUp)
        press(Key.DirectionCenter)
        // All apps shows: the home is gone meanwhile.
        rule.onNodeWithTag(HomeTags.card(B)).assertDoesNotExist()

        // Back onto the All apps button: Bravo is still the current card, so ↓ lands on it, not on Alfa.
        navigator.navigate(Screen.Home, HomeFocus.AllAppsButton)
        rule.waitForIdle()
        focused(HomeTags.ALL_APPS)
        press(Key.DirectionDown)
        focused(HomeTags.card(B))
    }

    @Test
    fun settingsKeepTheAddCardForTheWayBack() {
        show(listOf(A))
        press(Key.DirectionRight)
        focused(HomeTags.ADD)
        press(Key.DirectionUp)
        press(Key.DirectionRight)
        focused(HomeTags.SETTINGS)
        press(Key.DirectionCenter)
        assertEquals(Screen.Settings(SettingsSection.HOME), navigator.screen.value)
        assertEquals(HomeFocus.AddCard, navigator.homeFocus.value)
    }

    @Test
    fun addCardOpensAddToHome() {
        show(listOf(A))
        press(Key.DirectionRight)
        focused(HomeTags.ADD)
        press(Key.DirectionCenter)
        assertEquals(Screen.AddToHome, navigator.screen.value)
        assertEquals(HomeFocus.AddCard, navigator.homeFocus.value)
    }

    @Test
    fun focusedCardReachesFocusedApp() {
        val blue = Argb(0xFF1E88E5.toInt())
        appIcons.brands.value = mapOf(B to blue)
        show(listOf(A, B))
        assertEquals(A, focusedApp.state.value?.packageName)

        press(Key.DirectionRight)
        val focused = focusedApp.state.value
        assertEquals(B, focused?.packageName)
        assertEquals(blue, focused?.brand)
        // The card's centre in the root, once it has opened.
        val bounds = rule.onNodeWithTag(HomeTags.card(B)).fetchSemanticsNode().boundsInRoot
        assertEquals(bounds.center, focused?.centre)

        // The Add card: no app, no colour, no point.
        press(Key.DirectionRight)
        assertEquals(FocusedAppState(null, null, null), focusedApp.state.value)
    }

    @Test
    fun anUpdatePutsADotOnSettings() {
        show(listOf(A))
        rule.onNodeWithTag(DOT_TAG, useUnmergedTree = true).assertDoesNotExist()
        updates.state.value = UpdateState.Available(Release(Version(0, 2, 0), emptyList(), "u", 1))
        rule.waitForIdle()
        rule.onNodeWithTag(HomeTags.SETTINGS, useUnmergedTree = true).assert(hasAnyDescendant(hasTestTag(DOT_TAG)))
    }

    /** The current card is removed, or uninstalled, from All apps; then the home comes back, asked to focus [back]. */
    private fun comeBackWithoutAlfa(back: HomeFocus) {
        show(listOf(A, B, C), asTheShell = true)
        focused(HomeTags.card(A))
        navigator.navigate(Screen.AllApps, HomeFocus.Card(A))
        rule.waitForIdle()
        runBlocking { settingsStore.update { it.copy(homeApps = listOf(B, C)) } }
        rule.waitForIdle()
        navigator.navigate(Screen.Home, back)
        rule.waitForIdle()
    }

    @Test
    fun backFromAllAppsKeepsItsButtonWhenTheCurrentCardIsGone() {
        comeBackWithoutAlfa(HomeFocus.AllAppsButton)
        focused(HomeTags.ALL_APPS)
        press(Key.DirectionDown)
        focused(HomeTags.card(B))
    }

    @Test
    fun homeGoesToTheFirstCardWhenTheCurrentOneIsGone() {
        comeBackWithoutAlfa(HomeFocus.First)
        focused(HomeTags.card(B))
    }
}
