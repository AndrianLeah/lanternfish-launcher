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
}
