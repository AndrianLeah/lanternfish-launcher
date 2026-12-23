package io.github.andrianleah.lanternfish.core.screensaver

import org.junit.Assert.assertEquals
import org.junit.Test

class DecodeSizeTest {
    @Test
    fun targetSizeCapsLongEdge() {
        assertEquals(PixelSize(1920, 1440), DecodeSize.target(8000, 6000))
        assertEquals(PixelSize(1440, 1920), DecodeSize.target(6000, 8000))
        assertEquals(PixelSize(1000, 800), DecodeSize.target(1000, 800))
    }

    // The drawn edge is in the display's pixels already: under a host the interface is laid out at the display's size.
    @Test fun fullScreenAtTheShieldsScale() = assertEquals(3840, DecodeSize.edge(3840, 2f))

    @Test fun albumAtTheShieldsScale() = assertEquals(2740, DecodeSize.edge(2740, 2f))

    @Test fun fullScreenAtScaleOne() = assertEquals(1920, DecodeSize.edge(1920, 1f))

    @Test fun unknownEdgeIsFullScreen() = assertEquals(3840, DecodeSize.edge(0, 2f))
}
