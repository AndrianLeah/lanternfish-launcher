package io.github.andrianleah.lanternfish.feature.home

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.andrianleah.lanternfish.core.navigation.HomeFocus
import io.github.andrianleah.lanternfish.core.settings.HomeLayout
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import io.github.andrianleah.lanternfish.designsystem.NeutralAppColors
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
class HomeScreenTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    /**
     * Like a TV, which has no touch: when the focused item leaves, the system itself gives focus to the first thing on
     * the screen. In touch mode, a test's default, it doesn't.
     */
    @Before fun noTouch() = InstrumentationRegistry.getInstrumentation().setInTouchMode(false)

    private val launched = mutableListOf<String>()
    private val removed = mutableListOf<String>()
    private val moves = mutableListOf<Pair<Int, Int>>()
    private var shellBacks = 0

    private fun card(pkg: String, label: String) =
        HomeCard(pkg, label, IconSource.Letter(label.take(1)), NeutralAppColors, brand = null, lastUsed = null)

    private val four = listOf(
        card("app.a", "Alfa"),
        card("app.b", "Bravo"),
        card("app.c", "Charlie"),
        card("app.d", "Delta"),
    )

    private var cards by mutableStateOf(four)
    private var signal by mutableIntStateOf(0)

    private fun show(
        initial: List<HomeCard> = four,
        focus: HomeFocus = HomeFocus.First,
        layout: HomeLayout = HomeLayout.ROW,
        columns: Int = 3,
    ) {
        cards = initial
        rule.setContent {
            LauncherTheme {
                // The shell's own Back, which goes home from the home itself; layers over the home must not reach it.
                BackHandler { shellBacks++ }
                HomeScreen(
                    cards = cards,
                    time = "21:47",
                    date = "Saturday, December 12",
                    h24 = true,
                    initialFocus = focus,
                    homeSignal = signal,
                    onLaunch = { launched += it },
                    onAdd = {},
                    onAllApps = {},
                    onSettings = {},
                    onMove = { from, to -> moves += from to to },
                    // Like the view model: the card leaves the list.
                    onRemove = { pkg ->
                        removed += pkg
                        cards = cards.filter { it.packageName != pkg }
                    },
                    onAppInfo = {},
                    onFocusChanged = { _, _ -> },
                    layout = layout,
                    columns = columns,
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

    private fun left(tag: String) = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.left

    private fun width(tag: String) = rule.onNodeWithTag(tag).fetchSemanticsNode().size.width

    private fun longPress(pkg: String) {
        rule.onNodeWithTag(HomeTags.card(pkg)).performSemanticsAction(SemanticsActions.OnLongClick)
        rule.waitForIdle()
    }

    /** Focus card b, open its menu and choose Move. */
    private fun startMovingB() {
        press(Key.DirectionRight)
        longPress("app.b")
        press(Key.DirectionCenter)
        rule.onNodeWithText(MOVE_HINT).assertIsDisplayed()
    }

    @Test
    fun firstRunFocusesAddCard() {
        show(emptyList())
        focused(HomeTags.ADD)
        rule.onNodeWithText(EMPTY_HINT).assertIsDisplayed()
    }

    @Test
    fun initialFocusOnCard() {
        show(focus = HomeFocus.Card("app.c"))
        focused(HomeTags.card("app.c"))
    }

    @Test
    fun goneCardFallsBackToFirst() {
        show(focus = HomeFocus.Card("app.gone"))
        focused(HomeTags.card("app.a"))
    }

    @Test
    fun initialFocusOnSettingsButton() {
        show(focus = HomeFocus.SettingsButton)
        focused(HomeTags.SETTINGS)
        press(Key.DirectionDown)
        focused(HomeTags.card("app.a"))
    }

    @Test
    fun lastCardOpensWholeOnScreen() {
        // All four fit while narrow, so nothing scrolls before Delta opens towards the edge.
        show(four, HomeFocus.Card("app.d"))
        focused(HomeTags.card("app.d"))
        val box = rule.onNodeWithTag(HomeTags.card("app.d")).fetchSemanticsNode().boundsInRoot
        val screen = rule.onRoot().fetchSemanticsNode().size.width
        assertTrue("card ends at ${box.right}, screen is $screen", box.right <= screen)
    }

    @Test
    fun rightMovesFocusAlongRow() {
        show()
        focused(HomeTags.card("app.a"))
        press(Key.DirectionRight)
        focused(HomeTags.card("app.b"))
        press(Key.DirectionRight)
        focused(HomeTags.card("app.c"))
    }

    private fun cards(vararg labels: String) = labels.map { card("app.${it.lowercase()}", it) }

    @Test
    fun gridShowsEveryAppAndTheAddTile() {
        show(layout = HomeLayout.GRID)
        listOf("app.a", "app.b", "app.c", "app.d").forEach { rule.onNodeWithTag(HomeTags.card(it)).assertIsDisplayed() }
        rule.onNodeWithTag(HomeTags.ADD).assertIsDisplayed()
        focused(HomeTags.card("app.a"))
    }

    @Test
    fun gridMovesFocusAcrossAndDown() {
        // Three columns: Alfa Bravo Charlie, then Delta and the Add tile.
        show(layout = HomeLayout.GRID)
        press(Key.DirectionRight)
        focused(HomeTags.card("app.b"))
        press(Key.DirectionDown)
        focused(HomeTags.ADD)
        press(Key.DirectionLeft)
        focused(HomeTags.card("app.d"))
        press(Key.DirectionUp)
        focused(HomeTags.card("app.a"))
    }

    @Test
    fun gridNeverLeavesSideways() {
        show(layout = HomeLayout.GRID)
        press(Key.DirectionLeft)
        focused(HomeTags.card("app.a"))
        press(Key.DirectionRight)
        press(Key.DirectionRight)
        press(Key.DirectionRight)
        focused(HomeTags.card("app.c"))
    }

    @Test
    fun gridUpFromTheTopRowGoesToTheToolbar() {
        show(layout = HomeLayout.GRID)
        press(Key.DirectionRight)
        press(Key.DirectionUp)
        focused(HomeTags.ALL_APPS)
        press(Key.DirectionDown)
        focused(HomeTags.card("app.b"))
    }

    @Test
    fun gridShowsTwoRowsAndScrollsAWholeRow() {
        // Alfa Bravo Charlie / Delta Echo Foxtrot / Golf Hotel and the Add tile: the third row is off screen.
        show(cards("Alfa", "Bravo", "Charlie", "Delta", "Echo", "Foxtrot", "Golf", "Hotel"), layout = HomeLayout.GRID)
        rule.onNodeWithTag(HomeTags.card("app.golf")).assertIsNotDisplayed()
        press(Key.DirectionDown)
        press(Key.DirectionDown)
        focused(HomeTags.card("app.golf"))
        rule.onNodeWithTag(HomeTags.card("app.golf")).assertIsDisplayed()
        rule.onNodeWithTag(HomeTags.card("app.delta")).assertIsDisplayed()
        rule.onNodeWithTag(HomeTags.card("app.alfa")).assertIsNotDisplayed()
    }

    @Test
    fun gridMoveGoesByRows() {
        show(cards("Alfa", "Bravo", "Charlie", "Delta", "Echo", "Foxtrot"), layout = HomeLayout.GRID)
        press(Key.DirectionRight)
        longPress("app.bravo")
        press(Key.DirectionCenter)
        rule.onNodeWithText(MOVE_HINT_GRID).assertIsDisplayed()
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        assertEquals(listOf(1 to 4), moves)
    }

    @Test
    fun upGoesToToolbarAndDownReturns() {
        show()
        press(Key.DirectionRight)
        press(Key.DirectionUp)
        focused(HomeTags.ALL_APPS)
        press(Key.DirectionDown)
        focused(HomeTags.card("app.b"))
    }

    @Test
    fun toolbarFocusKeepsCardOpen() {
        show()
        press(Key.DirectionRight)
        press(Key.DirectionUp)
        focused(HomeTags.ALL_APPS)
        assertEquals(640, width(HomeTags.card("app.b")))
        assertEquals(172, width(HomeTags.card("app.a")))
    }

    @Test
    fun okLaunchesFocusedApp() {
        show()
        press(Key.DirectionRight)
        press(Key.DirectionCenter)
        assertEquals(listOf("app.b"), launched)
    }

    @Test
    fun longPressOpensMenuWithThreeItems() {
        show()
        press(Key.DirectionRight)
        longPress("app.b")
        rule.onNodeWithText("Move").assertIsDisplayed()
        rule.onNodeWithText("Remove from home").assertIsDisplayed()
        rule.onNodeWithText("App info").assertIsDisplayed()
        focused(HomeTags.MENU_MOVE)
    }

    @Test
    fun menuSitsAboveCard() {
        show()
        press(Key.DirectionRight)
        longPress("app.b")
        val menu = rule.onNodeWithTag(HomeTags.MENU).fetchSemanticsNode().boundsInRoot
        assertEquals(306f, left(HomeTags.card("app.b")))
        assertEquals(306f, menu.left)
        assertEquals(580f - 32f, menu.bottom)
        assertEquals(226f, menu.top)
    }

    @Test
    fun menuKeepsFocusAndBackReturnsToCard() {
        show()
        press(Key.DirectionRight)
        longPress("app.b")
        focused(HomeTags.MENU_MOVE)
        // Up and Down wrap at the ends (menuFocusWrapsAround); Left and Right never leave the menu.
        repeat(2) { press(Key.DirectionDown) }
        focused(HomeTags.MENU_INFO)
        press(Key.DirectionLeft)
        press(Key.DirectionRight)
        focused(HomeTags.MENU_INFO)
        rule.pressBackKey()
        rule.onNodeWithTag(HomeTags.MENU_MOVE).assertDoesNotExist()
        focused(HomeTags.card("app.b"))
        assertTrue(launched.isEmpty())
        assertEquals(0, shellBacks)
    }

    @Test
    fun menuClosesOnDispatcherBack() {
        show()
        press(Key.DirectionRight)
        longPress("app.b")
        focused(HomeTags.MENU_MOVE)
        rule.pressBackOnDispatcher()
        rule.onNodeWithTag(HomeTags.MENU_MOVE).assertDoesNotExist()
        focused(HomeTags.card("app.b"))
        assertEquals(0, shellBacks)
    }

    @Test
    fun menuFocusWrapsAround() {
        show()
        press(Key.DirectionRight)
        longPress("app.b")
        focused(HomeTags.MENU_MOVE)
        press(Key.DirectionUp)
        focused(HomeTags.MENU_INFO)
        press(Key.DirectionDown)
        focused(HomeTags.MENU_MOVE)
    }

    @Test
    fun longPressKeyOpensMenuWithoutStartingMove() {
        show()
        press(Key.DirectionRight)
        rule.onRoot().performKeyInput {
            keyDown(Key.DirectionCenter)
            advanceEventTime(700)
            keyUp(Key.DirectionCenter)
        }
        rule.waitForIdle()
        focused(HomeTags.MENU_MOVE)
        rule.onNodeWithText(MOVE_HINT).assertDoesNotExist()
        assertTrue(launched.isEmpty())
        press(Key.DirectionCenter)
        rule.onNodeWithText(MOVE_HINT).assertIsDisplayed()
    }

    @Test
    fun moveThenOkReorders() {
        show()
        startMovingB()
        press(Key.DirectionRight)
        press(Key.DirectionCenter)
        assertEquals(listOf(1 to 2), moves)
        rule.onNodeWithText(MOVE_HINT).assertDoesNotExist()
        assertTrue(left(HomeTags.card("app.c")) < left(HomeTags.card("app.b")))
        focused(HomeTags.card("app.b"))
        assertTrue(launched.isEmpty())
    }

    @Test
    fun moveNeverPassesAddCard() {
        show()
        startMovingB()
        repeat(5) { press(Key.DirectionRight) }
        press(Key.DirectionCenter)
        assertEquals(listOf(1 to 3), moves)
    }

    @Test
    fun moveClosesOnBackKey() {
        show()
        startMovingB()
        press(Key.DirectionRight)
        rule.pressBackKey()
        assertTrue(moves.isEmpty())
        rule.onNodeWithText(MOVE_HINT).assertDoesNotExist()
        assertTrue(left(HomeTags.card("app.b")) < left(HomeTags.card("app.c")))
        focused(HomeTags.card("app.b"))
        assertEquals(0, shellBacks)
    }

    @Test
    fun moveClosesOnDispatcherBack() {
        show()
        startMovingB()
        press(Key.DirectionRight)
        rule.pressBackOnDispatcher()
        assertTrue(moves.isEmpty())
        rule.onNodeWithText(MOVE_HINT).assertDoesNotExist()
        assertTrue(left(HomeTags.card("app.b")) < left(HomeTags.card("app.c")))
        focused(HomeTags.card("app.b"))
        assertEquals(0, shellBacks)
    }

    @Test
    fun backOutsideMoveReachesTheShell() {
        show()
        rule.pressBackOnDispatcher()
        rule.pressBackKey()
        assertEquals(2, shellBacks)
    }

    @Test
    fun removesCardWhenAppUninstalled() {
        show()
        press(Key.DirectionRight)
        focused(HomeTags.card("app.b"))
        cards = four.filter { it.packageName != "app.b" }
        rule.waitForIdle()
        rule.onNodeWithTag(HomeTags.card("app.b")).assertDoesNotExist()
        focused(HomeTags.card("app.c"))
    }

    @Test
    fun removingLastCardFocusesAddCard() {
        show(four.take(1))
        cards = emptyList()
        rule.waitForIdle()
        focused(HomeTags.ADD)
    }

    @Test
    fun homeSignalCancelsMoveAndClosesMenu() {
        show()
        startMovingB()
        press(Key.DirectionRight)
        signal++
        rule.waitForIdle()
        assertTrue(moves.isEmpty())
        rule.onNodeWithText(MOVE_HINT).assertDoesNotExist()
        assertTrue(left(HomeTags.card("app.b")) < left(HomeTags.card("app.c")))
        focused(HomeTags.card("app.a"))

        press(Key.DirectionRight)
        longPress("app.b")
        focused(HomeTags.MENU_MOVE)
        signal++
        rule.waitForIdle()
        rule.onNodeWithTag(HomeTags.MENU_MOVE).assertDoesNotExist()
        focused(HomeTags.card("app.a"))
    }

    private companion object {
        const val EMPTY_HINT = "Add the apps you use most: you’ll find them here, in the order you like."
        const val MOVE_HINT = "← → move   ·   OK confirm   ·   Back cancel"
        const val MOVE_HINT_GRID = "← → ↑ ↓ move   ·   OK confirm   ·   Back cancel"
    }

    /** Opens the menu of the focused card [pkg] and chooses Remove from home. */
    private fun remove(pkg: String) {
        focused(HomeTags.card(pkg))
        longPress(pkg)
        press(Key.DirectionDown)
        focused(HomeTags.MENU_REMOVE)
        // Frame by frame: the toolbar never lights up on the way.
        rule.mainClock.autoAdvance = false
        rule.onRoot().performKeyInput { pressKey(Key.DirectionCenter) }
        repeat(10) {
            rule.mainClock.advanceTimeByFrame()
            rule.onNodeWithTag(HomeTags.ALL_APPS).assertIsNotFocused()
        }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        rule.onNodeWithTag(HomeTags.card(pkg)).assertDoesNotExist()
    }

    private fun removalGoesToTheNextThenThePrevious(layout: HomeLayout) {
        show(four, HomeFocus.Card("app.b"), layout)
        remove("app.b")
        focused(HomeTags.card("app.c"))
        press(Key.DirectionRight)
        // Delta is the last app now: the one before it takes the focus.
        remove("app.d")
        focused(HomeTags.card("app.c"))
        remove("app.c")
        focused(HomeTags.card("app.a"))
        remove("app.a")
        focused(HomeTags.ADD)
        assertEquals(listOf("app.b", "app.d", "app.c", "app.a"), removed)
    }

    @Test
    fun removingACardGoesToTheNextThenThePrevious() = removalGoesToTheNextThenThePrevious(HomeLayout.ROW)

    @Test
    fun removingATileGoesToTheNextThenThePrevious() = removalGoesToTheNextThenThePrevious(HomeLayout.GRID)

    /** Uninstalled from its App info screen, or from a PC, with the focus on it. */
    @Test
    fun anUninstalledTileGivesItsFocusToTheNext() {
        show(four, HomeFocus.Card("app.c"), HomeLayout.GRID)
        cards = four.filter { it.packageName != "app.c" }
        rule.waitForIdle()
        focused(HomeTags.card("app.d"))
    }

    @Test
    fun anUninstallNeverTakesTheFocusFromTheToolbar() {
        show(four, HomeFocus.Card("app.c"))
        press(Key.DirectionUp)
        focused(HomeTags.ALL_APPS)
        press(Key.DirectionRight)
        focused(HomeTags.SETTINGS)
        cards = four.filter { it.packageName != "app.c" }
        rule.waitForIdle()
        focused(HomeTags.SETTINGS)
        press(Key.DirectionDown)
        focused(HomeTags.card("app.d"))
    }
}
