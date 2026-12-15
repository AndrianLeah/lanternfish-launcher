package io.github.andrianleah.lanternfish.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.andrianleah.lanternfish.core.settings.AllAppsOrder
import io.github.andrianleah.lanternfish.core.settings.ClockFormat
import io.github.andrianleah.lanternfish.core.settings.GRID_COLUMNS
import io.github.andrianleah.lanternfish.core.settings.HomeLayout
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.designsystem.components.RowKind
import io.github.andrianleah.lanternfish.designsystem.components.SettingRow

/**
 * Home: how many apps the home holds, the layout (and the grid's columns), Last used, the clock, the order of All apps,
 * system apps.
 */
@Composable
internal fun SectionHome(
    settings: LauncherSettings,
    homeCount: Int,
    firstRow: FocusRequester,
    lastRow: FocusRequester,
    onUpdate: ((LauncherSettings) -> LauncherSettings) -> Unit,
    openSheet: OpenSheet,
) {
    SettingsPanel(
        title = stringResource(R.string.settings_section_home),
        description = stringResource(R.string.settings_home_description),
    ) {
        SettingRow(label = stringResource(R.string.settings_home_count), value = homeCount.toString(), kind = RowKind.INFO)
        PickerRow(
            label = stringResource(R.string.settings_layout),
            description = stringResource(R.string.settings_layout_description),
            options = listOf(
                HomeLayout.ROW to stringResource(R.string.settings_layout_row),
                HomeLayout.GRID to stringResource(R.string.settings_layout_grid),
            ),
            selected = settings.homeLayout,
            onSelect = { layout -> onUpdate { it.copy(homeLayout = layout) } },
            openSheet = openSheet,
            modifier = Modifier.focusRequester(firstRow).testTag(SettingsTags.LAYOUT),
        )
        if (settings.homeLayout == HomeLayout.GRID) {
            PickerRow(
                label = stringResource(R.string.settings_columns),
                description = stringResource(R.string.settings_columns_description),
                options = GRID_COLUMNS.map { it to it.toString() },
                selected = settings.gridColumns,
                onSelect = { columns -> onUpdate { it.copy(gridColumns = columns) } },
                openSheet = openSheet,
                modifier = Modifier.testTag(SettingsTags.COLUMNS),
            )
        }
        SettingRow(
            label = stringResource(R.string.settings_last_used),
            value = null,
            kind = RowKind.SWITCH,
            checked = settings.showLastUsed,
            onClick = { onUpdate { it.copy(showLastUsed = !it.showLastUsed) } },
            modifier = Modifier.testTag(SettingsTags.LAST_USED),
        )
        PickerRow(
            label = stringResource(R.string.settings_clock),
            description = stringResource(R.string.settings_clock_description),
            options = listOf(
                ClockFormat.AUTO to stringResource(R.string.settings_clock_auto),
                ClockFormat.H24 to stringResource(R.string.settings_clock_24),
                ClockFormat.H12 to stringResource(R.string.settings_clock_12),
            ),
            selected = settings.clock,
            onSelect = { clock -> onUpdate { it.copy(clock = clock) } },
            openSheet = openSheet,
            modifier = Modifier.testTag(SettingsTags.CLOCK),
        )
        PickerRow(
            label = stringResource(R.string.settings_order),
            description = stringResource(R.string.settings_order_description),
            options = listOf(
                AllAppsOrder.ALPHABETICAL to stringResource(R.string.settings_order_alphabetical),
                AllAppsOrder.RECENT to stringResource(R.string.settings_order_recent),
            ),
            selected = settings.allAppsOrder,
            onSelect = { order -> onUpdate { it.copy(allAppsOrder = order) } },
            openSheet = openSheet,
            modifier = Modifier.testTag(SettingsTags.ORDER),
        )
        SettingRow(
            label = stringResource(R.string.settings_system_apps),
            value = null,
            kind = RowKind.SWITCH,
            checked = settings.showSystemApps,
            onClick = { onUpdate { it.copy(showSystemApps = !it.showSystemApps) } },
            modifier = Modifier.focusRequester(lastRow).testTag(SettingsTags.SYSTEM_APPS),
        )
    }
}
