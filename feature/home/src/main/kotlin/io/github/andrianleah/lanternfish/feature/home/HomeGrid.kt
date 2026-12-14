package io.github.andrianleah.lanternfish.feature.home

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import io.github.andrianleah.lanternfish.core.ui.DpadDirections
import io.github.andrianleah.lanternfish.designsystem.Dimens
import io.github.andrianleah.lanternfish.designsystem.components.AddTile
import io.github.andrianleah.lanternfish.designsystem.components.HomeTile

/** Where the grid sits: under the clock, down to where the row's cards end. */
internal val GridTop = 300.dp
private val GridHeight = 640.dp

/**
 * The home apps as a grid of [columns] tiles, two rows on screen, closed by the Add tile; more rows scroll, a whole row
 * at a time. The current tile is open; ↓ from the toolbar comes back to it, ↑ from the top row goes to the toolbar,
 * and focus never leaves the grid any other way.
 */
@Composable
internal fun HomeGrid(
    state: HomeState,
    shown: List<HomeCard>,
    columns: Int,
    onLaunch: (String) -> Unit,
    onAdd: () -> Unit,
) {
    val gridState = state.gridState
    BoxWithConstraints(
        Modifier
            .padding(start = Dimens.Margin, end = Dimens.Margin, top = GridTop)
            .fillMaxWidth()
            .height(GridHeight),
    ) {
        val rowHeight = (maxHeight - Dimens.Gap) / 2
        // A TV pivots the focused item to 30 % of the list by default; rows exactly half the grid tall scroll by whole
        // rows when moved only as far as the next one needs.
        CompositionLocalProvider(LocalBringIntoViewSpec provides WholeRows) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                state = gridState,
                verticalArrangement = Arrangement.spacedBy(Dimens.Gap),
                horizontalArrangement = Arrangement.spacedBy(Dimens.Gap),
                modifier = Modifier
                    .fillMaxSize()
                    .focusProperties {
                        // ↓ from the toolbar comes back to the current tile.
                        onEnter = {
                            val key = state.current
                            if (requestedFocusDirection in DpadDirections && key != null &&
                                gridState.layoutInfo.visibleItemsInfo.any { it.key == key }
                            ) {
                                state.requester(key).requestFocus()
                            }
                        }
                        // ↑ from the top row goes to the toolbar; the D-pad leaves no other way. A focus request (the menu) may.
                        onExit = {
                            val d = requestedFocusDirection
                            if (d == FocusDirection.Left || d == FocusDirection.Right || d == FocusDirection.Down) cancelFocusChange()
                        }
                    }
                    .focusGroup(),
            ) {
                items(shown, key = { it.packageName }) { card ->
                    val key = card.packageName
                    HomeTile(
                        name = card.label,
                        icon = card.icon,
                        colors = card.colors,
                        open = state.current == key,
                        moving = state.move?.packageName == key,
                        onClick = { onLaunch(key) },
                        onLongClick = { state.openMenu(key) },
                        shapeKey = key,
                        modifier = Modifier
                            .height(rowHeight)
                            .rowItem(state, key)
                            .testTag(HomeTags.card(key))
                            .reportBounds(state, key),
                    )
                }
                item(key = ADD_KEY) {
                    AddTile(
                        label = stringResource(R.string.home_add_card),
                        onClick = onAdd,
                        modifier = Modifier
                            .height(rowHeight)
                            .rowItem(state, ADD_KEY)
                            .testTag(HomeTags.ADD)
                            .reportBounds(state, ADD_KEY),
                    )
                }
            }
        }
    }
}

/** Scrolls an item fully into the grid by the least distance: a whole row, since two rows fill it. */
private object WholeRows : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float = when {
        offset < 0f -> offset
        offset + size > containerSize -> offset + size - containerSize
        else -> 0f
    }
}

/** Keeps [state]'s bounds of [key] up to date, in root pixels: the menu sits by them, and the background glows there. */
internal fun Modifier.reportBounds(state: HomeState, key: String) = onGloballyPositioned {
    val box = Rect(it.positionInRoot(), it.size.toSize())
    if (state.bounds[key] != box) state.bounds[key] = box
}
