package io.github.andrianleah.lanternfish.core.ui

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.map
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

    /** The clock follows the test's virtual time, from half a millisecond past a whole one. */
    @Test
    fun minuteAndSecondTickersEmitAtStartThenOnceAsEachBegins() = runTest {
        val late = start.plusNanos(500_000)
        val seconds = secondTicker { late.plusNanos(testScheduler.currentTime * 1_000_000) }.take(4).map { it.second }.toList()
        assertEquals(listOf(30, 31, 32, 33), seconds)
        val from = testScheduler.currentTime
        val minutes = minuteTicker { late.plusNanos((testScheduler.currentTime - from) * 1_000_000) }.take(3).map { it.minute }.toList()
        assertEquals(listOf(59, 0, 1), minutes)
        assertEquals(90_000L, testScheduler.currentTime - from)
    }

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
