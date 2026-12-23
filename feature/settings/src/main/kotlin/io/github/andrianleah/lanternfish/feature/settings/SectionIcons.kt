package io.github.andrianleah.lanternfish.feature.settings

import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import io.github.andrianleah.lanternfish.designsystem.R as DsR
import io.github.andrianleah.lanternfish.designsystem.components.SettingRowWidth
import io.github.andrianleah.lanternfish.designsystem.components.SegmentRow
import io.github.andrianleah.lanternfish.designsystem.components.RowGroup
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.andrianleah.lanternfish.core.data.IconPack
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.settings.MissingIcon
import io.github.andrianleah.lanternfish.designsystem.components.IconPreview
import io.github.andrianleah.lanternfish.designsystem.components.IconSource
import io.github.andrianleah.lanternfish.designsystem.components.RowKind
import io.github.andrianleah.lanternfish.designsystem.components.SettingRow

/**
 * Icons: a strip of icons as they look now, then the icon pack and the fallback. [packUpdate] is the version
 * Lanternfish's own pack can update to, from its own screen.
 */
@Composable
internal fun SectionIcons(
    settings: LauncherSettings,
    iconPacks: List<IconPack>,
    iconPreview: List<IconSource>,
    packUpdate: String?,
    firstRow: FocusRequester,
    lastRow: FocusRequester,
    onUpdate: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onOpenPack: () -> Unit,
    openSheet: OpenSheet,
) {
    SettingsPanel(
        title = stringResource(R.string.settings_section_icons),
        description = stringResource(R.string.settings_icons_description),
    ) {
        Row(
            Modifier
                .size(SettingRowWidth, IconStripTokens.Height)
                .background(LauncherTheme.neutral.surfaceContainer, RoundedCornerShape(IconStripTokens.Corner))
                .padding(IconStripTokens.Padding),
            horizontalArrangement = Arrangement.spacedBy(IconStripTokens.Gap),
        ) {
            iconPreview.forEach { IconPreview(it) }
        }
        // Only while Lanternfish's own pack is installed: the row is the way into its screen.
        val packInstalled = iconPacks.any { it.packageName == LauncherSettings.DEFAULT_ICON_PACK }
        // A pack that is no longer installed counts as none: its icons are gone.
        val pack = settings.iconPack.takeIf { stored -> iconPacks.any { it.packageName == stored } }
            ?: LauncherSettings.NO_ICON_PACK
        RowGroup {
            if (packInstalled) {
                row {
                    SettingRow(
                        label = stringResource(R.string.settings_open_pack),
                        // The row has no second line: its description is the value, shown after the label.
                        value = packUpdate?.let { stringResource(R.string.updates_available, it) }
                            ?: stringResource(R.string.settings_open_pack_description),
                        kind = RowKind.VALUE,
                        icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_apps),
                        onClick = onOpenPack,
                        modifier = Modifier.focusRequester(firstRow).testTag(SettingsTags.OPEN_PACK),
                    )
                }
            }
            row {
                PickerRow(
                    label = stringResource(R.string.settings_icon_pack),
                    title = stringResource(R.string.settings_icon_pack_title),
                    description = stringResource(
                        if (iconPacks.isEmpty()) R.string.settings_icon_pack_description_none else R.string.settings_icon_pack_description,
                    ),
                    options = listOf(LauncherSettings.NO_ICON_PACK to stringResource(R.string.settings_icon_pack_none)) + iconPacks.map { it.packageName to it.label },
                    selected = pack,
                    onSelect = { chosen -> onUpdate { it.copy(iconPack = chosen) } },
                    openSheet = openSheet,
                    icon = DsR.drawable.ic_set_ui_star,
                    modifier = (if (packInstalled) Modifier else Modifier.focusRequester(firstRow)).testTag(SettingsTags.ICON_PACK),
                )
            }
            row {
                SegmentRow(
                    label = stringResource(R.string.settings_missing_icon),
                    icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_letter),
                    options = listOf(
                        MissingIcon.MONOGRAM to stringResource(R.string.settings_missing_icon_monogram),
                        MissingIcon.APP_ICON to stringResource(R.string.settings_missing_icon_app),
                    ),
                    selected = settings.missingIcon,
                    onSelect = { missing -> onUpdate { it.copy(missingIcon = missing) } },
                    modifier = Modifier.focusRequester(lastRow).testTag(SettingsTags.MISSING_ICON),
                )
            }
        }
    }
}
