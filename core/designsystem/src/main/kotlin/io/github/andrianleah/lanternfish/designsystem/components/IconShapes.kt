package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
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

    /** The index in [focus] of the shape for [key]. */
    fun indexFor(key: String): Int = Math.floorMod(key.hashCode(), focus.size)
}
