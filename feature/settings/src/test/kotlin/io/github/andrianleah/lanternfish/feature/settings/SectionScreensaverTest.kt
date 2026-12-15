package io.github.andrianleah.lanternfish.feature.settings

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

private const val DESCRIPTION = "Photos come from the Pictures/Lanternfish folder on this device."

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class SectionScreensaverTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var settings by mutableStateOf(LauncherSettings())
    private var folder by mutableStateOf<PhotoFolder>(PhotoFolder.Ready(3))
    private var delay by mutableStateOf<Long?>(10 * 60_000L)
    private var canWrite by mutableStateOf(true)
    private var permissionRequests = 0
    private var rescans = 0
    private val delays = mutableListOf<Long>()
    private var startNows = 0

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
                            state = ScreensaverSectionState(settings, folder, delay, canWrite),
                            onUpdate = { settings = it(settings) },
                            onRequestPermission = { permissionRequests++ },
                            onRescan = { rescans++ },
                            onSetDelay = { delays += it },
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

    /** From the sidebar, → onto Folder and down [rows] rows. */
    private fun focusRow(rows: Int) {
        press(Key.DirectionRight)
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
        rule.onNodeWithText(
            "The Pictures/Lanternfish folder on this device is empty: until you add photos, the screensaver " +
                "shows only the clock. From the PC: adb push <folder> /sdcard/Pictures/Lanternfish",
        ).assertIsDisplayed()
        rule.onNodeWithText(DESCRIPTION).assertDoesNotExist()
        row(SettingsTags.FOLDER).assertTextContains("Empty")
        row(SettingsTags.PORTRAITS).assertDoesNotExist()
        row(SettingsTags.START_NOW).assertDoesNotExist()
        row(SettingsTags.START_DELAY).assertIsDisplayed()
        row(SettingsTags.NIGHT_CLOCK).assertIsDisplayed()
        // Photos arrive: the description and the rows come back.
        folder = PhotoFolder.Ready(1)
        rule.waitForIdle()
        rule.onNodeWithText(DESCRIPTION).assertIsDisplayed()
        row(SettingsTags.PORTRAITS).assertIsDisplayed()
        row(SettingsTags.START_NOW).assertIsDisplayed()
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
        // → from the sidebar lands on the first row, Folder.
        focusRow(0)
        press(Key.DirectionCenter)
        assertEquals(1, permissionRequests)
        option("Scan for photos again").assertDoesNotExist()
        focused(SettingsTags.FOLDER)
        assertEquals(0, rescans)
    }

    @Test
    fun folderSheetRescansAndCloses() {
        show()
        row(SettingsTags.FOLDER).assertTextContains("Pictures/Lanternfish · 3 photos")
        focusRow(0)
        press(Key.DirectionCenter)
        rule.onNodeWithText("Add photos from the PC: adb push <folder> /sdcard/Pictures/Lanternfish")
            .assertIsDisplayed()
        focused(SettingsTags.option("Scan for photos again"))
        // D-pad focus stays on the action.
        press(Key.DirectionUp)
        press(Key.DirectionLeft)
        press(Key.DirectionDown)
        focused(SettingsTags.option("Scan for photos again"))
        press(Key.DirectionCenter)
        assertEquals(1, rescans)
        option("Scan for photos again").assertDoesNotExist()
        focused(SettingsTags.FOLDER)
        assertEquals(0, permissionRequests)
    }

    @Test
    fun delayPickerWithoutWriteShowsAdbHint() {
        canWrite = false
        show()
        focusRow(1)
        focused(SettingsTags.START_DELAY)
        press(Key.DirectionCenter)
        rule.onNodeWithText(
            "How long without using the remote. Changing this needs a permission: from the PC, " +
                "adb shell appops set io.github.andrianleah.lanternfish WRITE_SETTINGS allow",
        ).assertIsDisplayed()
        option("5 minutes").assertDoesNotExist()
        option("Never").assertDoesNotExist()
        press(Key.DirectionDown)
        rule.pressBackKey()
        rule.onNodeWithText("Changing this needs a permission", substring = true).assertDoesNotExist()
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
        row(SettingsTags.PHOTO_SECONDS).assertTextContains("20 seconds")
        row(SettingsTags.PHOTO_ORDER).assertTextContains("Random")
        row(SettingsTags.PORTRAITS).assertTextContains("Two side by side")
        row(SettingsTags.NIGHT_CLOCK).assertTextContains("00:00 – 07:00")

        focusRow(2)
        press(Key.DirectionCenter)
        rule.onNodeWithText("How long each photo stays before the next one.").assertIsDisplayed()
        listOf("10 seconds", "20 seconds", "30 seconds", "60 seconds").forEach { option(it).assertIsDisplayed() }
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        assertEquals(30, settings.photoSeconds)

        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        rule.onNodeWithText("The order the photos appear in.").assertIsDisplayed()
        option("Oldest first").assertIsDisplayed()
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        assertEquals(PhotoOrder.NEWEST, settings.photoOrder)
        row(SettingsTags.PHOTO_ORDER).assertTextContains("Newest first")

        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        rule.onNodeWithText("A portrait photo on its own leaves a lot of black at the sides: side by side, two fit.")
            .assertIsDisplayed()
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        assertEquals(PortraitMode.SINGLE, settings.portraits)
        row(SettingsTags.PORTRAITS).assertTextContains("One at a time")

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

    @Test
    fun startNowRowCallsStartNow() {
        show()
        focusRow(7)
        focused(SettingsTags.START_NOW)
        row(SettingsTags.START_NOW).assertTextContains("Start now")
        press(Key.DirectionCenter)
        assertEquals(1, startNows)
    }
}
