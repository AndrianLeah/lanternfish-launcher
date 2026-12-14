package io.github.andrianleah.lanternfish.core.color

import org.junit.Assert.assertEquals
import org.junit.Test

class ColorFadeTest {
    private fun tint(vararg c: Int) =
        BackgroundTint(Argb.rgb(c[0], c[1], c[2]), Argb.rgb(c[3], c[4], c[5]), Argb.rgb(c[6], c[7], c[8]))

    // Even channel differences, so every halfway mix is exact.
    private val a = tint(0, 100, 200, 40, 40, 40, 250, 0, 0)
    private val b = tint(200, 100, 0, 80, 120, 40, 50, 0, 200)
    private val ab = tint(100, 100, 100, 60, 80, 40, 150, 0, 100)
    private val c = tint(100, 200, 50, 60, 80, 240, 0, 0, 0)

    /** Shows [a], then starts fading to [b] at 1000 ms. */
    private fun fadeAtoB() = ColorFade(600).apply {
        target(a, 0)
        target(b, 1_000)
    }

    @Test
    fun firstTargetShowsAtOnce() {
        val fade = ColorFade(600)
        assertEquals(BackgroundTint.Default, fade.current(0))
        fade.target(a, 0)
        assertEquals(a, fade.current(0))
    }

    @Test
    fun fadeStartsAtOldColour() {
        assertEquals(a, fadeAtoB().current(1_000))
    }

    @Test
    fun fadeMidpointIsHalfway() {
        assertEquals(ab, fadeAtoB().current(1_300))
    }

    @Test
    fun fadeEndsAtTarget() {
        val fade = fadeAtoB()
        assertEquals(b, fade.current(1_600))
        assertEquals(b, fade.current(9_000))
    }

    @Test
    fun retargetStartsFromCurrent() {
        val fade = fadeAtoB()
        fade.target(c, 1_300)
        assertEquals(ab, fade.current(1_300))
        assertEquals(tint(100, 150, 75, 60, 80, 140, 75, 0, 50), fade.current(1_600))
        assertEquals(c, fade.current(1_900))
    }

    @Test
    fun sameTargetKeepsFading() {
        val fade = fadeAtoB()
        fade.target(b, 1_300)
        assertEquals(ab, fade.current(1_300))
        assertEquals(b, fade.current(1_600))
    }
}
