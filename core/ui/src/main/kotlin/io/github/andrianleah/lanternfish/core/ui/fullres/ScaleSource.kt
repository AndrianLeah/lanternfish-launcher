package io.github.andrianleah.lanternfish.core.ui.fullres

import android.view.View
import io.github.andrianleah.lanternfish.designsystem.DisplayScale

/** Where a [FullResolutionHost] learns how many display pixels each of its own pixels covers. */
fun interface ScaleSource {
    fun scaleOf(host: View): Float
}

/**
 * The display's current mode against the host's size. The Shield sends 3840 × 2160 to a 4K TV but lays apps out in a
 * 1920 × 1080 window: 2. Before the host is attached, or where the mode is unknown, 1.
 */
object DisplayModeScale : ScaleSource {
    override fun scaleOf(host: View): Float {
        val mode = host.display?.mode ?: return 1f
        return DisplayScale.of(mode.physicalWidth, mode.physicalHeight, host.width, host.height)
    }
}
