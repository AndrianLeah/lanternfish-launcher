package io.github.andrianleah.lanternfish.designsystem.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

/** The start's still: the launcher's name, bottom right, where the starting window has it, and gone once faded. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StartNameTest {
    private fun drawn(width: Int, height: Int, shown: Float): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.BLACK)
        StartName(ApplicationProvider.getApplicationContext()).draw(canvas, width.toFloat(), height.toFloat(), shown)
        return bitmap
    }

    /** How many pixels in the name's box are lit, out of every one in it. */
    private fun Bitmap.litInName(scale: Int): Int {
        var lit = 0
        for (x in StartScreenTokens.NAME_LEFT.toInt() * scale until StartScreenTokens.NAME_RIGHT.toInt() * scale) {
            for (y in StartScreenTokens.NAME_TOP.toInt() * scale until StartScreenTokens.NAME_BOTTOM.toInt() * scale) {
                if (Color.red(getPixel(x, y)) > 128) lit++
            }
        }
        return lit
    }

    @Test
    fun theNameIsBottomRightAndNowhereElse() {
        for (scale in listOf(1, 2)) {
            val bitmap = drawn(1920 * scale, 1080 * scale, 1f)
            assertTrue("at ×$scale", bitmap.litInName(scale) > 2000 * scale * scale)
            assertEquals(Color.BLACK, bitmap.getPixel(960 * scale, 540 * scale))
            assertEquals(Color.BLACK, bitmap.getPixel(100 * scale, 1000 * scale))
        }
    }

    @Test
    fun aFadedNameIsGone() = assertEquals(0, drawn(1920, 1080, 0f).litInName(1))
}
