package io.github.andrianleah.lanternfish.core.screensaver

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** Moves the night clock a little every minute, so that no pixel stays lit in one place on the OLED. */
object BurnInGuard {
    private const val RADIUS = 32.0
    private const val POINTS = 8

    /** Point [minuteIndex] mod 8 of 8 points evenly spaced on a 32 px circle, starting at (32, 0). */
    fun clockOffset(minuteIndex: Long): Pair<Int, Int> {
        val angle = Math.floorMod(minuteIndex, POINTS.toLong()) * 2 * PI / POINTS
        return (RADIUS * cos(angle)).roundToInt() to (RADIUS * sin(angle)).roundToInt()
    }
}
