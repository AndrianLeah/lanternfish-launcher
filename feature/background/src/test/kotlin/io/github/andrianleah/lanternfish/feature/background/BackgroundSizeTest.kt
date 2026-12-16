package io.github.andrianleah.lanternfish.feature.background

import androidx.compose.ui.unit.IntSize
import io.github.andrianleah.lanternfish.core.settings.Background
import org.junit.Assert.assertEquals
import org.junit.Test

class BackgroundSizeTest {
    private val fullHd = IntSize(1920, 1080)

    @Test fun shapesAtTheShieldsScale() = assertEquals(IntSize(3840, 2160), BackgroundSize.of(Background.MOSAIC, 2f, fullHd))

    @Test fun shapesAtScaleOneAreAsToday() = assertEquals(IntSize(1920, 1080), BackgroundSize.of(Background.MOSAIC, 1f, fullHd))

    // The buffer is the display's pixels: the window's pixels times the scale, whatever the window's size.
    @Test fun shapesFromAHalfSizeWindowFillTheDisplay() =
        assertEquals(IntSize(1920, 1080), BackgroundSize.of(Background.MOSAIC, 2f, IntSize(960, 540)))

    @Test fun shapesFromA720pWindowOnA4kDisplay() =
        assertEquals(IntSize(3840, 2160), BackgroundSize.of(Background.MOSAIC, 3f, IntSize(1280, 720)))

    @Test
    fun everyShapeKindFollowsTheScale() {
        for (kind in listOf(Background.MOSAIC, Background.BADGES, Background.RINGS, Background.SHAPE)) {
            assertEquals(kind.name, IntSize(3840, 2160), BackgroundSize.of(kind, 2f, fullHd))
        }
    }

    @Test
    fun softKindsStaySoft() {
        for (kind in listOf(Background.AURORA, Background.NEBULA, Background.MATRIX)) {
            assertEquals(kind.name, IntSize(960, 540), BackgroundSize.of(kind, 2f, fullHd))
        }
    }
}
