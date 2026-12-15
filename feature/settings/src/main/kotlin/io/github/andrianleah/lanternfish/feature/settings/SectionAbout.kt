package io.github.andrianleah.lanternfish.feature.settings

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
        SettingRow(label = stringResource(R.string.settings_version), value = version, kind = RowKind.INFO)
        val updates = remember { FocusRequester() }
        // The open sheet follows these: it is drawn outside this section.
        val shownUpdate by rememberUpdatedState(update)
        val shownVersion by rememberUpdatedState(about?.versionName.orEmpty())
        SettingRow(
            label = stringResource(R.string.settings_updates),
            // The permission is the sheet's business: the row says what there is.
            value = updateStatus(if (update is UpdateState.NeedsPermission) UpdateState.Available(update.release) else update),
            kind = RowKind.VALUE,
            onClick = { openSheet(updates) { close -> UpdatesSheet(shownVersion, shownUpdate, updateActions, close) } },
            modifier = Modifier.focusRequester(firstRow).focusRequester(updates).testTag(SettingsTags.UPDATES),
        )
        SettingRow(
            label = stringResource(R.string.settings_updates_auto),
            value = stringResource(R.string.settings_updates_auto_value).takeIf { settings.checkUpdates },
            kind = RowKind.SWITCH,
            checked = settings.checkUpdates,
            onClick = { onUpdate { it.copy(checkUpdates = !it.checkUpdates) } },
            modifier = Modifier.testTag(SettingsTags.UPDATES_AUTO),
        )
        SettingRow(label = stringResource(R.string.settings_device), value = device, kind = RowKind.INFO)
        SettingRow(label = stringResource(R.string.settings_storage), value = storage, kind = RowKind.INFO)
        SettingRow(
            label = stringResource(R.string.settings_installed_apps),
            value = about?.installedApps?.toString(),
            kind = RowKind.INFO,
        )
        val licenses = remember { FocusRequester() }
        SettingRow(
            label = stringResource(R.string.settings_licenses),
            value = stringResource(R.string.settings_licenses_value),
            kind = RowKind.VALUE,
            onClick = { openSheet(licenses) { close -> LicensesSheet(close) } },
            modifier = Modifier.focusRequester(licenses).focusRequester(lastRow).testTag(SettingsTags.LICENSES),
        )
    }
}
