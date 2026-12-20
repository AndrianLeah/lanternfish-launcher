package io.github.andrianleah.lanternfish.designsystem

import org.junit.Assert.assertEquals
import org.junit.Test

class DisplayScaleTest {
    @Test fun shieldAt4K() = assertEquals(2f, DisplayScale.of(3840, 2160, 1920, 1080), 0f)

    @Test fun sameSizeIsOne() = assertEquals(1f, DisplayScale.of(1920, 1080, 1920, 1080), 0f)

    @Test fun smallerDisplayIsOne() = assertEquals(1f, DisplayScale.of(1280, 720, 1920, 1080), 0f)

    @Test fun takesTheSmallerRatio() = assertEquals(1600f / 1080f, DisplayScale.of(3840, 1600, 1920, 1080), 1e-6f)

    @Test fun unknownSizeIsOne() {
        assertEquals(1f, DisplayScale.of(3840, 2160, 0, 0), 0f)
        assertEquals(1f, DisplayScale.of(0, 0, 1920, 1080), 0f)
    }

    @Test fun cappedAt2160KeepsTheShieldsTwo() = assertEquals(2f, DisplayScale.capped(2f, 2160, 1080), 0f)

    @Test fun cappedAt1440DrawsAtFourThirds() = assertEquals(4f / 3f, DisplayScale.capped(2f, 1440, 1080), 1e-6f)

    @Test fun cappedAt1080DrawsInTheWindow() = assertEquals(1f, DisplayScale.capped(2f, 1080, 1080), 0f)

    @Test fun cappedNeverRaisesTheDisplaysScale() = assertEquals(4f / 3f, DisplayScale.capped(4f / 3f, 2160, 1080), 1e-6f)

    @Test fun cappedWithAnUnknownWindowIsTheDisplaysScale() = assertEquals(2f, DisplayScale.capped(2f, 1080, 0), 0f)

    @Test fun cappedNeverGoesBelowOne() = assertEquals(1f, DisplayScale.capped(2f, 720, 1080), 0f)

    private val heights = listOf(2160, 1440, 1080)

    @Test fun a4KDisplayOffersAllThree() = assertEquals(listOf(2160, 1440, 1080), DisplayScale.renderHeights(heights, 2160, 1080))

    @Test fun a1440pDisplayOffersTwo() = assertEquals(listOf(1440, 1080), DisplayScale.renderHeights(heights, 1440, 1080))

    @Test fun a1080pDisplayOffersNone() = assertEquals(emptyList<Int>(), DisplayScale.renderHeights(heights, 1080, 1080))

    @Test fun anUnknownDisplayOffersNone() = assertEquals(emptyList<Int>(), DisplayScale.renderHeights(heights, 0, 1080))
}
