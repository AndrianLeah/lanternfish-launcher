package io.github.andrianleah.lanternfish.feature.home

import io.github.andrianleah.lanternfish.designsystem.components.StartTimeline
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The start's clock on its own: what shows, when, as the home is drawn early, late or never. */
class StartClockTest {
    private val start = 5_000_000_000L

    private fun StartClock.at(millis: Int) = onFrame(start + millis * 1_000_000L)

    private fun StartClock.drawnAt(millis: Int) = onHomeDrawn(start + millis * 1_000_000L)

    @Test
    fun theFirstFrameHasTheBeamsComingIn() {
        val clock = StartClock(loaded = false, still = false)
        assertEquals(StartTimeline.FIRST_MOTION, clock.motion, 0f)
        clock.at(0)
        assertEquals(StartTimeline.FIRST_MOTION, clock.motion, 0f)
        assertTrue(clock.showsStart && clock.waiting && clock.entering && !clock.revealed)
    }

    @Test
    fun aHomeDrawnEarlyWaitsForTheFish() {
        val clock = StartClock(loaded = false, still = false)
        clock.at(0)
        clock.drawnAt(300)
        assertFalse(clock.waiting)
        clock.at(849)
        assertEquals(0f, clock.opening, 0f)
        assertFalse(clock.revealed)
        clock.at(850)
        assertTrue(clock.revealed)
        clock.at(850 + 325)
        assertEquals(StartTimeline.OPEN / 2, clock.opening, 1e-4f)
        assertTrue(clock.showsStart)
        clock.at(850 + 650)
        assertFalse(clock.showsStart)
        // The entrance began 0.24 s into the reveal, and runs on after it.
        assertEquals(0.65f - HomeScreenTokens.ENTRANCE_AFTER, clock.entranceSeconds, 1e-4f)
        assertTrue(clock.entering && clock.running)
        clock.at(850 + 240 + 1400 + 1)
        assertFalse(clock.entering || clock.running)
    }

    @Test
    fun theFirstFrameHoldsWhileTheStartingWindowFades() {
        val clock = StartClock(loaded = false, still = false, holdMillis = 200f)
        clock.at(0)
        clock.at(199)
        assertEquals(StartTimeline.FIRST_MOTION, clock.motion, 0f)
        clock.at(200 + 850)
        assertEquals(StartTimeline.FORMED_MOTION, clock.motion, 1e-5f)
        // A home drawn during the hold still waits for the whole formation.
        clock.drawnAt(200 + 900)
        assertTrue(clock.revealed)
        val held = StartClock(loaded = false, still = false, holdMillis = 200f)
        held.at(0)
        held.drawnAt(100)
        held.at(200 + 849)
        assertFalse(held.revealed)
        held.at(200 + 850)
        assertTrue(held.revealed)
    }

    @Test
    fun aHomeDrawnLateIsRevealedWhenItIsDrawn() {
        val clock = StartClock(loaded = false, still = false)
        clock.at(0)
        clock.at(2999)
        val before = clock.motion
        clock.drawnAt(3000)
        assertTrue(clock.revealed)
        assertTrue(clock.motion > before)
        assertEquals(0f, clock.opening, 0f)
        clock.at(3650)
        assertFalse(clock.showsStart)
    }

    @Test
    fun aHomeNeverDrawnKeepsTheFishSwimming() {
        val clock = StartClock(loaded = false, still = false)
        clock.at(0)
        clock.at(60_000)
        assertTrue(clock.showsStart && clock.waiting && !clock.revealed)
        assertEquals(StartTimeline.FORMED_MOTION + 59.15f, clock.motion, 1e-3f)
        assertEquals(0f, clock.opening, 0f)
    }

    @Test
    fun theHomeDrawnTwiceCountsOnce() {
        val clock = StartClock(loaded = false, still = false)
        clock.at(0)
        clock.drawnAt(400)
        clock.drawnAt(1200)
        clock.at(850)
        assertTrue(clock.revealed)
    }

    @Test
    fun withMotionOffTheFishIsSettledAndTheHomeShowsWhenDrawn() {
        val clock = StartClock(loaded = false, still = true)
        assertEquals(StartTimeline.SETTLED_MOTION, clock.motion, 0f)
        assertTrue(clock.showsStart && !clock.waiting && !clock.running && !clock.entering)
        clock.drawnAt(40)
        assertFalse(clock.showsStart)
        assertTrue(clock.revealed)
        assertFalse(clock.entering || clock.running)
    }

    @Test
    fun onTheWayBackThereIsNoStart() {
        val clock = StartClock(loaded = true, still = false)
        assertFalse(clock.showsStart || clock.waiting || clock.entering || clock.running)
        assertTrue(clock.revealed)
    }
}
