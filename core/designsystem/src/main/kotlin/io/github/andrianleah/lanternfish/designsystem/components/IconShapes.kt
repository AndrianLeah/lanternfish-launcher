package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon

/**
 * The Material 3 Expressive shapes a focused app's icon takes, each one round enough to hold the icon. An app always
 * gets the same one, picked from its key (the package name), so the row looks varied but never reshuffles.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal object IconShapes {
    val focus: List<RoundedPolygon> = listOf(
        MaterialShapes.Cookie4Sided,
        MaterialShapes.Cookie6Sided,
        MaterialShapes.Cookie7Sided,
        MaterialShapes.Cookie9Sided,
        MaterialShapes.Cookie12Sided,
        MaterialShapes.Clover4Leaf,
        MaterialShapes.Clover8Leaf,
        MaterialShapes.Sunny,
        MaterialShapes.SoftBurst,
        MaterialShapes.Pentagon,
        MaterialShapes.Gem,
        MaterialShapes.Puffy,
    )

    /** What the start screen's light turns into while the home loads: round first, then one after the other, and again. */
    val loading: List<RoundedPolygon> = listOf(
        MaterialShapes.Circle,
        MaterialShapes.Cookie9Sided,
        MaterialShapes.Cookie4Sided,
        MaterialShapes.Cookie12Sided,
        MaterialShapes.Pentagon,
        MaterialShapes.Sunny,
    )

    /** The shape the start screen's light opens the home with. */
    val opening: RoundedPolygon = MaterialShapes.Cookie12Sided

    /** The index in [focus] of the shape for [key]. */
    fun indexFor(key: String): Int = Math.floorMod(key.hashCode(), focus.size)
}

/** Adds [morph] at [progress] (0 its first shape, 1 its second), taken from the unit square through [matrix]. */
internal fun Path.add(morph: Morph, progress: Float, matrix: Matrix) {
    val shape = Path()
    val cubics = morph.asCubics(progress.coerceIn(0f, 1f))
    cubics.firstOrNull()?.let { shape.moveTo(it.anchor0X, it.anchor0Y) }
    for (c in cubics) shape.cubicTo(c.control0X, c.control0Y, c.control1X, c.control1Y, c.anchor1X, c.anchor1Y)
    shape.close()
    shape.transform(matrix)
    addPath(shape)
}
