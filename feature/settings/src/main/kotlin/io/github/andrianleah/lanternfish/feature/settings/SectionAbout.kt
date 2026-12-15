package io.github.andrianleah.lanternfish.feature.settings

import io.github.andrianleah.lanternfish.designsystem.R as DsR
import io.github.andrianleah.lanternfish.designsystem.components.RowGroup
import androidx.annotation.StringRes
import androidx.annotation.DrawableRes
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.andrianleah.lanternfish.core.data.AboutInfo
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.ui.rememberLocalizedText
import io.github.andrianleah.lanternfish.core.update.UpdateState
import io.github.andrianleah.lanternfish.designsystem.components.RowKind
import io.github.andrianleah.lanternfish.designsystem.components.SettingRow

/**
 * About: the version and its updates, the device, free space and installed apps, then the licences. The rows are
 * blank until [about] is read.
 */
@Composable
internal fun SectionAbout(
    about: AboutInfo?,
    settings: LauncherSettings,
    update: UpdateState,
    updateActions: UpdateActions,
    firstRow: FocusRequester,
    lastRow: FocusRequester,
    onUpdate: ((LauncherSettings) -> LauncherSettings) -> Unit,
    openSheet: OpenSheet,
) {
    val text = rememberLocalizedText()
    val version = about?.let {
        stringResource(R.string.settings_about_version_value, it.versionName, text.monthYear(it.updated))
    }
    val device = about?.let { stringResource(R.string.settings_about_device_value, it.model, it.androidVersion) }
    val storage = about?.let {
        stringResource(R.string.settings_about_storage_value, text.bytes(it.freeBytes), text.bytes(it.totalBytes))
    }
    SettingsPanel(
        title = stringResource(R.string.settings_section_about),
        description = stringResource(R.string.settings_about_description),
    ) {
        val updates = remember { FocusRequester() }
        // The open sheet follows these: it is drawn outside this section.
        val shownUpdate by rememberUpdatedState(update)
        val shownVersion by rememberUpdatedState(about?.versionName.orEmpty())
        val licenses = remember { FocusRequester() }
        RowGroup {
            row { Info(R.string.settings_version, version, DsR.drawable.ic_set_ui_info) }
            row {
                SettingRow(
                    label = stringResource(R.string.settings_updates),
                    // The permission is the sheet's business: the row says what there is.
                    value = updateStatus(if (update is UpdateState.NeedsPermission) UpdateState.Available(update.release) else update),
                    kind = RowKind.VALUE,
                    icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_refresh),
                    onClick = { openSheet(updates) { close -> UpdatesSheet(shownVersion, shownUpdate, updateActions, close) } },
                    modifier = Modifier.focusRequester(firstRow).focusRequester(updates).testTag(SettingsTags.UPDATES),
                )
            }
            row {
                SettingRow(
                    label = stringResource(R.string.settings_updates_auto),
                    value = stringResource(R.string.settings_updates_auto_value).takeIf { settings.checkUpdates },
                    kind = RowKind.SWITCH,
                    icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_clock),
                    checked = settings.checkUpdates,
                    onClick = { onUpdate { it.copy(checkUpdates = !it.checkUpdates) } },
                    modifier = Modifier.testTag(SettingsTags.UPDATES_AUTO),
                )
            }
        }
        RowGroup {
            row { Info(R.string.settings_device, device, DsR.drawable.ic_set_ui_tv) }
            row { Info(R.string.settings_storage, storage, DsR.drawable.ic_set_ui_disk) }
            row { Info(R.string.settings_installed_apps, about?.installedApps?.toString(), DsR.drawable.ic_set_ui_apps) }
            row {
                SettingRow(
                    label = stringResource(R.string.settings_licenses),
                    value = stringResource(R.string.settings_licenses_value),
                    kind = RowKind.VALUE,
                    icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_page),
                    onClick = { openSheet(licenses) { close -> LicensesSheet(close) } },
                    modifier = Modifier.focusRequester(licenses).focusRequester(lastRow).testTag(SettingsTags.LICENSES),
                )
            }
        }
    }
}

@Composable
private fun Info(@StringRes label: Int, value: String?, @DrawableRes icon: Int) =
    SettingRow(label = stringResource(label), value = value, kind = RowKind.INFO, icon = ImageVector.vectorResource(icon))
