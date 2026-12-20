package io.github.andrianleah.lanternfish.feature.screensaver

import android.os.Bundle
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import io.github.andrianleah.lanternfish.core.data.CurrentSettings
import io.github.andrianleah.lanternfish.core.data.PhotoDecoder
import io.github.andrianleah.lanternfish.core.data.Photos
import io.github.andrianleah.lanternfish.core.settings.SettingsStore
import io.github.andrianleah.lanternfish.core.ui.fullres.setFullResolutionContent
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import javax.inject.Inject
import kotlinx.coroutines.launch

/** "Start now": the screensaver in the launcher's own full-screen activity. Any key or touch closes it. */
@AndroidEntryPoint
class ScreensaverActivity : ComponentActivity() {
    @Inject lateinit var settingsStore: SettingsStore
    @Inject lateinit var photos: Photos
    @Inject lateinit var decoder: PhotoDecoder
    @Inject lateinit var currentSettings: CurrentSettings

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val host = setFullResolutionContent { LauncherTheme { DeviceScreensaver(settingsStore, photos, decoder) } }
        lifecycleScope.launch { followRenderResolution(currentSettings, host) }
    }

    // Once hidden it is done: when the system dream starts on top after the screen-off timeout, the key that
    // ends the dream must land on the launcher, not on this screensaver again. No FLAG_KEEP_SCREEN_ON, so
    // the device's own sleep timer still runs.
    override fun onStop() {
        super.onStop()
        finish()
    }

    // A key closes it on the way up, so neither half reaches the launcher underneath. Tracking skips an up
    // whose down went elsewhere, such as the OK that opened it.
    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        event.startTracking()
        return true
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (event.isTracking && !event.isCanceled) finish()
        return true
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_UP) finish()
        return true
    }
}
