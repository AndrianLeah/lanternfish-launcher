package io.github.andrianleah.lanternfish.core.ui

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.time.Duration
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/** Emits [now] at once, then as every second begins. */
fun secondTicker(now: () -> ZonedDateTime = ZonedDateTime::now): Flow<ZonedDateTime> =
    ticker(now) { it.truncatedTo(ChronoUnit.SECONDS).plusSeconds(1) }

/** Emits [now] at once, then as every minute begins. */
fun minuteTicker(now: () -> ZonedDateTime = ZonedDateTime::now): Flow<ZonedDateTime> =
    ticker(now) { it.truncatedTo(ChronoUnit.MINUTES).plusMinutes(1) }

/**
 * Emits [now] at once, then as every day begins, in the zone [now] gives, so that day-relative text such as "today" and
 * "yesterday" rolls over.
 */
fun dayTicker(now: () -> ZonedDateTime = ZonedDateTime::now): Flow<ZonedDateTime> =
    ticker(now) { it.toLocalDate().plusDays(1).atStartOfDay(it.zone) }

/** Emits [now], then again at the [next] moment after each. A wake-up a little early only emits the same one again. */
private fun ticker(now: () -> ZonedDateTime, next: (ZonedDateTime) -> ZonedDateTime): Flow<ZonedDateTime> = flow {
    while (true) {
        val t = now()
        emit(t)
        // Rounded up to the millisecond: down, it would wake just before the moment, and once more for it.
        delay(Duration.between(t, next(t)).plusNanos(NANOS_A_MILLI - 1).toMillis().coerceAtLeast(1))
    }
}

private const val NANOS_A_MILLI = 1_000_000L
