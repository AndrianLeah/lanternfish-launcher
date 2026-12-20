package io.github.andrianleah.lanternfish.feature.home

import io.github.andrianleah.lanternfish.designsystem.components.StartTimeline
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The start's clock on its own: the still while the app is busy, then the motion, the reveal and the entrance. */
class StartClockTest {
    private val start = 5_000_000_000L

    private fun StartClock.at(millis: Float) = onFrame(start + (millis * 1_000_000L).toLong())

    /** The home's first frame at 0, then calm frames 16 ms apart: the motion begins on the fifth, at 64 ms. */
    private fun StartClock.quietFromTheFirstFrame(): Float {
        for (i in 0..StartClock.CALM_FRAMES) at(i * FRAME)
        return StartClock.CALM_FRAMES * FRAME
    }

    @Test
    fun untilTheHomeIsReadyTheNameStandsStill() {
        val clock = StartClock(loaded = false, still = false)
        assertFalse(clock.begun)
        assertEquals(1f, clock.name, 0f)
        assertEquals(0f, clock.opening, 0f)
        assertTrue(clock.showsStart && clock.running && clock.entering && !clock.revealed)
    }

    @Test
    fun theMotionBeginsOnceFramesAreCalm() {
        val clock = StartClock(loaded = false, still = false)
        clock.at(0f)
        repeat(StartClock.CALM_FRAMES - 1) { clock.at((it + 1) * FRAME) }
        assertFalse(clock.begun)
        clock.at(StartClock.CALM_FRAMES * FRAME)
        assertTrue(clock.begun)
        assertEquals(StartTimeline.FIRST_MOTION, clock.motion, 0f)
        assertEquals(1f, clock.name, 0f)
    }

    @Test
    fun aSlowFrameStartsTheCountAgain() {
        val clock = StartClock(loaded = false, still = false)
        clock.at(0f)
        clock.at(16f)
        clock.at(32f)
        clock.at(32f + 120f) // the first frame of the full-resolution layer, say
        for (i in 1 until StartClock.CALM_FRAMES) clock.at(152f + i * FRAME)
        assertFalse(clock.begun)
        clock.at(152f + StartClock.CALM_FRAMES * FRAME)
        assertTrue(clock.begun)
    }

    @Test
    fun anAppThatStaysBusyStartsAfterASecond() {
        val clock = StartClock(loaded = false, still = false)
        var t = 0f
        while (t < StartClock.CALM_LIMIT_MILLIS - 40f) {
            clock.at(t)
            t += 40f
        }
        assertFalse(clock.begun)
        clock.at(StartClock.CALM_LIMIT_MILLIS)
        assertTrue(clock.begun)
    }

    @Test
    fun theNameFadesTheFishFormsAndTheHomeOpens() {
        val clock = StartClock(loaded = false, still = false)
        val begun = clock.quietFromTheFirstFrame()
        var t = begun
        fun advanceTo(ms: Float) {
            while (t < begun + ms) {
                t += FRAME
                clock.at(t)
            }
        }
        advanceTo(StartTimeline.NAME_FADE_MILLIS)
        assertEquals(0f, clock.name, 0f)
        assertFalse(clock.revealed)
        assertEquals(0f, clock.opening, 0f)
        advanceTo(StartTimeline.FORMATION_MILLIS)
        assertTrue(clock.revealed)
        assertTrue(clock.showsStart)
        advanceTo(StartTimeline.FORMATION_MILLIS + StartTimeline.REVEAL_MILLIS)
        assertFalse(clock.showsStart)
        // The entrance began 0.24 s into the reveal, and runs on after it.
        assertTrue(clock.entering && clock.running)
        advanceTo(StartTimeline.FORMATION_MILLIS + 240f + 1400f + FRAME)
        assertFalse(clock.entering || clock.running)
    }

    @Test
    fun aLateFrameSlowsTheMotionDownAndNeverJumps() {
        val clock = StartClock(loaded = false, still = false)
        val begun = clock.quietFromTheFirstFrame()
        clock.at(begun + 16f)
        val before = clock.motion
        clock.at(begun + 16f + 200f)
        // 200 ms late, the picture moves on by 50 ms of motion only.
        assertEquals(StartTimeline.motion(16f + StartClock.STEP_LIMIT_MILLIS), clock.motion, 1e-5f)
        assertTrue(clock.motion > before)
    }

