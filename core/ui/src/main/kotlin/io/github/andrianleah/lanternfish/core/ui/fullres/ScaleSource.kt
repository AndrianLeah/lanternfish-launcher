package io.github.andrianleah.lanternfish.core.ui.fullres

import android.view.View
import io.github.andrianleah.lanternfish.designsystem.DisplayScale

/** Where a [FullResolutionHost] learns how many display pixels each of its own pixels covers. */
fun interface ScaleSource {
    fun scaleOf(host: View): Float
}

/**
 * The display's current mode against the display's size as the app is given it. The Shield sends 3840 × 2160 to a 4K
 * TV but gives apps a 1920 × 1080 display: 2. Known as soon as the host is attached, before its first layout, so the
 * interface is composed and measured once, at the display's size. Before the host is attached, or where the mode is
 * unknown, 1.
 */
object DisplayModeScale : ScaleSource {
    override fun scaleOf(host: View): Float {
        val mode = host.display?.mode ?: return 1f
        val metrics = host.resources.displayMetrics
        return DisplayScale.of(mode.physicalWidth, mode.physicalHeight, metrics.widthPixels, metrics.heightPixels)
    }
}
