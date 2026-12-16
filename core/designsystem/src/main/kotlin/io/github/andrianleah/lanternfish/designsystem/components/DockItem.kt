package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.util.lerp
import io.github.andrianleah.lanternfish.designsystem.LauncherMotion
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme

/** A dock item's sizes, for keeping the open one whole on screen. */
val DockHeight = DockItemTokens.Height
val DockClosedWidth = DockItemTokens.RestWidth
val DockOpenWidth = DockItemTokens.OpenWidth

/**
 * An app in the dock under the stage: its icon on the app's shape, in the stage's own colours, [container] and [content],
 * read as they are drawn; [open], a white pill. A [moving] one is open, with an outline.
 */
@Composable
fun DockItem(
    name: String,
    icon: IconSource,
    container: () -> Color,
    content: () -> Color,
    open: Boolean,
    moving: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    shapeKey: String = name,
) {
    val on = open || moving
    val width = animateFloatAsState(if (on) 1f else 0f, LauncherMotion.settle(), label = "width")
    val shape = rememberAppShape(shapeKey)
    val art = rememberIconArt(icon)
    val neutral = LauncherTheme.neutral
    FlatSurface(
        onClick = onClick,
        onLongClick = onLongClick,
        shape = RectangleShape,
        container = Color.Transparent,
        content = neutral.inverseOnSurface,
        interactionSource = remember { MutableInteractionSource() },
        modifier = modifier.semantics { contentDescription = name }.between(DockClosedWidth, DockOpenWidth, DockHeight, width),
    ) {
        Spacer(
            Modifier.fillMaxSize().drawBehind {
                val p = width.value
                val fill = lerp(container(), neutral.inverseSurface, p)
                // The shape fills out into the pill, and back.
                if (p < 0.2f) with(shape) { drawShape(center, size.height / 2, 0f, fill) }
                if (p > 0.02f) drawRoundRect(fill, cornerRadius = CornerRadius(size.height / 2), alpha = (p * 5f).coerceAtMost(1f))
                val iconSize = lerp(DockItemTokens.RestIconSize.toPx(), DockItemTokens.OpenIconSize.toPx(), p)
                with(art) { drawIcon(center, iconSize, lerp(content(), neutral.inverseOnSurface, p), fill) }
                if (moving) {
                    val stroke = DockItemTokens.MovingRingWidth.toPx()
                    drawRoundRect(
                        content(),
                        topLeft = Offset(stroke / 2, stroke / 2),
                        size = size.copy(size.width - stroke, size.height - stroke),
                        cornerRadius = CornerRadius((size.height - stroke) / 2),
                        style = Stroke(stroke),
                    )
                }
            },
        )
    }
}
