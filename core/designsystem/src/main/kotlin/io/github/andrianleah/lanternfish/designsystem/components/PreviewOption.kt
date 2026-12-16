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
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.designsystem.AppColorScheme
import io.github.andrianleah.lanternfish.designsystem.LauncherColors
import io.github.andrianleah.lanternfish.designsystem.LauncherMotion
import io.github.andrianleah.lanternfish.designsystem.LauncherType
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
    val tones = LocalAppColorScheme.current ?: AppColorScheme.Own
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val corner by animateDpAsState(if (focused) 34.dp else 26.dp, LauncherMotion.settle(), label = "corner")
    FlatSurface(
        onClick = onClick,
        shape = RoundedCornerShape(corner),
        container = when {
            focused -> tones.solid
            selected -> tones.label
            else -> LauncherColors.Background.copy(alpha = 0f)
        },
        content = tones.ink,
        interactionSource = interaction,
        modifier = modifier.semantics { this.selected = selected }.width(width),
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(corner - 8.dp))) { preview(Modifier.matchParentSize()) }
            Text(
                label,
                style = LauncherType.Secondary,
                color = if (focused) tones.ink else if (selected) tones.onLabel else LauncherColors.ContentPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
    }
}
