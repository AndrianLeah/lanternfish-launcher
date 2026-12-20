package io.github.andrianleah.lanternfish.core.ui.fullres

import android.view.View
import io.github.andrianleah.lanternfish.designsystem.DisplayScale

/**
 * The heights among [candidates] this view's display can be drawn at, tallest first, for [FullResolutionHost.renderHeight]:
 * from the window's height up to the tallest mode the display has, even while it shows another, as when a video switched
 * the TV to 1080p. None where there is nothing to choose: a 1080p display, or a view not on a display.
 */
fun View.renderHeights(candidates: List<Int>): List<Int> {
    val tallest = display?.supportedModes?.maxOfOrNull { it.physicalHeight } ?: return emptyList()
    return DisplayScale.renderHeights(candidates, tallest, resources.displayMetrics.heightPixels)
}
