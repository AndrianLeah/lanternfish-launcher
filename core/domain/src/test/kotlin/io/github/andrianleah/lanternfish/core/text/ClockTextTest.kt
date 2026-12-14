package io.github.andrianleah.lanternfish.core.text

import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class ClockTextTest {
    @Test
    fun h24PadsTheHour() {
        assertEquals("09:05", ClockText.time(LocalTime.of(9, 5), h24 = true))
        assertEquals("21:47", ClockText.time(LocalTime.of(21, 47), h24 = true))
        assertEquals("00:05", ClockText.time(LocalTime.of(0, 5), h24 = true))
    }

    @Test
    fun h12HasNoLeadingZero() {
        assertEquals("9:05", ClockText.time(LocalTime.of(9, 5), h24 = false))
        assertEquals("9:47", ClockText.time(LocalTime.of(21, 47), h24 = false))
        assertEquals("12:00", ClockText.time(LocalTime.of(12, 0), h24 = false))
        assertEquals("12:00", ClockText.time(LocalTime.of(0, 0), h24 = false))
    }
}
