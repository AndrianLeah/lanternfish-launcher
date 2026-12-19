package io.github.andrianleah.lanternfish.designsystem.components

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import java.lang.management.ManagementFactory

/** The start's picture: what it covers, what it leaves open, and that a frame of it costs no allocation. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ConfluenzaTest {
    private fun drawn(width: Int, height: Int, motion: Float, opening: Float): Pair<ConfluenzaRenderer, Bitmap> {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val renderer = ConfluenzaRenderer(android.graphics.Color.BLACK)
        renderer.draw(Canvas(bitmap), width.toFloat(), height.toFloat(), motion, opening)
        return renderer to bitmap
    }

    /** One frame at 60 Hz of the reveal, on the picture's opening scale. */
    private val lastFrame = StartTimeline.OPEN - StartTimeline.OPEN * (1000f / 60f) / StartTimeline.REVEAL_MILLIS

    @Test
    fun theHoleCoversTheCornersOnTheLastFrame() {
        for ((width, height) in listOf(1920 to 1080, 3840 to 2160, 1280 to 800)) {
            // Wherever the fish has swum to, the hole reaches every corner.
            for (motion in listOf(1.6f, 2.2f, 3.1f, 4.4f, 5.7f, 9.9f)) {
                val renderer = ConfluenzaRenderer(android.graphics.Color.BLACK)
                val canvas = Canvas(Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888))
                renderer.draw(canvas, width.toFloat(), height.toFloat(), motion, lastFrame)
                for ((x, y) in listOf(0f to 0f, width - 1f to 0f, 0f to height - 1f, width - 1f to height - 1f)) {
                    assertTrue("$width × $height at $motion s: ($x, $y)", renderer.covers(x, y))
                }
            }
        }
    }

    @Test
    fun nothingIsOpenBeforeTheReveal() {
        val (renderer, bitmap) = drawn(480, 270, 2.2f, 0f)
        assertFalse(renderer.covers(240f, 135f))
        // Away from the fish and its tails, which run off at the left, it is the start's black.
        for ((x, y) in listOf(479 to 0, 479 to 269)) {
            assertTrue("($x, $y)", bitmap.getPixel(x, y) == android.graphics.Color.BLACK)
        }
    }

    @Test
    fun theHomeShowsThroughTheOpeningHole() {
        for (opening in listOf(0.2f, 0.3f, 0.6f)) {
            val (renderer, bitmap) = drawn(480, 270, 2.2f, opening)
            var inside = 0
            for (y in 4 until 266 step 6) for (x in 4 until 476 step 6) {
                // Away from the hole's edge, where the outline is smoothed: nothing is drawn over the home.
                val deep = listOf(0 to 0, 3 to 0, -3 to 0, 0 to 3, 0 to -3).all { (dx, dy) -> renderer.covers(x + dx + 0.5f, y + dy + 0.5f) }
                if (!deep) continue
                inside++
                assertTrue("$opening: ($x, $y) is ${Integer.toHexString(bitmap.getPixel(x, y))}", bitmap.getPixel(x, y) == 0)
            }
            assertTrue("$opening: $inside points in the hole", inside > 10)
        }
    }

    @Test
    fun aFullyOpenHomeDrawsNothing() {
        val (_, bitmap) = drawn(480, 270, 3f, StartTimeline.OPEN)
        assertTrue(bitmap.getPixel(240, 135) == 0)
    }

    @Test
    fun earlyInTheFormationTheBeamsComeIn() {
        val (_, bitmap) = drawn(1920, 1080, EARLY_MOTION, 0f)
        // The coral beam enters at the top left, the amber at the bottom left; the right is still dark.
        assertTrue(red(bitmap.getPixel(40, 130)) > 120)
        assertTrue(red(bitmap.getPixel(40, 940)) > 200)
        assertTrue(bitmap.getPixel(1800, 540) == android.graphics.Color.BLACK)
    }

    @Test
    fun theSettledFishHasItsEyeAndItsLight() {
        val (_, bitmap) = drawn(1920, 1080, SETTLED_MOTION, 0f)
        // swim.svg: the eye at (1339, 381), dark; the head around it, bright amber.
        val eye = bitmap.getPixel(1339, 381)
        assertTrue(red(eye) < 40 && green(eye) < 40)
        val head = bitmap.getPixel(1339, 300)
        assertTrue(red(head) > 230 && green(head) > 150)
    }

    @Test
    fun drawingAFrameAllocatesNothing() {
        val bitmap = Bitmap.createBitmap(480, 270, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val renderer = ConfluenzaRenderer(android.graphics.Color.BLACK)
        // Every gradient of the formation is used once first: Android makes each one's native object on first use.
        var motion = 0f
        while (motion < 4f) {
            renderer.draw(canvas, 480f, 270f, motion, 0f)
            renderer.draw(canvas, 480f, 270f, motion, 0.3f)
            motion += 0.005f
        }
        val threads = ManagementFactory.getThreadMXBean() as com.sun.management.ThreadMXBean
        val thread = Thread.currentThread().id
        val before = threads.getThreadAllocatedBytes(thread)
        for (frame in 0 until 120) {
            val m = 0.23f + frame * 0.03f
            renderer.draw(canvas, 480f, 270f, m, if (frame < 60) 0f else (frame - 60) / 60f * 0.8f)
        }
        val allocated = threads.getThreadAllocatedBytes(thread) - before
        assertTrue("$allocated bytes in 120 frames", allocated < 1024)
    }

    private fun red(pixel: Int) = android.graphics.Color.red(pixel)

    private fun green(pixel: Int) = android.graphics.Color.green(pixel)

    private companion object {
        /** A quarter of a second into the beams' crossing, both on screen. */
        const val EARLY_MOTION = 0.23f

        /** The fish settled in its swim, as swim.svg draws it. */
        const val SETTLED_MOTION = 2.2f
    }
}
