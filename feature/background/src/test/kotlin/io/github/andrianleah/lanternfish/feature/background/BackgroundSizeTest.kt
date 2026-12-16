package io.github.andrianleah.lanternfish.feature.background

import androidx.compose.ui.unit.IntSize
import io.github.andrianleah.lanternfish.core.settings.Background
import org.junit.Assert.assertEquals
import org.junit.Test

class BackgroundSizeTest {
    @Test fun shapesAtTheShieldsScale() = assertEquals(IntSize(3840, 2160), BackgroundSize.of(Background.MOSAIC, 2f))

    @Test fun shapesAtScaleOneAreAsToday() = assertEquals(IntSize(1920, 1080), BackgroundSize.of(Background.MOSAIC, 1f))

    @Test
    fun everyShapeKindFollowsTheScale() {
        for (kind in listOf(Background.MOSAIC, Background.BADGES, Background.RINGS, Background.SHAPE)) {
            assertEquals(kind.name, IntSize(3840, 2160), BackgroundSize.of(kind, 2f))
        }
    }

    @Test
    fun softKindsStaySoft() {
        for (kind in listOf(Background.AURORA, Background.NEBULA, Background.MATRIX)) {
            assertEquals(kind.name, IntSize(960, 540), BackgroundSize.of(kind, 2f))
        }
    }
}
