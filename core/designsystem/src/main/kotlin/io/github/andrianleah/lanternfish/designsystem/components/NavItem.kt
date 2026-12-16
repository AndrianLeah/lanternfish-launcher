package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.ui.unit.sp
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
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.designsystem.AppColorScheme
import io.github.andrianleah.lanternfish.designsystem.LauncherColors
import io.github.andrianleah.lanternfish.designsystem.LauncherMotion
import io.github.andrianleah.lanternfish.designsystem.LauncherType

/**
 * A section of the settings, in its own colour [tones]: solid with the focus, dark while it is the [selected] one and
 * focus is among its rows. A [dot] after the name says there is something new behind it.
 */
@Composable
fun NavItem(
    icon: ImageVector,
    label: String,
    tones: AppColorScheme,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    dot: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val corner by animateDpAsState(if (focused || selected) 46.dp else 24.dp, LauncherMotion.settle(), label = "corner")
    val ink = if (focused) tones.ink else if (selected) tones.onLabel else LauncherColors.ContentPrimary
    FlatSurface(
        onClick = onClick,
        shape = RoundedCornerShape(corner),
        container = if (focused) tones.solid else if (selected) tones.dim else LauncherColors.Background.copy(alpha = 0f),
        content = ink,
        interactionSource = interaction,
        modifier = modifier.semantics { this.selected = selected }.width(430.dp).height(92.dp),
    ) {
        Row(
            Modifier.fillMaxSize().padding(start = 18.dp, end = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ShapeBadge(icon, label, Modifier.size(58.dp), tones)
            // A long name, as Device settings is in some languages, takes two lines.
            Text(
                label,
                style = LauncherType.Row.copy(lineHeight = 33.sp),
                color = ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            if (dot) Box(Modifier.offset(x = (-6).dp).size(12.dp).background(ink, CircleShape).testTag(DOT_TAG))
        }
    }
}
