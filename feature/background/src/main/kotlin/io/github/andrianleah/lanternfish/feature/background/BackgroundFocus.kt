package io.github.andrianleah.lanternfish.feature.background

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import io.github.andrianleah.lanternfish.core.color.ShaderPoint
import io.github.andrianleah.lanternfish.core.navigation.FocusedAppState

/**
 * What the background follows on the home: the last card that had focus and its centre, as the home writes them to
 * the focused app. Focus on the Add card (written as no package) or on the toolbar (not written) keeps both.
 */
@Stable
internal class BackgroundFocus {
    var card by mutableStateOf<FocusedAppState?>(null)
        private set
    private var centre by mutableStateOf<Offset?>(null)

    /**
     * The last focused card's package: it changes only when focus reaches another card, so going to the Add card
     * and back to the same card does not restart Matrix's ripple.
     */
    val focusKey: String? get() = card?.packageName

    /** The root's size in pixels: the home reports centres in root pixels. */
    var rootSize by mutableStateOf(IntSize.Zero)

    /** The card's centre in shader space, once both it and the root's size are known. */
    val point: Pair<Float, Float>?
        get() {
            val c = centre ?: return null
            val size = rootSize.takeIf { it.height > 0 } ?: return null
            return ShaderPoint.of(c.x, c.y, size.width.toFloat(), size.height.toFloat())
        }

    /** A repeat report for the same card, as its centre moves while it opens, only moves the point. */
    fun onHomeFocus(focused: FocusedAppState?) {
        if (focused?.packageName == null) return
        card = focused
        focused.centre?.let { centre = it }
    }
}
