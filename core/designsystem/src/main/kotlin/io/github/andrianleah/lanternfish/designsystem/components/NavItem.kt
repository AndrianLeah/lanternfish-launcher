package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.designsystem.AppColorScheme
import io.github.andrianleah.lanternfish.designsystem.LauncherMotion
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme

/**
 * A section of the settings, in its own colours [scheme]: solid with the focus, dark while it is the [selected] one and
 * focus is among its rows. A [dot] after the name says there is something new behind it.
 */
@Composable
fun NavItem(
    icon: ImageVector,
    label: String,
    scheme: AppColorScheme,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    dot: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val corner by animateDpAsState(if (focused || selected) NavItemTokens.FocusCorner else NavItemTokens.RestCorner, LauncherMotion.settle(), label = "corner")
    val colors = scheme.colors
    val ink = if (focused) colors.onPrimary else if (selected) colors.onSecondaryContainer else LauncherTheme.neutral.onSurface
    FlatSurface(
        onClick = onClick,
        shape = RoundedCornerShape(corner),
        container = if (focused) colors.primary else if (selected) colors.primaryContainer else LauncherTheme.neutral.background.copy(alpha = 0f),
        content = ink,
        interactionSource = interaction,
        modifier = modifier.semantics { this.selected = selected }.width(NavItemTokens.Width).height(NavItemTokens.Height),
    ) {
        Row(
            Modifier.fillMaxSize().padding(start = NavItemTokens.PaddingStart, end = NavItemTokens.PaddingEnd),
            horizontalArrangement = Arrangement.spacedBy(NavItemTokens.Gap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ShapeBadge(icon, label, Modifier.size(NavItemTokens.BadgeSize), scheme)
            // A long name, as Device settings is in some languages, takes two lines.
            Text(
                label,
                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = NavItemTokens.LabelLineHeight),
                color = ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (dot) {
                val dot = Modifier.offset(x = NavItemTokens.DotGap - NavItemTokens.Gap).size(NavItemTokens.DotSize)
                Box(dot.background(ink, CircleShape).testTag(DOT_TAG))
            }
        }
    }
}
