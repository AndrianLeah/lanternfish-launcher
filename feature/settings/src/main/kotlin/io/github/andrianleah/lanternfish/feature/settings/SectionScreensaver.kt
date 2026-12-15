package io.github.andrianleah.lanternfish.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import io.github.andrianleah.lanternfish.core.screensaver.NightWindow
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.settings.PHOTO_SECONDS
import io.github.andrianleah.lanternfish.core.settings.PhotoOrder
import io.github.andrianleah.lanternfish.core.settings.PortraitMode
import io.github.andrianleah.lanternfish.core.ui.clockUses24Hour
import io.github.andrianleah.lanternfish.core.ui.rememberLocalizedText
import io.github.andrianleah.lanternfish.core.data.ScreensaverSystemSettings
import io.github.andrianleah.lanternfish.designsystem.components.InfoBox
import io.github.andrianleah.lanternfish.designsystem.components.PickerSheet
import io.github.andrianleah.lanternfish.designsystem.components.RowKind
import io.github.andrianleah.lanternfish.designsystem.components.SettingRow
import kotlin.math.roundToInt
import io.github.andrianleah.lanternfish.designsystem.R as DsR

/** The photo folder Pictures/Lanternfish as Folder shows it. */
sealed interface PhotoFolder {
    data object NoPermission : PhotoFolder
    data object Empty : PhotoFolder
    data class Ready(val count: Int) : PhotoFolder
}

/** What Screensaver shows: the launcher's settings, the folder and the system's delay. */
data class ScreensaverSectionState(
    val settings: LauncherSettings,
    val folder: PhotoFolder,
    val startDelayMs: Long?,
    val canWriteSystem: Boolean,
)

/** The hours of "Clock only at night", as the screensaver applies them. */
private val Night = NightWindow()

/**
 * Screensaver: the folder, the system's delay, the slideshow options and Start now. An empty
 * folder puts a notice in place of the description and hides Portrait photos and Start now.
 */
@Composable
internal fun SectionScope.SectionScreensaver(
    state: ScreensaverSectionState,
    onUpdate: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onRequestPermission: () -> Unit,
    onRescan: () -> Unit,
    onSetDelay: (Long) -> Unit,
    onStartNow: () -> Unit,
) {
    val settings = state.settings
    val empty = state.folder == PhotoFolder.Empty
    SettingsPanel(
        title = stringResource(R.string.settings_section_screensaver),
        description = {
            if (empty) {
                InfoBox(
                    icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_info),
                    text = stringResource(R.string.settings_screensaver_empty),
                )
            } else {
                PanelDescription(stringResource(R.string.settings_screensaver_description))
            }
        },
    ) {
        FolderRow(state.folder, onRequestPermission, onRescan)
        DelayRow(state.startDelayMs, state.canWriteSystem, onSetDelay)
        PickerRow(
            label = stringResource(R.string.settings_photo_seconds),
            description = stringResource(R.string.settings_photo_seconds_description),
            options = PHOTO_SECONDS.map { it to pluralStringResource(R.plurals.settings_photo_seconds_value, it, it) },
            selected = settings.photoSeconds,
            onSelect = { seconds -> onUpdate { it.copy(photoSeconds = seconds) } },
            openSheet = openSheet,
            modifier = Modifier.testTag(SettingsTags.PHOTO_SECONDS),
        )
        PickerRow(
            label = stringResource(R.string.settings_photo_order),
            description = stringResource(R.string.settings_photo_order_description),
            options = listOf(
                PhotoOrder.RANDOM to stringResource(R.string.settings_photo_order_random),
                PhotoOrder.NEWEST to stringResource(R.string.settings_photo_order_newest),
                PhotoOrder.OLDEST to stringResource(R.string.settings_photo_order_oldest),
            ),
            selected = settings.photoOrder,
            onSelect = { order -> onUpdate { it.copy(photoOrder = order) } },
            openSheet = openSheet,
            modifier = Modifier.testTag(SettingsTags.PHOTO_ORDER),
        )
        if (!empty) {
            PickerRow(
                label = stringResource(R.string.settings_portraits),
                description = stringResource(R.string.settings_portraits_description),
                options = listOf(
                    PortraitMode.PAIR to stringResource(R.string.settings_portraits_pair),
                    PortraitMode.SINGLE to stringResource(R.string.settings_portraits_single),
                ),
                selected = settings.portraits,
                onSelect = { mode -> onUpdate { it.copy(portraits = mode) } },
                openSheet = openSheet,
                modifier = Modifier.testTag(SettingsTags.PORTRAITS),
            )
        }
        SettingRow(
            label = stringResource(R.string.settings_captions),
            value = null,
            kind = RowKind.SWITCH,
            checked = settings.captions,
            onClick = { onUpdate { it.copy(captions = !it.captions) } },
            modifier = Modifier.testTag(SettingsTags.CAPTIONS),
        )
        val h24 = clockUses24Hour(settings.clock)
        val text = rememberLocalizedText()
        SettingRow(
            label = stringResource(R.string.settings_night_clock),
            value = stringResource(
                R.string.settings_night_clock_value,
                text.timeWithDayPeriod(Night.start, h24),
                text.timeWithDayPeriod(Night.end, h24),
            ),
            kind = RowKind.SWITCH,
            checked = settings.nightClockOnly,
            onClick = { onUpdate { it.copy(nightClockOnly = !it.nightClockOnly) } },
            // Last when the folder is empty: there is nothing to start.
            modifier = (if (empty) Modifier.focusRequester(lastRow) else Modifier).testTag(SettingsTags.NIGHT_CLOCK),
        )
        if (!empty) {
            SettingRow(
                label = stringResource(R.string.settings_start_now),
                value = null,
                kind = RowKind.VALUE,
                onClick = onStartNow,
                modifier = Modifier.focusRequester(lastRow).testTag(SettingsTags.START_NOW),
            )
        }
    }
}

