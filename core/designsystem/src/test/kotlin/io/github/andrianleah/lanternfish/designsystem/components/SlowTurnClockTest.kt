package io.github.andrianleah.lanternfish.designsystem.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

/** The slow turn moves on every second frame, at the speed it always had. */
class SlowTurnClockTest {
    private val frame = 1_000_000_000L / 60
    private val speed = 0.07f

    private fun clock() = SlowTurnClock(speed, frames = 2)

    @Test
    fun theAngleChangesOnEverySecondFrame() {
        val clock = clock()
        val changed = (0..6).map { clock.onFrame(it * frame) }
        assertEquals(listOf(false, false, true, false, true, false, true), changed)
    }

    @Test
    fun aSecondOfFramesTurnsItBySpeedTimesASecond() {
        val clock = clock()
        for (i in 0..60) clock.onFrame(i * frame)
        assertEquals(speed * 1f, clock.angle, speed * 2f / 60f)
    }

    /** A stall must not make it jump: a change moves it by two frames' worth of time at most, 0.1 s. */
    @Test
    fun aStallMovesItByATenthOfASecondAtMost() {
        val clock = clock()
        clock.onFrame(0)
        clock.onFrame(frame)
        clock.onFrame(2 * frame)
        val before = clock.angle
        clock.onFrame(2 * frame + 300_000_000L)
        clock.onFrame(3 * frame + 300_000_000L)
        assertTrue(clock.angle - before <= speed * 0.1f + 1e-6f)
    }

    @Test
    fun theAngleWrapsAtAFullTurn() {
        val fast = SlowTurnClock(10f, frames = 2)
        for (i in 0..60) fast.onFrame(i * frame)
        assertEquals((10.0 % (2 * PI)).toFloat(), fast.angle, 10f * 2f / 60f)
        assertTrue(fast.angle < 2 * PI)
    }
}