    @Test
    fun withMotionOffTheNameLeavesOnceTheAppIsQuiet() {
        val clock = StartClock(loaded = false, still = true)
        assertTrue(clock.showsStart && clock.running && !clock.entering && !clock.begun)
        clock.quietFromTheFirstFrame()
        assertFalse(clock.showsStart || clock.begun || clock.entering || clock.running)
        assertTrue(clock.revealed)
    }

    @Test
    fun onTheWayBackThereIsNoStart() {
        val clock = StartClock(loaded = true, still = false)
        assertFalse(clock.showsStart || clock.entering || clock.running)
        assertTrue(clock.revealed)
    }

    /** Frames 16 ms apart from [from] to [to]: a step longer than STEP_LIMIT_MILLIS would move the clock less. */
    private fun StartClock.framesFrom(from: Float, to: Float) {
        var t = from
        while (t < to) {
            t = minOf(t + FRAME, to)
            at(t)
        }
    }

    @Test
    fun aQuietStartWaitsForCalmFramesThenFadesTheStillWithNoMotionOrEntrance() {
        val clock = StartClock(loaded = false, still = false, playsMotion = false)
        assertTrue(clock.showsStart && !clock.revealed)
        val calm = clock.quietFromTheFirstFrame()
        assertFalse(clock.begun)
        assertTrue(clock.revealed)
        assertFalse(clock.entering)
        assertEquals(1f, clock.cover, 0f)
        clock.framesFrom(calm, calm + StartTimeline.NAME_FADE_MILLIS / 2)
        assertEquals(0.5f, clock.cover, 0.01f)
        assertEquals(0.5f, clock.name, 0.01f)
        assertTrue(clock.showsStart && clock.running && !clock.begun)
        clock.framesFrom(calm + StartTimeline.NAME_FADE_MILLIS / 2, calm + StartTimeline.NAME_FADE_MILLIS)
        assertEquals(0f, clock.cover, 0f)
        assertFalse(clock.showsStart || clock.running || clock.entering || clock.begun)
    }

    @Test
    fun aSkipDuringTheMotionEndsTheStartAndTheEntranceAtOnce() {
        val clock = StartClock(loaded = false, still = false)
        val calm = clock.quietFromTheFirstFrame()
        clock.framesFrom(calm, calm + 300f)
        assertTrue(clock.begun && clock.showsStart)
        clock.skip()
        assertFalse(clock.showsStart || clock.entering || clock.running)
        assertTrue(clock.revealed)
    }

    /** Pressed during the still, a key makes the start leave by the fade as soon as the home is ready: no calm frames. */
    @Test
    fun aSkipDuringTheStillMakesAMotionStartLeaveByTheFade() {
        val clock = StartClock(loaded = false, still = false)
        clock.skip()
        assertTrue(clock.showsStart && !clock.revealed)
        clock.at(0f)
        assertTrue(clock.revealed)
        clock.framesFrom(0f, StartTimeline.NAME_FADE_MILLIS)
        assertFalse(clock.showsStart || clock.running || clock.entering)
        assertFalse(clock.begun)
    }

    @Test
    fun aSkipDuringTheQuietFadeEndsItAtOnce() {
        val clock = StartClock(loaded = false, still = false, playsMotion = false)
        val calm = clock.quietFromTheFirstFrame()
        clock.framesFrom(calm, calm + 100f)
        clock.skip()
        assertFalse(clock.showsStart || clock.running)
    }

    @Test
    fun aSkipWithAnimationsOffChangesNothing() {
        val clock = StartClock(loaded = false, still = true)
        clock.skip()
        clock.at(0f)
        // As without the key: the name waits for calm frames.
        assertTrue(clock.showsStart && !clock.revealed)
        clock.framesFrom(0f, StartClock.CALM_FRAMES * FRAME)
        assertFalse(clock.showsStart)
        assertTrue(clock.revealed)
    }

    private companion object {
        const val FRAME = 16f
    }
}
