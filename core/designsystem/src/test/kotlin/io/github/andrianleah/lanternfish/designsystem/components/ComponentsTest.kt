package io.github.andrianleah.lanternfish.designsystem.components

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import io.github.andrianleah.lanternfish.designsystem.NeutralAppColors
import io.github.andrianleah.lanternfish.designsystem.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class ComponentsTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Composable
    private fun card(name: String, modifier: Modifier = Modifier, onLongClick: () -> Unit = {}) = AppCard(
        name = name,
        lastUsed = "yesterday",
        icon = IconSource.Letter("A"),
        colors = NeutralAppColors,
        moving = false,
        onClick = {},
        onLongClick = onLongClick,
        modifier = modifier,
    )

    private var dismissed = 0
    private var screenBacks = 0

    private fun width(tag: String) = rule.onNodeWithTag(tag).fetchSemanticsNode().size.width

    @Test
    fun appCardGrowsWhenFocused() {
        val focus = FocusRequester()
        rule.setContent { LauncherTheme { card("Twitch", Modifier.focusRequester(focus).testTag("card")) } }
        assertEquals(172, width("card"))
        rule.runOnIdle { focus.requestFocus() }
        rule.waitForIdle()
        assertEquals(640, width("card"))
    }

    @Test
    fun appCardStaysOpenWhenExpanded() {
        rule.setContent {
            LauncherTheme {
                AppCard("Twitch", null, IconSource.Letter("T"), NeutralAppColors, false, {}, {}, Modifier.testTag("card"), expanded = true)
            }
        }
        rule.waitForIdle()
        assertEquals(640, width("card"))
        rule.onNodeWithText("Twitch").assertIsDisplayed()
    }

    @Test
    fun appCardLongClick() {
        var longClicked = false
        rule.setContent { LauncherTheme { card("Twitch", Modifier.testTag("card"), onLongClick = { longClicked = true }) } }
        rule.onNodeWithTag("card").performSemanticsAction(SemanticsActions.OnLongClick)
        assertTrue(longClicked)
    }

    @Test
    fun longNameTakesTwoLinesAtMost() {
        val focus = FocusRequester()
        val long = "N".repeat(60)
        rule.setContent {
            LauncherTheme {
                Column {
                    card(long, Modifier.focusRequester(focus).testTag("card"))
                    // A moving card is open without focus: its one-letter name is the one-line reference.
                    AppCard("N", null, IconSource.Letter("A"), NeutralAppColors, true, {}, {})
                }
            }
        }
        rule.runOnIdle { focus.requestFocus() }
        rule.waitForIdle()
        assertEquals(640, width("card"))
        val longHeight = rule.onNodeWithText(long, useUnmergedTree = true).fetchSemanticsNode().size.height
        val oneLine = rule.onNodeWithText("N", useUnmergedTree = true).fetchSemanticsNode().size.height
        // Two lines: taller than one and a half, shorter than two and a half (three would pass that).
        assertTrue("$longHeight against one line of $oneLine", longHeight in (oneLine * 3 / 2)..(oneLine * 5 / 2))
    }

    @Test
    fun backgroundOptionLabelStartsAtPadding() {
        rule.setContent {
            LauncherTheme { BackgroundOption("Black", ColorPainter(Color.Black), selected = true, onClick = {}) }
        }
        // Left-aligned under the preview, at the option's 10 px padding, as in the design file.
        val label = rule.onNodeWithText("Black", useUnmergedTree = true).getBoundsInRoot()
        assertEquals(10f, label.left.value, 0.5f)
    }

    @Test
    fun addCardShowsLabelOnlyWhenFocused() {
        val focus = FocusRequester()
        rule.setContent { LauncherTheme { AddCard("Add", {}, Modifier.focusRequester(focus)) } }
        rule.onNodeWithText("Add").assertDoesNotExist()
        rule.runOnIdle { focus.requestFocus() }
        rule.waitForIdle()
        rule.onNodeWithText("Add").assertIsDisplayed()
    }

    @Test
    fun infoRowIsNotFocusable() {
        val focus = FocusRequester()
        rule.setContent {
            LauncherTheme {
                Column {
                    SettingRow("Clock", "24-hour", RowKind.VALUE, modifier = Modifier.focusRequester(focus).testTag("value"))
                    SettingRow("Versione", "0.1", RowKind.INFO, modifier = Modifier.testTag("info"))
                }
            }
        }
        rule.runOnIdle { focus.requestFocus() }
        rule.waitForIdle()
        rule.onNodeWithTag("value").assertIsFocused()
        rule.onNodeWithTag("value").performKeyInput { pressKey(Key.DirectionDown) }
        rule.waitForIdle()
        rule.onNodeWithTag("value").assertIsFocused()
    }

    @Test
    fun switchStateDescription() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        var checked = true
        rule.setContent { LauncherTheme { LauncherSwitch(checked, focused = false, Modifier.testTag("switch")) } }
        val on = rule.onNodeWithTag("switch").fetchSemanticsNode().config[SemanticsProperties.StateDescription]
        assertEquals(context.getString(R.string.switch_on), on)
        assertEquals("On", on)
    }

    @Test
    fun switchOffStateDescription() {
        rule.setContent { LauncherTheme { LauncherSwitch(false, focused = false, Modifier.testTag("switch")) } }
        val off = rule.onNodeWithTag("switch").fetchSemanticsNode().config[SemanticsProperties.StateDescription]
        assertEquals("Off", off)
    }

    /** A picker over a screen that has its own Back, as the settings do: only the picker may close. */
    private fun showPicker() {
        rule.setContent {
            LauncherTheme {
                BackHandler { screenBacks++ }
                PickerSheet("Clock", "Choose a format", onDismiss = { dismissed++ }) {
                    ChoiceRow("24-hour", checked = true, onClick = {})
                }
            }
        }
        rule.waitForIdle()
    }

    @Test
    fun pickerClosesOnDispatcherBack() {
        showPicker()
        rule.pressBackOnDispatcher()
        assertEquals(1, dismissed)
        assertEquals(0, screenBacks)
    }

    @Test
    fun pickerClosesOnBackKey() {
        showPicker()
        rule.pressBackKey()
        assertEquals(1, dismissed)
        assertEquals(0, screenBacks)
    }
}
