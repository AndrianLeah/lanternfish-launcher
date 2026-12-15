package io.github.andrianleah.lanternfish.feature.settings

import android.os.SystemClock
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.andrianleah.lanternfish.core.data.AboutInfo
import io.github.andrianleah.lanternfish.core.navigation.SettingsSection
import io.github.andrianleah.lanternfish.core.settings.Background
import io.github.andrianleah.lanternfish.core.settings.ClockFormat
import io.github.andrianleah.lanternfish.core.settings.HomeLayout
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.update.Release
import io.github.andrianleah.lanternfish.core.update.UpdateState
import io.github.andrianleah.lanternfish.core.update.Version
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import io.github.andrianleah.lanternfish.designsystem.components.DOT_TAG
import io.github.andrianleah.lanternfish.designsystem.components.IconSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import java.time.LocalDate
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class SettingsScreenTest {
    private companion object {
        const val NO_PACK_DESCRIPTION =
            "No pack installed: install Lanternfish Icon Pack to get the launcher’s icons."
    }

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    /** Like a TV: without touch, the system itself gives focus to the first thing on screen when the focused one leaves. */
    @Before fun noTouch() = InstrumentationRegistry.getInstrumentation().setInTouchMode(false)

    private var section by mutableStateOf(SettingsSection.HOME)
    private var settings by mutableStateOf(LauncherSettings())
    private var packs by mutableStateOf(emptyList<Pair<String, String>>())
    private var signal by mutableIntStateOf(0)
    private val sections = mutableListOf<SettingsSection>()
    private var updates = 0
    private var deviceSettingsCalls = 0
    private var packOpens = 0
    private var backs = 0
    private var update: UpdateState by mutableStateOf(UpdateState.NotChecked)
    private var packUpdate: String? by mutableStateOf(null)
    private val updateCalls = mutableListOf<String>()
    private val updateActions = UpdateActions(
        check = { updateCalls += "check" },
        install = { updateCalls += "install" },
        allow = { updateCalls += "allow" },
    )
    private val release = Release(Version(0, 2, 0), listOf("Updates from inside the launcher", "Icon pack updates"), "u", 2_936_013)

    private var about: AboutInfo? by mutableStateOf<AboutInfo?>(AboutInfo(
        versionName = "0.1.0",
        updated = LocalDate.of(2026, 12, 1),
        model = "SHIELD Android TV",
        androidVersion = "11",
        freeBytes = 687_865_856,
        totalBytes = 5_368_709_120,
        installedApps = 15,
    ))

    /** Like the view model: the section and the settings follow the callbacks. */
    private fun show(start: SettingsSection = SettingsSection.HOME) {
        section = start
        rule.setContent {
            LauncherTheme {
                SettingsScreen(
                    section = section,
                    state = SettingsUiState(
                        settings = settings,
                        iconPacks = packs,
                        about = about,
                        iconPreview = listOf(IconSource.Letter("A"), IconSource.Letter("B")),
                        homeCount = 5,
                        update = update,
                        packUpdate = packUpdate,
                    ),
                    homeSignal = signal,
                    onSection = {
                        sections += it
                        section = it
                    },
                    onUpdate = { transform ->
                        updates++
                        settings = transform(settings)
                    },
                    onDeviceSettings = { deviceSettingsCalls++ },
                    onOpenPack = { packOpens++ },
                    updateActions = updateActions,
                    onBack = { backs++ },
                    screensaver = {
                        SectionScreensaver(
                            state = ScreensaverSectionState(settings, PhotoFolder.Ready(3), 600_000L, canWriteSystem = true),
                            onUpdate = { transform -> settings = transform(settings) },
                            onRequestPermission = {},
                            onRescan = {},
                            onSetDelay = {},
                            onStartNow = {},
                        )
                    },
                )
            }
        }
        rule.waitForIdle()
    }

    private fun press(key: Key) {
        rule.onRoot().performKeyInput { pressKey(key) }
        rule.waitForIdle()
    }

    private fun focused(tag: String) = rule.onNodeWithTag(tag).assertIsFocused()

    private fun title(text: String) = rule.onNodeWithTag(SettingsTags.TITLE).assertTextEquals(text)

    private fun option(label: String) = rule.onNodeWithTag(SettingsTags.option(label))

    /** From the Home section's sidebar item, opens Clock format. */
    private fun openClockPicker() {
        press(Key.DirectionRight)
        // Layout, Last used, then the clock.
        press(Key.DirectionDown)
        press(Key.DirectionDown)
        focused(SettingsTags.CLOCK)
        press(Key.DirectionCenter)
    }

    @Test
    fun sidebarFocusSwitchesSection() {
        show()
        focused(SettingsTags.section(SettingsSection.HOME))
        title("Home")
        press(Key.DirectionDown)
        focused(SettingsTags.section(SettingsSection.BACKGROUND))
        title("Background")
        press(Key.DirectionDown)
        title("Icons")
        press(Key.DirectionDown)
        title("Screensaver")
        rule.onNodeWithText("Photos come from the Pictures/Lanternfish folder on this device.").assertIsDisplayed()
        press(Key.DirectionDown)
        title("About")
        // The device settings are an action, not a section.
        press(Key.DirectionDown)
        focused(SettingsTags.DEVICE_SETTINGS)
        title("About")
        assertEquals(
            listOf(SettingsSection.BACKGROUND, SettingsSection.ICONS, SettingsSection.SCREENSAVER, SettingsSection.ABOUT),
            sections,
        )
    }

    @Test
    @Config(qualifiers = "it-rIT-w960dp-h540dp-xhdpi")
    fun italianDeviceShowsItalian() {
        show()
        val names = listOf("Home", "Sfondo", "Icone", "Salvaschermo", "Informazioni")
        SettingsSection.entries.zip(names).forEach { (section, name) ->
            rule.onNodeWithTag(SettingsTags.section(section)).assertTextContains(name)
        }
        rule.onNodeWithTag(SettingsTags.DEVICE_SETTINGS).assertTextContains("Impostazioni del dispositivo")
    }

    @Test
    fun rightEntersRowsLeftReturns() {
        settings = LauncherSettings(background = Background.MATRIX)
        show()
        // Apps on home is read-only, so the first row to take focus is the next one: Layout.
        press(Key.DirectionRight)
        focused(SettingsTags.LAYOUT)
        press(Key.DirectionDown)
        press(Key.DirectionDown)
        press(Key.DirectionDown)
        press(Key.DirectionDown)
        focused(SettingsTags.SYSTEM_APPS)
        // The selected section, not the sidebar item beside the row.
        press(Key.DirectionLeft)
        focused(SettingsTags.section(SettingsSection.HOME))
        press(Key.DirectionRight)
        focused(SettingsTags.LAYOUT)
        assertTrue(sections.isEmpty())
        // In Background the first row is the backgrounds, entered on the selected one, not the nearest.
        press(Key.DirectionLeft)
        press(Key.DirectionDown)
        press(Key.DirectionRight)
        focused(SettingsTags.background(Background.MATRIX))
        // OK on a section enters its rows too.
        press(Key.DirectionLeft)
        press(Key.DirectionLeft)
        press(Key.DirectionLeft)
        press(Key.DirectionLeft)
        focused(SettingsTags.section(SettingsSection.BACKGROUND))
        press(Key.DirectionCenter)
        focused(SettingsTags.background(Background.MATRIX))
        assertEquals(listOf(SettingsSection.BACKGROUND), sections)
    }

    @Test
    fun pickerSelectsAndCloses() {
        show()
        openClockPicker()
        focused(SettingsTags.option("Automatic"))
        press(Key.DirectionDown)
        press(Key.DirectionDown)
        focused(SettingsTags.option("12-hour"))
        press(Key.DirectionCenter)
        assertEquals(ClockFormat.H12, settings.clock)
        option("12-hour").assertDoesNotExist()
        focused(SettingsTags.CLOCK)
        rule.onNodeWithTag(SettingsTags.CLOCK).assertTextContains("12-hour")
    }

    @Test
    fun columnsShowOnlyInTheGrid() {
        show()
        rule.onNodeWithTag(SettingsTags.LAYOUT).assertTextContains("Row")
        rule.onNodeWithTag(SettingsTags.COLUMNS).assertDoesNotExist()
        press(Key.DirectionRight)
        focused(SettingsTags.LAYOUT)
        press(Key.DirectionCenter)
        press(Key.DirectionDown)
        focused(SettingsTags.option("Grid"))
        press(Key.DirectionCenter)
        assertEquals(HomeLayout.GRID, settings.homeLayout)
        rule.onNodeWithTag(SettingsTags.COLUMNS).assertTextContains("6")
    }

    @Test
    fun columnsPickerStoresTheCount() {
        settings = LauncherSettings(homeLayout = HomeLayout.GRID)
        show()
        press(Key.DirectionRight)
        press(Key.DirectionDown)
        focused(SettingsTags.COLUMNS)
        press(Key.DirectionCenter)
        focused(SettingsTags.option("6"))
        press(Key.DirectionDown)
        press(Key.DirectionDown)
        focused(SettingsTags.option("8"))
        press(Key.DirectionCenter)
        assertEquals(8, settings.gridColumns)
        rule.onNodeWithTag(SettingsTags.COLUMNS).assertTextContains("8")
    }

    @Test
    fun pickerKeepsFocusInside() {
        show()
        openClockPicker()
        // Up and Down wrap at the ends (pickerFocusWrapsAround); Left and Right never leave the sheet.
        press(Key.DirectionLeft)
        focused(SettingsTags.option("Automatic"))
        press(Key.DirectionDown)
        press(Key.DirectionRight)
        focused(SettingsTags.option("24-hour"))
        assertTrue(sections.isEmpty())
    }

    @Test
    fun pickerFocusWrapsAround() {
        show()
        openClockPicker()
        focused(SettingsTags.option("Automatic"))
        press(Key.DirectionUp)
        focused(SettingsTags.option("12-hour"))
        press(Key.DirectionDown)
        focused(SettingsTags.option("Automatic"))
        assertTrue(sections.isEmpty())
    }

    @Test
    fun backFromPickerKeepsValue() {
        show()
        openClockPicker()
        press(Key.DirectionDown)
        rule.pressBackKey()
        option("12-hour").assertDoesNotExist()
        assertEquals(ClockFormat.AUTO, settings.clock)
        assertEquals(0, updates)
        focused(SettingsTags.CLOCK)
        assertEquals(0, backs)
    }

    @Test
    fun backOnTheDispatcherFromPickerKeepsValue() {
        show()
        openClockPicker()
        press(Key.DirectionDown)
        rule.pressBackOnDispatcher()
        option("12-hour").assertDoesNotExist()
        assertEquals(ClockFormat.AUTO, settings.clock)
        assertEquals(0, updates)
        focused(SettingsTags.CLOCK)
        assertEquals(0, backs)
    }

    @Test
    fun backgroundRowsHiddenWhenBlack() {
        show(SettingsSection.BACKGROUND)
        rule.onNodeWithTag(SettingsTags.INTENSITY).assertDoesNotExist()
        rule.onNodeWithTag(SettingsTags.TINT).assertDoesNotExist()
        // → lands on the selected background.
        press(Key.DirectionRight)
        focused(SettingsTags.background(Background.BLACK))
        press(Key.DirectionRight)
        focused(SettingsTags.background(Background.AURORA))
        press(Key.DirectionCenter)
        assertEquals(Background.AURORA, settings.background)
        rule.onNodeWithTag(SettingsTags.INTENSITY).assertIsDisplayed()
        rule.onNodeWithTag(SettingsTags.TINT).assertIsDisplayed()
        press(Key.DirectionLeft)
        press(Key.DirectionCenter)
        assertEquals(Background.BLACK, settings.background)
        rule.onNodeWithTag(SettingsTags.INTENSITY).assertDoesNotExist()
        rule.onNodeWithTag(SettingsTags.TINT).assertDoesNotExist()
    }

    @Test
    fun iconPackPickerListsInstalledPacks() {
        show(SettingsSection.ICONS)
        press(Key.DirectionRight)
        focused(SettingsTags.ICON_PACK)
        press(Key.DirectionCenter)
        focused(SettingsTags.option("None"))
        rule.onNodeWithText(NO_PACK_DESCRIPTION).assertIsDisplayed()
        rule.pressBackKey()

        packs = listOf("test.pack.one" to "Pacchetto Uno")
        rule.waitForIdle()
        press(Key.DirectionCenter)
        rule.onNodeWithText(NO_PACK_DESCRIPTION).assertDoesNotExist()
        press(Key.DirectionDown)
        focused(SettingsTags.option("Pacchetto Uno"))
        press(Key.DirectionCenter)
        assertEquals("test.pack.one", settings.iconPack)
        rule.onNodeWithTag(SettingsTags.ICON_PACK).assertTextContains("Pacchetto Uno")
    }

    @Test
    fun openPackRowFollowsInstalledPacks() {
        show(SettingsSection.ICONS)
        // The pack is not installed: no row, and nothing crashes.
        rule.onNodeWithTag(SettingsTags.OPEN_PACK).assertDoesNotExist()

        packs = listOf(LauncherSettings.DEFAULT_ICON_PACK to "Lanternfish Icon Pack")
        rule.waitForIdle()
        rule.onNodeWithTag(SettingsTags.OPEN_PACK).assertIsDisplayed()
        rule.onNodeWithText("Open Lanternfish Icon Pack").assertIsDisplayed()
        rule.onNodeWithText("The icons, the ones still to draw and the requests.").assertIsDisplayed()

        // Uninstalled while the settings are open: the row goes away.
        packs = emptyList()
        rule.waitForIdle()
        rule.onNodeWithTag(SettingsTags.OPEN_PACK).assertDoesNotExist()

        // Another pack alone does not show it.
        packs = listOf("test.pack.one" to "Pacchetto Uno")
        rule.waitForIdle()
        rule.onNodeWithTag(SettingsTags.OPEN_PACK).assertDoesNotExist()
    }

    @Test
    fun noStyleRow() {
        show(SettingsSection.ICONS)
        rule.onNodeWithTag("settings.iconStyle").assertDoesNotExist()
        rule.onNodeWithText("Stile").assertDoesNotExist()
        rule.onNodeWithTag(SettingsTags.ICON_PACK).assertIsDisplayed()
        rule.onNodeWithTag(SettingsTags.MISSING_ICON).assertIsDisplayed()
    }

    @Test
    fun choosingNoneStoresEmpty() {
        packs = listOf("test.pack.one" to "Pacchetto Uno")
        settings = settings.copy(iconPack = "test.pack.one")
        show(SettingsSection.ICONS)
        press(Key.DirectionRight)
        focused(SettingsTags.ICON_PACK)
        press(Key.DirectionCenter)
        press(Key.DirectionUp)
        focused(SettingsTags.option("None"))
        press(Key.DirectionCenter)
        assertEquals(LauncherSettings.NO_ICON_PACK, settings.iconPack)
        assertEquals("", settings.iconPack)
    }

    @Test
    fun uninstalledPackShowsNone() {
        // The stored pack is the default one, and it is not installed.
        packs = listOf("test.pack.one" to "Pacchetto Uno")
        show(SettingsSection.ICONS)
        assertEquals(LauncherSettings.DEFAULT_ICON_PACK, settings.iconPack)
        rule.onNodeWithTag(SettingsTags.ICON_PACK).assertTextContains("None")
        press(Key.DirectionRight)
        press(Key.DirectionCenter)
        focused(SettingsTags.option("None"))
    }

    @Test
    fun emptyStateSuggestsThePack() {
        show(SettingsSection.ICONS)
        press(Key.DirectionRight)
        press(Key.DirectionCenter)
        rule.onNodeWithText(NO_PACK_DESCRIPTION).assertIsDisplayed()
    }

    @Test
    fun licencesNoLongerCreditSimpleIcons() {
        show(SettingsSection.ABOUT)
        press(Key.DirectionRight)
        press(Key.DirectionDown)
        press(Key.DirectionDown)
        focused(SettingsTags.LICENSES)
        press(Key.DirectionCenter)
        rule.onNodeWithText("Code: AndroidX and Kotlin, Apache 2.0.", substring = true).assertIsDisplayed()
        rule.onNodeWithText("Simple Icons", substring = true).assertDoesNotExist()
    }

    @Test
    fun licencesNameTheLaunchersOwnLicence() {
        show(SettingsSection.ABOUT)
        press(Key.DirectionRight)
        press(Key.DirectionDown)
        press(Key.DirectionDown)
        focused(SettingsTags.LICENSES)
        press(Key.DirectionCenter)
        rule.onNodeWithText("Lanternfish Launcher: free software under the GNU GPL 3.0.", substring = true).assertIsDisplayed()
    }

    @Test
    fun licensesSheetHoldsFocusUntilBack() {
        show(SettingsSection.ABOUT)
        rule.onNodeWithText("656 MB of 5 GB").assertIsDisplayed()
        press(Key.DirectionRight)
        press(Key.DirectionDown)
        press(Key.DirectionDown)
        focused(SettingsTags.LICENSES)
        press(Key.DirectionCenter)
        rule.onNodeWithText("Code: AndroidX and Kotlin, Apache 2.0.", substring = true).assertIsDisplayed()
        press(Key.DirectionLeft)
        press(Key.DirectionUp)
        press(Key.DirectionDown)
        // Next and Previous follow the order of the screen, not its geometry.
        press(Key.Tab)
        rule.onNodeWithTag(SettingsTags.LICENSES).assertIsNotFocused()
        rule.onNodeWithTag(SettingsTags.section(SettingsSection.ABOUT)).assertIsNotFocused()
        rule.pressBackKey()
        rule.onNodeWithText("Code: AndroidX and Kotlin, Apache 2.0.", substring = true).assertDoesNotExist()
        focused(SettingsTags.LICENSES)
        assertEquals(0, backs)
        assertTrue(sections.isEmpty())
    }

    @Test
    fun deviceSettingsEntryCallsCallback() {
        show()
        repeat(5) { press(Key.DirectionDown) }
        focused(SettingsTags.DEVICE_SETTINGS)
        press(Key.DirectionCenter)
        assertEquals(1, deviceSettingsCalls)
        assertEquals(0, backs)
    }

    @Test
    fun homeSignalClosesPicker() {
        show()
        openClockPicker()
        focused(SettingsTags.option("Automatic"))
        signal++
        rule.waitForIdle()
        option("Automatic").assertDoesNotExist()
        focused(SettingsTags.CLOCK)
        assertEquals(0, updates)
    }

    @Test
    fun sectionChangeFromOutsideClosesSheetAndMovesSidebarFocus() {
        show()
        openClockPicker()
        focused(SettingsTags.option("Automatic"))
        // What the system's screensaver settings do through MainActivity while the picker is open.
        section = SettingsSection.SCREENSAVER
        rule.waitForIdle()
        option("Automatic").assertDoesNotExist()
        title("Screensaver")
        focused(SettingsTags.section(SettingsSection.SCREENSAVER))
        // → enters Screensaver on its first row.
        press(Key.DirectionRight)
        focused(SettingsTags.FOLDER)
        press(Key.DirectionLeft)
        focused(SettingsTags.section(SettingsSection.SCREENSAVER))
        assertTrue(sections.isEmpty())
        assertEquals(0, updates)
    }

    @Test
    fun sectionChangeFromOutsideMovesSidebarFocus() {
        show()
        focused(SettingsTags.section(SettingsSection.HOME))
        section = SettingsSection.SCREENSAVER
        rule.waitForIdle()
        focused(SettingsTags.section(SettingsSection.SCREENSAVER))
        // From a row of another section too.
        press(Key.DirectionUp)
        press(Key.DirectionUp)
        press(Key.DirectionRight)
        focused(SettingsTags.background(Background.BLACK))
        section = SettingsSection.ABOUT
        rule.waitForIdle()
        focused(SettingsTags.section(SettingsSection.ABOUT))
        title("About")
        rule.pressBackKey()
        assertEquals(1, backs)
        assertEquals(listOf(SettingsSection.ICONS, SettingsSection.BACKGROUND), sections)
    }

    @Test
    fun aboutShowsNoPlaceholderBeforeTheRead() {
        val read = about
        about = null
        show(SettingsSection.ABOUT)
        for (placeholder in listOf("January 1970", "Android", "0 MB", "0.0 GB")) {
            rule.onAllNodesWithText(placeholder, substring = true).assertCountEquals(0)
        }
        rule.onNodeWithText("656 MB of 5 GB").assertDoesNotExist()
        about = read
        rule.waitForIdle()
        rule.onNodeWithText("0.1.0", substring = true).assertIsDisplayed()
        rule.onNodeWithText("656 MB of 5 GB").assertIsDisplayed()
        rule.onNodeWithText("SHIELD Android TV · Android 11").assertIsDisplayed()
    }

    @Test
    fun backFromSidebarCallsOnBack() {
        show()
        press(Key.DirectionRight)
        focused(SettingsTags.LAYOUT)
        // Back from a row goes to the sidebar first.
        rule.pressBackKey()
        focused(SettingsTags.section(SettingsSection.HOME))
        assertEquals(0, backs)
        rule.pressBackKey()
        assertEquals(1, backs)
    }

    @Test
    fun backOnTheDispatcherFromSidebarCallsOnBack() {
        show()
        press(Key.DirectionRight)
        focused(SettingsTags.LAYOUT)
        // Back from a row goes to the sidebar first.
        rule.pressBackOnDispatcher()
        focused(SettingsTags.section(SettingsSection.HOME))
        assertEquals(0, backs)
        rule.pressBackOnDispatcher()
        assertEquals(1, backs)
    }

    private fun dots() = rule.onAllNodesWithTag(DOT_TAG, useUnmergedTree = true)

    private fun status(text: String) = rule.onNodeWithTag(SettingsTags.UPDATE_STATUS).assertTextEquals(text)

    private fun step(text: String) = rule.onNodeWithTag(SettingsTags.UPDATE_STEP).assertTextEquals(text).assertIsFocused()

    private fun openUpdates() {
        show(SettingsSection.ABOUT)
        press(Key.DirectionRight)
        focused(SettingsTags.UPDATES)
        press(Key.DirectionCenter)
    }

    private fun become(state: UpdateState) {
        update = state
        rule.waitForIdle()
    }

    @Test
    fun anUpdateShowsOnItsRowAndOnAbout() {
        show(SettingsSection.ABOUT)
        dots().assertCountEquals(0)
        become(UpdateState.UpToDate)
        rule.onNodeWithTag(SettingsTags.UPDATES).assertTextContains("Up to date")
        dots().assertCountEquals(0)
        become(UpdateState.Available(release))
        rule.onNodeWithTag(SettingsTags.UPDATES).assertTextContains("0.2.0 available")
        dots().assertCountEquals(1)
    }

    @Test
    fun theSheetInstallsAndFollowsTheDownload() {
        update = UpdateState.Available(release)
        openUpdates()
        rule.onNodeWithText("Installed version 0.1.0").assertIsDisplayed()
        status("0.2.0 available")
        rule.onNodeWithText("Icon pack updates").assertIsDisplayed()
        step("Install")
        // The only thing to press: no arrow takes the focus off it.
        for (key in listOf(Key.DirectionUp, Key.DirectionLeft, Key.DirectionDown, Key.DirectionRight)) {
            press(key)
            step("Install")
        }
        press(Key.DirectionCenter)
        assertEquals(listOf("install"), updateCalls)

        become(UpdateState.Downloading(release, 1_258_291, 2_936_013))
        status("Downloading 0.2.0")
        rule.onNodeWithText("1.2 MB of 2.8 MB").assertIsDisplayed()
        rule.onNodeWithTag(SettingsTags.UPDATE_STEP).assertDoesNotExist()
        // Nothing to press: the keys stay in the sheet, and OK does nothing to the row under it.
        press(Key.DirectionLeft)
        press(Key.Tab)
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        assertEquals(listOf("install"), updateCalls)
        status("Downloading 0.2.0")

        // The step that comes back takes the focus.
        become(UpdateState.DownloadFailed(release))
        status("The download didn’t finish")
        step("Try again")
        press(Key.DirectionCenter)
        assertEquals(listOf("install", "install"), updateCalls)
    }

    @Test
    fun backClosesTheSheetWhileItDownloads() {
        update = UpdateState.Available(release)
        openUpdates()
        become(UpdateState.Downloading(release, 0, 2_936_013))
        rule.pressBackKey()
        rule.onNodeWithTag(SettingsTags.UPDATE_STATUS).assertDoesNotExist()
        focused(SettingsTags.UPDATES)
        rule.onNodeWithTag(SettingsTags.UPDATES).assertTextContains("Downloading 0.2.0")
        assertEquals(0, backs)
    }

    @Test
    fun theSheetAsksForThePermission() {
        update = UpdateState.NeedsPermission(release)
        openUpdates()
        status("Allow the launcher to install apps")
        step("Allow")
        rule.onNodeWithTag(SettingsTags.UPDATES).assertTextContains("0.2.0 available")
        press(Key.DirectionCenter)
        assertEquals(listOf("allow"), updateCalls)
        become(UpdateState.Installing(release))
        status("Installing 0.2.0")
        rule.onNodeWithTag(SettingsTags.UPDATE_STEP).assertDoesNotExist()
        become(UpdateState.InstallFailed(release))
        step("Try again")
    }

    @Test
    fun theSheetChecksOnRequest() {
        openUpdates()
        rule.onNodeWithTag(SettingsTags.UPDATE_STATUS).assertDoesNotExist()
        step("Check for updates")
        press(Key.DirectionCenter)
        become(UpdateState.Checking)
        status("Checking GitHub…")
        become(UpdateState.CheckFailed)
        status("Couldn’t reach GitHub")
        step("Try again")
        press(Key.DirectionCenter)
        assertEquals(listOf("check", "check"), updateCalls)
        become(UpdateState.UpToDate)
        step("Check for updates")
    }

    @Test
    fun automaticChecksCanBeSwitchedOff() {
        show(SettingsSection.ABOUT)
        press(Key.DirectionRight)
        press(Key.DirectionDown)
        focused(SettingsTags.UPDATES_AUTO)
        rule.onNodeWithTag(SettingsTags.UPDATES_AUTO).assertTextContains("Once a day")
        press(Key.DirectionCenter)
        assertEquals(false, settings.checkUpdates)
        rule.onNodeWithText("Once a day").assertDoesNotExist()
        press(Key.DirectionCenter)
        assertEquals(true, settings.checkUpdates)
    }

    @Test
    fun aPackUpdateShowsOnItsRowOnly() {
        packs = listOf(LauncherSettings.DEFAULT_ICON_PACK to "Lanternfish Icon Pack")
        packUpdate = "1.1.4"
        show(SettingsSection.ICONS)
        rule.onNodeWithTag(SettingsTags.OPEN_PACK).assertTextContains("1.1.4 available")
        dots().assertCountEquals(0)
        press(Key.DirectionRight)
        press(Key.DirectionCenter)
        assertEquals(1, packOpens)
    }

    /** The pack is uninstalled while its row has the focus: the section stays, on its first row. */
    @Test
    fun aRowThatLeavesKeepsTheFocusInItsSection() {
        packs = listOf(LauncherSettings.DEFAULT_ICON_PACK to "Lanternfish Icon Pack")
        show(SettingsSection.ICONS)
        press(Key.DirectionRight)
        focused(SettingsTags.OPEN_PACK)
        packs = emptyList()
        rule.waitForIdle()
        title("Icons")
        focused(SettingsTags.ICON_PACK)
        assertTrue(sections.isEmpty())
    }

    @Test
    fun theSidebarWrapsAround() {
        show()
        press(Key.DirectionUp)
        focused(SettingsTags.DEVICE_SETTINGS)
        title("Home")
        press(Key.DirectionUp)
        focused(SettingsTags.section(SettingsSection.ABOUT))
        press(Key.DirectionDown)
        press(Key.DirectionDown)
        focused(SettingsTags.section(SettingsSection.HOME))
        title("Home")
    }

    @Test
    fun aSectionsRowsWrapAround() {
        settings = LauncherSettings(background = Background.MATRIX)
        show()
        press(Key.DirectionRight)
        press(Key.DirectionUp)
        focused(SettingsTags.SYSTEM_APPS)
        press(Key.DirectionDown)
        focused(SettingsTags.LAYOUT)
        press(Key.DirectionLeft)
        // The backgrounds are one row: up from any of them goes to the last row, and down comes back to the chosen one.
        press(Key.DirectionDown)
        press(Key.DirectionRight)
        press(Key.DirectionLeft)
        press(Key.DirectionUp)
        focused(SettingsTags.TINT)
        press(Key.DirectionDown)
        focused(SettingsTags.background(Background.MATRIX))
        // With Black they are the only row: nowhere else to go.
        repeat(3) { press(Key.DirectionLeft) }
        press(Key.DirectionCenter)
        press(Key.DirectionRight)
        press(Key.DirectionDown)
        press(Key.DirectionUp)
        focused(SettingsTags.background(Background.AURORA))
    }

    @Test
    fun holdingAnArrowStopsAtTheEnd() {
        show()
        press(Key.DirectionRight)
        hold(Key.DirectionDown)
        focused(SettingsTags.SYSTEM_APPS)
        hold(Key.DirectionUp)
        focused(SettingsTags.LAYOUT)
        press(Key.DirectionLeft)
        hold(Key.DirectionDown)
        focused(SettingsTags.DEVICE_SETTINGS)
    }

    /** Holds [key] long enough to run past the end of any list. */
    private fun hold(key: Key) {
        val code = key.nativeKeyCode
        val start = SystemClock.uptimeMillis()
        for (repeat in 0..14) {
            rule.runOnUiThread { rule.activity.dispatchKeyEvent(KeyEvent(start, start + repeat * 50L, KeyEvent.ACTION_DOWN, code, repeat)) }
            rule.waitForIdle()
        }
        rule.runOnUiThread { rule.activity.dispatchKeyEvent(KeyEvent(start, start + 800, KeyEvent.ACTION_UP, code, 0)) }
        rule.waitForIdle()
    }
}
