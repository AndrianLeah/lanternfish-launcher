package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.andrianleah.lanternfish.designsystem.LauncherColors

/** A photo to choose, in a frame that is bright when focused and grey when [selected]; [image] is null until it loads. */
@Composable
fun PhotoOption(
    name: String,
    image: ImageBitmap?,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    FlatSurface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        container = when {
            focused -> focusFill
            selected -> LauncherColors.ContentIcon
            else -> LauncherColors.SurfaceContainerHigh
        },
        content = LauncherColors.ContentPrimary,
        interactionSource = interaction,
        modifier = modifier.fillMaxWidth().height(158.dp).semantics {
            contentDescription = name
            this.selected = selected
        },
    ) {
        Box(Modifier.fillMaxSize().padding(8.dp).clip(RoundedCornerShape(16.dp)).background(LauncherColors.SurfaceShape)) {
            if (image != null) {
                Image(image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
        }
    }
}
