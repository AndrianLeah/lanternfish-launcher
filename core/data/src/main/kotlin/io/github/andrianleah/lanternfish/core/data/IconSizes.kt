package io.github.andrianleah.lanternfish.core.data

import kotlin.math.roundToInt

/**
 * How large picture icons are made. The interface draws them at about 128 window pixels at most where they are small;
 * at a display scale of 2 that is 256 of the TV's own pixels, so they are made that large, from drawables loaded at
 * the density that matches.
 */
internal object IconSizes {
    /** A small picture icon's edge on the 1920 grid. */
    const val SMALL = 128

    /** A small picture icon's edge in the display's pixels. */
    fun small(scale: Float): Int = (SMALL * scale.coerceAtLeast(1f)).roundToInt()

    /** The density to load a picture drawable at: the device's [deviceDpi] times the display scale. */
    fun density(deviceDpi: Int, scale: Float): Int = (deviceDpi * scale.coerceAtLeast(1f)).roundToInt()
}
