package io.github.andrianleah.lanternfish.designsystem

import android.util.DisplayMetrics
import android.view.Display
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * How many of the display's own pixels one window pixel covers: 2 on a Shield sending 4K to a 1920 × 1080 window,
 * 1 where the window is as large as the display. What the launcher draws at this many times its size reaches the
 * screen without being enlarged.
 */
object DisplayScale {
    /** The display's [mode] against the size the app is given it at, [window]. */
    fun of(mode: Display.Mode, window: DisplayMetrics): Float =
        of(mode.physicalWidth, mode.physicalHeight, window.widthPixels, window.heightPixels)

    /** The smaller of the two ratios, so that nothing is made larger than the display; never below 1, and 1 when a size is unknown. */
    fun of(physicalWidth: Int, physicalHeight: Int, windowWidth: Int, windowHeight: Int): Float {
        if (physicalWidth <= 0 || physicalHeight <= 0 || windowWidth <= 0 || windowHeight <= 0) return 1f
        val ratio = minOf(physicalWidth.toFloat() / windowWidth, physicalHeight.toFloat() / windowHeight)
        return ratio.coerceAtLeast(1f)
    }

    /**
     * The [displayScale] lowered so that the window's [windowHeight] lines are drawn as at most [renderHeight]: 4/3 for
     * 1440 lines in a 1080 window. Never above the display's own scale, never below 1; the display's scale when the
     * window's height is unknown.
     */
    fun capped(displayScale: Float, renderHeight: Int, windowHeight: Int): Float {
        if (windowHeight <= 0) return displayScale
        return minOf(displayScale, (renderHeight.toFloat() / windowHeight).coerceAtLeast(1f))
    }

    /**
     * The heights among [candidates] a display offers: those from the window's [windowHeight] up to its
     * [tallestModeHeight], tallest first. None when fewer than two are left, since there is nothing to choose.
     */
    fun renderHeights(candidates: List<Int>, tallestModeHeight: Int, windowHeight: Int): List<Int> {
        val offered = candidates.filter { it in windowHeight..tallestModeHeight }.sortedDescending()
        return if (offered.size < 2) emptyList() else offered
    }
}

/**
 * The [DisplayScale] of the window the content is drawn in: 1 outside a host that draws at the display's resolution.
 * Under one, the content is laid out at the display's size, which [LauncherTheme] takes into its density: its pixels
 * are the display's.
 */
val LocalDisplayScale: ProvidableCompositionLocal<Float> = staticCompositionLocalOf { 1f }
