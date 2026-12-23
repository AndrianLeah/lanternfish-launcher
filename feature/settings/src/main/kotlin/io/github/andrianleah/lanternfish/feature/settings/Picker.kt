package io.github.andrianleah.lanternfish.feature.settings

import io.github.andrianleah.lanternfish.designsystem.components.SheetButton
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.annotation.DrawableRes
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import io.github.andrianleah.lanternfish.core.ui.WrapFocus
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import io.github.andrianleah.lanternfish.designsystem.components.ChoiceRow
import io.github.andrianleah.lanternfish.designsystem.components.PickerSheet
import io.github.andrianleah.lanternfish.designsystem.components.RowKind
import io.github.andrianleah.lanternfish.designsystem.components.SettingRow
import io.github.andrianleah.lanternfish.core.ui.DpadDirections

/**
 * A sheet of choices from the right, each with its [text]. The selected option has focus first, and D-pad focus stays among the options,
 * wrapping from one end to the other; a long list scrolls. OK selects and closes, Back closes. With [onOk], OK does that
 * instead, on the selected option too.
 */
@Composable
fun <T> Picker(
    title: String,
    description: String,
    options: List<T>,
    text: @Composable (T) -> String,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    onOk: (T) -> Unit = {
        if (it != selected) onSelect(it)
        onDismiss()
    },
) {
    PickerSheet(title, description, onDismiss) {
        ScrollingRows(options.size, first = options.indexOf(selected)) { index, modifier ->
            val value = options[index]
            val label = text(value)
            ChoiceRow(
                label = label,
                checked = value == selected,
                onClick = { onOk(value) },
                modifier = modifier.testTag(SettingsTags.option(label)),
            )
        }
    }
}

/**
 * A sheet's [count] rows, in a list that scrolls when they do not all fit. The [first] one has focus when they come,
 * which may be after the sheet has opened, and again when they become another [list]. Each takes its modifier.
 */
@Composable
internal fun ColumnScope.ScrollingRows(
    count: Int,
    first: Int,
    list: Any = Unit,
    key: ((index: Int) -> Any)? = null,
    row: @Composable (index: Int, modifier: Modifier) -> Unit,
) {
    val state = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val focus = remember(list, count) {
        WrapFocus(count) { index, focus ->
            fun onScreen() = state.layoutInfo.visibleItemsInfo.any { it.index == index }
            scope.launch {
                if (!onScreen()) {
                    state.scrollToItem(index)
                    snapshotFlow { onScreen() }.first { it }
                }
                focus()
            }
        }
    }
    LaunchedEffect(list, count == 0) {
        // The rows of this list are placed after this frame: until then the old ones are.
        withFrameNanos { }
        focus.requestFocus(first.coerceAtLeast(0))
    }
    LazyColumn(
        state = state,
        modifier = Modifier.weight(1f, fill = false).staysInside(),
        verticalArrangement = Arrangement.spacedBy(SheetContentTokens.RowGap),
    ) {
        items(count, key) { index -> row(index, focus.item(index)) }
    }
}

/** D-pad focus stays among a sheet's rows. */
private fun Modifier.staysInside() =
    focusProperties { onExit = { if (requestedFocusDirection in DpadDirections) cancelFocusChange() } }.focusGroup()

/**
 * A sheet with one action, a button. The action has focus first and keeps it;
 * OK runs it and closes, Back closes.
 */
@Composable
internal fun ActionSheet(
    title: String,
    description: String,
    action: String,
    onAction: () -> Unit,
    onDismiss: () -> Unit,
) {
    val requester = remember { FocusRequester() }
    LaunchedEffect(Unit) { requester.requestFocus() }
    PickerSheet(title, description, onDismiss) {
        SheetRows {
            SheetButton(
                label = action,
                onClick = {
                    onAction()
                    onDismiss()
                },
                modifier = Modifier.focusRequester(requester).testTag(SettingsTags.option(action)),
            )
        }
    }
}

/** A sheet's rows: D-pad focus stays among them. */
@Composable
internal fun SheetRows(rows: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.staysInside(),
        verticalArrangement = Arrangement.spacedBy(SheetContentTokens.RowGap),
        content = rows,
    )
}

/**
 * A Value row that shows the current choice and opens a [Picker] of [options], titled with the
 * row's label unless [title] says otherwise.
 */
@Composable
internal fun <T> SectionScope.PickerRow(
    label: String,
    description: String,
    options: List<T>,
    text: @Composable (T) -> String,
    selected: T,
    onSelect: (T) -> Unit,
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
    title: String = label,
) {
    val row = remember { FocusRequester() }
    SettingRow(
        label = label,
        value = if (selected in options) text(selected) else null,
        kind = RowKind.VALUE,
        icon = ImageVector.vectorResource(icon),
        onClick = { openSheet(row) { close -> Picker(title, description, options, text, selected, onSelect, close) } },
        modifier = modifier.focusRequester(row),
    )
}
