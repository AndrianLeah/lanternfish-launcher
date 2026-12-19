package io.github.andrianleah.lanternfish.designsystem.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The start's motion: the name fading, the formation and the reveal, on one clock. */
class StartTimelineTest {
    @Test
    fun theMotionBeginsWithTheBeamsComingIn() = assertEquals(StartTimeline.FIRST_MOTION, StartTimeline.motion(0f), 0f)

    @Test
    fun theFormationEndsWhenTheFishHasFormed() = assertEquals(StartTimeline.FORMED_MOTION, StartTimeline.motion(950f), 1e-5f)

    @Test
    fun motionIsContinuousAcrossTheFormation() {
        val before = StartTimeline.motion(949.9f)
        val after = StartTimeline.motion(950.1f)
        assertEquals(before, after, 1e-3f)
        // From there on it runs at the speed of real time, and arrives at it at that speed.
        val slopeBefore = (StartTimeline.motion(950f) - StartTimeline.motion(949f)) * 1000f
        val slopeAfter = (StartTimeline.motion(951f) - StartTimeline.motion(950f)) * 1000f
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
    fun theNameFadesAsTheBeamsComeIn() {
        assertEquals(1f, StartTimeline.name(0f), 0f)
        assertEquals(0.5f, StartTimeline.name(125f), 1e-5f)
        assertEquals(0f, StartTimeline.name(250f), 0f)
        assertEquals(0f, StartTimeline.name(5000f), 0f)
    }

    @Test
    fun theHomeOpensOnceTheFishHasFormed() {
        assertEquals(0f, StartTimeline.opening(949f), 0f)
        assertFalse(StartTimeline.isRevealing(949f))
        assertTrue(StartTimeline.isRevealing(950f))
        assertEquals(StartTimeline.OPEN / 2f, StartTimeline.opening(950f + 325f), 1e-5f)
        assertEquals(StartTimeline.OPEN, StartTimeline.opening(950f + 650f), 0f)
        assertEquals(StartTimeline.OPEN, StartTimeline.opening(5000f), 0f)
    }

    @Test
    fun theMotionTakes1600ms() {
        assertFalse(StartTimeline.isOpen(1599f))
        assertTrue(StartTimeline.isOpen(1600f))
    }
}