/**
 * Folder, the first row: the folder's state. OK asks for the storage permission when it is
 * missing, and otherwise opens a sheet that looks for photos pushed from the PC.
 */
@Composable
private fun SectionScope.FolderRow(folder: PhotoFolder, onRequestPermission: () -> Unit, onRescan: () -> Unit) {
    val row = remember { FocusRequester() }
    val title = stringResource(R.string.settings_folder)
    val description = stringResource(R.string.settings_folder_description)
    val action = stringResource(R.string.settings_folder_rescan)
    SettingRow(
        label = title,
        value = when (folder) {
            is PhotoFolder.Ready -> pluralStringResource(R.plurals.settings_folder_ready, folder.count, folder.count)
            PhotoFolder.Empty -> stringResource(R.string.settings_folder_empty)
            PhotoFolder.NoPermission -> stringResource(R.string.settings_folder_no_permission)
        },
        kind = RowKind.VALUE,
        onClick = {
            if (folder == PhotoFolder.NoPermission) {
                onRequestPermission()
            } else {
                openSheet(row) { close -> ActionSheet(title, description, action, onRescan, close) }
            }
        },
        modifier = Modifier.focusRequester(firstRow).focusRequester(row).testTag(SettingsTags.FOLDER),
    )
}

/**
 * Start after: the system's delay. Without the permission to write it, the sheet only says how to
 * grant it from the PC.
 */
@Composable
private fun SectionScope.DelayRow(delayMs: Long?, canWrite: Boolean, onSetDelay: (Long) -> Unit) {
    val row = remember { FocusRequester() }
    val title = stringResource(R.string.settings_delay)
    val description = stringResource(R.string.settings_delay_description)
    val withoutPermission = "$description ${stringResource(R.string.settings_delay_permission)}"
    val options = ScreensaverSystemSettings.DELAYS.map { it to delayText(it) }
    SettingRow(
        label = title,
        value = delayMs?.let { delayText(it) },
        kind = RowKind.VALUE,
        onClick = {
            openSheet(row) { close ->
                if (canWrite) {
                    Picker(title, description, options, selected = delayMs ?: -1L, onSelect = onSetDelay, onDismiss = close)
                } else {
                    PickerSheet(title, withoutPermission, onDismiss = close) {}
                }
            }
        },
        modifier = Modifier.focusRequester(row).testTag(SettingsTags.START_DELAY),
    )
}

/** "Mai", "1 ora", or minutes, rounded, for any other value such as the TV settings' 2 hours. */
@Composable
private fun delayText(ms: Long): String = when (ms) {
    ScreensaverSystemSettings.NEVER -> stringResource(R.string.settings_delay_never)
    ScreensaverSystemSettings.HOUR_MS -> stringResource(R.string.settings_delay_hour)
    else -> {
        val minutes = (ms / 60_000.0).roundToInt()
        pluralStringResource(R.plurals.settings_delay_minutes, minutes, minutes)
    }
}
