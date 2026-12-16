package io.github.andrianleah.lanternfish.designsystem

import android.graphics.Paint
import androidx.core.content.res.ResourcesCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TypographyTest {
    /** The font as its authors publish it draws the small letter as the capital: a new copy of it would bring that back. */
    @Test
    fun theSmallRussianYaIsNotTheCapital() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        for (font in listOf(R.font.rethink_sans_medium, R.font.rethink_sans_semibold, R.font.rethink_sans_bold)) {
            val paint = Paint().apply {
                typeface = ResourcesCompat.getFont(context, font)
                textSize = 100f
            }
            assertNotEquals(paint.measureText("Я"), paint.measureText("я"), 0.5f)
        }
    }

    /** "Trips (1)" is a folder with one photo, not a first item: the font would put the 1 in a circle. */
    @Test
    fun aNumberInBracketsStaysOne() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val paint = Paint().apply {
            typeface = ResourcesCompat.getFont(context, R.font.rethink_sans_medium)
            textSize = 100f
        }
        val joined = paint.measureText("(1)")
        paint.fontFeatureSettings = LauncherTypography.labelLarge.fontFeatureSettings
        assertNotEquals(joined, paint.measureText("(1)"), 0.5f)
    }
}
