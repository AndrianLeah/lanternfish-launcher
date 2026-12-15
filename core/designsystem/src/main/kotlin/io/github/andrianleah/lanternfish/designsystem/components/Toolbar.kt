package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.designsystem.LauncherColors
import io.github.andrianleah.lanternfish.designsystem.LauncherType
import io.github.andrianleah.lanternfish.designsystem.stateOnMenu
import io.github.andrianleah.lanternfish.designsystem.stateOnToolbarItem
import io.github.andrianleah.lanternfish.designsystem.stateToolbarItem

@Composable
fun Toolbar(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier
            .background(LauncherColors.SurfaceContainerHigh, RoundedCornerShape(42.dp))
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** The test tag of the dot on a [ToolbarItem] or a [MenuItem]. */
const val DOT_TAG = "dot"

/**
 * A round icon button that widens into a pill with its label on focus. A [dot] on the icon's corner says there is
 * something new behind it.
 */
@Composable
fun ToolbarItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dot: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val ink = stateOnToolbarItem(focused)
    FlatSurface(
        onClick = onClick,
        shape = CircleShape,
        container = stateToolbarItem(focused),
        content = ink,
        interactionSource = interaction,
        modifier = modifier,
    ) {
        Row(
            Modifier
                .defaultMinSize(68.dp, 68.dp)
                .padding(if (focused) PaddingValues(start = 22.dp, top = 19.dp, end = 26.dp, bottom = 19.dp) else PaddingValues(19.dp)),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(30.dp)) {
                Icon(icon, contentDescription = if (focused) null else label, tint = ink, modifier = Modifier.size(30.dp))
                if (dot) ToolbarDot(focused)
            }
            if (focused) Text(label, style = LauncherType.Toolbar, color = ink, maxLines = 1)
        }
    }
}

/** A dot 12 wide over the icon's top right corner, with a ring of the button's own colour around it. */
@Composable
private fun ToolbarDot(focused: Boolean) {
    Box(
        Modifier
            .offset(x = 19.dp, y = (-7).dp)
            .requiredSize(18.dp)
            .background(stateToolbarItem(focused), CircleShape)
            .padding(3.dp)
            .background(stateOnMenu(focused), CircleShape)
            .testTag(DOT_TAG),
    )
}
