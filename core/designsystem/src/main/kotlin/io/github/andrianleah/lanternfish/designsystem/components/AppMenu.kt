package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.fillMaxSize
import io.github.andrianleah.lanternfish.designsystem.ComponentColors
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
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme

private val MenuShape = RoundedCornerShape(AppMenuTokens.Corner)

/** The long-press menu of an app: its icon and name on top, then the actions. */
@Composable
fun AppMenu(
    title: String,
    icon: IconSource,
    modifier: Modifier = Modifier,
    items: @Composable ColumnScope.() -> Unit,
) {
    val neutral = LauncherTheme.neutral
    val shadow = Shadow(
        radius = AppMenuTokens.ShadowRadius,
        color = neutral.scrim.copy(alpha = AppMenuTokens.SHADOW_ALPHA),
        offset = AppMenuTokens.ShadowOffset,
    )
    Column(
        modifier
            .width(AppMenuTokens.Width)
            .dropShadow(MenuShape, shadow)
            .background(neutral.surfaceContainerLow, MenuShape)
            .padding(AppMenuTokens.Padding),
        verticalArrangement = Arrangement.spacedBy(AppMenuTokens.ItemGap),
    ) {
        Row(
            Modifier.width(MenuItemTokens.Width).height(AppMenuTokens.HeaderHeight).padding(
                start = AppMenuTokens.HeaderPaddingHorizontal,
                top = AppMenuTokens.HeaderPaddingTop,
                end = AppMenuTokens.HeaderPaddingHorizontal,
                bottom = AppMenuTokens.HeaderPaddingBottom,
            ),
            horizontalArrangement = Arrangement.spacedBy(AppMenuTokens.HeaderGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(icon, AppMenuTokens.HeaderIconSize, ComponentColors.TileIcon, neutral.surfaceContainerLow)
            Text(
                title,
                style = MaterialTheme.typography.labelLarge,
                color = neutral.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        items()
    }
}

/** One line of a menu or of the settings' sidebar; a [dot] after the label says there is something new behind it. */
@Composable
fun MenuItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    dot: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val neutral = LauncherTheme.neutral
    val ink = if (focused) focusInk else neutral.onSurface
    val corner by animateDpAsState(if (focused) MenuItemTokens.FocusCorner else MenuItemTokens.RestCorner, LauncherMotion.settle(), label = "corner")
    val fill = when {
        focused -> focusFill
        selected -> neutral.surfaceContainerHigh
        else -> neutral.surfaceContainerHigh.copy(alpha = 0f)
    }
    FlatSurface(
        onClick = onClick,
        shape = RoundedCornerShape(corner),
        container = fill,
        content = ink,
        interactionSource = interaction,
        modifier = modifier.width(MenuItemTokens.Width).height(MenuItemTokens.Height),
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = MenuItemTokens.PaddingHorizontal),
            horizontalArrangement = Arrangement.spacedBy(MenuItemTokens.Gap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(MenuItemTokens.IconSize))
            // A long one, as some are in German, takes two lines.
            val style = MaterialTheme.typography.labelLarge.copy(lineHeight = MenuItemTokens.LabelLineHeight)
            Text(label, style = style, color = ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (dot) {
                val dot = Modifier.offset(x = MenuItemTokens.DotGap - MenuItemTokens.Gap).size(MenuItemTokens.DotSize)
                Box(dot.background(ink, CircleShape).testTag(DOT_TAG))
            }
        }
    }
}
