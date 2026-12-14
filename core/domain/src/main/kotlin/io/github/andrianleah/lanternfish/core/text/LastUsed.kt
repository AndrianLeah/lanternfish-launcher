package io.github.andrianleah.lanternfish.core.text

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime

/** When an app was last used, as values: the words and the date order come from the language shown. */
sealed interface LastUsed {
    data class Today(val time: LocalTime) : LastUsed

    data class Yesterday(val time: LocalTime) : LastUsed

    data class ThisYear(val date: LocalDate) : LastUsed

    data class Older(val date: LocalDate) : LastUsed

    companion object {
        /** [at] against [now], in now's zone; an instant after today counts as today. */
        fun of(at: Instant, now: ZonedDateTime): LastUsed {
            val used = at.atZone(now.zone)
            val date = used.toLocalDate()
            val today = now.toLocalDate()
            return when {
                !date.isBefore(today) -> Today(used.toLocalTime())
                date == today.minusDays(1) -> Yesterday(used.toLocalTime())
                date.year == today.year -> ThisYear(date)
                else -> Older(date)
            }
        }
    }
}
