package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.util.lerp
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.designsystem.ComponentColors
import io.github.andrianleah.lanternfish.designsystem.LauncherMotion
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme

/** An app among all the others: its icon on its shape, which swells with the focus, and its name. */
@Composable
fun GridTile(
    label: String,
    icon: IconSource,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    shapeKey: String = label,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val swell = animateFloatAsState(if (focused) 1f else 0f, LauncherMotion.swell(), label = "swell")
    val shape = rememberAppShape(shapeKey)
    val art = rememberIconArt(icon)
    val neutral = LauncherTheme.neutral
    val ink = if (focused) neutral.inverseOnSurface else ComponentColors.ToolbarIcon
    FlatSurface(
        onClick = onClick,
        onLongClick = onLongClick,
        shape = RoundedCornerShape(GridTileTokens.Corner),
        container = if (focused) neutral.inverseSurface else neutral.surfaceContainer,
        content = ink,
        interactionSource = interaction,
        modifier = modifier.size(GridTileTokens.Width, GridTileTokens.Height),
    ) {
        Column(
            Modifier.fillMaxSize().padding(
                start = GridTileTokens.Padding,
                top = GridTileTokens.PaddingTop,
                end = GridTileTokens.Padding,
                bottom = GridTileTokens.Padding,
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(
                Modifier.size(GridTileTokens.SpotSize).drawBehind {
                    val p = swell.value
                    val back = lerp(neutral.surfaceContainerHighest, ComponentColors.FocusShape, p.coerceIn(0f, 1f))
                    val radius = lerp(GridTileTokens.RestShapeRadius.toPx(), GridTileTokens.FocusShapeRadius.toPx(), p)
                    with(shape) { drawShape(center, radius, 0.5f * p, back) }
                    val glyph = lerp(ComponentColors.TileIcon, neutral.inverseOnSurface, p.coerceIn(0f, 1f))
                    with(art) { drawIcon(center, GridTileTokens.IconSize.toPx(), glyph, back) }
                },
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = ink,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = GridTileTokens.NameGap),
            )
        }
    }
}
