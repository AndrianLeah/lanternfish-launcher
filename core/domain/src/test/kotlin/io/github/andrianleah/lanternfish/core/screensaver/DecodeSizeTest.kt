package io.github.andrianleah.lanternfish.core.screensaver

import org.junit.Assert.assertEquals
import org.junit.Test

class DecodeSizeTest {
    @Test
    fun targetSizeCapsLongEdge() {
        assertEquals(1920 to 1440, DecodeSize.target(8000, 6000))
        assertEquals(1440 to 1920, DecodeSize.target(6000, 8000))
        assertEquals(1000 to 800, DecodeSize.target(1000, 800))
    }

    @Test fun edgeAtTheShieldsScale() = assertEquals(3840, DecodeSize.edge(1920, 2f))

    @Test fun albumEdgeAtTheShieldsScale() = assertEquals(2740, DecodeSize.edge(1370, 2f))

    @Test fun edgeAtScaleOne() = assertEquals(1920, DecodeSize.edge(1920, 1f))

    @Test fun unknownEdgeIsFullScreen() = assertEquals(3840, DecodeSize.edge(0, 2f))
}
