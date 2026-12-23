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
import io.github.andrianleah.lanternfish.core.data.PictureFolder
import io.github.andrianleah.lanternfish.core.data.ScreensaverSystemSettings
import io.github.andrianleah.lanternfish.core.screensaver.NightWindow
import io.github.andrianleah.lanternfish.core.settings.PHOTO_SECONDS
import io.github.andrianleah.lanternfish.core.settings.PhotoOrder
import io.github.andrianleah.lanternfish.core.settings.PortraitMode
import io.github.andrianleah.lanternfish.core.settings.ScreensaverStyle
import io.github.andrianleah.lanternfish.core.ui.clockUses24Hour
import io.github.andrianleah.lanternfish.core.ui.rememberLocalizedText
import io.github.andrianleah.lanternfish.designsystem.R as DsR
import io.github.andrianleah.lanternfish.designsystem.components.InfoBox
import io.github.andrianleah.lanternfish.designsystem.components.RowGroup
import io.github.andrianleah.lanternfish.designsystem.components.RowKind
import io.github.andrianleah.lanternfish.designsystem.components.ScreensaverStylePreview
import io.github.andrianleah.lanternfish.designsystem.components.SegmentRow
import io.github.andrianleah.lanternfish.designsystem.components.SettingRow
import kotlin.math.roundToInt

/** The screensaver's photo folder: not chosen yet, without photos, or with how many. */
sealed interface PhotoFolder {
    data object NoPermission : PhotoFolder
    data object NotChosen : PhotoFolder
    data object Empty : PhotoFolder
    data class Ready(val count: Int) : PhotoFolder
}

/** What Screensaver shows besides the settings: the folder, those it can be, and the system's delay. */
data class ScreensaverSectionState(
    val folder: PhotoFolder,
    val folders: List<PictureFolder>?,
    val startDelayMs: Long?,
    val canWriteSystem: Boolean,
)

/** The hours of "Clock only at night", as the screensaver applies them. */
private val Night = NightWindow()

/**
 * Screensaver: its style, to choose by its looks, the folder, the system's delay, the slideshow options and Start now. No
 * folder, or an empty one, puts a notice in place of the description and hides Start now. What only one style has shows
 * with that style.
 */
@Composable
internal fun SectionScope.SectionScreensaver(
    state: ScreensaverSectionState,
    onRequestPermission: () -> Unit,
    onSetDelay: (Long) -> Unit,
    onSystemScreensaver: () -> Unit,
    onStartNow: () -> Unit,
) {
    val empty = state.folder == PhotoFolder.Empty || state.folder == PhotoFolder.NotChosen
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
        val opening = settings.screensaverStyle == ScreensaverStyle.OPENING
        val h24 = clockUses24Hour(settings.clock)
        StyleRow(
            styles = ScreensaverStyle.entries,
            text = { stringResource(it.label) },
            selected = settings.screensaverStyle,
            onSelect = { style -> onUpdate { it.copy(screensaverStyle = style) } },
            tag = SettingsTags::saverStyle,
        ) { style, modifier -> ScreensaverStylePreview(style, h24, modifier) }
        RowGroup {
            row {
                PhotoFolderRow(
                    chosen = settings.photoFolder,
                    folders = state.folders,
                    allowed = state.folder != PhotoFolder.NoPermission,
                    onAllow = onRequestPermission,
                    onChoose = { path -> onUpdate { it.copy(photoFolder = path) } },
                    modifier = Modifier.testTag(SettingsTags.FOLDER),
                )
            }
            row { DelayRow(state.startDelayMs, state.canWriteSystem, onSetDelay, onSystemScreensaver) }
            row {
                SegmentRow(
                    label = stringResource(R.string.settings_photo_seconds),
                    icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_image),
                    options = PHOTO_SECONDS,
                    text = { stringResource(R.string.settings_photo_seconds_short, it) },
                    selected = settings.photoSeconds,
                    onSelect = { seconds -> onUpdate { it.copy(photoSeconds = seconds) } },
                    modifier = Modifier.testTag(SettingsTags.PHOTO_SECONDS),
                )
            }
            row {
                SegmentRow(
                    label = stringResource(R.string.settings_photo_order),
                    icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_sort),
                    options = PhotoOrder.entries,
                    text = { stringResource(it.label) },
                    selected = settings.photoOrder,
                    onSelect = { order -> onUpdate { it.copy(photoOrder = order) } },
                    modifier = Modifier.testTag(SettingsTags.PHOTO_ORDER),
                )
            }
        }
        val text = rememberLocalizedText()
        RowGroup {
            if (opening) {
                row {
                    SegmentRow(
                        label = stringResource(R.string.settings_portraits),
                        icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_portrait),
                        options = PortraitMode.entries,
                        text = { stringResource(it.label) },
                        selected = settings.portraits,
                        onSelect = { mode -> onUpdate { it.copy(portraits = mode) } },
                        modifier = Modifier.testTag(SettingsTags.PORTRAITS),
                    )
                }
                row {
                    SettingRow(
                        label = stringResource(R.string.settings_captions),
                        value = null,
                        kind = RowKind.SWITCH,
                        icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_caption),
                        checked = settings.captions,
                        onClick = { onUpdate { it.copy(captions = !it.captions) } },
                        modifier = Modifier.testTag(SettingsTags.CAPTIONS),
                    )
                }
            }
            row {
                SettingRow(
                    label = stringResource(R.string.settings_night_clock),
                    value = stringResource(
                        R.string.settings_night_clock_value,
                        text.timeWithDayPeriod(Night.start, h24),
                        text.timeWithDayPeriod(Night.end, h24),
                    ),
                    kind = RowKind.SWITCH,
                    icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_moon),
                    checked = settings.nightClockOnly,
                    onClick = { onUpdate { it.copy(nightClockOnly = !it.nightClockOnly) } },
                    // Last when the folder is empty: there is nothing to start.
                    modifier = (if (empty) Modifier.focusRequester(lastRow) else Modifier).testTag(SettingsTags.NIGHT_CLOCK),
                )
            }
            if (!empty) {
                row {
                    SettingRow(
                        label = stringResource(R.string.settings_start_now),
                        value = null,
                        kind = RowKind.VALUE,
                        icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_play),
                        onClick = onStartNow,
                        modifier = Modifier.focusRequester(lastRow).testTag(SettingsTags.START_NOW),
                    )
                }
            }
        }
    }
}

