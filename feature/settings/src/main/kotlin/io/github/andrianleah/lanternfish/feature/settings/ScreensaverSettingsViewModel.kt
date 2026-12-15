package io.github.andrianleah.lanternfish.feature.settings

import kotlinx.coroutines.delay
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.andrianleah.lanternfish.core.data.PictureFolder
import io.github.andrianleah.lanternfish.core.data.CurrentSettings
import io.github.andrianleah.lanternfish.core.data.AppActions
import io.github.andrianleah.lanternfish.core.data.Photos
import io.github.andrianleah.lanternfish.core.data.SystemScreensaver
import io.github.andrianleah.lanternfish.core.data.di.IoDispatcher
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/** The state of the Screensaver section: the photo folder, the system's delay, and starting the screensaver. */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ScreensaverSettingsViewModel @Inject constructor(
    private val photos: Photos,
    private val screensaverSystem: SystemScreensaver,
    private val appActions: AppActions,
    private val currentSettings: CurrentSettings,
    @IoDispatcher private val io: CoroutineDispatcher,
) : ViewModel() {
    /** Bumped to read the photos again, after a permission answer and on the way back from Android's settings. */
    private val photoReads = MutableStateFlow(0)

    /** Bumped to read the system's screensaver delay and write access again, after a change. */
    private val systemReads = MutableStateFlow(0)

    /**
     * The chosen folder, read off the main thread each time Screensaver starts showing it, so photos just copied to the
     * device count when the section opens. Ready(0) until the first read: the rows keep their places, where Empty would
     * move them.
     */
    val photoFolder: StateFlow<PhotoFolder> = chosenFolder()
        .mapLatest { readPhotoFolder(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), PhotoFolder.Ready(0))

    /** Every folder with pictures, for choosing one; null while they are looked for, through the whole storage. */
    val folders: StateFlow<List<PictureFolder>?> = photoReads
        .mapLatest {
            delay(PASSING_MS)
            if (photos.hasPermission()) photos.folders() else null
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), null)

    private fun chosenFolder(): Flow<String> =
        combine(currentSettings.settings.map { it.photoFolder }.distinctUntilChanged(), photoReads) { folder, _ -> folder }

    /** The system's screensaver delay in ms, null when none is stored; read like [photoFolder]. */
    val startDelay: StateFlow<Long?> = systemReads
        .mapLatest { withContext(io) { screensaverSystem.startDelayMs() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), null)

    /** Whether the launcher may write the delay, or only Android's own settings can; read like [photoFolder]. */
    val canWriteSystem: StateFlow<Boolean> = systemReads
        .mapLatest { withContext(io) { screensaverSystem.canWrite() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), false)

    fun readPhotosAgain() = photoReads.update { it + 1 }

    fun setStartDelay(ms: Long) {
        viewModelScope.launch {
            withContext(io) { screensaverSystem.setStartDelayMs(ms) }
            systemReads.update { it + 1 }
        }
    }

    /** Android's own screensaver settings; [readSystemAgain] on the way back. */
    fun openSystemScreensaver() = appActions.openScreensaverSettings()

    fun readSystemAgain() = systemReads.update { it + 1 }

    fun startNow() = appActions.startScreensaver()

    private suspend fun readPhotoFolder(folder: String): PhotoFolder = withContext(io) {
        if (!photos.hasPermission()) return@withContext PhotoFolder.NoPermission
        if (folder.isEmpty()) return@withContext PhotoFolder.NotChosen
        val count = photos.photosIn(folder).orEmpty().size
        if (count == 0) PhotoFolder.Empty else PhotoFolder.Ready(count)
    }
}
