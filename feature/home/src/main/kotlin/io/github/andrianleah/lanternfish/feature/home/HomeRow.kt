package io.github.andrianleah.lanternfish.feature.home

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.toSize
import io.github.andrianleah.lanternfish.core.ui.DpadDirections
import io.github.andrianleah.lanternfish.designsystem.LayoutTokens
import io.github.andrianleah.lanternfish.designsystem.components.BlockAddOpenWidth
import io.github.andrianleah.lanternfish.designsystem.components.BlockClosedWidth
import io.github.andrianleah.lanternfish.designsystem.components.BlockHeight
import io.github.andrianleah.lanternfish.designsystem.components.BlockOpenWidth
import io.github.andrianleah.lanternfish.designsystem.components.DockClosedWidth
import io.github.andrianleah.lanternfish.designsystem.components.DockHeight
import io.github.andrianleah.lanternfish.designsystem.components.DockOpenWidth

/** The home's own margin: closer to the edge than the other screens', as its tiles are large. */
internal val HomeMargin = LayoutTokens.MarginHorizontal

/** Where a row of the home is, and its items' widths: closed, open, and the Add item's when open. */
internal class RowLook(val top: Dp, val height: Dp, val closed: Dp, val open: Dp, val addOpen: Dp, val gap: Dp) {
    companion object {
        val Blocks = RowLook(HomeScreenTokens.BlocksTop, BlockHeight, BlockClosedWidth, BlockOpenWidth, BlockAddOpenWidth, HomeScreenTokens.BlocksGap)
        val Dock = RowLook(HomeScreenTokens.DockTop, DockHeight, DockClosedWidth, DockOpenWidth, DockOpenWidth, HomeScreenTokens.DockGap)
    }
}

/**
 * The home apps in a row, [shown] in the order the [state] gives, closed by the Add item. The current one is open and
 * scrolls whole on screen as it opens; ↓ from the toolbar comes back to it, and ← → never leave the row. [app] and [add]
 * draw the items, with the modifier they are given.
 */
@Composable
internal fun HomeRow(
    state: HomeState,
    shown: List<HomeCard>,
    look: RowLook,
    entrance: Entrance?,
    add: @Composable (Modifier) -> Unit,
    app: @Composable (HomeCard, Modifier) -> Unit,
) {
    val listState = state.listState
    val density = LocalDensity.current
    // On a TV, lazy lists pivot the focused item to 30 % of their width, and any bring-into-view re-aims every frame at
    // a card that is still moving: with cards that change width, both jump the row one way and back. The home row
    // scrolls only by [OpenInMargins], once per change, by where the open item will end up.
    val margin = with(density) { HomeMargin.toPx() }
    val closed = with(density) { look.closed.toPx() }
    CompositionLocalProvider(LocalBringIntoViewSpec provides NoAutoScroll) {
        LazyRow(
            state = listState,
            modifier = Modifier
                .padding(top = look.top)
                .fillMaxWidth()
                .height(look.height)
                .focusProperties {
                    // ↓ from the toolbar comes back to the current card.
                    onEnter = {
                        val key = state.current
                        if (requestedFocusDirection in DpadDirections && key != null &&
                            listState.layoutInfo.visibleItemsInfo.any { it.key == key }
                        ) {
                            state.requester(key).requestFocus()
                        }
                    }
                    onExit = {
                        val direction = requestedFocusDirection
                        if (direction == FocusDirection.Left || direction == FocusDirection.Right) cancelFocusChange()
                    }
                }
                .focusGroup()
                .onSizeChanged { state.span = margin..(it.width - margin) },
            contentPadding = PaddingValues(horizontal = HomeMargin),
            horizontalArrangement = Arrangement.spacedBy(look.gap),
        ) {
            itemsIndexed(shown, key = { _, it -> it.packageName }) { index, card ->
                val key = card.packageName
                OpenInMargins(state, key, with(density) { look.open.toPx() }, closed)
                app(
                    card,
                    Modifier
                        .rowItem(state, key)
                        .testTag(HomeTags.card(key))
                        // Before the entrance, so that the place reported is the card's own, not where that draws it.
                        .reportBounds(state, key)
                        .entering(entrance, index),
                )
            }
            item(key = ADD_KEY) {
                OpenInMargins(state, ADD_KEY, with(density) { look.addOpen.toPx() }, closed)
                add(
                    Modifier
                        .rowItem(state, ADD_KEY)
                        .testTag(HomeTags.ADD)
                        .reportBounds(state, ADD_KEY)
                        .entering(entrance, shown.size),
                )
            }
        }
    }
}

/** Focus never scrolls the home row: [OpenInMargins] and Move do, by where the open item will end up. */
internal object NoAutoScroll : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float = 0f
}

/**
 * Once, as [key] becomes the open item, scrolls the row so that it will be whole inside the margins when open
 * ([openWidth] wide). Where it ends up: a still-open item on its left closes to [closedWidth] and pulls it left by what
 * it gives back. The scroll runs on the cards' own spring, so the row moves one way and stops where it should.
 */
@Composable
private fun OpenInMargins(state: HomeState, key: String, openWidth: Float, closedWidth: Float) {
    val opening = state.open == key && state.move == null
    LaunchedEffect(opening) {
        if (!opening) return@LaunchedEffect
        val mine = state.bounds[key] ?: return@LaunchedEffect
        val visible = state.listState.layoutInfo.visibleItemsInfo.mapTo(HashSet()) { it.key }
        val shift = state.bounds.filter { (k, box) -> k != key && k in visible && box.right <= mine.left + 1f && box.width > closedWidth + 1f }
            .values.sumOf { (it.width - closedWidth).toDouble() }.toFloat()
        val left = mine.left - shift
        state.scrollToShow(left, left + openWidth)
    }
}

internal fun Modifier.rowItem(state: HomeState, key: String) = this
    .focusRequester(state.requester(key))
    .onFocusChanged { state.onRowFocus(key, it.isFocused) }

/** Keeps [state]'s bounds of [key] up to date, in root pixels: the menu sits by them, and the background glows there. */
internal fun Modifier.reportBounds(state: HomeState, key: String) = onGloballyPositioned {
    val box = Rect(it.positionInRoot(), it.size.toSize())
    if (state.bounds[key] != box) state.bounds[key] = box
}
