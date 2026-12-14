package io.github.andrianleah.lanternfish.core.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LongPressOkGateTest {
    private val gate = LongPressOkGate()
    private var opened = 0

    private fun key(down: Boolean, repeat: Int, canOpen: Boolean = true) =
        gate.handle(down, repeat, canOpen) { opened++ }

    @Test
    fun firstPressPassesThrough() {
        assertFalse(key(down = true, repeat = 0))
        assertEquals(0, opened)
    }

    @Test
    fun repeatOpensOnceAndSwallowsTheRestOfThePress() {
        assertFalse(key(true, 0))
        assertTrue(key(true, 1))
        assertTrue(key(true, 2))
        assertTrue(key(false, 0))
        assertEquals(1, opened)
    }

    @Test
    fun aFreshPressWorksAgain() {
        key(true, 0); key(true, 1); key(false, 0)
        assertFalse(key(true, 0))
        assertFalse(key(false, 0))
        assertTrue(key(true, 1))
        assertEquals(2, opened)
    }

    @Test
    fun repeatDoesNothingWhenItCannotOpen() {
        assertFalse(key(true, 0))
        assertFalse(key(true, 1, canOpen = false))
        assertFalse(key(false, 0, canOpen = false))
        assertEquals(0, opened)
    }
}
