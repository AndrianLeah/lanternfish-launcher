package io.github.andrianleah.lanternfish.feature.screensaver

import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.core.text.ClockText
import io.github.andrianleah.lanternfish.designsystem.HeroType
import io.github.andrianleah.lanternfish.designsystem.components.ShapeTable
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Whatever the time, it stays inside the clock's shape, whichever that is and however it is turned. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ClockRoomTest {
    private fun widest(style: TextStyle, size: Float): Float {
        val measurer = TextMeasurer(createFontFamilyResolver(ApplicationProvider.getApplicationContext()), Density(1f), LayoutDirection.Ltr)
        return (0 until 24 * 60).maxOf { minute ->
            val time = ClockText.time(LocalTime.of(minute / 60, minute % 60), h24 = true)
            measurer.measure(time, style.copy(fontSize = size.sp), softWrap = false).size.width.toFloat()
        }
    }

    /** How far the shape [kind] goes on its narrower side, over the rows from [top] to [bottom] of its centre. */
    private fun room(kind: Int, radius: Float, turned: Double, top: Float, bottom: Float): Float {
        var least = Float.MAX_VALUE
        for (i in 0 until ShapeTable.ANGLES) {
            val r = ShapeTable.radii[kind * ShapeTable.ANGLES + i] * radius
            val angle = i * 2 * PI / ShapeTable.ANGLES + turned
            if (r * sin(angle) in top..bottom) least = minOf(least, abs(r * cos(angle)).toFloat())
        }
        return least
    }

    @Test
    fun theOpeningClockFitsItsShape() {
        val digits = OpeningSaverTokens.BadgeDigits.value
        val half = widest(HeroType.Digits, digits) / 2
        val tall = digits * HeroType.DIGIT_HEIGHT / 2
        for (kind in OpeningShapes) {
            for (step in 0 until 360 step 3) {
                val room = room(kind, OpeningSaverTokens.Badge.value, Math.toRadians(step.toDouble()), -tall, tall)
                assertTrue("shape $kind at $step: $half in $room", room - half >= 4f)
            }
        }
    }

    @Test
    fun theNightClockFitsItsShape() {
        val digits = HeroType.NightDigits.fontSize.value
        val half = widest(HeroType.NightDigits, digits) / 2
        val top = NightClockTokens.DigitsTop.value - 540f
        for (kind in NightShapes) {
            val room = room(kind, NightClockTokens.Ring.value, -PI / 2, top, top + digits * HeroType.DIGIT_HEIGHT)
            assertTrue("shape $kind: $half in $room", room - half >= 20f)
        }
    }
}
