package io.github.andrianleah.lanternfish.feature.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import io.github.andrianleah.lanternfish.core.screensaver.Photo
import io.github.andrianleah.lanternfish.core.settings.BACKGROUND_PHOTO_MINUTES
import io.github.andrianleah.lanternfish.core.settings.Background
import io.github.andrianleah.lanternfish.core.settings.Intensity
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.settings.MINUTES_A_DAY
import io.github.andrianleah.lanternfish.core.settings.ONE_PHOTO
import io.github.andrianleah.lanternfish.designsystem.R as DsR
import io.github.andrianleah.lanternfish.designsystem.components.PreviewLandscape
import io.github.andrianleah.lanternfish.designsystem.components.RowGroup
import io.github.andrianleah.lanternfish.designsystem.components.RowKind
import io.github.andrianleah.lanternfish.designsystem.components.SegmentRow
import io.github.andrianleah.lanternfish.designsystem.components.SettingRow
import io.github.andrianleah.lanternfish.designsystem.components.SettingRowWidth

private val Background.label: Int
    get() = when (this) {
        Background.BLACK -> R.string.settings_background_black
        Background.MOSAIC -> R.string.settings_background_mosaic
        Background.BADGES -> R.string.settings_background_badges
        Background.RINGS -> R.string.settings_background_rings
        Background.SHAPE -> R.string.settings_background_shape
        Background.PHOTO -> R.string.settings_background_photo
        Background.AURORA -> R.string.settings_background_aurora
        Background.NEBULA -> R.string.settings_background_nebula
        Background.MATRIX -> R.string.settings_background_matrix
    }

/** Its picture in the settings: none for the photo, whose preview is the launcher's own landscape, drawn. */
internal val Background.picture: Int?
    get() = when (this) {
        Background.BLACK -> DsR.drawable.thumb_black
        Background.MOSAIC -> DsR.drawable.thumb_mosaic
        Background.BADGES -> DsR.drawable.thumb_badges
        Background.RINGS -> DsR.drawable.thumb_rings
        Background.SHAPE -> DsR.drawable.thumb_shape
        Background.PHOTO -> null
        Background.AURORA -> DsR.drawable.thumb_aurora
        Background.NEBULA -> DsR.drawable.thumb_nebula
        Background.MATRIX -> DsR.drawable.thumb_matrix
    }

internal const val CHOICES_A_ROW = 5

/**
 * Background: the backgrounds, then what the chosen one can change. Black has nothing, an animated one its intensity
 * and tint, and Photo its folder, how long each photo stays, and its intensity.
 */
@Composable
internal fun SectionScope.SectionBackground(photos: BackgroundPhotos, photoActions: BackgroundPhotoActions) {
    val photo = settings.background == Background.PHOTO
    SettingsPanel(
        title = stringResource(R.string.settings_section_background),
        description = stringResource(
            if (photo) R.string.settings_background_photo_description else R.string.settings_background_description,
        ),
    ) {
        Column {
            Background.entries.chunked(CHOICES_A_ROW).forEach { row ->
                Row {
                    row.forEach { background ->
                        val selected = settings.background == background
                        PreviewChoice(
                            label = stringResource(background.label),
                            selected = selected,
                            width = SettingRowWidth / CHOICES_A_ROW,
                            onClick = {
                                if (!selected) onUpdate { it.choosing(background) }
                                if (background == Background.PHOTO && !photos.allowed) photoActions.allow()
                            },
                            tag = SettingsTags.background(background),
                        ) {
                            val picture = background.picture
                            if (picture == null) {
                                PreviewLandscape(it)
                            } else {
                                Image(painterResource(picture), contentDescription = null, contentScale = ContentScale.Crop, modifier = it)
                            }
                        }
                    }
                }
            }
        }
        if (settings.background != Background.BLACK) {
            RowGroup {
                if (photo) {
                    row {
                        PhotoFolderRow(
                            chosen = settings.backgroundFolder,
                            folders = photos.folders,
                            allowed = photos.allowed,
                            onAllow = photoActions.allow,
                            onChoose = { path -> onUpdate { it.copy(backgroundFolder = path) } },
                            modifier = Modifier.testTag(SettingsTags.PHOTO_FOLDER),
                        )
                    }
                    row { PhotoTimeRow(photos.photos, photoActions.thumbnail) }
                }
                row {
                    SegmentRow(
                        label = stringResource(R.string.settings_intensity),
                        icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_sun),
                        options = Intensity.entries,
                        text = { stringResource(it.label) },
                        selected = settings.intensity,
                        onSelect = { intensity -> onUpdate { it.copy(intensity = intensity) } },
                        modifier = (if (photo) Modifier.focusRequester(lastRow) else Modifier).testTag(SettingsTags.INTENSITY),
                    )
                }
                if (!photo) {
                    row {
                        SettingRow(
                            label = stringResource(R.string.settings_tint),
                            value = null,
                            kind = RowKind.SWITCH,
                            icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_drop),
                            checked = settings.tintFromApp,
                            onClick = { onUpdate { it.copy(tintFromApp = !it.tintFromApp) } },
                            modifier = Modifier.focusRequester(lastRow).testTag(SettingsTags.TINT),
                        )
                    }
                }
            }
        }
    }
}

