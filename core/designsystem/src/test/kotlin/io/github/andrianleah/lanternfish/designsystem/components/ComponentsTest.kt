package io.github.andrianleah.lanternfish.designsystem.components

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onParent
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.core.icons.IconSource
import io.github.andrianleah.lanternfish.core.testing.pressBackKey
import io.github.andrianleah.lanternfish.core.testing.pressBackOnDispatcher
import io.github.andrianleah.lanternfish.designsystem.AppColorScheme
import io.github.andrianleah.lanternfish.designsystem.AppTheme
import io.github.andrianleah.lanternfish.designsystem.HeroType
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import io.github.andrianleah.lanternfish.designsystem.NeutralColorScheme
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
    private fun Card(name: String, open: Boolean, modifier: Modifier = Modifier, onLongClick: () -> Unit = {}) = BlockCard(
        name = name,
        lastUsed = "Yesterday",
        icon = IconSource.Letter("A"),
        scheme = AppColorScheme.Grey,
        open = open,
        moving = false,
        onClick = {},
        onLongClick = onLongClick,
        modifier = modifier,
    )

    private var dismissed = 0
    private var screenBacks = 0

    private fun width(tag: String) = rule.onNodeWithTag(tag).fetchSemanticsNode().size.width

    @Test
    fun aBlockOpensWithItsName() {
        var open by mutableStateOf(false)
        rule.setContent { LauncherTheme { Card("Twitch", open, Modifier.testTag("card")) } }
        assertEquals(150, width("card"))
        rule.onNodeWithText("Twitch", useUnmergedTree = true).assertDoesNotExist()
        open = true
        rule.waitForIdle()
        assertEquals(744, width("card"))
        rule.onNodeWithText("Twitch", useUnmergedTree = true).assertIsDisplayed()
        rule.onNodeWithText("Yesterday", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun aBlockHasALongClick() {
        var longClicked = false
        rule.setContent { LauncherTheme { Card("Twitch", true, Modifier.testTag("card"), onLongClick = { longClicked = true }) } }
        rule.onNodeWithTag("card").performSemanticsAction(SemanticsActions.OnLongClick)
        assertTrue(longClicked)
    }

    private fun fitted(text: String): TextLayoutResult {
        val found = mutableListOf<TextLayoutResult>()
        val _ = rule.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(found)
        return found.single()
    }

    /** Whether a text shows whole: no line of it ends in an ellipsis. */
    private fun TextLayoutResult.whole() = (0 until lineCount).none(::isLineEllipsized)

    /**
     * An app's name in All apps keeps the two lines it needs, and a name a little narrower than the tile stays on one:
     * neither ends in an ellipsis.
     */
    @Test
    fun gridTileNamesShowWhole() {
        rule.setContent {
            LauncherTheme {
                Row {
                    GridTile("Lanternfish Icon Pack", IconSource.Letter("L"), {}, {})
                    GridTile("Google Play Store", IconSource.Letter("G"), {}, {})
                }
            }
        }
        val twoLines = fitted("Lanternfish Icon Pack")
        assertEquals(2, twoLines.lineCount)
        assertTrue(twoLines.whole())
        val oneLine = fitted("Google Play Store")
        assertEquals(1, oneLine.lineCount)
        assertTrue(oneLine.whole())
    }

    /** A name too long for the app menu's header ends in an ellipsis, rather than losing words without a sign. */
    @Test
    fun appMenuTitleEndsInAnEllipsisWhenLong() {
        val name = "Lanternfish Launcher Companion for Every Television"
        rule.setContent { LauncherTheme { AppMenu(name, IconSource.Letter("L")) {} } }
        assertTrue(fitted(name).isLineEllipsized(0))
    }

    /** A row drawn in an app's colours keeps the launcher's own white for its label: only the app's roles change. */
    @Test
    fun settingRowLabelStaysNeutral() {
        rule.setContent {
            LauncherTheme { AppTheme(AppColorScheme.Own) { SettingRow("Clock", "24-hour", RowKind.VALUE, info()) } }
        }
        assertEquals(NeutralColorScheme.onSurface, fitted("Clock").layoutInput.style.color)
    }

    /** A name is as large as it can be in two lines, and no word of it is broken to get there. */
    @Test
    fun aNameShrinksRatherThanBreakAWord() {
        val names = listOf("Plex", "Prime Video", "Crunchyroll Premium", "Android TV Remote Service")
        var name by mutableStateOf(names[0])
        rule.setContent { LauncherTheme { FittingText(name, HeroType.BlockName, 440.dp, 44.sp, { Color.White }) } }
        for (each in names) {
            name = each
            rule.waitForIdle()
            val layout = fitted(each)
            assertTrue(each, layout.lineCount <= 2 && !layout.hasVisualOverflow)
            for (line in 0 until layout.lineCount - 1) assertEquals("$each is broken", ' ', each[layout.getLineEnd(line) - 1])
        }
        assertTrue(fitted(names.last()).layoutInput.style.fontSize.value < HeroType.BlockName.fontSize.value)
        name = "Plex"
        rule.waitForIdle()
        assertEquals(HeroType.BlockName.fontSize, fitted("Plex").layoutInput.style.fontSize)
    }

    @Test
    fun theAddBlockShowsItsLabelOnlyWhenFocused() {
        val focus = FocusRequester()
        rule.setContent { LauncherTheme { BlockAdd("Add", {}, Modifier.focusRequester(focus)) } }
        rule.onNodeWithText("Add", useUnmergedTree = true).assertDoesNotExist()
        rule.runOnIdle { focus.requestFocus() }
        rule.waitForIdle()
        rule.onNodeWithText("Add", useUnmergedTree = true).assertIsDisplayed()
    }

    /** ← and → change the value at once; ← on the first value is left to the screen, a held one is not. */
    @Test
    fun segmentsChangeWithTheArrows() {
        val focus = FocusRequester()
        var value by mutableIntStateOf(1)
        val left = mutableListOf<Key>()
        rule.setContent {
            LauncherTheme {
                Box(Modifier.onKeyEvent { if (it.type == KeyEventType.KeyDown) left += it.key; false }) {
                    SegmentRow("Columns", info(), listOf(1, 2, 3), { listOf("one", "two", "three")[it - 1] }, value, { value = it }, Modifier.focusRequester(focus).testTag("row"))
                }
            }
        }
        rule.runOnIdle { focus.requestFocus() }
        fun press(key: Key) = rule.onNodeWithTag("row").performKeyInput { pressKey(key) }.also { rule.waitForIdle() }
        press(Key.DirectionRight)
        assertEquals(2, value)
        rule.onNodeWithText("two", useUnmergedTree = true).onParent().assertIsSelected()
        press(Key.DirectionRight)
        press(Key.DirectionRight)
        assertEquals(3, value)
        press(Key.DirectionCenter)
        assertEquals("OK goes round", 1, value)
        assertEquals(emptyList<Key>(), left.filter { it == Key.DirectionRight })
        press(Key.DirectionLeft)
        assertEquals(1, value)
        assertEquals(listOf(Key.DirectionLeft), left.filter { it == Key.DirectionLeft })
    }

    /** Only the outside of a group is round: the rows of a group are counted as they are put in it. */
    @Test
    fun everyRowOfAGroupShows() {
        var more by mutableStateOf(false)
        rule.setContent {
            LauncherTheme {
                RowGroup {
                    row { SettingRow("First", null, RowKind.INFO, info()) }
                    if (more) row { SettingRow("Second", null, RowKind.INFO, info()) }
                }
            }
        }
        rule.onNodeWithText("First").assertIsDisplayed()
        more = true
        rule.waitForIdle()
        rule.onNodeWithText("Second").assertIsDisplayed()
    }

    @Composable
    private fun info() = ImageVector.vectorResource(R.drawable.ic_set_ui_info)

    @Test
    fun infoRowIsNotFocusable() {
        val focus = FocusRequester()
        rule.setContent {
            LauncherTheme {
                Column {
                    SettingRow("Clock", "24-hour", RowKind.VALUE, info(), modifier = Modifier.focusRequester(focus).testTag("value"))
                    SettingRow("Versione", "0.1", RowKind.INFO, info(), modifier = Modifier.testTag("info"))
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
