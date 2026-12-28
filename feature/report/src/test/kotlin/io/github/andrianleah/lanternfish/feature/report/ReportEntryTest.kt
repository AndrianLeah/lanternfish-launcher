package io.github.andrianleah.lanternfish.feature.report

import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.core.navigation.HomeFocus
import io.github.andrianleah.lanternfish.core.navigation.Screen
import io.github.andrianleah.lanternfish.core.navigation.SettingsSection
import io.github.andrianleah.lanternfish.core.report.Notice
import io.github.andrianleah.lanternfish.core.testing.FakeLauncherNavigator
import io.github.andrianleah.lanternfish.core.testing.FakeReports
import io.github.andrianleah.lanternfish.core.testing.pressBackKey
import io.github.andrianleah.lanternfish.core.ui.localizedText
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import java.time.LocalDate
import java.util.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** "Report a problem" from the settings, and the way back to them. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class ReportEntryTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val navigator = FakeLauncherNavigator()
    private val zone = TimeZone.getDefault()

    @Before fun inRome() = TimeZone.setDefault(TimeZone.getTimeZone("Europe/Rome"))

    @After fun backHome() = TimeZone.setDefault(zone)

    private fun open(reports: FakeReports) {
        navigator.navigate(Screen.Report, HomeFocus.SettingsButton)
        rule.setContent { LauncherTheme { ReportEntry(reports, navigator).Content(Screen.Report) } }
        rule.waitForIdle()
    }

    private fun text(@StringRes id: Int, vararg values: Any) = rule.onNodeWithText(rule.activity.getString(id, *values))

    private val aboutAgain = Screen.Settings(SettingsSection.ABOUT, onReport = true)

    @Test
    fun itHandlesOnlyTheReport() {
        val entry = ReportEntry(FakeReports(), navigator)
        assertTrue(entry.handles(Screen.Report))
        for (screen in listOf(Screen.Home, Screen.AllApps, Screen.AddToHome, aboutAgain)) assertFalse(entry.handles(screen))
    }

    @Test
    fun theLastCrashIsThereWithItsDate() {
        val reports = FakeReports(last = FakeReports.CRASHED)
        open(reports)
        text(R.string.report_name).assertIsDisplayed()
        text(R.string.report_send).assertIsDisplayed()
        // The order of the words is Android's, which Robolectric's SDK 30 doesn't have (LocalizedTextTest).
        val day = localizedText(rule.activity).day(LocalDate.of(2026, 12, 27))
        text(R.string.report_note_last, day, "9:14 PM").assertIsDisplayed()
        rule.waitUntil(5_000) { reports.shown == setOf(Notice.Crash(FakeReports.CRASHED)) }
        rule.onNodeWithTag("code").assertIsDisplayed()
    }

    @Test
    fun withoutACrashItAsksWhatIsWrong() {
        open(FakeReports())
        text(R.string.report_write).assertIsDisplayed()
        text(R.string.report_note_none).assertIsDisplayed()
        rule.onNodeWithTag("code").assertIsDisplayed()
    }

    @Test
    fun doneGoesBackToItsRow() {
        open(FakeReports())
        text(R.string.report_done).assertIsFocused()
        rule.onRoot().performKeyInput { pressKey(Key.DirectionCenter) }
        rule.waitForIdle()
        assertEquals(aboutAgain, navigator.screen.value)
        assertEquals("the home keeps its place", HomeFocus.SettingsButton, navigator.homeFocus.value)
    }

    @Test
    fun soDoesBack() {
        open(FakeReports(last = FakeReports.CRASHED))
        rule.pressBackKey()
        assertEquals(aboutAgain, navigator.screen.value)
    }
}
