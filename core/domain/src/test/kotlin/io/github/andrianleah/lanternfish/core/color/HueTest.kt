package io.github.andrianleah.lanternfish.core.color

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HueTest {
    private fun lightness(c: Argb) = 0.2126f * c.red + 0.7152f * c.green + 0.0722f * c.blue

    @Test
    fun theEndsAreBlackAndWhite() {
        val hue = Hue.of(Argb.parse("#1ED760"))
        assertEquals(Argb.parse("#000000"), hue.tone(0f, 0f))
        assertEquals(Argb.parse("#FFFFFF"), hue.tone(1f, 0f))
        assertEquals(Argb.parse("#636363"), Hue.Grey.tone(0.5f))
    }

    @Test
    fun aToneKeepsTheHue() {
        val green = Hue.of(Argb.parse("#1ED760")).tone(0.82f)
        assertTrue(green.toString(), green.green > green.red + 60 && green.green > green.blue + 60)
        val red = Hue.of(Argb.parse("#FF0033")).tone(0.42f, 0.7f)
        assertTrue(red.toString(), red.red > red.green + 60 && red.red > red.blue + 60)
    }

    /** Text on a tone is read by its lightness alone, so it must be the same for every app. */
    @Test
    fun tonesOfOneLightnessAreEquallyBright() {
        val bright = listOf("#1ED760", "#FF0033", "#7B5CFF", "#E5A00D", "#1A98FF").map { lightness(Hue.of(Argb.parse(it)).tone(0.84f)) }
        assertTrue(bright.toString(), bright.max() - bright.min() < 45f)
        assertTrue(bright.toString(), bright.min() > 150f)
    }

    @Test
    fun aStrongBrandIsToned() {
        assertTrue(Hue.of(Argb.parse("#FF0000")).strength <= 0.1701f)
        assertTrue(Hue.of(Argb.parse("#101010")).strength < 0.001f)
    }

    @Test
    fun aPhotosHueComesFromItsColourfulPixels() {
        val grey = IntArray(200) { 0xFF808080.toInt() }
        assertEquals(Hue.Grey, Hue.ofPhoto(grey))
        val sail = grey + IntArray(20) { 0xFFD02020.toInt() }
        val hue = Hue.ofPhoto(sail)
        assertTrue(hue.toString(), hue.a > 0.1f)
        assertTrue(hue.strength <= 0.1501f)
        assertEquals(Hue.Grey, Hue.ofPhoto(IntArray(0)))
    }
}
