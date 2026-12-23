package io.github.andrianleah.lanternfish.feature.home

import io.github.andrianleah.lanternfish.core.testing.pressBackKey
import io.github.andrianleah.lanternfish.core.testing.pressBackOnDispatcher
import androidx.compose.ui.test.requestFocus
import java.time.LocalTime
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.runtime.key
import io.github.andrianleah.lanternfish.core.text.LastUsed
import io.github.andrianleah.lanternfish.core.settings.TileSize
import io.github.andrianleah.lanternfish.core.settings.HomeStyle
import io.github.andrianleah.lanternfish.designsystem.AppColorScheme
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
    private val opened = mutableListOf<String>()
    private var sizes by mutableStateOf(emptyMap<String, TileSize>())
    private var shellBacks = 0

    private fun card(pkg: String, label: String) =
        HomeCard(pkg, label, IconSource.Letter(label.take(1)), AppColorScheme.Grey, brand = null, lastUsed = null)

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
        style: HomeStyle = HomeStyle.BLOCKS,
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
                    actions = HomeActions(
                        launch = { launched += it },
                        add = {},
                        allApps = { opened += "all apps" },
                        settings = { opened += "settings" },
                        move = { from, to -> moves += from to to },
                        // Like the view model: the card leaves the list.
                        remove = { pkg ->
                            removed += pkg
                            cards = cards.filter { it.packageName != pkg }
                        },
                        appInfo = {},
                        resize = { pkg, size -> sizes = sizes + (pkg to size) },
                    ),
                    onFocusChanged = { _, _ -> },
                    look = HomeLook(style, sizes),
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

    private fun assertRowAtRest() = cards.forEach { assertEquals(it.label, 150, width(HomeTags.card(it.packageName))) }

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

    // Four apps on the board: Alfa large, Bravo wide beside it over Charlie and Delta, and the Add tile under them all.

    @Test
    fun theBoardHasEveryAppAndTheLaunchersButtons() {
        show(style = HomeStyle.BOARD)
        listOf("app.a", "app.b", "app.c", "app.d").forEach { rule.onNodeWithTag(HomeTags.card(it)).assertIsDisplayed() }
        listOf(HomeTags.ADD, HomeTags.ALL_APPS, HomeTags.SETTINGS).forEach { rule.onNodeWithTag(it).assertIsDisplayed() }
        focused(HomeTags.card("app.a"))
        // The hour over the minutes.
        rule.onNodeWithText("21").assertIsDisplayed()
        rule.onNodeWithText("47").assertIsDisplayed()
    }

    @Test
    fun theDpadGoesAroundTheBoard() {
        show(style = HomeStyle.BOARD)
        press(Key.DirectionRight)
        focused(HomeTags.card("app.b"))
        press(Key.DirectionRight)
        focused(HomeTags.card("app.b"))
        press(Key.DirectionDown)
        focused(HomeTags.card("app.c"))
        press(Key.DirectionRight)
        focused(HomeTags.card("app.d"))
        press(Key.DirectionDown)
        focused(HomeTags.ADD)
        press(Key.DirectionLeft)
        focused(HomeTags.SETTINGS)
        press(Key.DirectionCenter)
        press(Key.DirectionLeft)
        focused(HomeTags.ALL_APPS)
        press(Key.DirectionCenter)
        assertEquals(listOf("settings", "all apps"), opened)
        press(Key.DirectionUp)
        focused(HomeTags.card("app.a"))
    }

    /** The focused tile grows and the others make room; with focus on the launcher's own tiles, every app is at rest. */
    @Test
    fun theFocusedTileGrows() {
        show(style = HomeStyle.BOARD)
        val open = width(HomeTags.card("app.a"))
        press(Key.DirectionRight)
        assertTrue(width(HomeTags.card("app.a")) < open)
        press(Key.DirectionDown)
        assertTrue(width(HomeTags.card("app.c")) > width(HomeTags.card("app.d")))
        // The board is as wide as ever: its last column ends where the margin begins.
        assertEquals(1920f - 96f, rule.onNodeWithTag(HomeTags.card("app.d")).fetchSemanticsNode().boundsInRoot.right, 1.5f)
    }

    @Test
    fun aLongBoardGoesOnToTheRight() {
        show((1..14).map { card("app.$it", "App $it") }, style = HomeStyle.BOARD)
        rule.onNodeWithTag(HomeTags.card("app.8")).assertIsNotDisplayed()
        repeat(3) { press(Key.DirectionRight) }
        val screen = rule.onRoot().fetchSemanticsNode().size.width
        val seen = rule.onNode(isFocused()).fetchSemanticsNode().boundsInRoot
        assertTrue("$seen", seen.left >= 95f && seen.right <= screen - 95f)
        rule.onNodeWithText("21").assertIsNotDisplayed()
        // And back, to the clock.
        repeat(8) { press(Key.DirectionLeft) }
        rule.onNodeWithText("21").assertIsDisplayed()
    }

    /** OK on Size goes on to the next one, and the menu stays to go on; the board changes behind it. */
    @Test
    fun theMenuChangesTheTilesSize() {
        show(style = HomeStyle.BOARD)
        press(Key.DirectionRight)
        longPress("app.b")
        press(Key.DirectionDown)
        focused(HomeTags.MENU_SIZE)
        rule.onNodeWithText("Size: Wide").assertIsDisplayed()
        press(Key.DirectionCenter)
        assertEquals(mapOf("app.b" to TileSize.SMALL), sizes)
        rule.onNodeWithText("Size: Small").assertIsDisplayed()
        press(Key.DirectionCenter)
        rule.onNodeWithText("Size: Large").assertIsDisplayed()
        rule.pressBackKey()
        focused(HomeTags.card("app.b"))
    }

    /** Wherever the app is on the board, its menu is whole on the screen and covers none of it. */
    @Test
    fun theMenuIsBesideItsTile() {
        show((1..12).map { card("app.$it", "App $it") }, style = HomeStyle.BOARD)
        val screen = rule.onRoot().fetchSemanticsNode().boundsInRoot
        for (app in 1..12) {
            signal++
            rule.waitForIdle()
            rule.onNodeWithTag(HomeTags.card("app.$app")).requestFocus()
            rule.waitForIdle()
            longPress("app.$app")
            val menu = rule.onNodeWithTag(HomeTags.MENU).fetchSemanticsNode().boundsInRoot
            val tile = rule.onNodeWithTag(HomeTags.card("app.$app")).fetchSemanticsNode().boundsInRoot
            assertTrue("app $app: $menu over $tile", !menu.overlaps(tile))
            assertTrue("app $app: $menu", menu.left >= 0f && menu.top >= 31f && menu.right <= screen.right && menu.bottom <= screen.bottom - 31f)
            rule.pressBackKey()
        }
    }

    @Test
    fun onlyTheBoardHasSizes() {
        show()
        longPress("app.a")
        rule.onNodeWithTag(HomeTags.MENU_SIZE).assertDoesNotExist()
    }

    /** The stage is the focused app's: its name is there, and changes with the focus in the dock. */
    @Test
    fun theStageShowsTheFocusedApp() {
        show(style = HomeStyle.STAGE)
        rule.onNodeWithTag(HomeTags.STAGE_NAME).assertTextEquals("Alfa")
        press(Key.DirectionRight)
        rule.onNodeWithTag(HomeTags.STAGE_NAME).assertTextEquals("Bravo")
        assertEquals(232, width(HomeTags.card("app.b")))
        assertEquals(132, width(HomeTags.card("app.a")))
        repeat(3) { press(Key.DirectionRight) }
        focused(HomeTags.ADD)
        rule.onNodeWithTag(HomeTags.STAGE_NAME).assertTextEquals("Add an app")
    }

    /** With focus in the toolbar the app stays on stage, and its place in the dock closes. */
    @Test
    fun theStageKeepsItsAppUnderTheToolbar() {
        show(style = HomeStyle.STAGE)
        press(Key.DirectionRight)
        press(Key.DirectionUp)
        focused(HomeTags.ALL_APPS)
        rule.onNodeWithTag(HomeTags.STAGE_NAME).assertTextEquals("Bravo")
        assertEquals(132, width(HomeTags.card("app.b")))
        press(Key.DirectionDown)
        focused(HomeTags.card("app.b"))
    }

    @Test
    fun theStageSaysWhenTheAppWasUsed() {
        show(four.map { it.copy(lastUsed = LastUsed.Today(LocalTime.of(21, 40))) }, style = HomeStyle.STAGE)
        rule.onNodeWithTag(HomeTags.STAGE_DETAIL).assertTextEquals("Last used · today, 21:40")
    }

    @Test
    fun everyStyleStartsEmpty() {
        var style by mutableStateOf(HomeStyle.STAGE)
        rule.setContent {
            LauncherTheme {
                key(style) { HomeScreen(emptyList(), "21:47", "", true, HomeFocus.First, 0, NoActions, { _, _ -> }, HomeLook(style)) }
            }
        }
        for (each in HomeStyle.entries) {
            style = each
            rule.waitForIdle()
            focused(HomeTags.ADD)
        }
    }

    private fun moving(style: HomeStyle) {
        show(style = style)
        startMovingB()
        press(Key.DirectionUp)
        press(Key.DirectionDown)
        press(Key.DirectionRight)
        press(Key.DirectionCenter)
        assertEquals(listOf(1 to 2), moves)
        rule.onNodeWithText(MOVE_HINT).assertDoesNotExist()
        focused(HomeTags.card("app.b"))
        assertTrue(launched.isEmpty())
    }

    @Test fun anAppMovesOnTheStage() = moving(HomeStyle.STAGE)

    @Test fun anAppMovesOnTheBoard() = moving(HomeStyle.BOARD)

    @Test
    fun upGoesToToolbarAndDownReturns() {
        show()
        press(Key.DirectionRight)
        press(Key.DirectionUp)
        focused(HomeTags.ALL_APPS)
        press(Key.DirectionDown)
        focused(HomeTags.card("app.b"))
    }

    /** Only what has the focus looks focused: with focus in the toolbar, the whole row is at rest. */
    @Test
    fun toolbarFocusClosesTheCardAndDownOpensItAgain() {
        show()
        press(Key.DirectionRight)
        press(Key.DirectionUp)
        focused(HomeTags.ALL_APPS)
        assertRowAtRest()
        press(Key.DirectionDown)
        focused(HomeTags.card("app.b"))
        assertEquals(744, width(HomeTags.card("app.b")))
        assertEquals(150, width(HomeTags.card("app.a")))
    }

    @Test
    fun comingBackToTheToolbarOpensNoCard() {
        show(focus = HomeFocus.SettingsButton)
        focused(HomeTags.SETTINGS)
        assertRowAtRest()
    }

    /** The menu belongs to its card, so the card stays open under it. */
    @Test
    fun menuKeepsItsCardOpen() {
        show()
        press(Key.DirectionRight)
        longPress("app.b")
        assertEquals(744, width(HomeTags.card("app.b")))
    }

    /** The last card, opened by scrolling the row, opens whole again after the toolbar. */
    @Test
    fun theLastCardOpensWholeAgainAfterTheToolbar() {
        show(initial = (1..9).map { card("app.$it", "App $it") }, focus = HomeFocus.Card("app.9"))
        press(Key.DirectionUp)
        assertEquals(150, width(HomeTags.card("app.9")))
        press(Key.DirectionDown)
        focused(HomeTags.card("app.9"))
        assertEquals(744, width(HomeTags.card("app.9")))
        assertTrue(left(HomeTags.card("app.9")) + 744f <= 1920f - 95f)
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
        assertEquals(260f, left(HomeTags.card("app.b")))
        assertEquals(260f, menu.left)
        assertEquals(584f - 32f, menu.bottom)
        assertEquals(230f, menu.top)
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
        val NoActions = HomeActions({}, {}, {}, {}, { _, _ -> }, {}, {}, { _, _ -> })
    }

    /** Opens the menu of the focused card [pkg] and chooses Remove from home. */
    private fun remove(pkg: String) {
        focused(HomeTags.card(pkg))
        longPress(pkg)
        while (rule.onAllNodes(hasTestTag(HomeTags.MENU_REMOVE) and isFocused()).fetchSemanticsNodes().isEmpty()) press(Key.DirectionDown)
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

    private fun removalGoesToTheNextThenThePrevious(style: HomeStyle) {
        show(four, HomeFocus.Card("app.b"), style)
        remove("app.b")
        focused(HomeTags.card("app.c"))
        // On the board Delta is under Charlie now.
        press(if (style == HomeStyle.BOARD) Key.DirectionDown else Key.DirectionRight)
        // Delta is the last app now: the one before it takes the focus.
        remove("app.d")
        focused(HomeTags.card("app.c"))
        remove("app.c")
        focused(HomeTags.card("app.a"))
        remove("app.a")
        focused(HomeTags.ADD)
        assertEquals(listOf("app.b", "app.d", "app.c", "app.a"), removed)
    }

    @Test fun removingABlockGoesToTheNextThenThePrevious() = removalGoesToTheNextThenThePrevious(HomeStyle.BLOCKS)

    @Test fun removingFromTheStageGoesToTheNextThenThePrevious() = removalGoesToTheNextThenThePrevious(HomeStyle.STAGE)

    @Test fun removingATileGoesToTheNextThenThePrevious() = removalGoesToTheNextThenThePrevious(HomeStyle.BOARD)

    /** Uninstalled from its App info screen, or from a PC, with the focus on it. */
    @Test
    fun anUninstalledTileGivesItsFocusToTheNext() {
        show(four, HomeFocus.Card("app.c"), HomeStyle.BOARD)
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
