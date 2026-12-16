package io.github.andrianleah.lanternfish.core.screensaver

import kotlin.math.max
import kotlin.math.roundToInt

object DecodeSize {
    /** A full-screen photo's long edge on the launcher's 1920 grid. */
    const val FULL_SCREEN_EDGE = 1920

    /** Keeps the aspect ratio; the long edge becomes [maxEdge] at most, never upscales. */
    fun target(width: Int, height: Int, maxEdge: Int = FULL_SCREEN_EDGE): Pair<Int, Int> {
        val longEdge = max(width, height)
        if (longEdge <= maxEdge) return width to height
        val scale = maxEdge.toDouble() / longEdge
        return if (width >= height) maxEdge to (height * scale).roundToInt() else (width * scale).roundToInt() to maxEdge
    }

    /**
     * The long edge to decode a photo at: the edge it is drawn at in window pixels, [drawnEdge], times the display
     * [scale], so that a photo on a Shield at 4K is decoded as large as the TV shows it. An unknown edge counts as a
     * full-screen one.
     */
    fun edge(drawnEdge: Int, scale: Float): Int {
        val edge = if (drawnEdge > 0) drawnEdge else FULL_SCREEN_EDGE
        return (edge * scale.coerceAtLeast(1f)).roundToInt()
    }
}