private val ScreensaverStyle.label: Int
    get() = when (this) {
        ScreensaverStyle.WINDOW -> R.string.settings_saver_window
        ScreensaverStyle.OPENING -> R.string.settings_saver_opening
        ScreensaverStyle.ALBUM -> R.string.settings_saver_album
    }

private val PhotoOrder.label: Int
    get() = when (this) {
        PhotoOrder.RANDOM -> R.string.settings_photo_order_random
        PhotoOrder.NEWEST -> R.string.settings_photo_order_newest
        PhotoOrder.OLDEST -> R.string.settings_photo_order_oldest
    }

private val PortraitMode.label: Int
    get() = when (this) {
        PortraitMode.PAIR -> R.string.settings_portraits_pair
        PortraitMode.SINGLE -> R.string.settings_portraits_single
    }

/**
 * Start after: the system's delay. Only a PC can give the permission to write it, so without it the sheet opens
 * Android's own screensaver settings, where the launcher's screensaver is chosen too.
 */
@Composable
private fun SectionScope.DelayRow(
    delayMs: Long?,
    canWrite: Boolean,
    onSetDelay: (Long) -> Unit,
    onSystemScreensaver: () -> Unit,
) {
    val row = remember { FocusRequester() }
    val title = stringResource(R.string.settings_delay)
    val description = stringResource(R.string.settings_delay_description)
    val inAndroid = "$description ${stringResource(R.string.settings_delay_android)}"
    val openAndroid = stringResource(R.string.settings_android_open)
    SettingRow(
        label = title,
        value = delayMs?.let { delayText(it) },
        kind = RowKind.VALUE,
        icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_clock),
        onClick = {
            openSheet(row) { close ->
                if (canWrite) {
                    Picker(
                        title = title,
                        description = description,
                        options = ScreensaverSystemSettings.DELAYS,
                        text = { delayText(it) },
                        selected = delayMs ?: -1L,
                        onSelect = onSetDelay,
                        onDismiss = close,
                    )
                } else {
                    ActionSheet(title, inAndroid, openAndroid, onSystemScreensaver, close)
                }
            }
        },
        modifier = Modifier.focusRequester(row).testTag(SettingsTags.START_DELAY),
    )
}

/** "Never", "1 hour", or minutes, rounded, for any other value such as the TV settings' 2 hours. */
@Composable
internal fun delayText(ms: Long): String = when (ms) {
    ScreensaverSystemSettings.NEVER -> stringResource(R.string.settings_delay_never)
    ScreensaverSystemSettings.HOUR_MS -> stringResource(R.string.settings_delay_hour)
    else -> {
        val minutes = (ms / 60_000.0).roundToInt()
        pluralStringResource(R.plurals.settings_delay_minutes, minutes, minutes)
    }
}
