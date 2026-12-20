package io.github.andrianleah.lanternfish.designsystem.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI

/**
 * Slow time moves on every second frame, at the speed of a clock, and what is read from it moves on the same frames:
 * a turn, and a stretch begun at any frame.
 */
class SlowTimeTest {
    private val frame = 1_000_000_000L / 60
    private val speed = 0.07f

    private fun time() = SlowTime(frames = 2)

    @Test
    fun itMovesOnEverySecondFrame() {
        val time = time()
        val moved = (0..6).map { time.onFrame(it * frame) }
        assertEquals(listOf(false, false, true, false, true, false, true), moved)
    }

    @Test
    fun aSecondOfFramesMovesItByASecond() {
        val time = time()
        for (i in 0..60) time.onFrame(i * frame)
        assertEquals(1.0, time.now, 2.0 / 60)
    }

    /** A stall must not make it jump: a move covers two frames' worth of time at most, 0.1 s. */
    @Test
    fun aStallMovesItByATenthOfASecondAtMost() {
        val time = time()
        time.onFrame(0)
        time.onFrame(frame)
        time.onFrame(2 * frame)
        val before = time.now
        time.onFrame(2 * frame + 300_000_000L)
        time.onFrame(3 * frame + 300_000_000L)
        assertTrue(time.now - before <= 0.1 + 1e-6)
    }

    /** Once it runs again, the time it stood still does not count. */
    @Test
    fun afterAStopItGoesOnFromWhereItStopped() {
        val time = time()
        for (i in 0..60) time.onFrame(i * frame)
        val stopped = time.now
        time.resume()
        val later = 600 * frame
        assertEquals(listOf(false, false, true), (0..2).map { time.onFrame(later + it * frame) })
        assertEquals(stopped + 2.0 / 60, time.now, 1e-6)
    }

    @Test
    fun aSecondOfFramesTurnsItBySpeedTimesASecond() {
        val time = time()
        for (i in 0..60) time.onFrame(i * frame)
        assertEquals(speed * 1f, time.turn(speed), speed * 2f / 60f)
    }

    @Test
    fun aTurnWrapsAtAFullTurn() {
        val time = time()
        for (i in 0..60) time.onFrame(i * frame)
        assertEquals((10.0 % (2 * PI)).toFloat(), time.turn(10f), 10f * 2f / 60f)
        assertTrue(time.turn(10f) < 2 * PI)
    }

    @Test
    fun aStretchGoesFromNothingToAllOverItsLength() {
        val time = time()
        time.onFrame(0)
        val start = time.now
        assertEquals(0f, time.since(start, 2f), 0f)
        for (i in 1..60) time.onFrame(i * frame)
        assertEquals(0.5f, time.since(start, 2f), 1f / 60f)
        for (i in 61..240) time.onFrame(i * frame)
        assertEquals(1f, time.since(start, 2f), 0f)
    }

    /** A stretch begun on a frame the time skipped still moves on the turn's frames, so the two cost one drawing. */
    @Test
    fun aStretchBegunBetweenMovesMovesWithTheTurn() {
        val time = time()
        for (i in 0..3) time.onFrame(i * frame)
        val start = time.now
        var turn = time.turn(speed)
        var stretch = time.since(start, 10f)
        val turned = mutableListOf<Boolean>()
        val stretched = mutableListOf<Boolean>()
        for (i in 4..11) {
            time.onFrame(i * frame)
            turned += time.turn(speed) != turn
            stretched += time.since(start, 10f) != stretch
            turn = time.turn(speed)
            stretch = time.since(start, 10f)
        }
        assertEquals(listOf(true, false, true, false, true, false, true, false), turned)
        assertEquals(turned, stretched)
    }
}
