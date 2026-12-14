package io.github.andrianleah.lanternfish.core.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OptionsTest {
    @Test
    fun autoFollowsTheDevice() {
        assertTrue(ClockFormat.AUTO.uses24Hour(device24Hour = true))
        assertFalse(ClockFormat.AUTO.uses24Hour(device24Hour = false))
    }

    @Test
    fun explicitFormatsIgnoreTheDevice() {
        for (device in listOf(true, false)) {
            assertTrue(ClockFormat.H24.uses24Hour(device))
            assertFalse(ClockFormat.H12.uses24Hour(device))
        }
    }

    @Test
    fun automaticIsTheDefaultAndListedFirst() {
        assertEquals(ClockFormat.AUTO, LauncherSettings().clock)
        assertEquals(listOf(ClockFormat.AUTO, ClockFormat.H24, ClockFormat.H12), ClockFormat.entries)
    }
}
