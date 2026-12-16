package io.github.andrianleah.lanternfish.feature.settings

import io.github.andrianleah.lanternfish.designsystem.components.SettingRowWidth
import io.github.andrianleah.lanternfish.designsystem.components.SegmentRow
import io.github.andrianleah.lanternfish.designsystem.components.RowGroup
import io.github.andrianleah.lanternfish.designsystem.components.PreviewOption
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.Image
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.runtime.rememberUpdatedState
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import io.github.andrianleah.lanternfish.core.screensaver.Photo
import io.github.andrianleah.lanternfish.core.settings.BACKGROUND_PHOTO_MINUTES
import io.github.andrianleah.lanternfish.core.settings.Background
import io.github.andrianleah.lanternfish.core.settings.Intensity
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.settings.MINUTES_A_DAY
import io.github.andrianleah.lanternfish.core.settings.ONE_PHOTO
import io.github.andrianleah.lanternfish.designsystem.components.RowKind
import io.github.andrianleah.lanternfish.designsystem.components.PreviewLandscape
import io.github.andrianleah.lanternfish.designsystem.components.SettingRow
import io.github.andrianleah.lanternfish.designsystem.R as DsR

/** A background in the picker, and its [preview] picture: none for the photo, whose preview is the launcher's own landscape, drawn. */
internal class BackgroundChoice(val background: Background, @StringRes val label: Int, @DrawableRes val preview: Int?)

internal val Choices = listOf(
    BackgroundChoice(Background.BLACK, R.string.settings_background_black, DsR.drawable.thumb_black),
    BackgroundChoice(Background.MOSAIC, R.string.settings_background_mosaic, DsR.drawable.thumb_mosaic),
    BackgroundChoice(Background.BADGES, R.string.settings_background_badges, DsR.drawable.thumb_badges),
    BackgroundChoice(Background.RINGS, R.string.settings_background_rings, DsR.drawable.thumb_rings),
    BackgroundChoice(Background.SHAPE, R.string.settings_background_shape, DsR.drawable.thumb_shape),
    BackgroundChoice(Background.PHOTO, R.string.settings_background_photo, null),
    BackgroundChoice(Background.AURORA, R.string.settings_background_aurora, DsR.drawable.thumb_aurora),
    BackgroundChoice(Background.NEBULA, R.string.settings_background_nebula, DsR.drawable.thumb_nebula),
    BackgroundChoice(Background.MATRIX, R.string.settings_background_matrix, DsR.drawable.thumb_matrix),
)

internal const val CHOICES_A_ROW = 5

/**
 * Background: the backgrounds, then what the chosen one can change. Black has nothing, an animated one its intensity
 * and tint, and Photo its folder, how long each photo stays, and its intensity.
 */
@Composable
internal fun SectionBackground(
    settings: LauncherSettings,
    firstRow: FocusRequester,
    lastRow: FocusRequester,
    onUpdate: ((LauncherSettings) -> LauncherSettings) -> Unit,
    openSheet: OpenSheet,
    photos: BackgroundPhotos,
    photoActions: BackgroundPhotoActions,
) {
    val photo = settings.background == Background.PHOTO
    SettingsPanel(
        title = stringResource(R.string.settings_section_background),
        description = stringResource(
            if (photo) R.string.settings_background_photo_description else R.string.settings_background_description,
        ),
    ) {
        Column {
            Choices.chunked(CHOICES_A_ROW).forEach { row ->
                Row {
                    row.forEach { choice ->
                        val selected = settings.background == choice.background
                        PreviewOption(
                            label = stringResource(choice.label),
                            selected = selected,
                            width = SettingRowWidth / CHOICES_A_ROW,
                            onClick = {
                                if (!selected) onUpdate { it.choosing(choice.background) }
                                if (choice.background == Background.PHOTO && !photos.allowed) photoActions.allow()
                            },
                            // → from the sidebar lands on the selected background.
                            modifier = Modifier
                                .then(if (selected) Modifier.focusRequester(firstRow) else Modifier)
                                .testTag(SettingsTags.background(choice.background)),
                        ) {
                            val picture = choice.preview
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
                            openSheet = openSheet,
                            modifier = Modifier.testTag(SettingsTags.PHOTO_FOLDER),
                        )
                    }
                    row { PhotoTimeRow(settings, photos.photos, photoActions.thumbnail, onUpdate, openSheet) }
                }
                row {
                    SegmentRow(
                        label = stringResource(R.string.settings_intensity),
                        icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_sun),
                        options = listOf(
                            Intensity.LOW to stringResource(R.string.settings_intensity_low),
                            Intensity.MEDIUM to stringResource(R.string.settings_intensity_medium),
                            Intensity.HIGH to stringResource(R.string.settings_intensity_high),
                        ),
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

/** [background] chosen: Photo starts from the screensaver's folder, when it has none of its own yet. */
private fun LauncherSettings.choosing(background: Background) =
    copy(background = background, backgroundFolder = backgroundFolder.ifEmpty { photoFolder })

/** How long each photo stays; the last choice keeps one photo, and goes on to choose it. */
@Composable
private fun PhotoTimeRow(
    settings: LauncherSettings,
    photos: List<Photo>?,
    thumbnail: suspend (uri: String) -> ImageBitmap?,
    onUpdate: ((LauncherSettings) -> LauncherSettings) -> Unit,
    openSheet: OpenSheet,
) {
    val row = remember { FocusRequester() }
    val label = stringResource(R.string.settings_photo_seconds)
    val description = stringResource(R.string.settings_background_photo_time_description)
    val photoTitle = stringResource(R.string.settings_background_photo)
    val choose = stringResource(R.string.settings_background_photo_choose)
    val one = ONE_PHOTO to stringResource(R.string.settings_background_photo_one)
    val times = BACKGROUND_PHOTO_MINUTES.map {
        it to if (it == MINUTES_A_DAY) stringResource(R.string.settings_background_photo_day) else delayText(it * 60_000L)
    }
    val selected = settings.backgroundPhotoMinutes
    // Read by the open sheets, so that photos found meanwhile come into them.
    val live by rememberUpdatedState(photos)
    SettingRow(
        label = label,
        value = (times + one).first { it.first == selected }.second,
        kind = RowKind.VALUE,
        icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_clock),
        onClick = {
            openSheet(row) { close ->
                var choosing by remember { mutableStateOf(false) }
                Picker(
                    title = label,
                    description = description,
                    // With no photos there is none to keep.
                    options = if (live?.isEmpty() == true) times else times + one,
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
