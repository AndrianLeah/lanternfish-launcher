package io.github.andrianleah.lanternfish.core.text

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class LastUsedTest {
    private val zone = ZoneId.of("Europe/Rome")
    private val now = ZonedDateTime.of(2026, 12, 14, 15, 4, 0, 0, zone)

    private fun at(y: Int, m: Int, d: Int, h: Int, min: Int): Instant =
        ZonedDateTime.of(y, m, d, h, min, 0, 0, zone).toInstant()

    @Test
    fun sameDayIsTodayWithTime() =
        assertEquals(LastUsed.Today(LocalTime.of(9, 30)), LastUsed.of(at(2026, 12, 14, 9, 30), now))

    @Test
    fun previousDayIsYesterday() =
        assertEquals(LastUsed.Yesterday(LocalTime.of(23, 10)), LastUsed.of(at(2026, 12, 13, 23, 10), now))

    @Test
    fun earlierThisYearIsADate() =
        assertEquals(LastUsed.ThisYear(LocalDate.of(2026, 3, 2)), LastUsed.of(at(2026, 3, 2, 9, 0), now))

    @Test
    fun previousYearIsOlder() =
        assertEquals(LastUsed.Older(LocalDate.of(2025, 12, 14)), LastUsed.of(at(2025, 12, 14, 9, 0), now))

    @Test
    fun futureInstantIsToday() =
        assertEquals(LastUsed.Today(LocalTime.of(10, 0)), LastUsed.of(at(2026, 12, 20, 10, 0), now))
}
