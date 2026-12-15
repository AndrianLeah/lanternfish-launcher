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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.designsystem.LauncherColors
import io.github.andrianleah.lanternfish.designsystem.LauncherMotion
import io.github.andrianleah.lanternfish.designsystem.LauncherType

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
    FlatSurface(
        onClick = onClick,
        onLongClick = onLongClick,
        shape = RoundedCornerShape(40.dp),
        container = if (focused) LauncherColors.FocusSurface else LauncherColors.Tile,
        content = if (focused) LauncherColors.FocusOnSurface else LauncherColors.ContentToolbar,
        interactionSource = interaction,
        modifier = modifier.size(204.dp, 196.dp),
    ) {
        Column(
            Modifier.fillMaxSize().padding(start = 12.dp, top = 20.dp, end = 12.dp, bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(
                Modifier.size(96.dp).drawBehind {
                    val p = swell.value
                    val back = lerp(LauncherColors.TileShape, LauncherColors.FocusShape, p.coerceIn(0f, 1f))
                    with(shape) { drawShape(center, lerp(42.dp.toPx(), 50.dp.toPx(), p), 0.5f * p, back) }
                    with(art) { drawIcon(center, 50.dp.toPx(), lerp(LauncherColors.ContentIcon, LauncherColors.FocusOnSurface, p.coerceIn(0f, 1f)), back) }
                },
            )
            Text(
                label,
                style = LauncherType.Tile,
                color = if (focused) LauncherColors.FocusOnSurface else LauncherColors.ContentToolbar,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}
