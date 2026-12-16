package io.github.andrianleah.lanternfish.core.ui.fullres

import android.view.View
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * The place under a window's interface for a view that draws its own surface, such as the moving background. Such a
 * view inside the interface would be placed by the layer's drawing, in the layer's larger coordinates; under it, the
 * window places it.
 */
fun interface Underlay {
    /** Adds [view] to fill the window, under the interface; the function returned takes it away. */
    fun place(view: View): () -> Unit
}

/** The [Underlay] of the host the content is in; null outside one, in tests and previews. */
val LocalUnderlay: ProvidableCompositionLocal<Underlay?> = staticCompositionLocalOf { null }
