package io.github.andrianleah.lanternfish.feature.settings

import org.junit.Assert.assertFalse
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import io.github.andrianleah.lanternfish.core.settings.ScreensaverStyle
import androidx.compose.ui.test.onAllNodesWithText
import io.github.andrianleah.lanternfish.core.data.PictureFolder
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.core.data.AboutInfo
import io.github.andrianleah.lanternfish.core.navigation.SettingsSection
import io.github.andrianleah.lanternfish.core.settings.ClockFormat
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.settings.PhotoOrder
import io.github.andrianleah.lanternfish.core.settings.PortraitMode
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import java.time.LocalDate
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val DESCRIPTION = "Shows the photos of a folder you choose."

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class SectionScreensaverTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var settings by mutableStateOf(LauncherSettings(photoFolder = "Pictures/Trips/"))
    private var folder by mutableStateOf<PhotoFolder>(PhotoFolder.Ready(3))
    private var folders by mutableStateOf(listOf(PictureFolder("DCIM/Camera/", 8), PictureFolder("Pictures/Trips/", 3)))
    private var delay by mutableStateOf<Long?>(10 * 60_000L)
    private var canWrite by mutableStateOf(true)
    private var permissionRequests = 0
    private val delays = mutableListOf<Long>()
    private var startNows = 0
    private var systemScreensavers = 0

    /** Screensaver open in the settings, with fake state that follows the callbacks like the view model. */
    private fun show() {
        rule.setContent {
            LauncherTheme {
                SettingsScreen(
                    section = SettingsSection.SCREENSAVER,
                    state = SettingsUiState(settings, emptyList(), AboutInfo("", LocalDate.of(2026, 12, 1), "", "", 0, 0, 0), emptyList(), homeCount = 0),
                    homeSignal = 0,
                    onSection = {},
                    onUpdate = { settings = it(settings) },
                    onDeviceSettings = {},
                    onOpenPack = {},
                    updateActions = UpdateActions({}, {}, {}),
                    onBack = {},
                    screensaver = {
                        SectionScreensaver(
                            state = ScreensaverSectionState(settings, folder, folders, delay, canWrite),
                            onUpdate = { settings = it(settings) },
                            onRequestPermission = { permissionRequests++ },
                            onSetDelay = { delays += it },
                            onSystemScreensaver = { systemScreensavers++ },
                            onStartNow = { startNows++ },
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

    private fun row(tag: String) = rule.onNodeWithTag(tag)

    private fun option(label: String) = rule.onNodeWithTag(SettingsTags.option(label))

    /** A switch row's state as the design system's switch reads it: "On" or "Off". */
    private fun switchState(tag: String, state: String) =
        row(tag).assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, state))

    /** From the sidebar, → onto the styles, ↓ to Folder and down [rows] rows. */
    private fun focusRow(rows: Int) {
        press(Key.DirectionRight)
        focused(SettingsTags.saverStyle(settings.screensaverStyle))
        press(Key.DirectionDown)
        focused(SettingsTags.FOLDER)
        repeat(rows) { press(Key.DirectionDown) }
    }

    @Test
    fun nightHoursFollowTheClock() {
        // The night window is 00:00 to 07:00. On a 12-hour clock this row alone shows AM/PM, so the span is clear.
        settings = settings.copy(clock = ClockFormat.H12)
        show()
        row(SettingsTags.NIGHT_CLOCK).assertTextContains("12:00 AM – 7:00 AM")
        settings = settings.copy(clock = ClockFormat.H24)
        rule.waitForIdle()
        row(SettingsTags.NIGHT_CLOCK).assertTextContains("00:00 – 07:00")
    }

    @Test
    fun emptyFolderShowsInfoAndHidesRows() {
        folder = PhotoFolder.Empty
        show()
        folders = emptyList()
        rule.waitForIdle()
        rule.onNodeWithText("until then, the screensaver shows only the clock", substring = true).assertIsDisplayed()
        rule.onNodeWithText(DESCRIPTION).assertDoesNotExist()
        row(SettingsTags.FOLDER).assertTextContains("Pictures/Trips")
        row(SettingsTags.START_NOW).assertDoesNotExist()
        row(SettingsTags.START_DELAY).assertIsDisplayed()
        row(SettingsTags.NIGHT_CLOCK).assertExists()
        // Photos arrive: the description and the rows come back.
        folder = PhotoFolder.Ready(1)
        rule.waitForIdle()
        rule.onNodeWithText(DESCRIPTION).assertIsDisplayed()
        row(SettingsTags.START_NOW).assertExists()
    }

    @Test
    fun noPermissionShowsServeIlPermesso() {
        folder = PhotoFolder.NoPermission
        show()
        row(SettingsTags.FOLDER).assertTextContains("Permission needed")
        rule.onNodeWithText(DESCRIPTION).assertIsDisplayed()
    }

    @Test
    fun okOnFolderWithoutPermissionRequestsIt() {
        folder = PhotoFolder.NoPermission
        show()
        focusRow(0)
        press(Key.DirectionCenter)
        assertEquals(1, permissionRequests)
        option("Pictures").assertDoesNotExist()
        focused(SettingsTags.FOLDER)
    }

    @Test
    fun theFolderIsChosenWithTheRemote() {
        settings = settings.copy(photoFolder = "")
        folder = PhotoFolder.NotChosen
        show()
        row(SettingsTags.FOLDER).assertTextContains("Choose a folder")
        row(SettingsTags.START_NOW).assertDoesNotExist()
        focusRow(0)
        press(Key.DirectionCenter)
        focused(SettingsTags.option("DCIM"))
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        focused(SettingsTags.option("Trips (3)"))
        press(Key.DirectionCenter)
        assertEquals("Pictures/Trips/", settings.photoFolder)
        row(SettingsTags.FOLDER).assertTextContains("Pictures/Trips (3)")
        focused(SettingsTags.FOLDER)
        assertEquals(0, permissionRequests)
    }

    @Test
    fun withoutPicturesTheSheetSaysSo() {
        settings = settings.copy(photoFolder = "")
        folder = PhotoFolder.NotChosen
        folders = emptyList()
        show()
        focusRow(0)
        press(Key.DirectionCenter)
        rule.onNodeWithText("No folder on this device has photos yet.").assertIsDisplayed()
        rule.pressBackKey()
        focused(SettingsTags.FOLDER)
    }

    /** Nothing in the settings asks for a PC. */
    @Test
    fun noCommandsInTheInterface() {
        canWrite = false
        show()
        for (text in listOf("adb", "sdcard", "PC")) assertEquals(0, rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().size)
    }

    @Test
    fun delayWithoutWriteOpensAndroidsOwnSettings() {
        canWrite = false
        show()
        focusRow(1)
        focused(SettingsTags.START_DELAY)
        press(Key.DirectionCenter)
        rule.onNodeWithText("Lanternfish Launcher as the screensaver", substring = true).assertIsDisplayed()
        rule.onNodeWithText("adb", substring = true).assertDoesNotExist()
        option("5 minutes").assertDoesNotExist()
        option("Never").assertDoesNotExist()
        rule.pressBackKey()
        focused(SettingsTags.START_DELAY)
        assertEquals(0, systemScreensavers)

        press(Key.DirectionCenter)
        focused(SettingsTags.option("Open Android’s settings"))
        press(Key.DirectionCenter)
        assertEquals(1, systemScreensavers)
        option("Open Android’s settings").assertDoesNotExist()
        focused(SettingsTags.START_DELAY)
        assertTrue(delays.isEmpty())
    }

    @Test
    fun delayPickerSetsDelay() {
        show()
        row(SettingsTags.START_DELAY).assertTextContains("10 minutes")
        focusRow(1)
        press(Key.DirectionCenter)
        rule.onNodeWithText("How long without using the remote.").assertIsDisplayed()
        listOf("5 minutes", "10 minutes", "15 minutes", "30 minutes", "1 hour", "Never").forEach { option(it).assertIsDisplayed() }
        focused(SettingsTags.option("10 minutes"))
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        assertEquals(listOf(15 * 60_000L), delays)
        option("15 minutes").assertDoesNotExist()
        focused(SettingsTags.START_DELAY)
        // Mai is the largest Int, as the system stores it.
        press(Key.DirectionCenter)
        repeat(4) { press(Key.DirectionDown) }
        press(Key.DirectionCenter)
        assertEquals(listOf(15 * 60_000L, Int.MAX_VALUE.toLong()), delays)
    }

    @Test
    fun delayRowShowsHoursNeverAndOtherMinutes() {
        delay = 60 * 60_000L
        show()
        row(SettingsTags.START_DELAY).assertTextContains("1 hour")
        delay = Int.MAX_VALUE.toLong()
        rule.waitForIdle()
        row(SettingsTags.START_DELAY).assertTextContains("Never")
        // Values the picker doesn't offer, such as the TV settings' 2 hours, show in minutes, rounded.
        delay = 2 * 60 * 60_000L
        rule.waitForIdle()
        row(SettingsTags.START_DELAY).assertTextContains("120 minutes")
        delay = 90_000L
        rule.waitForIdle()
        row(SettingsTags.START_DELAY).assertTextContains("2 minutes")
    }

    @Test
    fun slideshowRowsUpdateSettings() {
        settings = settings.copy(clock = ClockFormat.H24)
        show()
        row(SettingsTags.NIGHT_CLOCK).assertTextContains("00:00 – 07:00")

        focusRow(2)
        focused(SettingsTags.PHOTO_SECONDS)
        listOf("10 s", "20 s", "30 s", "60 s").forEach { row(SettingsTags.PHOTO_SECONDS).assertTextContains(it) }
        press(Key.DirectionRight)
        assertEquals(30, settings.photoSeconds)

        press(Key.DirectionDown)
        press(Key.DirectionRight)
        assertEquals(PhotoOrder.NEWEST, settings.photoOrder)

        press(Key.DirectionDown)
        press(Key.DirectionRight)
        assertEquals(PortraitMode.SINGLE, settings.portraits)

        press(Key.DirectionDown)
        focused(SettingsTags.CAPTIONS)
        row(SettingsTags.CAPTIONS).assertTextContains("Time and caption")
        switchState(SettingsTags.CAPTIONS, "On")
        press(Key.DirectionCenter)
        assertEquals(false, settings.captions)
        switchState(SettingsTags.CAPTIONS, "Off")

        press(Key.DirectionDown)
        focused(SettingsTags.NIGHT_CLOCK)
        row(SettingsTags.NIGHT_CLOCK).assertTextContains("Clock only at night")
        switchState(SettingsTags.NIGHT_CLOCK, "On")
        press(Key.DirectionCenter)
        assertEquals(false, settings.nightClockOnly)
        switchState(SettingsTags.NIGHT_CLOCK, "Off")
    }

    /** Portraits side by side and the clock over the photo are only for the photo that fills the screen. */
    @Test
    fun theStyleIsChosenAndHasItsOwnRows() {
        show()
        row(SettingsTags.PORTRAITS).assertExists()
        row(SettingsTags.CAPTIONS).assertExists()
        press(Key.DirectionRight)
        focused(SettingsTags.saverStyle(ScreensaverStyle.OPENING))
        press(Key.DirectionRight)
        press(Key.DirectionCenter)
        assertEquals(ScreensaverStyle.ALBUM, settings.screensaverStyle)
        row(SettingsTags.PORTRAITS).assertDoesNotExist()
        row(SettingsTags.CAPTIONS).assertDoesNotExist()
        // Back up from the rows, onto the chosen one.
        press(Key.DirectionDown)
        focused(SettingsTags.FOLDER)
        press(Key.DirectionUp)
        focused(SettingsTags.saverStyle(ScreensaverStyle.ALBUM))
    }

    @Test
    fun startNowRowCallsStartNow() {
        show()
        focusRow(7)
        focused(SettingsTags.START_NOW)
        row(SettingsTags.START_NOW).assertTextContains("Start now")
        press(Key.DirectionCenter)
        assertEquals(1, startNows)
    }

    /** The small drawings have a clock: it reads as the real one, in 12 or 24 hours. */
    @Test
    fun thePreviewsShowTheTimeInTheChosenFormat() {
        settings = settings.copy(clock = ClockFormat.H24)
        show()
        fun pictures() = ScreensaverStyle.entries.map { row(SettingsTags.saverStyle(it)).captureToImage().asAndroidBitmap() }
        val in24 = pictures()
        settings = settings.copy(clock = ClockFormat.H12)
        rule.waitForIdle()
        val in12 = pictures()
        in24.zip(in12).forEachIndexed { i, (a, b) -> assertFalse("${ScreensaverStyle.entries[i]}", a.sameAs(b)) }
        settings = settings.copy(clock = ClockFormat.H24)
        rule.waitForIdle()
        in24.zip(pictures()).forEachIndexed { i, (a, b) -> assertTrue("${ScreensaverStyle.entries[i]}", a.sameAs(b)) }
    }

    /** With the note about a missing folder the first row is lower: the way back to it still goes all the way up. */
    @Test
    fun goingAroundTheListComesBackToItsTop() {
        settings = settings.copy(photoFolder = "")
        show()
        press(Key.DirectionRight)
        val top = rule.onNodeWithTag(SettingsTags.saverStyle(settings.screensaverStyle)).fetchSemanticsNode().boundsInRoot
        press(Key.DirectionUp)
        press(Key.DirectionDown)
        focused(SettingsTags.saverStyle(settings.screensaverStyle))
        assertEquals(top, rule.onNodeWithTag(SettingsTags.saverStyle(settings.screensaverStyle)).fetchSemanticsNode().boundsInRoot)
    }
}
