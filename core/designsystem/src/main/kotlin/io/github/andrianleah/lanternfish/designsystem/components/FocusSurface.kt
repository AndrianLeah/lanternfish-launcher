package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import io.github.andrianleah.lanternfish.designsystem.LauncherMotion

/** How a [FocusSurface] looks, at rest or in focus: its fill, what is written on it, and its corners. */
@Immutable
internal class SurfaceLook(val container: Color, val ink: Color, val corner: Dp)

/**
 * A [FlatSurface] that shows its own focus: from [rest] to [focus] its colours fade and its corners settle. [shape] is
 * made of the corner, for one that is not the same all around. [body] gets the look it has now, its corner on the way.
 */
@Composable
internal fun FocusSurface(
    onClick: () -> Unit,
    rest: SurfaceLook,
    focus: SurfaceLook,
    modifier: Modifier = Modifier,
    shape: (corner: Dp) -> Shape = { RoundedCornerShape(it) },
    body: @Composable BoxScope.(focused: Boolean, look: SurfaceLook) -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val look = if (focused) focus else rest
    val corner by animateDpAsState(look.corner, LauncherMotion.settle(), label = "corner")
    FlatSurface(
        onClick = onClick,
        shape = shape(corner),
        container = look.container,
        content = look.ink,
        interactionSource = interaction,
        modifier = modifier,
    ) {
        body(focused, SurfaceLook(look.container, look.ink, corner))
    }
}
