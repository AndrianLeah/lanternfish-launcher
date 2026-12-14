package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon

/**
 * The Material 3 Expressive shapes a focused app's icon takes, each one round enough to hold the icon. An app always
 * gets the same one, picked from its key (the package name), so the row looks varied but never reshuffles.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
internal object IconShapes {
    val rest: RoundedPolygon = MaterialShapes.Circle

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

    /** The index in [focus] of the shape for [key]. */
    fun indexFor(key: String): Int = Math.floorMod(key.hashCode(), focus.size)

    /** The morph from the resting circle to [key]'s shape. */
    fun morphFor(key: String): Morph = Morph(rest, focus[indexFor(key)])
}

/** [morph] at [progress] (0 the circle, 1 the app's shape), scaled from the unit square to the layout's size. */
internal class MorphShape(private val morph: Morph, private val progress: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val path = Path()
        val cubics = morph.asCubics(progress.coerceIn(0f, 1f))
        cubics.firstOrNull()?.let { path.moveTo(it.anchor0X, it.anchor0Y) }
        for (c in cubics) path.cubicTo(c.control0X, c.control0Y, c.control1X, c.control1Y, c.anchor1X, c.anchor1Y)
        path.close()
        path.transform(Matrix().apply { scale(size.width, size.height) })
        return Outline.Generic(path)
    }
}
