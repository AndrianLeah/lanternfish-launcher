package io.github.andrianleah.lanternfish.feature.settings

import io.github.andrianleah.lanternfish.core.ui.clockUses24Hour
import io.github.andrianleah.lanternfish.core.ui.fullres.renderHeights
import io.github.andrianleah.lanternfish.core.settings.RenderResolution
import androidx.compose.ui.platform.LocalView
import io.github.andrianleah.lanternfish.designsystem.R as DsR
import io.github.andrianleah.lanternfish.designsystem.components.SettingRowWidth
import io.github.andrianleah.lanternfish.designsystem.components.SegmentRow
import io.github.andrianleah.lanternfish.designsystem.components.RowGroup
import io.github.andrianleah.lanternfish.designsystem.components.HomeStylePreview
import io.github.andrianleah.lanternfish.designsystem.components.PreviewOption
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.andrianleah.lanternfish.core.settings.AllAppsOrder
import io.github.andrianleah.lanternfish.core.settings.ClockFormat
import io.github.andrianleah.lanternfish.core.settings.HomeStyle
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.designsystem.components.RowKind
import io.github.andrianleah.lanternfish.designsystem.components.SettingRow

/**
 * Home: its style, to choose by its looks; Last used, the clock, the resolution where the display offers a choice and
 * the order of All apps; then system apps and how many apps the home holds.
 */
@Composable
internal fun SectionHome(
    settings: LauncherSettings,
    homeCount: Int,
    firstRow: FocusRequester,
    lastRow: FocusRequester,
    onUpdate: ((LauncherSettings) -> LauncherSettings) -> Unit,
    openSheet: OpenSheet,
    usageAccess: Boolean,
    onAllowUsage: () -> Unit,
) {
    SettingsPanel(
        title = stringResource(R.string.settings_section_home),
        description = stringResource(R.string.settings_home_description),
    ) {
        val h24 = clockUses24Hour(settings.clock)
        val view = LocalView.current
        val heights = remember(view) { view.renderHeights(RenderResolution.entries.map { it.height }) }
        PreviewRow(selected = firstRow) {
            HomeStyles.forEach { (style, label) ->
                val selected = settings.homeStyle == style
                PreviewOption(
                    label = stringResource(label),
                    selected = selected,
                    width = SettingRowWidth / HomeStyles.size,
                    onClick = { if (!selected) onUpdate { it.copy(homeStyle = style) } },
                    // → from the sidebar lands on the selected style.
                    modifier = Modifier
                        .then(if (selected) Modifier.focusRequester(firstRow) else Modifier)
                        .testTag(SettingsTags.homeStyle(style)),
                ) { HomeStylePreview(style, h24, it) }
            }
        }
        RowGroup {
            row { LastUsedRow(settings, usageAccess, onAllowUsage, onUpdate, openSheet) }
            row {
                SegmentRow(
                    label = stringResource(R.string.settings_clock),
                    icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_clock),
                    options = listOf(
                        ClockFormat.AUTO to stringResource(R.string.settings_clock_auto),
                        ClockFormat.H24 to stringResource(R.string.settings_clock_24),
                        ClockFormat.H12 to stringResource(R.string.settings_clock_12),
                    ),
                    selected = settings.clock,
                    onSelect = { clock -> onUpdate { it.copy(clock = clock) } },
                    modifier = Modifier.testTag(SettingsTags.CLOCK),
                )
            }
            if (heights.isNotEmpty()) row { ResolutionRow(settings, heights, onUpdate) }
            row { OrderRow(settings, usageAccess, onAllowUsage, onUpdate, openSheet) }
        }
        RowGroup {
            row {
                SettingRow(
                    label = stringResource(R.string.settings_home_count),
                    value = homeCount.toString(),
                    kind = RowKind.INFO,
                    icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_home),
                )
            }
            row {
                SettingRow(
                    label = stringResource(R.string.settings_system_apps),
                    value = null,
                    kind = RowKind.SWITCH,
                    icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_settings),
                    checked = settings.showSystemApps,
                    onClick = { onUpdate { it.copy(showSystemApps = !it.showSystemApps) } },
                    modifier = Modifier.focusRequester(lastRow).testTag(SettingsTags.SYSTEM_APPS),
                )
            }
        }
    }
}

