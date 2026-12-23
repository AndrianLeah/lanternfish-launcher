package io.github.andrianleah.lanternfish.feature.apps

import io.github.andrianleah.lanternfish.core.testing.pressBackKey
import io.github.andrianleah.lanternfish.core.testing.pressBackOnDispatcher
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.andrianleah.lanternfish.core.data.CatalogApp
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import io.github.andrianleah.lanternfish.designsystem.components.IconSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class AppsScreensTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    /**
     * Like a TV, which has no touch: when the focused item leaves, the system itself gives focus to the first thing on
     * the screen. In touch mode, a test's default, it doesn't.
     */
    @Before fun noTouch() = InstrumentationRegistry.getInstrumentation().setInTouchMode(false)

    private val launched = mutableListOf<String>()
    private val added = mutableListOf<String>()
    private val removed = mutableListOf<String>()
    private val infos = mutableListOf<String>()
    private val uninstalls = mutableListOf<String>()
    private val backs = mutableListOf<String?>()
    private var allBacks = 0

    private fun item(pkg: String, onHome: Boolean = false) =
        CatalogApp(pkg, pkg.uppercase(), IconSource.Letter(pkg.take(1).uppercase()), onHome)

    private var items by mutableStateOf(emptyList<CatalogApp>())

    private fun showAll(list: List<CatalogApp>) {
        items = list
        rule.setContent {
            LauncherTheme {
                AllAppsScreen(
                    items = items,
                    onLaunch = { launched += it },
                    onAddToHome = { added += it },
                    onRemoveFromHome = { removed += it },
                    onAppInfo = { infos += it },
                    onUninstall = { uninstalls += it },
                    onBack = { allBacks++ },
                )
            }
        }
        rule.waitForIdle()
    }

    /** Like the view model: adding an app takes it out of the list. */
    private fun showAdd(list: List<CatalogApp>) {
        items = list
        rule.setContent {
            LauncherTheme {
                AddToHomeScreen(
                    items = items,
                    onAdd = { pkg ->
                        added += pkg
                        items = items.filter { it.packageName != pkg }
                    },
                    onBack = { backs += it },
                )
            }
        }
        rule.waitForIdle()
    }

    private fun press(key: Key) {
        rule.onRoot().performKeyInput { pressKey(key) }
        rule.waitForIdle()
    }

    private fun focused(pkg: String) = rule.onNodeWithTag(AppsTags.tile(pkg)).assertIsFocused()

    private fun longPress(pkg: String) {
        rule.onNodeWithTag(AppsTags.tile(pkg)).performSemanticsAction(SemanticsActions.OnLongClick)
        rule.waitForIdle()
    }

    private val nine = (1..9).map { item("app$it") }

    @Test
    fun gridMovesFourWays() {
        showAll(nine)
        focused("app1")
        press(Key.DirectionRight)
        focused("app2")
        // Eight in a row: the ninth is under the first.
        press(Key.DirectionLeft)
        press(Key.DirectionDown)
        focused("app9")
        press(Key.DirectionUp)
        focused("app1")
    }

    @Test
    fun subtitleCountsApps() {
        showAll(nine)
        rule.onNodeWithText("9 apps").assertIsDisplayed()
    }

    @Test
    fun addSubtitleCountsApps() {
        showAdd(nine.take(3))
        rule.onNodeWithText("3 apps not on home yet · OK to add").assertIsDisplayed()
    }

    @Test
    fun okLaunches() {
        showAll(nine)
        press(Key.DirectionRight)
        press(Key.DirectionCenter)
        assertEquals(listOf("app2"), launched)
    }

    @Test
    fun menuOffersRemoveForHomeApp() {
        showAll(listOf(item("app1", onHome = true), item("app2")))
        longPress("app1")
        rule.onNodeWithTag(AppsTags.MENU_REMOVE).assertIsDisplayed().assertIsFocused()
        rule.onNodeWithTag(AppsTags.MENU_ADD).assertDoesNotExist()
        rule.onNodeWithTag(AppsTags.MENU_INFO).assertIsDisplayed()
        rule.onNodeWithTag(AppsTags.MENU_UNINSTALL).assertIsDisplayed()
        press(Key.DirectionCenter)
        assertEquals(listOf("app1"), removed)
        rule.onNodeWithTag(AppsTags.MENU).assertDoesNotExist()
        focused("app1")
    }

    @Test
    fun menuOffersAddForOtherApp() {
        showAll(listOf(item("app1", onHome = true), item("app2")))
        longPress("app2")
        rule.onNodeWithTag(AppsTags.MENU_ADD).assertIsDisplayed().assertIsFocused()
        rule.onNodeWithTag(AppsTags.MENU_REMOVE).assertDoesNotExist()
        press(Key.DirectionDown)
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        assertEquals(listOf("app2"), uninstalls)
        assertTrue(launched.isEmpty())
    }

    @Test
    fun backClosesMenuThenLeaves() {
        showAll(nine)
        longPress("app1")
        rule.pressBackKey()
        rule.onNodeWithTag(AppsTags.MENU).assertDoesNotExist()
        focused("app1")
        assertEquals(0, allBacks)
        rule.pressBackKey()
        assertEquals(1, allBacks)
    }

    @Test
    fun backOnTheDispatcherClosesMenuThenLeaves() {
        showAll(nine)
        longPress("app1")
        rule.pressBackOnDispatcher()
        rule.onNodeWithTag(AppsTags.MENU).assertDoesNotExist()
        focused("app1")
        assertEquals(0, allBacks)
        rule.pressBackOnDispatcher()
        assertEquals(1, allBacks)
    }

    @Test
    fun addRemovesTileAndKeepsFocusInGrid() {
        showAdd(nine.take(3))
        press(Key.DirectionCenter)
        assertEquals(listOf("app1"), added)
        rule.onNodeWithTag(AppsTags.tile("app1")).assertDoesNotExist()
        focused("app2")
        press(Key.DirectionRight)
        focused("app3")
        press(Key.DirectionCenter)
        focused("app2")
        assertTrue(backs.isEmpty())
    }

    @Test
    fun addingLastAppReturnsHome() {
        showAdd(listOf(item("app1")))
        press(Key.DirectionCenter)
        assertEquals(listOf<String?>("app1"), backs)
    }

    @Test
    fun backOnTheDispatcherReturnsLastAddedOrNull() {
        showAdd(nine.take(3))
        rule.pressBackOnDispatcher()
        assertEquals(listOf<String?>(null), backs)
    }

    @Test
    fun backReturnsLastAddedOrNull() {
        showAdd(nine.take(3))
        rule.pressBackKey()
        assertEquals(listOf<String?>(null), backs)
    }

    @Test
    fun backAfterAddReturnsThatApp() {
        showAdd(nine.take(3))
        press(Key.DirectionCenter)
        rule.pressBackKey()
        assertEquals(listOf<String?>("app1"), backs)
    }

    @Test
    fun addingGoesToTheNextAppEachTime() {
        showAdd(nine)
        press(Key.DirectionRight)
        press(Key.DirectionRight)
        focused("app3")
        press(Key.DirectionCenter)
        focused("app4")
        press(Key.DirectionCenter)
        focused("app5")
        assertEquals(listOf("app3", "app4"), added)
        // The last one of the list: the one before it.
        repeat(4) { press(Key.DirectionRight) }
        focused("app9")
        press(Key.DirectionCenter)
        focused("app8")
    }

    @Test
    fun anUninstalledAppGivesItsFocusToTheNext() {
        showAll(nine)
        press(Key.DirectionRight)
        press(Key.DirectionRight)
        focused("app3")
        items = nine.filter { it.packageName != "app3" }
        rule.waitForIdle()
        focused("app4")
        // Another app leaving changes nothing, and the place is still the right one afterwards.
        items = items.filter { it.packageName != "app1" }
        rule.waitForIdle()
        focused("app4")
        items = items.filter { it.packageName != "app4" }
        rule.waitForIdle()
        focused("app5")
    }
}
