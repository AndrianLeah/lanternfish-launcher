package io.github.andrianleah.lanternfish.core.icons

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector

/** What an app's icon is drawn from: `:core:data` finds it, and the design system draws it. */
sealed interface IconSource {
    /** A vector glyph, tinted with the icon colour. */
    data class Glyph(val vector: ImageVector) : IconSource

    /**
     * A ready-made picture (an app's own icon), drawn untinted in a circle. [bitmap] is a copy made for the small places
     * it shows in; [large] makes another at the size a large place draws it at, if it can.
     */
    data class Picture(val bitmap: ImageBitmap, val large: LargeIcon? = null) : IconSource

    /** The first letter of a name, for apps with no icon. */
    data class Letter(val letter: String) : IconSource
}

/** Makes a picture icon's copy [px] pixels square, for a place that draws it larger than its small copy. */
fun interface LargeIcon {
    /** The copy, or null when it cannot be made. */
    suspend fun at(px: Int): ImageBitmap?
}
