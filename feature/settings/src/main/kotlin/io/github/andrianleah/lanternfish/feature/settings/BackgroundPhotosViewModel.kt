package io.github.andrianleah.lanternfish.feature.settings

import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.andrianleah.lanternfish.core.data.CurrentSettings
import io.github.andrianleah.lanternfish.core.data.PhotoThumbnails
import io.github.andrianleah.lanternfish.core.data.Photos
import io.github.andrianleah.lanternfish.core.data.PictureFolder
import io.github.andrianleah.lanternfish.core.screensaver.Photo
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

/**
 * The device's pictures, for the Photo background: whether the launcher is [allowed] to read them, the [folders] that
 * have any, and the [photos] of the chosen one; each null while it is being read.
 */
data class BackgroundPhotos(
    val allowed: Boolean = true,
    val folders: List<PictureFolder>? = null,
    val photos: List<Photo>? = null,
)

/** What Background's photo rows ask for: the permission to read photos, and a photo's thumbnail. */
class BackgroundPhotoActions(
    val allow: () -> Unit = {},
    val thumbnail: suspend (uri: String) -> ImageBitmap? = { null },
)

/** How long a section is open before its slow reads begin. */
internal const val PASSING_MS = 250L

/** The pictures behind Background's photo rows, read each time the section shows and as the chosen folder changes. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class BackgroundPhotosViewModel @Inject constructor(
    private val photos: Photos,
    private val thumbnails: PhotoThumbnails,
    currentSettings: CurrentSettings,
) : ViewModel() {
    /** Bumped to read again, after a permission answer and on the way back from Android's settings. */
    private val reads = MutableStateFlow(0)

    /** The chosen folder's photos; another folder's never show under its name. */
    private val inFolder: Flow<List<Photo>?> =
        currentSettings.settings.map { it.backgroundFolder }.distinctUntilChanged().transformLatest { folder ->
            emit(null)
            emit(photos.photosIn(folder).orEmpty().sortedBy { it.name })
        }

    private val folders: Flow<List<PictureFolder>?> = flow {
        emit(null)
        // Not for a section that focus only passes over: finding the folders looks through the whole storage.
        delay(PASSING_MS)
        emit(photos.folders())
    }

    val state: StateFlow<BackgroundPhotos> = reads
        .flatMapLatest {
            if (photos.hasPermission()) {
                combine(folders, inFolder) { folders, photos -> BackgroundPhotos(true, folders, photos) }
            } else {
                flowOf(BackgroundPhotos(allowed = false))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), BackgroundPhotos())

    fun readAgain() = reads.update { it + 1 }

    suspend fun thumbnail(uri: String): ImageBitmap? = thumbnails.load(uri)
}
