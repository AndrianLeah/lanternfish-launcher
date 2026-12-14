package io.github.andrianleah.lanternfish.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.andrianleah.lanternfish.core.data.AboutInfo
import io.github.andrianleah.lanternfish.core.ui.rememberLocalizedText
import io.github.andrianleah.lanternfish.designsystem.components.RowKind
import io.github.andrianleah.lanternfish.designsystem.components.SettingRow

/** About: version, device, free space and installed apps, then the licences. The rows are blank until [about] is read. */
@Composable
internal fun SectionAbout(about: AboutInfo?, firstRow: FocusRequester, openSheet: OpenSheet) {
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
            modifier = Modifier.focusRequester(firstRow).focusRequester(licenses).testTag(SettingsTags.LICENSES),
        )
    }
}
