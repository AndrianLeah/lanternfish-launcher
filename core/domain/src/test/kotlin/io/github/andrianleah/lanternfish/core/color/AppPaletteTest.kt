package io.github.andrianleah.lanternfish.core.color

import org.junit.Assert.assertEquals
import org.junit.Test

class AppPaletteTest {
    private fun check(brand: String, container: String, shape: String, onShape: String, text: String) {
        val p = AppPalette.from(Argb.parse(brand))
        assertEquals(container, p.container.hex())
        assertEquals(shape, p.shape.hex())
        assertEquals(onShape, p.onShape.hex())
        assertEquals(text, p.text.hex())
    }

    @Test
    fun stremioMatchesFigCraft() = check("#7B5CFF", "#231E3A", "#9C85FF", "#16112E", "#EFEBFF")

    @Test
    fun twitchMatchesFigCraft() = check("#9146FF", "#261A3A", "#AD74FF", "#1A0D2E", "#F2E9FF")
}
