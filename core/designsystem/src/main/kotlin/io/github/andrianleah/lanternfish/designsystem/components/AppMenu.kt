package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.fillMaxSize
import io.github.andrianleah.lanternfish.designsystem.LauncherMotion
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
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

/** One line of a menu or of the settings' sidebar; a [dot] after the label says there is something new behind it. */
@Composable
fun MenuItem(
    icon: ImageVector,
    label: String,
    selected: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    dot: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val ink = if (focused) focusInk else LauncherColors.ContentPrimary
    val corner by animateDpAsState(if (focused) 35.dp else 20.dp, LauncherMotion.settle(), label = "corner")
    val fill = when {
        focused -> focusFill
        selected -> LauncherColors.SurfaceShape
        else -> LauncherColors.SurfaceShape.copy(alpha = 0f)
    }
    FlatSurface(
        onClick = onClick,
        shape = RoundedCornerShape(corner),
        container = fill,
        content = ink,
        interactionSource = interaction,
        modifier = modifier.width(460.dp).height(70.dp),
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(32.dp))
            // A long one, as some are in German, takes two lines.
            Text(label, style = LauncherType.Menu.copy(lineHeight = 29.sp), color = ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            // 12 after the label: the row's 18 spacing, less 6.
            if (dot) Box(Modifier.offset(x = (-6).dp).size(10.dp).background(ink, CircleShape).testTag(DOT_TAG))
        }
    }
}
