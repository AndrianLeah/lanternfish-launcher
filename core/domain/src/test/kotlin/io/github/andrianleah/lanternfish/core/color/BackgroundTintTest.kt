package io.github.andrianleah.lanternfish.core.color

import org.junit.Assert.assertEquals
import org.junit.Test

class BackgroundTintTest {
    @Test
    fun tintRotatesHue() {
        val brand = Argb.parse("#7B5CFF")
        val tint = BackgroundTint.from(brand)
        val b = brand.toHsl()
        val c2 = tint.c2.toHsl()
        val c3 = tint.c3.toHsl()
        assertEquals(brand, tint.c1)
        assertEquals(wrap(b[0] - 30f), c2[0], 1f)
        assertEquals(wrap(b[0] + 25f), c3[0], 1f)
        assertEquals(b[1], c2[1], 0.01f)
        assertEquals(b[2], c2[2], 0.01f)
        assertEquals(b[1], c3[1], 0.01f)
        assertEquals(b[2], c3[2], 0.01f)
    }

    private fun wrap(h: Float) = ((h % 360f) + 360f) % 360f
}
