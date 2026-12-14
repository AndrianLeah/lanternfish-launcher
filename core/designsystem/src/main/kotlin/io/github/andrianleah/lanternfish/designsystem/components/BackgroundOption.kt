package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.designsystem.LauncherColors
import io.github.andrianleah.lanternfish.designsystem.LauncherType
import io.github.andrianleah.lanternfish.designsystem.stateOnMenu

@Composable
fun BackgroundOption(
    label: String,
    preview: Painter,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val fill = when {
        focused -> LauncherColors.FocusSurface
        selected -> LauncherColors.SurfaceShape
        else -> LauncherColors.SurfaceShape.copy(alpha = 0f)
    }
    val ink = stateOnMenu(focused)
    val previewShape = RoundedCornerShape(18.dp)
    FlatSurface(
        onClick = onClick,
        shape = RoundedCornerShape(26.dp),
        container = fill,
        content = ink,
        interactionSource = interaction,
        modifier = modifier.size(268.dp, 203.dp),
    ) {
        // The label starts under the preview's left edge, as in the design file.
        Column(Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Image(
                painter = preview,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(248.dp, 140.dp)
                    .clip(previewShape)
                    .border(1.5.dp, LauncherColors.SurfaceShape, previewShape),
            )
            Text(label, style = LauncherType.Secondary, color = ink, maxLines = 1)
        }
    }
}
