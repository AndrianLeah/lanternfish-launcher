package io.github.andrianleah.lanternfish.core.screensaver

import java.time.LocalTime
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NightWindowTest {
    @Test
    fun nightWrapsMidnight() {
        val w = NightWindow(LocalTime.of(23, 0), LocalTime.of(2, 0))
        assertTrue(w.contains(LocalTime.of(1, 0)))
        assertTrue(w.contains(LocalTime.of(23, 0)))
        assertFalse(w.contains(LocalTime.of(3, 0)))
    }

    @Test
    fun nightDefaultExcludesSeven() {
        val w = NightWindow()
        assertTrue(w.contains(LocalTime.MIDNIGHT))
        assertTrue(w.contains(LocalTime.of(6, 59)))
        assertFalse(w.contains(LocalTime.of(7, 0)))
    }
}
