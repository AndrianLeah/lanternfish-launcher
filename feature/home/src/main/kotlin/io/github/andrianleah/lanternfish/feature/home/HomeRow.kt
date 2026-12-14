package io.github.andrianleah.lanternfish.feature.home

import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import io.github.andrianleah.lanternfish.core.ui.rememberLocalizedText
import io.github.andrianleah.lanternfish.core.ui.DpadDirections
import io.github.andrianleah.lanternfish.designsystem.Dimens
import io.github.andrianleah.lanternfish.designsystem.components.AddCard
import io.github.andrianleah.lanternfish.designsystem.components.AppCard
import kotlinx.coroutines.launch

/**
 * The row of home apps, [shown] in the order the [state] gives, closed by the Add card. The current card is open and
 * keeps itself whole on screen while it grows; ↓ from the toolbar comes back to it, and ← → never leave the row.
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
    val scope = rememberCoroutineScope()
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
            .focusGroup(),
        contentPadding = PaddingValues(horizontal = Dimens.Margin),
        horizontalArrangement = Arrangement.spacedBy(Dimens.Gap),
    ) {
        items(shown, key = { it.packageName }) { card ->
            val key = card.packageName
            val moving = state.move?.packageName == key
            val inView = remember { BringIntoViewRequester() }
            AppCard(
                name = card.label,
                lastUsed = card.lastUsed?.let { text.lastUsed(it, h24) },
                icon = card.icon,
                colors = card.colors,
                moving = moving,
                onClick = { onLaunch(key) },
                onLongClick = { state.openMenu(key) },
                expanded = state.current == key,
                modifier = Modifier
                    .rowItem(state, key)
                    .testTag(HomeTags.card(key))
                    .onGloballyPositioned {
                        val box = Rect(it.positionInRoot(), it.size.toSize())
                        if (state.bounds[key] != box) state.bounds[key] = box
                    }
                    .then(if (moving) Modifier.bringIntoViewRequester(state.moveView) else Modifier)
                    // Focus brings a card on screen while it is still narrow: keep the current one whole as it opens.
                    .bringIntoViewRequester(inView)
                    .onSizeChanged { if (state.current == key && state.move == null) scope.launch { inView.bringIntoView() } },
            )
        }
        item(key = ADD_KEY) {
            AddCard(
                label = stringResource(R.string.home_add_card),
                onClick = onAdd,
                modifier = Modifier.rowItem(state, ADD_KEY).testTag(HomeTags.ADD),
            )
        }
    }
}

private fun Modifier.rowItem(state: HomeState, key: String) = this
    .focusRequester(state.requester(key))
    .onFocusChanged { state.onRowFocus(key, it.isFocused) }
