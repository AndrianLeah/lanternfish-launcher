package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.designsystem.AppColorScheme
import io.github.andrianleah.lanternfish.designsystem.LauncherMotion
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import io.github.andrianleah.lanternfish.designsystem.LocalAppColorScheme

/**
 * Something to choose by its looks: a small [preview] of the screen over its name. The [selected] one keeps a dark tone
 * of the section's colour when focus is elsewhere.
 */
@Composable
fun PreviewOption(
    label: String,
    selected: Boolean,
    width: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    preview: @Composable (Modifier) -> Unit,
) {
    val colors = (LocalAppColorScheme.current ?: AppColorScheme.Own).colors
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val corner by animateDpAsState(if (focused) PreviewOptionTokens.FocusCorner else PreviewOptionTokens.RestCorner, LauncherMotion.settle(), label = "corner")
    FlatSurface(
        onClick = onClick,
        shape = RoundedCornerShape(corner),
        container = when {
            focused -> colors.primary
            selected -> colors.secondaryContainer
            else -> LauncherTheme.neutral.background.copy(alpha = 0f)
        },
        content = colors.onPrimary,
        interactionSource = interaction,
        modifier = modifier.semantics { this.selected = selected }.width(width),
    ) {
        Column(
            Modifier.padding(
                start = PreviewOptionTokens.Inset,
                top = PreviewOptionTokens.Inset,
                end = PreviewOptionTokens.Inset,
                bottom = PreviewOptionTokens.PaddingBottom,
            ),
            verticalArrangement = Arrangement.spacedBy(PreviewOptionTokens.Gap),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val drawing = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(corner - PreviewOptionTokens.Inset))
            Box(drawing) { preview(Modifier.matchParentSize()) }
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = if (focused) colors.onPrimary else if (selected) colors.onSecondaryContainer else LauncherTheme.neutral.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
