package io.github.andrianleah.lanternfish.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type

/**
 * Focus over a short vertical list of [count] items, as in the app menus and the pickers, that wraps around:
 * D-pad Up on the first item moves focus to the last, and Down on the last to the first. Each item takes
 * [item] with its index. Longer lists, the home row, the grids and the settings rows stop at their edges.
 */
@Stable
class WrapFocus(private val count: Int) {
    private val requesters = List(count) { FocusRequester() }

    fun requestFocus(index: Int) {
        requesters.getOrNull(index)?.requestFocus()
    }

    fun item(index: Int): Modifier = Modifier
        .onPreviewKeyEvent { event ->
            val target = when {
                event.type != KeyEventType.KeyDown -> null
                event.key == Key.DirectionUp && index == 0 -> count - 1
                event.key == Key.DirectionDown && index == count - 1 -> 0
                else -> null
            }
            target?.let { requesters[it].requestFocus() } != null
        }
        .focusRequester(requesters[index])
}

@Composable
fun rememberWrapFocus(count: Int): WrapFocus = remember(count) { WrapFocus(count) }
