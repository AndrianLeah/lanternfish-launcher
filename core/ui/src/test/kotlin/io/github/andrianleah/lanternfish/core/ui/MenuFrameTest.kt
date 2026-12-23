package io.github.andrianleah.lanternfish.core.ui

import io.github.andrianleah.lanternfish.core.testing.pressBackKey
import io.github.andrianleah.lanternfish.core.testing.pressBackOnDispatcher
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import io.github.andrianleah.lanternfish.designsystem.R as DsR
import io.github.andrianleah.lanternfish.designsystem.components.IconSource
import io.github.andrianleah.lanternfish.designsystem.components.MenuItem
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class MenuFrameTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private var menuBacks = 0
    private var screenBacks = 0

    /** A menu over a screen that has its own Back: only the menu may close. */
    private fun show(onBack: (() -> Unit)?) {
        rule.setContent {
            LauncherTheme {
                BackHandler { screenBacks++ }
                FocusTrappedMenu("Alfa", IconSource.Letter("A"), itemCount = 1, onBack = onBack) { focus ->
                    MenuItem(
                        icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_move),
                        label = "Move",
                        onClick = {},
                        modifier = focus.item(0),
                    )
                }
            }
        }
        rule.waitForIdle()
    }

    @Test
    fun menuClosesOnDispatcherBack() {
        show { menuBacks++ }
        rule.pressBackOnDispatcher()
        assertEquals(1, menuBacks)
        assertEquals(0, screenBacks)
    }

    @Test
    fun menuClosesOnBackKey() {
        show { menuBacks++ }
        rule.pressBackKey()
        assertEquals(1, menuBacks)
        assertEquals(0, screenBacks)
    }

    @Test
    fun menuWithoutOnBackLeavesBackToTheScreen() {
        show(onBack = null)
        rule.pressBackOnDispatcher()
        rule.pressBackKey()
        assertEquals(2, screenBacks)
    }
}
