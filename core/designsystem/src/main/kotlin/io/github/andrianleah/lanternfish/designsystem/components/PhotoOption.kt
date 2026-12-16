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
import io.github.andrianleah.lanternfish.designsystem.ComponentColors
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme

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
    val neutral = LauncherTheme.neutral
    FlatSurface(
        onClick = onClick,
        shape = RoundedCornerShape(PhotoOptionTokens.Corner),
        container = when {
            focused -> focusFill
            selected -> ComponentColors.TileIcon
            else -> neutral.surfaceContainerLow
        },
        content = neutral.onSurface,
        interactionSource = interaction,
        modifier = modifier.fillMaxWidth().height(PhotoOptionTokens.Height).semantics {
            contentDescription = name
            this.selected = selected
        },
    ) {
        val photo = Modifier.fillMaxSize().padding(PhotoOptionTokens.Inset).clip(RoundedCornerShape(PhotoOptionTokens.PhotoCorner))
        Box(photo.background(neutral.surfaceContainerHigh)) {
            if (image != null) {
                Image(image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            }
        }
    }
}
