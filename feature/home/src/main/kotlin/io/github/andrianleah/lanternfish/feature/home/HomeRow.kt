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
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import io.github.andrianleah.lanternfish.core.ui.rememberLocalizedText
import io.github.andrianleah.lanternfish.core.ui.DpadDirections
import io.github.andrianleah.lanternfish.designsystem.Dimens
import io.github.andrianleah.lanternfish.designsystem.components.AddCard
import io.github.andrianleah.lanternfish.designsystem.components.AppCard
import io.github.andrianleah.lanternfish.designsystem.components.AppCardClosedWidth
import io.github.andrianleah.lanternfish.designsystem.components.AddCardOpenWidth
import io.github.andrianleah.lanternfish.designsystem.components.AppCardOpenWidth

/**
 * The row of home apps, [shown] in the order the [state] gives, closed by the Add card. The current card is open and
 * scrolls whole on screen as it opens; ↓ from the toolbar comes back to it, and ← → never leave the row.
 */
@Composable
internal fun HomeRow(
    state: HomeState,
    shown: List<HomeCard>,
    h24: Boolean,
    onLaunch: (String) -> Unit,
    onAdd: () -> Unit,
) {
    val listState = state.listState
    val text = rememberLocalizedText()
    val density = LocalDensity.current
    // On a TV, lazy lists pivot the focused item to 30 % of their width, and any bring-into-view re-aims every frame at
    // a card that is still moving: with cards that change width, both jump the row one way and back. The home row
    // scrolls only by [opening], once per change, by where the open item will end up.
    val margin = with(density) { Dimens.Margin.toPx() }
    CompositionLocalProvider(LocalBringIntoViewSpec provides NoAutoScroll) {
    LazyRow(
        state = listState,
        modifier = Modifier
            .padding(top = 580.dp)
            .fillMaxWidth()
            .height(360.dp)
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
        contentPadding = PaddingValues(horizontal = Dimens.Margin),
        horizontalArrangement = Arrangement.spacedBy(Dimens.Gap),
    ) {
        items(shown, key = { it.packageName }) { card ->
            val key = card.packageName
            val moving = state.move?.packageName == key
            OpenInMargins(state, key, with(density) { AppCardOpenWidth.toPx() }, with(density) { AppCardClosedWidth.toPx() })
            AppCard(
                name = card.label,
                lastUsed = card.lastUsed?.let { text.lastUsed(it, h24) },
                icon = card.icon,
                colors = card.colors,
                moving = moving,
                onClick = { onLaunch(key) },
                onLongClick = { state.openMenu(key) },
                expanded = state.current == key,
                shapeKey = key,
                openWithFocus = false,
                modifier = Modifier
                    .rowItem(state, key)
                    .testTag(HomeTags.card(key))
                    .onGloballyPositioned {
                        val box = Rect(it.positionInRoot(), it.size.toSize())
                        if (state.bounds[key] != box) state.bounds[key] = box
                    }

            )
        }
        item(key = ADD_KEY) {
            OpenInMargins(state, ADD_KEY, with(density) { AddCardOpenWidth.toPx() }, with(density) { AppCardClosedWidth.toPx() })
            AddCard(
                label = stringResource(R.string.home_add_card),
                onClick = onAdd,
                modifier = Modifier.rowItem(state, ADD_KEY).testTag(HomeTags.ADD),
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
 * Once, as [key] becomes the current item, scrolls the row so that it will be whole inside the margins when open
 * ([openWidth] wide). Where it ends up: a still-open item on its left closes to [closedWidth] and pulls it left by what
 * it gives back. The scroll runs on the cards' own spring, so the row moves one way and stops where it should.
 */
@Composable
private fun OpenInMargins(state: HomeState, key: String, openWidth: Float, closedWidth: Float) {
    val opening = state.current == key && state.move == null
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
