package io.github.andrianleah.lanternfish.feature.screensaver

import android.service.dreams.DreamService
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import io.github.andrianleah.lanternfish.core.data.CurrentSettings
import io.github.andrianleah.lanternfish.core.data.PhotoDecoder
import io.github.andrianleah.lanternfish.core.data.Photos
import io.github.andrianleah.lanternfish.core.settings.SettingsStore
import io.github.andrianleah.lanternfish.core.ui.fullres.FullResolutionHost
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import javax.inject.Inject
import kotlinx.coroutines.launch

/** The system screensaver: the photos of the chosen folder, or the clock. Any input ends it. */
@AndroidEntryPoint
class PhotoDreamService : DreamService() {
    @Inject lateinit var settingsStore: SettingsStore
    @Inject lateinit var photos: Photos
    @Inject lateinit var decoder: PhotoDecoder
    @Inject lateinit var currentSettings: CurrentSettings

    private val owner = DreamLifecycleOwner()

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = false
        isFullscreen = true
        owner.handle(Lifecycle.Event.ON_CREATE)
        owner.handle(Lifecycle.Event.ON_START)
        // Drawn at the display's own resolution where it is larger than the window, as on a Shield at 4K.
        val view = FullResolutionHost(this).apply {
            setContent { LauncherTheme { DeviceScreensaver(settingsStore, photos, decoder) } }
        }
        // Before setContentView: the view creates its composition as soon as it is attached, and looks
        // the owners up from itself towards the decor view.
        owner.attachTo(window.decorView)
        // Started on the main thread, it sets the stored height before the view is first laid out.
        owner.lifecycleScope.launch { followRenderResolution(currentSettings, view) }
        setContentView(view)
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        owner.handle(Lifecycle.Event.ON_RESUME)
    }

    override fun onDreamingStopped() {
        owner.handle(Lifecycle.Event.ON_PAUSE)
        owner.handle(Lifecycle.Event.ON_STOP)
        super.onDreamingStopped()
    }

    override fun onDetachedFromWindow() {
        owner.handle(Lifecycle.Event.ON_DESTROY)
        super.onDetachedFromWindow()
    }
}
