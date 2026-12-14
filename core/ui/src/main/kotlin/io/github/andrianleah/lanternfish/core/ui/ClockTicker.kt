package io.github.andrianleah.lanternfish.core.ui

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.time.Duration
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/** Emits the current time now, then on every minute boundary, in the system's current zone. */
fun minuteTicker(): Flow<ZonedDateTime> = flow {
    while (true) {
        val now = ZonedDateTime.now()
        emit(now)
        val next = now.truncatedTo(ChronoUnit.MINUTES).plusMinutes(1)
        delay(Duration.between(now, next).toMillis().coerceAtLeast(1))
    }
}

/**
 * Emits [now] at once, then just after every midnight, in the zone [now] gives, so that day-relative text such
 * as "today" and "yesterday" rolls over. A wake-up a little early only emits the same day again.
 */
fun dayTicker(now: () -> ZonedDateTime = ZonedDateTime::now): Flow<ZonedDateTime> = flow {
    while (true) {
        val t = now()
        emit(t)
        val midnight = t.toLocalDate().plusDays(1).atStartOfDay(t.zone)
        delay(Duration.between(t, midnight).toMillis().coerceAtLeast(1))
    }
}
