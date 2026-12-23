package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.designsystem.ComponentColors
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme

/** Buttons joined in one bar: each has its own background, round on the outside. */
@Composable
fun Toolbar(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(ToolbarTokens.PairGap), verticalAlignment = Alignment.CenterVertically, content = content)
}

/** Which end of the bar a button is at. */
enum class ToolbarEnd { START, END }

/** The test tag of the dot on a [ToolbarItem], a [NavItem] or a [BoardButton]. */
const val DOT_TAG = "dot"

/**
 * An icon button that widens into a pill with its label on focus, round on the side of its [end] of the bar. A [dot] on the icon's corner says there is
 * something new behind it.
 */
@Composable
fun ToolbarItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    end: ToolbarEnd,
    modifier: Modifier = Modifier,
    dot: Boolean = false,
) {
    val neutral = LauncherTheme.neutral
    FocusSurface(
        onClick = onClick,
        rest = SurfaceLook(neutral.surfaceContainerLow, ComponentColors.ToolbarIcon, ToolbarTokens.InnerCorner),
        focus = SurfaceLook(neutral.inverseSurface, neutral.inverseOnSurface, ToolbarTokens.FocusCorner),
        modifier = modifier,
        // Towards its neighbour it is square, until it is a pill.
        shape = { inner ->
            val start = if (end == ToolbarEnd.START) ToolbarTokens.FocusCorner else inner
            val far = if (end == ToolbarEnd.END) ToolbarTokens.FocusCorner else inner
            RoundedCornerShape(topStart = start, bottomStart = start, topEnd = far, bottomEnd = far)
        },
    ) { focused, look ->
        Row(
            Modifier
                .defaultMinSize(ToolbarTokens.Height, ToolbarTokens.Height)
                .padding(if (focused) ToolbarTokens.FocusPadding else PaddingValues(ToolbarTokens.Padding)),
            horizontalArrangement = Arrangement.spacedBy(ToolbarTokens.IconLabelGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(ToolbarTokens.IconSize)) {
                Icon(icon, contentDescription = if (focused) null else label, tint = look.ink, modifier = Modifier.size(ToolbarTokens.IconSize))
                if (dot) ToolbarDot(focused)
            }
            if (focused) Text(label, style = MaterialTheme.typography.labelMediumEmphasized, color = look.ink, maxLines = 1)
        }
    }
}

/** A dot 12 wide over the icon's top right corner, with a ring of the button's own colour around it. */
@Composable
private fun ToolbarDot(focused: Boolean) {
    val neutral = LauncherTheme.neutral
    Box(
        Modifier
            .offset(x = ToolbarTokens.DotX, y = ToolbarTokens.DotY)
            .requiredSize(ToolbarTokens.DotSize)
            .background(if (focused) neutral.inverseSurface else neutral.surfaceContainerLow, CircleShape)
            .padding(ToolbarTokens.DotRing)
            .background(if (focused) neutral.inverseOnSurface else neutral.onSurface, CircleShape)
            .testTag(DOT_TAG),
    )
}
