package io.github.andrianleah.lanternfish.feature.settings

import io.github.andrianleah.lanternfish.core.settings.HomeStyle
import org.junit.Assert.assertFalse
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onParent
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.core.data.AboutInfo
import io.github.andrianleah.lanternfish.core.navigation.SettingsSection
import io.github.andrianleah.lanternfish.core.settings.ClockFormat
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class SectionHomeTest {
    @get:Rule
    val rule = createComposeRule()

    private var settings by mutableStateOf(LauncherSettings())

    private fun show() {
        rule.setContent {
            LauncherTheme {
                SettingsScreen(
                    section = SettingsSection.HOME,
                    state = SettingsUiState(settings, emptyList(), AboutInfo("", LocalDate.of(2026, 12, 1), "", "", 0, 0, 0), emptyList(), homeCount = 0),
                    homeSignal = 0,
                    onSection = {},
                    onUpdate = { settings = it(settings) },
                    onDeviceSettings = {},
                    onOpenPack = {},
                    updateActions = UpdateActions({}, {}, {}),
                    onBack = {},
                    screensaver = {},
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

    /** The clock's formats are on its row, the chosen one marked. */
    @Test
    fun theClocksFormatsAreOnItsRow() {
        show()
        listOf("Automatic", "24-hour", "12-hour").forEach { rule.onNodeWithTag(SettingsTags.CLOCK).assertTextContains(it) }
        // The style, Last used, then the clock.
        press(Key.DirectionRight)
        press(Key.DirectionDown)
        press(Key.DirectionDown)
        focused(SettingsTags.CLOCK)
        chosen("Automatic")
        press(Key.DirectionRight)
        press(Key.DirectionRight)
        chosen("12-hour")
        assertEquals(ClockFormat.H12, settings.clock)
    }

    @Test
    fun aStoredChoiceIsTheOneMarked() {
        settings = settings.copy(clock = ClockFormat.H24)
        show()
        chosen("24-hour")
    }

    private fun chosen(label: String) = rule.onNodeWithText(label, useUnmergedTree = true).onParent().assertIsSelected()

    /** The small drawings with a clock in them show the time as it is set on the row under them. */
    @Test
    fun thePreviewsShowTheTimeInTheChosenFormat() {
        settings = settings.copy(clock = ClockFormat.H24)
        show()
        fun pictures() = listOf(HomeStyle.BLOCKS, HomeStyle.BOARD).map { rule.onNodeWithTag(SettingsTags.homeStyle(it)).captureToImage().asAndroidBitmap() }
        val in24 = pictures()
        settings = settings.copy(clock = ClockFormat.H12)
        rule.waitForIdle()
        in24.zip(pictures()).forEach { (a, b) -> assertFalse(a.sameAs(b)) }
    }
}
