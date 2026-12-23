package io.github.andrianleah.lanternfish.feature.home

import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import io.github.andrianleah.lanternfish.core.navigation.HomeFocus
import io.github.andrianleah.lanternfish.core.ui.LongPressOkGate
import io.github.andrianleah.lanternfish.core.ui.OkKeys
import io.github.andrianleah.lanternfish.designsystem.LauncherMotion
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first

/** Row key of the Add card; a package name never contains a space. */
internal const val ADD_KEY = "add card"


/** The part of the home that last gained focus. */
internal enum class Area { ROW, TOOLBAR, MENU }

/** Move in progress: [order] is the row as shown, [start] the card's index when it began. */
internal data class Move(val packageName: String, val start: Int, val order: List<String>)

/** Where focus was at some moment: the [current] row item, and the [area] that had it. */
internal data class Place(val current: String?, val area: Area)

/** A programmatic focus request; every instance asks again, even for the same target. */
internal class FocusAsk(val target: HomeFocus)

/** The current row item as the home reports it: no card for the Add card, and the card's centre once laid out. */
internal data class Reported(val card: HomeCard?, val centre: Offset?)

/** Key state that must not trigger recomposition. */
private class KeyGate {
    /** Opens the menu on an OK press's first repeat and swallows the rest of that press. */
    val longPress = LongPressOkGate()

    /** In Move, OK confirms on release only after a press seen in Move. */
    var moveOkArmed = false
}

private fun rowFocus(key: String): HomeFocus = if (key == ADD_KEY) HomeFocus.AddCard else HomeFocus.Card(key)

