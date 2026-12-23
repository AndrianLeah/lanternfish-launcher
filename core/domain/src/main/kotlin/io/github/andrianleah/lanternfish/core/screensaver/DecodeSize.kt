package io.github.andrianleah.lanternfish.core.screensaver

import io.github.andrianleah.lanternfish.core.screen.ScreenGrid
import kotlin.math.max
import kotlin.math.roundToInt

/** A picture's size in pixels. */
data class PixelSize(val width: Int, val height: Int)

object DecodeSize {
    /** A full-screen photo's long edge on the launcher's grid. */
    const val FULL_SCREEN_EDGE = ScreenGrid.WIDTH

    /** Keeps the aspect ratio; the long edge becomes [maxEdge] at most, never upscales. */
    fun target(width: Int, height: Int, maxEdge: Int = FULL_SCREEN_EDGE): PixelSize {
        val longEdge = max(width, height)
        if (longEdge <= maxEdge) return PixelSize(width, height)
        val scale = maxEdge.toDouble() / longEdge
        return if (width >= height) PixelSize(maxEdge, (height * scale).roundToInt()) else PixelSize((width * scale).roundToInt(), maxEdge)
    }

    /**
     * The long edge to decode a photo at: [drawnEdge], the edge it is drawn at in the display's pixels, so that a
     * photo on a Shield at 4K is decoded as large as the TV shows it. An unknown edge counts as a full-screen one at
     * the display [scale].
     */
    fun edge(drawnEdge: Int, scale: Float): Int =
        if (drawnEdge > 0) drawnEdge else (FULL_SCREEN_EDGE * scale.coerceAtLeast(1f)).roundToInt()
}
