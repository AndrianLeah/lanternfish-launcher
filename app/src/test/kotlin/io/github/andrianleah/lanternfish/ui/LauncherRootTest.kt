package io.github.andrianleah.lanternfish.ui

import io.github.andrianleah.lanternfish.core.settings.HomeStyle
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.core.navigation.FeatureEntry
import io.github.andrianleah.lanternfish.core.navigation.Screen
import io.github.andrianleah.lanternfish.core.settings.Background
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.testing.FakeLauncherNavigator
import io.github.andrianleah.lanternfish.core.testing.FakeScreenWatch
import io.github.andrianleah.lanternfish.feature.background.BackgroundView
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The shell: the entry it shows, the saveable state it keeps for it, and the background it draws from the start. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class LauncherRootTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val navigator = FakeLauncherNavigator()
    private val screens = FakeScreenWatch()

    /** An entry for [screens] that counts its visits in saveable state: kept state counts on, new state starts at 1. */
    private abstract class VisitCounter(private val name: String, private val screens: Set<Screen>) : FeatureEntry {
        override fun handles(screen: Screen): Boolean = screen in screens

        @Composable
        override fun Content(screen: Screen) {
            var visits by rememberSaveable { mutableIntStateOf(0) }
            LaunchedEffect(Unit) { visits++ }
            BasicText("$name $visits")
        }
    }

    // A class each, as every feature's entry has.
    private class HomeCounter : VisitCounter("home", setOf(Screen.Home))

    private class GridsCounter : VisitCounter("grids", setOf(Screen.AllApps, Screen.AddToHome))

    private val entries = setOf(HomeCounter(), GridsCounter())

    private fun show(settings: LauncherSettings = LauncherSettings(background = Background.BLACK)) {
        rule.setContent { LauncherRoot(entries, navigator, MutableStateFlow(settings), screens) }
        rule.waitForIdle()
    }

    private fun go(screen: Screen) {
        rule.runOnIdle { navigator.navigate(screen) }
        rule.waitForIdle()
    }

    @Test
    fun homeKeepsItsStateAcrossATrip() {
        show()
        rule.onNodeWithText("home 1").assertExists()
        go(Screen.AllApps)
        rule.onNodeWithText("grids 1").assertExists()
        // The home's row position and current card are saveable state: back on the home, they are still there.
        go(Screen.Home)
        rule.onNodeWithText("home 2").assertExists()
    }

    @Test
    fun otherScreensStartAfreshOnEveryVisit() {
        show()
        go(Screen.AllApps)
        go(Screen.Home)
        go(Screen.AllApps)
        // Nothing is kept for a grid: opened again, it starts over, as it always did.
        rule.onNodeWithText("grids 1").assertExists()
    }

    @Test
    fun firstFrameDrawsTheStoredBackground() {
        // Off the home, the background is there but paused: no GL needs to run.
        navigator.navigate(Screen.AllApps)
        // No frame after the first composition: what it composed is all there is.
        rule.mainClock.autoAdvance = false
        rule.setContent {
            LauncherRoot(entries, navigator, MutableStateFlow(LauncherSettings(homeStyle = HomeStyle.BLOCKS, background = Background.AURORA)), screens)
        }
        // The stored Aurora, not the defaults' Black: a recreated activity never flashes black.
        assertEquals(1, backgroundViews().size)
    }

    /** A home that crashes in its very first composition has to be known by then, or nobody would count it. */
    @Test
    fun aScreenIsNamedBeforeItIsComposed() {
        val named = mutableListOf<List<String>>()
        val entry = object : FeatureEntry {
            override fun handles(screen: Screen) = true

            @Composable
            override fun Content(screen: Screen) {
                remember(screen) { screens.screens.toList().also { named += it } }
            }
        }
        rule.setContent { LauncherRoot(setOf(entry), navigator, MutableStateFlow(LauncherSettings(homeStyle = HomeStyle.STAGE)), screens) }
        go(Screen.AllApps)
        assertEquals(listOf(listOf("Home, Stage (home)"), listOf("Home, Stage (home)", "All apps")), named)
    }

    private fun backgroundViews(): List<BackgroundView> {
        val found = mutableListOf<BackgroundView>()
        fun visit(view: View) {
            if (view is BackgroundView) found += view
            if (view is ViewGroup) for (i in 0 until view.childCount) visit(view.getChildAt(i))
        }
        visit(rule.activity.window.decorView)
        return found
    }
}
