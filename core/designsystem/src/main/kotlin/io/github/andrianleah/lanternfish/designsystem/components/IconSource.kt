package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector

sealed interface IconSource {
    /** A vector glyph, tinted with the icon colour. */
    data class Glyph(val vector: ImageVector) : IconSource

    /** A ready-made picture (an app's own icon), drawn untinted in a circle. */
    data class Picture(val bitmap: ImageBitmap) : IconSource

    /** The first letter of a name, for apps with no icon. */
    data class Letter(val letter: String) : IconSource
}
