package io.github.andrianleah.lanternfish.feature.settings

import io.github.andrianleah.lanternfish.core.testing.pressBackKey
import io.github.andrianleah.lanternfish.core.testing.pressBackOnDispatcher
import androidx.compose.ui.test.assertIsNotDisplayed
import io.github.andrianleah.lanternfish.core.settings.ScreensaverStyle
import io.github.andrianleah.lanternfish.core.data.IconPack
import io.github.andrianleah.lanternfish.core.settings.HomeStyle
import io.github.andrianleah.lanternfish.core.settings.AllAppsOrder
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
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.ui.localizedText
import io.github.andrianleah.lanternfish.core.update.Release
import io.github.andrianleah.lanternfish.core.update.UpdateState
import io.github.andrianleah.lanternfish.core.update.Version
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import io.github.andrianleah.lanternfish.designsystem.components.DOT_TAG
import io.github.andrianleah.lanternfish.core.icons.IconSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import java.time.Instant
import java.time.LocalDate
import java.util.TimeZone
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
    /** With the style that has every section. */
    private var settings by mutableStateOf(LauncherSettings(homeStyle = HomeStyle.BLOCKS))
    private var packs by mutableStateOf(emptyList<IconPack>())
    private var signal by mutableIntStateOf(0)
    private val sections = mutableListOf<SettingsSection>()
    private var updates = 0
    private var deviceSettingsCalls = 0
    private var packOpens = 0
    private var backs = 0
    private var usageAccess = true
    private var usageAsked = 0
    private var reportsAsked = 0
    private var lastCrash: Instant? = null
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
    private fun show(start: SettingsSection = SettingsSection.HOME, onReport: Boolean = false) {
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
                        usageAccess = usageAccess,
                        lastCrash = lastCrash,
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
                    onAllowUsage = { usageAsked++ },
                    onReport = onReport,
                    onReportProblem = { reportsAsked++ },
                    screensaver = {
                        SectionScreensaver(
                            state = ScreensaverSectionState(PhotoFolder.Ready(3), emptyList(), 600_000L, canWriteSystem = true),
                            onRequestPermission = {},
                            onSetDelay = {},
                            onSystemScreensaver = {},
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

    /** Opens the one sheet of choices the sections always have: Icon pack, with three to choose from. */
    private fun openPicker() {
        packs = listOf(IconPack("test.one", "Pack One"), IconPack("test.two", "Pack Two"))
        show(SettingsSection.ICONS)
        press(Key.DirectionRight)
        focused(SettingsTags.ICON_PACK)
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
        rule.onNodeWithText("Shows the photos of a folder you choose.").assertIsDisplayed()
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
        settings = LauncherSettings(homeStyle = HomeStyle.BLOCKS, background = Background.MATRIX)
        show()
        // On the style the home has.
        press(Key.DirectionRight)
        focused(SettingsTags.homeStyle(HomeStyle.BLOCKS))
        press(Key.DirectionDown)
        press(Key.DirectionDown)
        press(Key.DirectionDown)
        press(Key.DirectionDown)
        focused(SettingsTags.SYSTEM_APPS)
        // The selected section, not the sidebar item beside the row.
        press(Key.DirectionLeft)
        focused(SettingsTags.section(SettingsSection.HOME))
        press(Key.DirectionRight)
        focused(SettingsTags.homeStyle(HomeStyle.BLOCKS))
        assertTrue(sections.isEmpty())
        // In Background the first row is the backgrounds, entered on the selected one, not the nearest.
        rule.pressBackKey()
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
        openPicker()
        focused(SettingsTags.option("None"))
        press(Key.DirectionDown)
        press(Key.DirectionDown)
        focused(SettingsTags.option("Pack Two"))
        press(Key.DirectionCenter)
        assertEquals("test.two", settings.iconPack)
        option("Pack Two").assertDoesNotExist()
        focused(SettingsTags.ICON_PACK)
        rule.onNodeWithTag(SettingsTags.ICON_PACK).assertTextContains("Pack Two")
    }

    /** The styles are chosen by their looks, and only the blocks have a background: the others fill the screen. */
    @Test
    fun theBackgroundIsOnlyForTheBlocks() {
        show()
        press(Key.DirectionRight)
        focused(SettingsTags.homeStyle(HomeStyle.BLOCKS))
        press(Key.DirectionLeft)
        focused(SettingsTags.homeStyle(HomeStyle.STAGE))
        press(Key.DirectionCenter)
        assertEquals(HomeStyle.STAGE, settings.homeStyle)
        focused(SettingsTags.homeStyle(HomeStyle.STAGE))
        rule.onNodeWithTag(SettingsTags.section(SettingsSection.BACKGROUND)).assertDoesNotExist()
        press(Key.DirectionRight)
        press(Key.DirectionCenter)
        rule.onNodeWithTag(SettingsTags.section(SettingsSection.BACKGROUND)).assertIsDisplayed()
    }

    /** Background asked for from outside, with a style that has none: Home opens, where the style is chosen. */
    @Test
    fun aMissingBackgroundSectionOpensHome() {
        settings = LauncherSettings(homeStyle = HomeStyle.BOARD)
        show(SettingsSection.BACKGROUND)
        title("Home")
        focused(SettingsTags.section(SettingsSection.HOME))
        assertEquals(listOf(SettingsSection.HOME), sections)
    }

    /** The values of a row are all there: ← and → go through them, and ← on the first goes back to the sections. */
    @Test
    fun aRowsValuesChangeInPlace() {
        show()
        press(Key.DirectionRight)
        press(Key.DirectionDown)
        press(Key.DirectionDown)
        focused(SettingsTags.CLOCK)
        press(Key.DirectionRight)
        assertEquals(ClockFormat.H24, settings.clock)
        press(Key.DirectionRight)
        press(Key.DirectionRight)
        assertEquals(ClockFormat.H12, settings.clock)
        focused(SettingsTags.CLOCK)
        press(Key.DirectionLeft)
        press(Key.DirectionLeft)
        assertEquals(ClockFormat.AUTO, settings.clock)
        focused(SettingsTags.CLOCK)
        press(Key.DirectionLeft)
        focused(SettingsTags.section(SettingsSection.HOME))
        assertEquals(ClockFormat.AUTO, settings.clock)
    }

    /** A section taller than the screen scrolls to the row in focus, and back to its title. */
    @Test
    fun aLongSectionScrolls() {
        show(SettingsSection.SCREENSAVER)
        press(Key.DirectionRight)
        press(Key.DirectionUp)
        focused(SettingsTags.START_NOW)
        rule.onNodeWithTag(SettingsTags.START_NOW).assertIsDisplayed()
        rule.onNodeWithTag(SettingsTags.TITLE).assertIsNotDisplayed()
        press(Key.DirectionDown)
        focused(SettingsTags.saverStyle(ScreensaverStyle.OPENING))
        rule.onNodeWithTag(SettingsTags.TITLE).assertIsDisplayed()
    }

    @Test
    fun pickerKeepsFocusInside() {
        openPicker()
        // Up and Down wrap at the ends (pickerFocusWrapsAround); Left and Right never leave the sheet.
        press(Key.DirectionLeft)
        focused(SettingsTags.option("None"))
        press(Key.DirectionDown)
        press(Key.DirectionRight)
        focused(SettingsTags.option("Pack One"))
        assertTrue(sections.isEmpty())
    }

    @Test
    fun pickerFocusWrapsAround() {
        openPicker()
        focused(SettingsTags.option("None"))
        press(Key.DirectionUp)
        focused(SettingsTags.option("Pack Two"))
        press(Key.DirectionDown)
        focused(SettingsTags.option("None"))
        assertTrue(sections.isEmpty())
    }

    @Test
    fun backFromPickerKeepsValue() {
        openPicker()
        press(Key.DirectionDown)
        rule.pressBackKey()
        option("Pack Two").assertDoesNotExist()
        assertEquals(LauncherSettings.DEFAULT_ICON_PACK, settings.iconPack)
        assertEquals(0, updates)
        focused(SettingsTags.ICON_PACK)
        assertEquals(0, backs)
    }

    @Test
    fun backOnTheDispatcherFromPickerKeepsValue() {
        openPicker()
        press(Key.DirectionDown)
        rule.pressBackOnDispatcher()
        option("Pack Two").assertDoesNotExist()
        assertEquals(LauncherSettings.DEFAULT_ICON_PACK, settings.iconPack)
        assertEquals(0, updates)
        focused(SettingsTags.ICON_PACK)
        assertEquals(0, backs)
    }

    /** The recent order needs to see when apps were used: without that, choosing it leads to Android's list first. */
    @Test
    fun theRecentOrderAsksToSeeWhenAppsWereUsed() {
        usageAccess = false
        show()
        press(Key.DirectionRight)
        repeat(3) { press(Key.DirectionDown) }
        focused(SettingsTags.ORDER)
        press(Key.DirectionRight)
        assertEquals(AllAppsOrder.ALPHABETICAL, settings.allAppsOrder)
        assertEquals(0, usageAsked)
        focused(SettingsTags.option("Open Android’s settings"))
        press(Key.DirectionCenter)
        assertEquals(AllAppsOrder.RECENT, settings.allAppsOrder)
        assertEquals(1, usageAsked)
        focused(SettingsTags.ORDER)
    }

    @Test
    fun backgroundRowsHiddenWhenBlack() {
        settings = LauncherSettings(homeStyle = HomeStyle.BLOCKS, background = Background.BLACK)
        show(SettingsSection.BACKGROUND)
        rule.onNodeWithTag(SettingsTags.INTENSITY).assertDoesNotExist()
        rule.onNodeWithTag(SettingsTags.TINT).assertDoesNotExist()
        // → lands on the selected background.
        press(Key.DirectionRight)
        focused(SettingsTags.background(Background.BLACK))
        press(Key.DirectionRight)
        focused(SettingsTags.background(Background.MOSAIC))
        press(Key.DirectionCenter)
        assertEquals(Background.MOSAIC, settings.background)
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

        packs = listOf(IconPack("test.pack.one", "Pacchetto Uno"))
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

        packs = listOf(IconPack(LauncherSettings.DEFAULT_ICON_PACK, "Lanternfish Icon Pack"))
        rule.waitForIdle()
        rule.onNodeWithTag(SettingsTags.OPEN_PACK).assertIsDisplayed()
        rule.onNodeWithText("Open Lanternfish Icon Pack").assertIsDisplayed()
        rule.onNodeWithText("The icons, the ones still to draw and the requests.").assertIsDisplayed()

        // Uninstalled while the settings are open: the row goes away.
        packs = emptyList()
        rule.waitForIdle()
        rule.onNodeWithTag(SettingsTags.OPEN_PACK).assertDoesNotExist()

        // Another pack alone does not show it.
        packs = listOf(IconPack("test.pack.one", "Pacchetto Uno"))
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
        packs = listOf(IconPack("test.pack.one", "Pacchetto Uno"))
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
        packs = listOf(IconPack("test.pack.one", "Pacchetto Uno"))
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
        press(Key.DirectionDown)
        focused(SettingsTags.LICENSES)
        press(Key.DirectionCenter)
        rule.onNodeWithText("Code: AndroidX, Kotlin and ZXing, Apache 2.0.", substring = true).assertIsDisplayed()
        rule.onNodeWithText("Simple Icons", substring = true).assertDoesNotExist()
    }

    @Test
    fun licencesNameTheLaunchersOwnLicence() {
        show(SettingsSection.ABOUT)
        press(Key.DirectionRight)
        press(Key.DirectionDown)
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
        press(Key.DirectionDown)
        focused(SettingsTags.LICENSES)
        press(Key.DirectionCenter)
        rule.onNodeWithText("Code: AndroidX, Kotlin and ZXing, Apache 2.0.", substring = true).assertIsDisplayed()
        press(Key.DirectionLeft)
        press(Key.DirectionUp)
        press(Key.DirectionDown)
        // Next and Previous follow the order of the screen, not its geometry.
        press(Key.Tab)
        rule.onNodeWithTag(SettingsTags.LICENSES).assertIsNotFocused()
        rule.onNodeWithTag(SettingsTags.section(SettingsSection.ABOUT)).assertIsNotFocused()
        rule.pressBackKey()
        rule.onNodeWithText("Code: AndroidX, Kotlin and ZXing, Apache 2.0.", substring = true).assertDoesNotExist()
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
        openPicker()
        focused(SettingsTags.option("None"))
        signal++
        rule.waitForIdle()
        option("None").assertDoesNotExist()
        focused(SettingsTags.ICON_PACK)
        assertEquals(0, updates)
    }

    @Test
    fun sectionChangeFromOutsideClosesSheetAndMovesSidebarFocus() {
        openPicker()
        focused(SettingsTags.option("None"))
        // What the system's screensaver settings do through MainActivity while the picker is open.
        section = SettingsSection.SCREENSAVER
        rule.waitForIdle()
        option("None").assertDoesNotExist()
        title("Screensaver")
        focused(SettingsTags.section(SettingsSection.SCREENSAVER))
        // → enters Screensaver on the style it has.
        press(Key.DirectionRight)
        focused(SettingsTags.saverStyle(ScreensaverStyle.OPENING))
        press(Key.DirectionLeft)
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
        focused(SettingsTags.background(settings.background))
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
        focused(SettingsTags.homeStyle(HomeStyle.BLOCKS))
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
        focused(SettingsTags.homeStyle(HomeStyle.BLOCKS))
        // Back from a row goes to the sidebar first.
        rule.pressBackOnDispatcher()
        focused(SettingsTags.section(SettingsSection.HOME))
        assertEquals(0, backs)
        rule.pressBackOnDispatcher()
        assertEquals(1, backs)
    }

    @Test
    fun aProblemIsReportedFromAbout() {
        show(SettingsSection.ABOUT)
        press(Key.DirectionRight)
        press(Key.DirectionDown)
        press(Key.DirectionDown)
        focused(SettingsTags.REPORT)
        rule.onNodeWithTag(SettingsTags.REPORT).assertTextEquals("Report a problem")
        press(Key.DirectionCenter)
        assertEquals(1, reportsAsked)
    }

    @Test
    fun theReportsRowSaysWhenItLastCrashed() {
        val zone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Rome"))
        try {
            lastCrash = Instant.parse("2026-12-27T20:14:00Z")
            show(SettingsSection.ABOUT)
            // The order of the words is Android's, which Robolectric's SDK 30 doesn't have (LocalizedTextTest).
            val day = localizedText(rule.activity).shortDay(LocalDate.of(2026, 12, 27))
            rule.onNodeWithTag(SettingsTags.REPORT).assertTextEquals("Report a problem", "Last crash: $day, 9:14 PM")
        } finally {
            TimeZone.setDefault(zone)
        }
    }

    /** Whoever closes the report finds themselves on the row that opened it, and Back goes on from there. */
    @Test
    fun theReportGivesTheFocusBackToItsRow() {
        show(SettingsSection.ABOUT, onReport = true)
        focused(SettingsTags.REPORT)
        assertEquals("the section stayed", emptyList<SettingsSection>(), sections)
        rule.pressBackKey()
        focused(SettingsTags.section(SettingsSection.ABOUT))
        assertEquals(0, backs)
        press(Key.DirectionUp)
        focused(SettingsTags.section(SettingsSection.SCREENSAVER))
        press(Key.DirectionDown)
        focused(SettingsTags.section(SettingsSection.ABOUT))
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
        packs = listOf(IconPack(LauncherSettings.DEFAULT_ICON_PACK, "Lanternfish Icon Pack"))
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
        packs = listOf(IconPack(LauncherSettings.DEFAULT_ICON_PACK, "Lanternfish Icon Pack"))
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
        settings = LauncherSettings(homeStyle = HomeStyle.BLOCKS, background = Background.MATRIX)
        show()
        press(Key.DirectionRight)
        press(Key.DirectionUp)
        focused(SettingsTags.SYSTEM_APPS)
        press(Key.DirectionDown)
        focused(SettingsTags.homeStyle(HomeStyle.BLOCKS))
        rule.pressBackKey()
        // The backgrounds are two rows: up from the top one goes to the last row, and down comes back to the chosen one.
        press(Key.DirectionDown)
        press(Key.DirectionRight)
        focused(SettingsTags.background(Background.MATRIX))
        press(Key.DirectionUp)
        focused(SettingsTags.background(Background.RINGS))
        press(Key.DirectionUp)
        focused(SettingsTags.TINT)
        press(Key.DirectionDown)
        focused(SettingsTags.background(Background.MATRIX))
        // With Black nothing is under them: nowhere else to go.
        press(Key.DirectionUp)
        repeat(3) { press(Key.DirectionLeft) }
        focused(SettingsTags.background(Background.BLACK))
        press(Key.DirectionCenter)
        press(Key.DirectionUp)
        focused(SettingsTags.background(Background.BLACK))
        press(Key.DirectionDown)
        focused(SettingsTags.background(Background.PHOTO))
        press(Key.DirectionDown)
        focused(SettingsTags.background(Background.PHOTO))
    }

    @Test
    fun holdingAnArrowStopsAtTheEnd() {
        show()
        press(Key.DirectionRight)
        hold(Key.DirectionDown)
        focused(SettingsTags.SYSTEM_APPS)
        hold(Key.DirectionUp)
        focused(SettingsTags.homeStyle(HomeStyle.BLOCKS))
        rule.pressBackKey()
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
