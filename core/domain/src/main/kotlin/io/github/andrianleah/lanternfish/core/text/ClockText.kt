package io.github.andrianleah.lanternfish.core.text

import java.time.LocalTime

object ClockText {
    /** "15:04" with [h24], else "3:04": no AM/PM marker either way. */
    fun time(t: LocalTime, h24: Boolean): String {
        val minutes = t.minute.toString().padStart(2, '0')
        return if (h24) {
            "${t.hour.toString().padStart(2, '0')}:$minutes"
        } else {
            "${(t.hour % 12).let { if (it == 0) 12 else it }}:$minutes"
        }
    }
}
