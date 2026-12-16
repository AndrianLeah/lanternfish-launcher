package io.github.andrianleah.lanternfish.feature.background

import androidx.compose.ui.unit.IntSize
import io.github.andrianleah.lanternfish.core.settings.Background
import kotlin.math.roundToInt

/**
 * The size of a background's GL buffer. The shapes have crisp edges, so they are drawn as large as the display shows
 * them: a 1920 × 1080 interface times the display scale, 3840 × 2160 on a Shield at 4K. The scenes (Aurora, Nebula,
 * Matrix) are soft by design and stay at 960 × 540, stretched to the screen: at 4K they would cost sixteen times the
 * work for nothing to see.
 */
internal object BackgroundSize {
    private const val SHAPES_WIDTH = 1920
    private const val SHAPES_HEIGHT = 1080
    private const val SCENE_WIDTH = 960
    private const val SCENE_HEIGHT = 540

    fun of(kind: Background, scale: Float): IntSize {
        if (!kind.hasShapes) return IntSize(SCENE_WIDTH, SCENE_HEIGHT)
        val s = scale.coerceAtLeast(1f)
        return IntSize((SHAPES_WIDTH * s).roundToInt(), (SHAPES_HEIGHT * s).roundToInt())
    }
}
