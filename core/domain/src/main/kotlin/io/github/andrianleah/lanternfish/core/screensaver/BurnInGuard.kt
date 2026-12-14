package io.github.andrianleah.lanternfish.core.screensaver

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

object BurnInGuard {
    enum class Corner { BOTTOM_START, BOTTOM_END, TOP_END, TOP_START }

    private const val RADIUS = 32.0
    private const val POINTS = 8

    fun cornerFor(slideIndex: Int): Corner = Corner.entries[Math.floorMod(slideIndex, Corner.entries.size)]

    /** Point [minuteIndex] mod 8 of 8 points evenly spaced on a 32 px circle, starting at (32, 0). */
    fun clockOffset(minuteIndex: Long): Pair<Int, Int> {
        val angle = Math.floorMod(minuteIndex, POINTS.toLong()) * 2 * PI / POINTS
        return (RADIUS * cos(angle)).roundToInt() to (RADIUS * sin(angle)).roundToInt()
    }
}
