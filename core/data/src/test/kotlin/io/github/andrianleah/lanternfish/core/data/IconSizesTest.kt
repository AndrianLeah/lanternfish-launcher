package io.github.andrianleah.lanternfish.core.data

import org.junit.Assert.assertEquals
import org.junit.Test

class IconSizesTest {
    @Test fun smallAtTheShieldsScale() = assertEquals(256, IconSizes.small(2f))

    @Test fun smallAtScaleOne() = assertEquals(128, IconSizes.small(1f))

    @Test fun densityAtTheShieldsScale() = assertEquals(640, IconSizes.density(320, 2f))

    @Test fun densityAtScaleOne() = assertEquals(320, IconSizes.density(320, 1f))
}
