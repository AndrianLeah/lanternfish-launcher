package io.github.andrianleah.lanternfish.core.screensaver

import java.time.LocalTime

/** Start inclusive, end exclusive; wraps past midnight when [start] is after [end]. */
data class NightWindow(
    val start: LocalTime = LocalTime.MIDNIGHT,
    val end: LocalTime = LocalTime.of(7, 0),
) {
    fun contains(t: LocalTime): Boolean =
        if (start <= end) t >= start && t < end else t >= start || t < end
}
