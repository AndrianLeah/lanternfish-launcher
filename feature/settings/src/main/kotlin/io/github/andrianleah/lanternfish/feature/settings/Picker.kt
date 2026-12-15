package io.github.andrianleah.lanternfish.feature.settings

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
import androidx.compose.ui.unit.dp
import io.github.andrianleah.lanternfish.designsystem.components.ChoiceRow
import io.github.andrianleah.lanternfish.designsystem.components.PickerSheet
import io.github.andrianleah.lanternfish.designsystem.components.RowKind
import io.github.andrianleah.lanternfish.designsystem.components.SettingRow
import io.github.andrianleah.lanternfish.core.ui.DpadDirections
import io.github.andrianleah.lanternfish.core.ui.rememberWrapFocus

/**
 * A sheet of choices from the right. The selected option has focus first, and D-pad focus stays
 * among the options, wrapping from one end to the other; OK selects and closes, Back closes.
 */
@Composable
fun <T> Picker(
    title: String,
    description: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
) {
    val focus = rememberWrapFocus(options.size)
    LaunchedEffect(Unit) { focus.requestFocus(options.indexOfFirst { it.first == selected }.coerceAtLeast(0)) }
    PickerSheet(title, description, onDismiss) {
        SheetRows {
            options.forEachIndexed { index, (value, label) ->
                ChoiceRow(
                    label = label,
                    checked = value == selected,
                    onClick = {
                        if (value != selected) onSelect(value)
                        onDismiss()
                    },
                    modifier = focus.item(index).testTag(SettingsTags.option(label)),
                )
            }
        }
    }
}

/**
 * A sheet with one action drawn as a choice, unchecked. The action has focus first and keeps it;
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
            ChoiceRow(
                label = action,
                checked = false,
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
        Modifier
            .focusProperties { onExit = { if (requestedFocusDirection in DpadDirections) cancelFocusChange() } }
            .focusGroup(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        content = rows,
    )
}

/**
 * A Value row that shows the current choice and opens a [Picker] of [options], titled with the
 * row's label unless [title] says otherwise.
 */
@Composable
internal fun <T> PickerRow(
    label: String,
    description: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    openSheet: OpenSheet,
    modifier: Modifier = Modifier,
    title: String = label,
) {
    val row = remember { FocusRequester() }
    SettingRow(
        label = label,
        value = options.firstOrNull { it.first == selected }?.second,
        kind = RowKind.VALUE,
        onClick = { openSheet(row) { close -> Picker(title, description, options, selected, onSelect, close) } },
        modifier = modifier.focusRequester(row),
    )
}
