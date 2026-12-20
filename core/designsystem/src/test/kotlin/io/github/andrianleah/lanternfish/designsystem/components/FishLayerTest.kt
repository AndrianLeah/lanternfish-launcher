package io.github.andrianleah.lanternfish.designsystem.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.compose.ui.unit.IntSize
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

/** Confluenza drawn at no more than 1920 × 1080 and scaled up: the beams cost a quarter of their 4K price. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FishLayerTest {
    private fun size(width: Int, height: Int) = FishLayer.size(width, height, 1920, 1080)

    @Test fun a4kScreenDrawsTheFishAt1080p() = assertEquals(IntSize(1920, 1080), size(3840, 2160))

    @Test fun a1440pScreenDrawsTheFishAt1080p() = assertEquals(IntSize(1920, 1080), size(2560, 1440))

    @Test fun a1080pScreenDrawsTheFishAtItsOwnSize() = assertEquals(IntSize(1920, 1080), size(1920, 1080))

    @Test fun aSmallerScreenIsNeverEnlarged() = assertEquals(IntSize(1280, 720), size(1280, 720))

    @Test fun aWideScreenKeepsItsShape() = assertEquals(IntSize(1920, 800), size(3840, 1600))

    /** A canvas that cannot draw a layer, as a bitmap's, gets the picture itself at its full size. */
    @Test
    fun aSoftwareCanvasGetsThePictureDrawnDirectlyAtFullSize() {
        val motion = 1.2f
        val opening = 0.3f
        val direct = Bitmap.createBitmap(960, 540, Bitmap.Config.ARGB_8888)
        ConfluenzaRenderer(Color.BLACK).draw(Canvas(direct), 960f, 540f, motion, opening)
        val layered = Bitmap.createBitmap(960, 540, Bitmap.Config.ARGB_8888)
        FishLayer().draw(Canvas(layered), 960f, 540f, ConfluenzaRenderer(Color.BLACK), motion, opening)
        assertTrue(direct.sameAs(layered))
    }
}
