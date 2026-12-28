package io.github.andrianleah.lanternfish.feature.report

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
import io.github.andrianleah.lanternfish.core.report.Notice
import io.github.andrianleah.lanternfish.core.testing.FakeReports
import io.github.andrianleah.lanternfish.core.testing.FakeScreenWatch
import io.github.andrianleah.lanternfish.core.testing.pressBackKey
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What a start shows before the home: a crash's code, the way out of a home that keeps closing, one after the other or nothing. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class BeforeHomeTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val crash = Notice.Crash(FakeReports.CRASHED)
    private val screens = FakeScreenWatch()
    private val went = mutableListOf<String>()
    private var homePresses by mutableIntStateOf(0)

    /** As the activity does: what comes after takes the place of what came before. */
    private var before by mutableStateOf(true)

    private fun start(reports: FakeReports) = rule.setContent {
        LauncherTheme {
            if (before) {
                BeforeHome(
                    reports, screens, homePresses,
                    onHome = { afterPage ->
                        went += if (afterPage) "home, quietly" else "home"
                        before = false
                    },
                    onSettings = {
                        went += "settings"
                        before = false
                    },
                    onDeviceSettings = { went += "device settings" },
                )
            }
        }
    }

    private fun ok() {
        rule.onRoot().performKeyInput { pressKey(Key.DirectionCenter) }
        rule.waitForIdle()
    }

    private fun down() {
        rule.onRoot().performKeyInput { pressKey(Key.DirectionDown) }
        rule.waitForIdle()
    }

    private fun FakeReports.untilShown(notice: Notice) = rule.waitUntil(5_000) { notice in shown }

    private fun text(id: Int) = rule.onNodeWithText(rule.activity.getString(id))

    @Test
    fun withNothingToShowTheHomeOpens() {
        start(FakeReports())
        rule.waitForIdle()
        assertEquals(listOf("home"), went)
        assertEquals(emptyList<String>(), screens.screens)
    }

    @Test
    fun theHomeWaitsUntilTheReportsHaveLooked() {
        val reports = FakeReports(listOf(crash), looksAtOnce = false)
        start(reports)
        rule.waitForIdle()
        text(R.string.report_crashed).assertDoesNotExist()
        reports.looked.complete(Unit)
        rule.waitForIdle()
        text(R.string.report_crashed).assertIsDisplayed()
        assertEquals(emptyList<String>(), went)
    }

    @Test
    fun aCrashShowsItsCodeAndContinueOpensTheHome() {
        val reports = FakeReports(listOf(crash))
        start(reports)
        reports.untilShown(crash)
        rule.onNodeWithTag("code").assertIsDisplayed()
        text(R.string.report_note_crashed).assertIsDisplayed()
        text(R.string.report_continue).assertIsFocused()
        assertEquals(listOf("Report"), screens.screens)
        assertEquals("nothing yet", emptyList<String>(), went)
        ok()
        assertEquals(listOf("home, quietly"), went)
        assertEquals(listOf<Notice>(crash), reports.left)
    }

    @Test
    fun backContinuesToo() {
        val reports = FakeReports(listOf(crash))
        start(reports)
        reports.untilShown(crash)
        rule.pressBackKey()
        assertEquals(listOf("home, quietly"), went)
    }

    @Test
    fun theHomeKeyContinuesOnceTheCodeIsThere() {
        homePresses = 1 // One from before says nothing of the code.
        val reports = FakeReports(listOf(crash))
        start(reports)
        reports.untilShown(crash)
        rule.waitForIdle()
        assertEquals(emptyList<String>(), went)
        rule.runOnIdle { homePresses++ }
        rule.waitForIdle()
        assertEquals(listOf("home, quietly"), went)
    }

    /** The code of the new crash first, then the way out: neither hides the other. */
    @Test
    fun aHomeThatKeepsClosingShowsItsCodeAndThenTheWayOut() {
        val reports = FakeReports(listOf(crash, Notice.KeepsClosing))
        start(reports)
        reports.untilShown(crash)
        ok()
        reports.untilShown(Notice.KeepsClosing)
        assertEquals(emptyList<String>(), went)
        text(R.string.closing_title).assertIsDisplayed()
        text(R.string.closing_again).assertIsDisplayed()
        assertEquals(listOf("Report", "Keeps closing"), screens.screens)
        ok() // Try again has the focus.
        assertEquals(listOf("home, quietly"), went)
        assertEquals(listOf(crash, Notice.KeepsClosing), reports.left)
    }

    @Test
    fun theWayOutLeadsToTheLaunchersSettings() {
        val reports = FakeReports(listOf(Notice.KeepsClosing))
        start(reports)
        reports.untilShown(Notice.KeepsClosing)
        down()
        ok()
        assertEquals(listOf("settings"), went)
        assertEquals(listOf<Notice>(Notice.KeepsClosing), reports.left)
    }

    @Test
    fun theWayOutLeadsToTheDevicesSettingsAndIsStillThereAfterThem() {
        val reports = FakeReports(listOf(Notice.KeepsClosing))
        start(reports)
        reports.untilShown(Notice.KeepsClosing)
        down()
        down()
        ok()
        assertEquals(listOf("device settings"), went)
        text(R.string.closing_title).assertIsDisplayed()
        assertEquals(emptyList<Notice>(), reports.left)
    }

    /** Both keys mean the home, which is what closes. */
    @Test
    fun onTheWayOutBackAndHomeDoNothing() {
        val reports = FakeReports(listOf(Notice.KeepsClosing))
        start(reports)
        reports.untilShown(Notice.KeepsClosing)
        rule.pressBackKey()
        rule.runOnIdle { homePresses++ }
        rule.waitForIdle()
        assertEquals(emptyList<String>(), went)
        text(R.string.closing_title).assertIsDisplayed()
    }
}
