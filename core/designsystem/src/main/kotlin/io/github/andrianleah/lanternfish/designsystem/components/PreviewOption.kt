package io.github.andrianleah.lanternfish.designsystem.components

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.designsystem.AppColorScheme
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
    val neutral = LauncherTheme.neutral
    FocusSurface(
        onClick = onClick,
        rest = if (selected) {
            SurfaceLook(colors.secondaryContainer, colors.onSecondaryContainer, PreviewOptionTokens.RestCorner)
        } else {
            SurfaceLook(neutral.background.copy(alpha = 0f), neutral.onSurface, PreviewOptionTokens.RestCorner)
        },
        focus = SurfaceLook(colors.primary, colors.onPrimary, PreviewOptionTokens.FocusCorner),
        modifier = modifier.semantics { this.selected = selected }.width(width),
    ) { _, look ->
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
            val drawing = Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(look.corner - PreviewOptionTokens.Inset))
            Box(drawing) { preview(Modifier.matchParentSize()) }
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = look.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
