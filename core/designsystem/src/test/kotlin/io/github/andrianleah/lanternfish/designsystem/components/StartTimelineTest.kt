package io.github.andrianleah.lanternfish.designsystem.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The start's timing: the formation, the wait while the home loads and the reveal, on one clock. */
class StartTimelineTest {
    @Test
    fun theFirstFrameIsAlreadyMoving() = assertEquals(StartTimeline.FIRST_MOTION, StartTimeline.motion(0f), 0f)

    @Test
    fun theFormationEndsWhenTheFishHasFormed() = assertEquals(StartTimeline.FORMED_MOTION, StartTimeline.motion(850f), 1e-5f)

    @Test
    fun motionIsContinuousAcrossTheFormation() {
        val before = StartTimeline.motion(849.9f)
        val after = StartTimeline.motion(850.1f)
        assertEquals(before, after, 1e-3f)
        // From there on it runs at the speed of real time, and arrives at it at that speed.
        val slopeBefore = (StartTimeline.motion(850f) - StartTimeline.motion(849f)) * 1000f
        val slopeAfter = (StartTimeline.motion(851f) - StartTimeline.motion(850f)) * 1000f
        assertEquals(1f, slopeBefore, 0.01f)
        assertEquals(1f, slopeAfter, 0.001f)
    }

    @Test
    fun motionNeverGoesBack() {
        var last = StartTimeline.motion(0f)
        for (ms in 1..5000) {
            val now = StartTimeline.motion(ms.toFloat())
            assertTrue("at $ms ms", now > last)
            last = now
        }
    }

    @Test
    fun readyEarlyWaitsForTheFormation() = assertEquals(850f, StartTimeline.revealStart(100f)!!, 0f)

    @Test
    fun readyAtTheFormationsEndRevealsThen() = assertEquals(850f, StartTimeline.revealStart(850f)!!, 0f)

    @Test
    fun readyLateRevealsAtOnce() = assertEquals(3000f, StartTimeline.revealStart(3000f)!!, 0f)

    @Test
    fun neverReadyNeverOpens() {
        assertNull(StartTimeline.revealStart(null))
        assertEquals(0f, StartTimeline.opening(60_000f, null), 0f)
        assertFalse(StartTimeline.isOpen(60_000f, null))
    }

    @Test
    fun theOpeningRunsOverItsTime() {
        val start = 1200f
        assertEquals(0f, StartTimeline.opening(1000f, start), 0f)
        assertEquals(0f, StartTimeline.opening(start, start), 0f)
        assertEquals(StartTimeline.OPEN / 2f, StartTimeline.opening(start + 325f, start), 1e-5f)
        assertEquals(StartTimeline.OPEN, StartTimeline.opening(start + 650f, start), 0f)
        assertEquals(StartTimeline.OPEN, StartTimeline.opening(start + 5000f, start), 0f)
        assertFalse(StartTimeline.isOpen(start + 649f, start))
        assertTrue(StartTimeline.isOpen(start + 650f, start))
    }

    @Test
    fun theHomeBeingReadyNeverRestartsOrMovesTheFish() {
        // Motion depends on the clock alone: an early, late or missing home changes only when the reveal starts.
        for (ms in listOf(0f, 400f, 850f, 1600f)) assertEquals(StartTimeline.motion(ms), StartTimeline.motion(ms), 0f)
        assertEquals(StartTimeline.revealStart(0f), StartTimeline.revealStart(849f))
    }

    @Test
    fun theFastestStartTakes1500ms() {
        val start = StartTimeline.revealStart(0f)!!
        assertTrue(StartTimeline.isOpen(1500f, start))
        assertFalse(StartTimeline.isOpen(1499f, start))
    }
}
