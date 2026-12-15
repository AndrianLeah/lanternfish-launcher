package io.github.andrianleah.lanternfish.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.settings.MissingIcon
import io.github.andrianleah.lanternfish.designsystem.LauncherColors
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
    iconPacks: List<Pair<String, String>>,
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
                .size(1080.dp, 120.dp)
                .background(LauncherColors.SurfaceContainer, RoundedCornerShape(28.dp))
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            iconPreview.forEach { IconPreview(it) }
        }
        Spacer(Modifier.height(PanelGap))
        // Only while Lanternfish's own pack is installed: the row is the way into its screen.
        val packInstalled = iconPacks.any { it.first == LauncherSettings.DEFAULT_ICON_PACK }
        if (packInstalled) {
            SettingRow(
                label = stringResource(R.string.settings_open_pack),
                // The row has no second line: its description is the value, shown after the label.
                value = packUpdate?.let { stringResource(R.string.updates_available, it) }
                    ?: stringResource(R.string.settings_open_pack_description),
                kind = RowKind.VALUE,
                onClick = onOpenPack,
                modifier = Modifier.focusRequester(firstRow).testTag(SettingsTags.OPEN_PACK),
            )
        }
        // A pack that is no longer installed counts as none: its icons are gone.
        val pack = settings.iconPack.takeIf { stored -> iconPacks.any { it.first == stored } }
            ?: LauncherSettings.NO_ICON_PACK
        PickerRow(
            label = stringResource(R.string.settings_icon_pack),
            title = stringResource(R.string.settings_icon_pack_title),
            description = stringResource(
                if (iconPacks.isEmpty()) R.string.settings_icon_pack_description_none else R.string.settings_icon_pack_description,
            ),
            options = listOf(LauncherSettings.NO_ICON_PACK to stringResource(R.string.settings_icon_pack_none)) + iconPacks,
            selected = pack,
            onSelect = { chosen -> onUpdate { it.copy(iconPack = chosen) } },
            openSheet = openSheet,
            modifier = (if (packInstalled) Modifier else Modifier.focusRequester(firstRow)).testTag(SettingsTags.ICON_PACK),
        )
        PickerRow(
            label = stringResource(R.string.settings_missing_icon),
            description = stringResource(R.string.settings_missing_icon_description),
            options = listOf(
                MissingIcon.MONOGRAM to stringResource(R.string.settings_missing_icon_monogram),
                MissingIcon.APP_ICON to stringResource(R.string.settings_missing_icon_app),
            ),
            selected = settings.missingIcon,
            onSelect = { missing -> onUpdate { it.copy(missingIcon = missing) } },
            openSheet = openSheet,
            modifier = Modifier.focusRequester(lastRow).testTag(SettingsTags.MISSING_ICON),
        )
    }
}
