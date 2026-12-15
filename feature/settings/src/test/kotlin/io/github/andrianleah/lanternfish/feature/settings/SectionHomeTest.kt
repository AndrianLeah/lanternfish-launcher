package io.github.andrianleah.lanternfish.feature.settings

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

    private fun openClockSheet() {
        // Layout, Last used, then the clock.
        press(Key.DirectionRight)
        press(Key.DirectionDown)
        press(Key.DirectionDown)
        focused(SettingsTags.CLOCK)
        press(Key.DirectionCenter)
    }

    @Test
    fun clockSheetOffersAutomaticFirst() {
        show()
        rule.onNodeWithTag(SettingsTags.CLOCK).assertTextContains("Automatic")
        openClockSheet()
        // The sheet opens on the chosen option, the first; then 24-hour and 12-hour follow.
        focused(SettingsTags.option("Automatic"))
        press(Key.DirectionDown)
        focused(SettingsTags.option("24-hour"))
        press(Key.DirectionDown)
        focused(SettingsTags.option("12-hour"))
        press(Key.DirectionCenter)
        assertEquals(ClockFormat.H12, settings.clock)
    }

    @Test
    fun aStoredChoiceIsTheOneSelected() {
        settings = settings.copy(clock = ClockFormat.H24)
        show()
        rule.onNodeWithTag(SettingsTags.CLOCK).assertTextContains("24-hour")
        openClockSheet()
        focused(SettingsTags.option("24-hour"))
    }
}
