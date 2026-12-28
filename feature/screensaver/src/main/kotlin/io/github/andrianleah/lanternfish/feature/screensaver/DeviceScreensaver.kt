package io.github.andrianleah.lanternfish.feature.screensaver

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.andrianleah.lanternfish.core.data.CurrentSettings
import io.github.andrianleah.lanternfish.core.data.PhotoDecoder
import io.github.andrianleah.lanternfish.core.data.Photos
import io.github.andrianleah.lanternfish.core.report.ScreenWatch
import io.github.andrianleah.lanternfish.core.report.word
import io.github.andrianleah.lanternfish.core.screensaver.Photo
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.settings.SettingsStore
import io.github.andrianleah.lanternfish.core.ui.fullres.FullResolutionHost
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import java.time.ZonedDateTime
import javax.inject.Inject
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

/** The screensaver as the device runs it: the same in the system's dream and in the launcher's own activity. */
class DeviceScreensaver @Inject constructor(
    val settingsStore: SettingsStore,
    private val photos: Photos,
    private val decoder: PhotoDecoder,
    private val currentSettings: CurrentSettings,
    private val screens: ScreenWatch,
) {
    /**
     * Reads the settings and the chosen folder's photos once, then shows [ScreensaverContent]; black until both are read.
     * When the folder holds photos just copied to the device, which MediaStore does not list yet, the clock shows while
     * they are scanned, then the slideshow starts. A report knows of it before the first photo is drawn.
     */
    @Composable
    fun Content() {
        val style = currentSettings.settings.collectAsStateWithLifecycle().value.screensaverStyle
        LaunchedEffect(style) { screens.screensaver(style.word) }
        DisposableEffect(Unit) { onDispose { screens.screensaver(null) } }
        val input by produceState<ScreensaverInput?>(null) {
            val settings = settingsStore.settings.first()
            if (!photos.hasPermission()) {
                value = ScreensaverInput(null, settings)
                return@produceState
            }
            // Photos not listed yet: the clock, until photosIn() has the folder scanned or gives up after its timeout.
            if (photos.isStale(settings.photoFolder)) value = ScreensaverInput(null, settings)
            var found = photos.photosIn(settings.photoFolder)
            // Nothing there: the clock, and another look now and then, as a USB drive or the storage may still come.
            while (found.isNullOrEmpty() && settings.photoFolder.isNotEmpty()) {
                value = ScreensaverInput(null, settings)
                delay(LOOK_AGAIN_MS)
                found = photos.photosIn(settings.photoFolder)
            }
            value = ScreensaverInput(found, settings)
        }
        when (val loaded = input) {
            null -> Box(Modifier.fillMaxSize().background(LauncherTheme.neutral.background))
            else -> ScreensaverContent(loaded.photos, loaded.settings, decoder, ZonedDateTime::now, Random.Default)
        }
    }

    /** Keeps [host] drawing at the resolution chosen in the settings; started on the main thread, from the first layout. */
    suspend fun followRenderResolution(host: FullResolutionHost) = followRenderResolution(currentSettings, host)
}

/** How often an empty folder is looked at again. */
private const val LOOK_AGAIN_MS = 30_000L

private class ScreensaverInput(val photos: List<Photo>?, val settings: LauncherSettings)
