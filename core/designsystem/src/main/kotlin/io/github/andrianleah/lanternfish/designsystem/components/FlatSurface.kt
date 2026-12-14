package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Glow
import androidx.tv.material3.Surface
import io.github.andrianleah.lanternfish.designsystem.LauncherMotion

/**
 * The tv-material Surface with the launcher's rules: no scale, border or glow on focus, and one
 * fill and content colour per state that the caller works out from its own focus state.
 */
@Composable
internal fun FlatSurface(
    onClick: () -> Unit,
    shape: Shape,
    container: Color,
    content: Color,
    interactionSource: MutableInteractionSource,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    body: @Composable BoxScope.() -> Unit,
) {
    val fill by animateColorAsState(container, tween(LauncherMotion.COLOR_FADE_MS), label = "fill")
    val ink by animateColorAsState(content, tween(LauncherMotion.COLOR_FADE_MS), label = "ink")
    Surface(
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier,
        shape = ClickableSurfaceDefaults.shape(shape, shape, shape, shape, shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = fill,
            contentColor = ink,
            focusedContainerColor = fill,
            focusedContentColor = ink,
            pressedContainerColor = fill,
            pressedContentColor = ink,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(border = Border.None, focusedBorder = Border.None, pressedBorder = Border.None),
        glow = ClickableSurfaceDefaults.glow(Glow.None, Glow.None, Glow.None),
        interactionSource = interactionSource,
        content = body,
    )
}