/** The home's [HomeState], [board] or not: the current row item is saved, so it survives while another screen is shown. */
@Composable
internal fun rememberHomeState(initialFocus: HomeFocus, homeSignal: Int, keys: List<String>, board: Boolean): HomeState {
    val current = rememberSaveable { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    return remember { HomeState(current, listState, initialFocus, homeSignal, keys) }.also { it.board = board }
}

/**
 * What the home keeps between frames: where focus is and is asked to go, the open menu, Move, and the key gate.
 * Row items are keyed by package, and the Add card by [ADD_KEY].
 */
@Stable
internal class HomeState(
    currentState: MutableState<String?>,
    val listState: LazyListState,
    initialFocus: HomeFocus,
    homeSignal: Int,
    keys: List<String>,
) {
    /** The current row item: the focused one, or the last focused while focus is elsewhere. */
    var current by currentState
        private set

    /** Where focus was last: kept up to date by the row, the toolbar and the menu. */
    var area by mutableStateOf(
        if (initialFocus == HomeFocus.AllAppsButton || initialFocus == HomeFocus.SettingsButton) Area.TOOLBAR else Area.ROW,
    )

    /**
     * The row item shown open, in its colours: the current one while focus is on it or in its menu. With focus in the
     * toolbar there is none, or two things would look focused at once.
     */
    val open: String? get() = current.takeIf { area != Area.TOOLBAR || arriving }

    /**
     * Focus has been asked for on a row item and is not there yet. The system may give it to the toolbar meanwhile, the
     * first thing on the screen: the card must not begin to close for that.
     */
    private var arriving by mutableStateOf(area == Area.ROW)

    private var rowFocused by mutableStateOf<String?>(null)

    /** The card whose menu is open. */
    var menuFor by mutableStateOf<String?>(null)
        private set

    var move by mutableStateOf<Move?>(null)
        private set

    /** A confirmed order shown until the new cards arrive, so the card does not jump back meanwhile. */
    private var pendingOrder by mutableStateOf<List<String>?>(null)

    var focusAsk by mutableStateOf<FocusAsk?>(FocusAsk(initialFocus))
        private set

    private var handledSignal = homeSignal

    /** Each row item's bounds in root pixels, once laid out. */
    val bounds = mutableStateMapOf<String, Rect>()

    private val requesters = HashMap<String, FocusRequester>()
    val allApps = FocusRequester()
    val settings = FocusRequester()

    /** The toolbar item focus enters on: the one focused last. */
    var lastToolbar by mutableStateOf(allApps)

    /** The home is a board: every tile is there, and the board itself follows the focus. */
    var board = false

    private fun isShown(key: String): Boolean =
        if (board) bounds.containsKey(key) else listState.layoutInfo.visibleItemsInfo.any { it.key == key }

    /** The part of the row an item must stay inside, in root pixels (the screen inside its margins). Set by the row. */
    var span: ClosedFloatingPointRange<Float> = 0f..Float.MAX_VALUE

    private val gate = KeyGate()
    private var previousKeys = keys

    fun requester(key: String) = requesters.getOrPut(key) { FocusRequester() }

    /** The row's order: Move's while it runs, then a confirmed one until the cards catch up, else [keys]. */
    fun order(keys: List<String>): List<String> = move?.order ?: pendingOrder ?: keys

    /** Moves focus to [target], with [order] the row as shown; a card no longer there falls back to the first. */
    suspend fun moveFocusTo(target: HomeFocus, order: List<String>) {
        when (target) {
            HomeFocus.AllAppsButton, HomeFocus.SettingsButton -> {
                val open = current
                if (open == null || (open != ADD_KEY && open !in order)) current = order.firstOrNull() ?: ADD_KEY
                arriving = false
                (if (target == HomeFocus.AllAppsButton) allApps else settings).requestFocus()
            }
            else -> {
                val wanted = (target as? HomeFocus.Card)?.packageName?.takeIf { it in order }
                val key = when {
                    wanted != null -> wanted
                    target == HomeFocus.AddCard -> ADD_KEY
                    else -> order.firstOrNull() ?: ADD_KEY
                }
                current = key
                val index = order.indexOf(key).takeIf { it >= 0 } ?: order.size
                if (!board && !isShown(key)) listState.scrollToItem(index)
                arriving = true
                snapshotFlow { isShown(key) }.first { it }
                requester(key).requestFocus()
                arriving = false
            }
        }
    }

    /** The Home key, seen once per [signal]: closes the menu, cancels Move and asks for the first card. */
    fun onHomeSignal(signal: Int) {
        if (signal == handledSignal) return
        handledSignal = signal
        menuFor = null
        move = null
        focusAsk = FocusAsk(HomeFocus.First)
    }

    /** Where focus is now. */
    fun place() = Place(current, area)

    /**
     * The home list changed: an app was added, removed, uninstalled or moved. [was] is where focus was before the
     * change showed: when the focused card leaves, the system gives focus to the first thing on the screen, the
     * toolbar, and that is not where the user went.
     */
    fun onKeysChanged(keys: List<String>, was: Place) {
        val before = previousKeys
        previousKeys = keys
        val keySet = keys.toSet()
        bounds.keys.retainAll(keySet + ADD_KEY)
        requesters.keys.retainAll(keySet + ADD_KEY)
        pendingOrder?.let { if (it == keys || it.toSet() != keySet) pendingOrder = null }
        move?.let { if (it.order.toSet() != keySet) move = null }
        menuFor?.let { if (it !in keySet) menuFor = null }
        val open = was.current
        // Not one that left while another screen was shown: the home has found its focus already.
        if (open != null && open in before && open !in keySet) {
            val neighbour = keys.getOrNull(before.indexOf(open)) ?: keys.lastOrNull() ?: ADD_KEY
            current = neighbour
            if (was.area != Area.TOOLBAR) focusAsk = FocusAsk(rowFocus(neighbour))
        }
    }

    /** The current row item among [cards] with its centre; null before there is one. */
    fun reported(cards: List<HomeCard>): Reported? = when (val key = current) {
        null -> null
        ADD_KEY -> Reported(null, null)
        else -> cards.firstOrNull { it.packageName == key }?.let { Reported(it, bounds[key]?.center) }
    }

    /** Keeps the moving card on screen once the row is laid out in its new order. */
    suspend fun bringMovingCardIntoView() {
        if (board) return
        snapshotFlow { listState.layoutInfo }.drop(1).first()
        withFrameNanos { }
        val box = move?.let { bounds[it.packageName] } ?: return
        scrollToShow(box.left, box.right)
    }

    /**
     * Scrolls the row by the least distance that puts root pixels [left]..[right] inside [span], at the cards' own pace,
     * so a scroll and the cards' change of width move together and never back.
     */
    suspend fun scrollToShow(left: Float, right: Float) {
        val delta = when {
            right > span.endInclusive -> right - span.endInclusive
            left < span.start -> left - span.start
            else -> 0f
        }
        if (delta != 0f) listState.animateScrollBy(delta, LauncherMotion.settle())
    }

    /** A row item gained or lost focus. */
    fun onRowFocus(key: String, focused: Boolean) {
        if (focused) {
            current = key
            rowFocused = key
            area = Area.ROW
        } else if (rowFocused == key) {
            rowFocused = null
        }
    }

    fun openMenu(key: String) {
        menuFor = key
    }

    /** Closes [key]'s menu and gives focus back to its card. */
    fun closeMenu(key: String) = leaveMenu(to = key, from = key)

    /**
     * Closes [key]'s menu before its card leaves the home, with [order] the row as shown: focus goes to the app after
     * it, or to the one before when it is the last.
     */
    fun closeMenuToRemove(key: String, order: List<String>) {
        val index = order.indexOf(key)
        leaveMenu(to = order.getOrNull(index + 1) ?: order.getOrNull(index - 1) ?: ADD_KEY, from = key)
    }

    /**
     * Focus leaves the menu while the menu is still there: an item that goes away focused would send it to the toolbar
     * for a moment. The card the menu was opened [from] is on screen; [to] may have to be scrolled in first.
     */
    private fun leaveMenu(to: String, from: String) {
        requester(if (isShown(to)) to else from).requestFocus()
        menuFor = null
        focusAsk = FocusAsk(rowFocus(to))
    }

    /** Ends Move with the order as it was, as Back does. */
    fun endMove() {
        move = null
    }

    /** Starts Move for [key], with [order] the row as shown. */
    fun startMove(key: String, order: List<String>) {
        gate.moveOkArmed = false
        move = Move(key, order.indexOf(key), order)
    }

    /**
     * Keys before the focused item sees them: Move takes the D-pad and OK while it runs, calling [onMove]
     * with the shown indices on a confirmed move; otherwise OK goes through the long-press gate. True if consumed.
     */
    fun onKey(event: KeyEvent, onMove: (from: Int, to: Int) -> Unit): Boolean {
        val m = move
        return when {
            m != null -> onMoveKey(event, m, onMove)
            event.key in OkKeys -> onOkKey(event)
            else -> false
        }
    }

    private fun onMoveKey(event: KeyEvent, m: Move, onMove: (from: Int, to: Int) -> Unit): Boolean {
        val down = event.type == KeyEventType.KeyDown
        when (event.key) {
            Key.DirectionLeft, Key.DirectionRight -> if (down) {
                val from = m.order.indexOf(m.packageName)
                val to = if (event.key == Key.DirectionLeft) from - 1 else from + 1
                if (to in m.order.indices) {
                    move = m.copy(order = m.order.toMutableList().apply { add(to, removeAt(from)) })
                }
            }
            // On the board too an app moves along the order; its tile, and its size with it, follow.
            Key.DirectionUp, Key.DirectionDown -> Unit
            in OkKeys -> when {
                down && event.nativeKeyEvent.repeatCount == 0 -> gate.moveOkArmed = true
                !down && gate.moveOkArmed -> {
                    val end = m.order.indexOf(m.packageName)
                    move = null
                    if (end != m.start) {
                        pendingOrder = m.order
                        onMove(m.start, end)
                    }
                }
            }
            else -> return false
        }
        return true
    }

    private fun onOkKey(event: KeyEvent): Boolean {
        val key = rowFocused
        return gate.longPress.handle(event, canOpen = menuFor == null && key != null && key != ADD_KEY) {
            menuFor = key
        }
    }
}
