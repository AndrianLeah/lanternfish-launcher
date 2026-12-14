package io.github.andrianleah.lanternfish.core.screensaver

import kotlin.math.max
import kotlin.math.roundToInt

object DecodeSize {
    /** Keeps the aspect ratio; the long edge becomes [maxEdge] at most, never upscales. */
    fun target(width: Int, height: Int, maxEdge: Int = 1920): Pair<Int, Int> {
        val longEdge = max(width, height)
        if (longEdge <= maxEdge) return width to height
        val scale = maxEdge.toDouble() / longEdge
        return if (width >= height) maxEdge to (height * scale).roundToInt() else (width * scale).roundToInt() to maxEdge
    }
}