private val Intensity.label: Int
    get() = when (this) {
        Intensity.LOW -> R.string.settings_intensity_low
        Intensity.MEDIUM -> R.string.settings_intensity_medium
        Intensity.HIGH -> R.string.settings_intensity_high
    }

/** [background] chosen: Photo starts from the screensaver's folder, when it has none of its own yet. */
private fun LauncherSettings.choosing(background: Background) =
    copy(background = background, backgroundFolder = backgroundFolder.ifEmpty { photoFolder })

@Composable
private fun photoTimeText(minutes: Int): String = when (minutes) {
    ONE_PHOTO -> stringResource(R.string.settings_background_photo_one)
    MINUTES_A_DAY -> stringResource(R.string.settings_background_photo_day)
    else -> delayText(minutes * 60_000L)
}

/** How long each photo stays; the last choice keeps one photo, and goes on to choose it. */
@Composable
private fun SectionScope.PhotoTimeRow(photos: List<Photo>?, thumbnail: suspend (uri: String) -> ImageBitmap?) {
    val row = remember { FocusRequester() }
    val label = stringResource(R.string.settings_photo_seconds)
    val description = stringResource(R.string.settings_background_photo_time_description)
    val photoTitle = stringResource(R.string.settings_background_photo)
    val choose = stringResource(R.string.settings_background_photo_choose)
    val selected = settings.backgroundPhotoMinutes
    // Read by the open sheets, so that photos found meanwhile come into them.
    val live by rememberUpdatedState(photos)
    SettingRow(
        label = label,
        value = photoTimeText(selected),
        kind = RowKind.VALUE,
        icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_clock),
        onClick = {
            openSheet(row) { close ->
                var choosing by remember { mutableStateOf(false) }
                Picker(
                    title = label,
                    description = description,
                    // With no photos there is none to keep.
                    options = if (live?.isEmpty() == true) BACKGROUND_PHOTO_MINUTES else BACKGROUND_PHOTO_MINUTES + ONE_PHOTO,
                    text = { photoTimeText(it) },
                    selected = selected,
                    onSelect = {},
                    onDismiss = close,
                    onOk = { minutes ->
                        if (minutes == ONE_PHOTO) {
                            choosing = true
                        } else {
                            if (minutes != selected) onUpdate { it.copy(backgroundPhotoMinutes = minutes) }
                            close()
                        }
                    },
                )
                // Over the choices, not in their place: the focused one would leave, and take the focus elsewhere.
                if (choosing) {
                    PhotoPicker(
                        title = photoTitle,
                        description = choose,
                        photos = live.orEmpty(),
                        chosen = settings.backgroundPhoto,
                        thumbnail = thumbnail,
                        onChoose = { p -> onUpdate { it.copy(backgroundPhotoMinutes = ONE_PHOTO, backgroundPhoto = p.name) } },
                        onDismiss = close,
                    )
                }
            }
        },
        modifier = Modifier.focusRequester(row).testTag(SettingsTags.PHOTO_TIME),
    )
}
