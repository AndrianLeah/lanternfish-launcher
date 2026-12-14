package io.github.andrianleah.lanternfish.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import io.github.andrianleah.lanternfish.core.data.AppActions
import io.github.andrianleah.lanternfish.core.data.Photos
import io.github.andrianleah.lanternfish.core.data.SystemScreensaver
import io.github.andrianleah.lanternfish.core.data.di.IoDispatcher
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
    @IoDispatcher private val io: CoroutineDispatcher,
) : ViewModel() {
    /** Bumped to read the photo folder again: after a rescan and after a permission answer. */
    private val photoReads = MutableStateFlow(0)

    /** Bumped to read the system's screensaver delay and write access again, after a change. */
    private val systemReads = MutableStateFlow(0)

    /**
     * The photo folder, read off the main thread each time Screensaver starts showing it, so photos
     * pushed from the PC count when the section opens. Ready(0) until the first read: Folder keeps
     * its place, where Empty would move the rows.
     */
    val photoFolder: StateFlow<PhotoFolder> = photoReads
        .mapLatest { readPhotoFolder() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), PhotoFolder.Ready(0))

    /** The system's screensaver delay in ms, null when none is stored; read like [photoFolder]. */
    val startDelay: StateFlow<Long?> = systemReads
        .mapLatest { withContext(io) { screensaverSystem.startDelayMs() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), null)

    /** Whether the launcher may write the delay: WRITE_SETTINGS, granted from the PC; read like [photoFolder]. */
    val canWriteSystem: StateFlow<Boolean> = systemReads
        .mapLatest { withContext(io) { screensaverSystem.canWrite() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(), false)

    /** Has the media scanner index the folder, as after an `adb push`, then reads it again. */
    fun rescan() {
        viewModelScope.launch {
            photos.rescan()
            photoReads.update { it + 1 }
        }
    }

    fun onPermissionResult() = photoReads.update { it + 1 }

    fun setStartDelay(ms: Long) {
        viewModelScope.launch {
            withContext(io) { screensaverSystem.setStartDelayMs(ms) }
            systemReads.update { it + 1 }
        }
    }

    fun startNow() = appActions.startScreensaver()

    private suspend fun readPhotoFolder(): PhotoFolder = withContext(io) {
        if (!photos.hasPermission()) return@withContext PhotoFolder.NoPermission
        val count = photos.freshPhotos().size
        if (count == 0) PhotoFolder.Empty else PhotoFolder.Ready(count)
    }
}
