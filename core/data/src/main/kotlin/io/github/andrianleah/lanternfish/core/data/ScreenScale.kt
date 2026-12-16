package io.github.andrianleah.lanternfish.core.data

import android.content.Context
import android.hardware.display.DisplayManager
import android.view.Display
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.andrianleah.lanternfish.designsystem.DisplayScale
import javax.inject.Inject

/**
 * The display scale for what is made outside any window: photos and icons, made as large as the TV shows them. On a
 * Shield sending 4K to a 1920 × 1080 interface it is 2.
 */
fun interface ScreenScale {
    fun current(): Float
}

/**
 * The default display's mode against the size the app is given. Read at every call, so a photo decoded after the TV
 * changed mode follows the new one.
 */
class DisplayScreenScale @Inject constructor(@ApplicationContext private val context: Context) : ScreenScale {
    override fun current(): Float {
        val display = context.getSystemService(DisplayManager::class.java)?.getDisplay(Display.DEFAULT_DISPLAY) ?: return 1f
        val mode = display.mode
        val metrics = context.resources.displayMetrics
        return DisplayScale.of(mode.physicalWidth, mode.physicalHeight, metrics.widthPixels, metrics.heightPixels)
    }
}
