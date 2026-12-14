package io.github.andrianleah.lanternfish.core.screensaver

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BurnInGuardTest {
    @Test
    fun cornersCycle() {
        assertEquals(BurnInGuard.Corner.BOTTOM_START, BurnInGuard.cornerFor(0))
        assertEquals(BurnInGuard.Corner.BOTTOM_END, BurnInGuard.cornerFor(1))
        assertEquals(BurnInGuard.Corner.TOP_END, BurnInGuard.cornerFor(2))
        assertEquals(BurnInGuard.Corner.TOP_START, BurnInGuard.cornerFor(3))
        assertEquals(BurnInGuard.Corner.BOTTOM_START, BurnInGuard.cornerFor(4))
    }

    @Test
    fun clockOffsetsStayWithin32AndChangeEveryMinute() {
        assertEquals(32 to 0, BurnInGuard.clockOffset(0))
        assertEquals(0 to 32, BurnInGuard.clockOffset(2))
        for (m in -20L..40L) {
            val (x, y) = BurnInGuard.clockOffset(m)
            assertTrue(abs(x) <= 32 && abs(y) <= 32)
            assertNotEquals(BurnInGuard.clockOffset(m), BurnInGuard.clockOffset(m + 1))
        }
        assertEquals(BurnInGuard.clockOffset(0), BurnInGuard.clockOffset(8))
    }
}
