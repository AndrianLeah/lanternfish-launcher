package io.github.andrianleah.lanternfish.designsystem

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * How many of the display's own pixels one window pixel covers: 2 on a Shield sending 4K to a 1920 × 1080 window,
 * 1 where the window is as large as the display. What the launcher draws at this many times its size reaches the
 * screen without being enlarged.
 */
object DisplayScale {
    /** The smaller of the two ratios, so that nothing is made larger than the display; never below 1, and 1 when a size is unknown. */
    fun of(physicalWidth: Int, physicalHeight: Int, windowWidth: Int, windowHeight: Int): Float {
        if (physicalWidth <= 0 || physicalHeight <= 0 || windowWidth <= 0 || windowHeight <= 0) return 1f
        val ratio = minOf(physicalWidth.toFloat() / windowWidth, physicalHeight.toFloat() / windowHeight)
        return ratio.coerceAtLeast(1f)
    }
}

/**
 * The [DisplayScale] of the window the content is drawn in: 1 outside a host that draws at the display's resolution.
 * Under one, the content is laid out at the display's size, which [LauncherTheme] takes into its density: its pixels
 * are the display's.
 */
val LocalDisplayScale: ProvidableCompositionLocal<Float> = staticCompositionLocalOf { 1f }
