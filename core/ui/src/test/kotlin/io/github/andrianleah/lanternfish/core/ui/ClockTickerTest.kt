package io.github.andrianleah.lanternfish.core.ui

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class ClockTickerTest {
    private val start = ZonedDateTime.of(2026, 12, 13, 23, 59, 30, 0, ZoneId.of("Europe/Rome"))

    @Test
    fun dayTickerEmitsAtStartThenAfterEachMidnight() = runTest {
        // The clock follows the test's virtual time.
        val ticks = dayTicker { start.plusNanos(testScheduler.currentTime * 1_000_000) }.take(3).toList()
        assertEquals(
            listOf(LocalDate.of(2026, 12, 13), LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 15)),
            ticks.map { it.toLocalDate() },
        )
        assertEquals(30_000L + 24 * 3_600_000L, testScheduler.currentTime)
    }
}