private val HomeStyles = listOf(
    HomeStyle.STAGE to R.string.settings_home_stage,
    HomeStyle.BLOCKS to R.string.settings_home_blocks,
    HomeStyle.BOARD to R.string.settings_home_board,
)

/**
 * The resolution the launcher draws at, among the [heights] the display offers, tallest first. A stored one this display
 * does not offer, as a 4K chosen on another TV, is drawn at its tallest: that one is marked.
 */
@Composable
private fun ResolutionRow(settings: LauncherSettings, heights: List<Int>, onUpdate: ((LauncherSettings) -> LauncherSettings) -> Unit) {
    val offered = RenderResolution.entries.filter { it.height in heights }
    SegmentRow(
        label = stringResource(R.string.settings_resolution),
        icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_tv),
        options = offered.map { it to stringResource(it.label) },
        selected = settings.renderResolution.takeIf { it in offered } ?: offered.first(),
        onSelect = { resolution -> onUpdate { it.copy(renderResolution = resolution) } },
        modifier = Modifier.testTag(SettingsTags.RESOLUTION),
    )
}

private val RenderResolution.label: Int
    get() = when (this) {
        RenderResolution.UHD -> R.string.settings_resolution_uhd
        RenderResolution.QHD -> R.string.settings_resolution_qhd
        RenderResolution.FHD -> R.string.settings_resolution_fhd
    }

/** Last used: a switch, but until the launcher may see when apps were used, it says so and leads there. */
@Composable
private fun LastUsedRow(
    settings: LauncherSettings,
    usageAccess: Boolean,
    onAllowUsage: () -> Unit,
    onUpdate: ((LauncherSettings) -> LauncherSettings) -> Unit,
    openSheet: OpenSheet,
) {
    val row = remember { FocusRequester() }
    val label = stringResource(R.string.settings_last_used)
    SettingRow(
        label = label,
        value = if (usageAccess) null else stringResource(R.string.settings_permission_needed),
        kind = RowKind.SWITCH,
        icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_star),
        checked = settings.showLastUsed && usageAccess,
        onClick = {
            if (usageAccess) {
                onUpdate { it.copy(showLastUsed = !it.showLastUsed) }
            } else {
                openSheet(row) { close ->
                    UsageAccessSheet(label, onDismiss = close) {
                        onUpdate { it.copy(showLastUsed = true) }
                        onAllowUsage()
                    }
                }
            }
        },
        modifier = Modifier.focusRequester(row).testTag(SettingsTags.LAST_USED),
    )
}

/** The order of All apps; the recent one needs to see when apps were used, and leads there when it may not. */
@Composable
private fun OrderRow(
    settings: LauncherSettings,
    usageAccess: Boolean,
    onAllowUsage: () -> Unit,
    onUpdate: ((LauncherSettings) -> LauncherSettings) -> Unit,
    openSheet: OpenSheet,
) {
    val row = remember { FocusRequester() }
    val recent = stringResource(R.string.settings_order_recent)
    SegmentRow(
        label = stringResource(R.string.settings_order),
        icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_sort),
        options = listOf(
            AllAppsOrder.ALPHABETICAL to stringResource(R.string.settings_order_alphabetical),
            AllAppsOrder.RECENT to recent,
        ),
        selected = settings.allAppsOrder,
        onSelect = { order ->
            if (order == AllAppsOrder.RECENT && !usageAccess) {
                openSheet(row) { close ->
                    UsageAccessSheet(recent, onDismiss = close) {
                        onUpdate { it.copy(allAppsOrder = AllAppsOrder.RECENT) }
                        onAllowUsage()
                    }
                }
            } else {
                onUpdate { it.copy(allAppsOrder = order) }
            }
        },
        modifier = Modifier.focusRequester(row).testTag(SettingsTags.ORDER),
    )
}

/** What to do in Android's list of apps, before it opens. */
@Composable
private fun UsageAccessSheet(title: String, onDismiss: () -> Unit, onOpen: () -> Unit) {
    ActionSheet(
        title = title,
        description = stringResource(R.string.settings_usage_permission),
        action = stringResource(R.string.settings_android_open),
        onAction = onOpen,
        onDismiss = onDismiss,
    )
}
