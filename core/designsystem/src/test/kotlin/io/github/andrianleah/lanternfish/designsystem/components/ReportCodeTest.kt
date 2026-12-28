package io.github.andrianleah.lanternfish.designsystem.components

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.core.testing.scan
import io.github.andrianleah.lanternfish.designsystem.AppColorScheme
import io.github.andrianleah.lanternfish.designsystem.AppTheme
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import io.github.andrianleah.lanternfish.designsystem.R
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The pieces of a report's page: its code, drawn as on a TV and read back as a phone does, its steps and its choices. */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class ReportCodeTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var text by mutableStateOf<String?>(null)
    private var shown = 0

    private fun show() = rule.setContent { LauncherTheme { QrCode(text, Modifier.testTag("code")) { shown++ } } }

    /** Where the code begins, past the panel's round corner. */
    private fun PixelMap.firstDark(): Pair<Int, Int> {
        for (y in width / 40 until height) for (x in width / 40 until width / 2) if (this[x, y].luminance() < 0.5f) return x to y
        error("no code")
    }

    /** The longest link a report may have, on a screen where each pixel of the design is [scale]: 89 modules of 8, with four free on each side. */
    private fun readsTheLongest(scale: Int) {
        text = "https://andrianleah.github.io/lanternfish-launcher/report/#" + List(1_578) { it * 7 % 10 }.joinToString("")
        show()
        rule.waitUntil(5_000) { shown == 1 }
        val map = rule.onNodeWithTag("code").captureToImage().toPixelMap()
        assertEquals("the panel", 776 * scale, map.width)
        assertEquals(text, scan(map.buffer, map.width))
        val (left, top) = map.firstDark()
        assertEquals("four modules free", 32 * scale to 32 * scale, left to top)
        assertEquals("the corner mark, seven modules wide", 7 * 8 * scale, (left until map.width).takeWhile { map[it, top].luminance() < 0.5f }.size)
    }

    @Test
    fun aPhoneReadsTheLongestReport() = readsTheLongest(scale = 1)

    @Test
    @Config(qualifiers = "w960dp-h540dp-xxxhdpi")
    fun aPhoneReadsTheLongestReportAt4K() = readsTheLongest(scale = 2)

    @Test
    fun itSaysItIsShownOnceThereIsACodeAndOnlyThen() {
        show()
        rule.waitForIdle()
        assertEquals(0, shown)
        rule.runOnIdle { text = "https://andrianleah.github.io/lanternfish-launcher/report/#12" }
        rule.waitForIdle()
        rule.waitUntil(5_000) { shown == 1 }
        rule.waitForIdle()
        assertEquals(1, shown)
    }

    @Test
    fun aStepSaysItsNumberAndWhatToDo() {
        rule.setContent { LauncherTheme { ReportStep(2, "Read the report there") } }
        rule.onNodeWithText("2").assertIsDisplayed()
        rule.onNodeWithText("Read the report there").assertIsDisplayed()
    }

    @Test
    fun aChoiceSaysWhatItDoesAndTakesOk() {
        var chosen = ""
        rule.setContent {
            LauncherTheme {
                AppTheme(AppColorScheme.Own) {
                    Column {
                        RowGroup {
                            for (name in listOf("Try again", "Device settings")) row {
                                WayOutRow(
                                    label = name,
                                    about = "About $name",
                                    icon = ImageVector.vectorResource(R.drawable.ic_set_ui_refresh),
                                    onClick = { chosen = name },
                                    modifier = Modifier.testTag(name),
                                )
                            }
                        }
                    }
                }
            }
        }
        rule.onNodeWithText("About Device settings", useUnmergedTree = true).assertIsDisplayed()
        val row = rule.onNodeWithTag("Device settings")
        row.assertWidthIsEqualTo(776.dp).assertHeightIsEqualTo(136.dp)
        row.requestFocus()
        row.assertIsFocused()
        row.performKeyInput { pressKey(Key.DirectionCenter) }
        rule.runOnIdle { assertEquals("Device settings", chosen) }
    }
}
