package io.github.andrianleah.lanternfish.feature.settings

import androidx.activity.ComponentActivity
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.core.data.CatalogStore
import io.github.andrianleah.lanternfish.core.data.HomeAppsStore
import io.github.andrianleah.lanternfish.core.data.StoredSettings
import io.github.andrianleah.lanternfish.core.navigation.HomeFocus
import io.github.andrianleah.lanternfish.core.navigation.Screen
import io.github.andrianleah.lanternfish.core.navigation.SettingsSection
import io.github.andrianleah.lanternfish.core.screensaver.Photo
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.testing.FakeAppActions
import io.github.andrianleah.lanternfish.core.testing.FakeAppIcons
import io.github.andrianleah.lanternfish.core.testing.FakeDeviceInfo
import io.github.andrianleah.lanternfish.core.testing.FakeInstalledApps
import io.github.andrianleah.lanternfish.core.testing.FakeLauncherUpdates
import io.github.andrianleah.lanternfish.core.testing.FakeLauncherNavigator
import io.github.andrianleah.lanternfish.core.testing.FakePhotos
import io.github.andrianleah.lanternfish.core.testing.FakeSystemScreensaver
import io.github.andrianleah.lanternfish.core.testing.FakeUsageStatsSource
import io.github.andrianleah.lanternfish.core.testing.inMemorySettingsStore
import io.github.andrianleah.lanternfish.core.testing.testApp
import io.github.andrianleah.lanternfish.core.update.Release
import io.github.andrianleah.lanternfish.core.update.UpdateState
import io.github.andrianleah.lanternfish.core.update.Version
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The settings as their entry shows them: where Back leads, what the sections keep, and the actions it wires. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class SettingsEntryTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val navigator = FakeLauncherNavigator()
    private val store = ViewModelStore()

    /** The stores' scope, on the main looper as the app's is; icons resolve there too. */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val settingsStore = inMemorySettingsStore()
    private val installedApps = FakeInstalledApps(listOf(testApp("app.a", "Alfa"), testApp("app.b", "Bravo")))
    private val appActions = FakeAppActions()
    private val appIcons = FakeAppIcons()
    private val updates = FakeLauncherUpdates()

    /** A folder with a photo: an empty one hides Start now. */
    private val photos = FakePhotos(indexed = listOf(Photo(1, "content://photo/1", 1920, 1080, null)))

    @After fun tearDown() {
        store.clear()
        scope.cancel()
    }

    private fun show(section: SettingsSection) {
        val catalogStore = CatalogStore(
            settingsStore, installedApps, appIcons, FakeUsageStatsSource(), "launcher", scope, Dispatchers.Main.immediate,
        )
        val homeAppsStore = HomeAppsStore(settingsStore, installedApps, catalogStore, scope)
        val factory = viewModelFactory {
            initializer { SettingsViewModel(
                    settingsStore, StoredSettings(settingsStore, scope), homeAppsStore, catalogStore, appActions, FakeDeviceInfo(),
                    updates,
                ) }
            initializer { ScreensaverSettingsViewModel(photos, FakeSystemScreensaver(), appActions, Dispatchers.Main.immediate) }
        }
        val provider = ViewModelProvider(store, factory)
        val screen = Screen.Settings(section)
        navigator.screen.value = screen
        rule.setContent {
            LauncherTheme {
                SettingsRoute(
                    screen,
                    provider[SettingsViewModel::class.java],
                    provider[ScreensaverSettingsViewModel::class.java],
                    navigator,
                )
            }
        }
        rule.waitForIdle()
    }

    private fun press(key: Key) {
        rule.onRoot().performKeyInput { pressKey(key) }
        rule.waitForIdle()
    }

    @Test
    fun entryHandlesOnlyTheSettings() {
        val entry = SettingsEntry(navigator)
        for (section in SettingsSection.entries) assertTrue(entry.handles(Screen.Settings(section)))
        for (screen in listOf(Screen.Home, Screen.AllApps, Screen.AddToHome)) assertFalse(entry.handles(screen))
    }

    @Test
    fun backFromTheSidebarReturnsToTheSettingsButton() {
        show(SettingsSection.HOME)
        rule.onNodeWithTag(SettingsTags.section(SettingsSection.HOME)).assertIsFocused()
        rule.pressBackKey()
        assertEquals(Screen.Home, navigator.screen.value)
        assertEquals(HomeFocus.SettingsButton, navigator.homeFocus.value)
    }

    @Test
    fun movingToAnotherSectionKeepsTheStoredHomeFocus() {
        navigator.homeFocus.value = HomeFocus.Card("app.b")
        show(SettingsSection.HOME)
        press(Key.DirectionDown)
        assertEquals(Screen.Settings(SettingsSection.BACKGROUND), navigator.screen.value)
        assertEquals(HomeFocus.Card("app.b"), navigator.homeFocus.value)
    }

    @Test
    fun theDeviceSettingsEntryOpensTheSystemSettings() {
        show(SettingsSection.HOME)
        repeat(5) { press(Key.DirectionDown) }
        rule.onNodeWithTag(SettingsTags.DEVICE_SETTINGS).assertIsFocused()
        press(Key.DirectionCenter)
        assertEquals(1, appActions.systemSettingsOpened)
    }

    @Test
    fun openPackRowLaunchesThePack() {
        // The pack is installed: the catalogue's packs have it, and the row sits above Icon pack.
        appIcons.packs.value = listOf(LauncherSettings.DEFAULT_ICON_PACK to "Lanternfish Icon Pack")
        show(SettingsSection.ICONS)
        press(Key.DirectionRight)
        rule.onNodeWithTag(SettingsTags.OPEN_PACK).assertIsFocused()
        press(Key.DirectionCenter)
        assertEquals(listOf(LauncherSettings.DEFAULT_ICON_PACK), appActions.launchedPackages)
    }

    @Test
    fun startNowGoesThroughTheScreensaverViewModel() {
        show(SettingsSection.SCREENSAVER)
        press(Key.DirectionRight)
        // ↑ from the first row of Screensaver goes around to the last one: Start now.
        press(Key.DirectionUp)
        rule.onNodeWithTag(SettingsTags.START_NOW).assertIsFocused()
        press(Key.DirectionCenter)
        assertEquals(1, appActions.screensaverStarts)
    }

    @Test
    fun theUpdatesSheetReachesTheUpdater() {
        show(SettingsSection.ABOUT)
        press(Key.DirectionRight)
        press(Key.DirectionCenter)
        rule.onNodeWithTag(SettingsTags.UPDATE_STEP).assertIsFocused()
        press(Key.DirectionCenter)
        val release = Release(Version(0, 2, 0), emptyList(), "u", 1)
        updates.state.value = UpdateState.Available(release)
        rule.waitForIdle()
        press(Key.DirectionCenter)
        updates.state.value = UpdateState.NeedsPermission(release)
        rule.waitForIdle()
        press(Key.DirectionCenter)
        assertEquals(listOf("check", "install", "allow"), updates.calls)
    }
}
