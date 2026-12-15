package io.github.andrianleah.lanternfish.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type

/**
 * Focus over a short vertical list of [count] items, as in the app menus and the pickers, that wraps around:
 * D-pad Up on the first item moves focus to the last, and Down on the last to the first. Each item takes
 * [item] with its index. A held key stops at the end: only a new press goes around. The home row and the grids, which
 * scroll, stop at their edges. A list that scrolls passes [reach], which brings an item on screen before it takes focus.
 */
// Each item's modifier holds this list's own focus requesters, so it is a member rather than an extension of Modifier.
@Suppress("ModifierFactoryExtensionFunction")
@Stable
class WrapFocus(
    private val count: Int,
    private val reach: (index: Int, focus: () -> Unit) -> Unit = { _, focus -> focus() },
) {
    private val requesters = List(count) { FocusRequester() }

    fun requestFocus(index: Int) {
        requesters.getOrNull(index)?.let { reach(index) { it.requestFocus() } }
    }

    fun item(index: Int): Modifier = Modifier
        .onPreviewKeyEvent { event ->
            val target = when {
                event.type != KeyEventType.KeyDown || event.nativeKeyEvent.repeatCount > 0 -> null
                event.key == Key.DirectionUp && index == 0 -> count - 1
                event.key == Key.DirectionDown && index == count - 1 -> 0
                else -> null
            }
            target?.let(::requestFocus) != null
        }
        .focusRequester(requesters[index])
}

@Composable
fun rememberWrapFocus(count: Int): WrapFocus = remember(count) { WrapFocus(count) }

/**
 * Makes a vertical group wrap around without knowing its items: D-pad Up and Down move as usual, and where there is
 * nothing further a new press asks [wrap] for the other end. A held key stops there, as in [WrapFocus].
 */
fun Modifier.wrapVertically(focusManager: FocusManager, wrap: (FocusDirection) -> Unit): Modifier = onKeyEvent { event ->
    val direction = when (event.key) {
        Key.DirectionUp -> FocusDirection.Up
        Key.DirectionDown -> FocusDirection.Down
        else -> return@onKeyEvent false
    }
    if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
    if (!focusManager.moveFocus(direction) && event.nativeKeyEvent.repeatCount == 0) wrap(direction)
    true
}
