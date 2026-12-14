package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.designsystem.LauncherColors
import io.github.andrianleah.lanternfish.designsystem.LauncherType
import io.github.andrianleah.lanternfish.designsystem.stateOnMenu

private val MenuShape = RoundedCornerShape(32.dp)

/** The long-press menu of an app: its icon and name on top, then the actions. */
@Composable
fun AppMenu(
    title: String,
    icon: IconSource,
    modifier: Modifier = Modifier,
    items: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .width(492.dp)
            .dropShadow(MenuShape, Shadow(radius = 64.dp, color = Color.Black.copy(alpha = 0.8f), offset = DpOffset(0.dp, 24.dp)))
            .background(LauncherColors.SurfaceContainerHigh, MenuShape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            Modifier.width(460.dp).height(68.dp).padding(start = 24.dp, top = 12.dp, end = 24.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(icon, 40.dp, LauncherColors.ContentIcon, LauncherColors.SurfaceContainerHigh)
            Text(title, style = LauncherType.Menu, color = LauncherColors.ContentPrimary, maxLines = 1)
        }
        items()
    }
}

@Composable
fun MenuItem(
    icon: ImageVector,
    label: String,
    selected: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val ink = stateOnMenu(focused)
    val fill = when {
        focused -> LauncherColors.FocusSurface
        selected -> LauncherColors.SurfaceShape
        else -> LauncherColors.SurfaceShape.copy(alpha = 0f)
    }
    FlatSurface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        container = fill,
        content = ink,
        interactionSource = interaction,
        modifier = modifier.width(460.dp).height(70.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(32.dp))
            Text(label, style = LauncherType.Menu, color = ink, maxLines = 1)
        }
    }
}
