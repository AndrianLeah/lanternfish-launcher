package io.github.andrianleah.lanternfish.core.color

import org.junit.Assert.assertEquals
import org.junit.Test

class ShaderPointTest {
    @Test
    fun centreIsOrigin() {
        val (x, y) = ShaderPoint.of(960f, 540f, 1920f, 1080f)
        assertEquals(0f, x, 1e-4f)
        assertEquals(0f, y, 1e-4f)
    }

    @Test
    fun topLeftCorner() {
        val (x, y) = ShaderPoint.of(0f, 0f, 1920f, 1080f)
        assertEquals(-0.8889f, x, 1e-4f)
        assertEquals(0.5f, y, 1e-4f)
    }
}
