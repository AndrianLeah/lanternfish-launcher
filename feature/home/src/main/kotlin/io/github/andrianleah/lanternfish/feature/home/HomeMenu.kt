package io.github.andrianleah.lanternfish.feature.home

import io.github.andrianleah.lanternfish.designsystem.LocalAppColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import io.github.andrianleah.lanternfish.core.settings.TileSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.andrianleah.lanternfish.core.ui.FocusTrappedMenu
import io.github.andrianleah.lanternfish.core.ui.MenuOverlay
import io.github.andrianleah.lanternfish.designsystem.components.MenuItem
import kotlin.math.roundToInt
import io.github.andrianleah.lanternfish.designsystem.R as DsR

/** Space between the menu and its app, and between it and the edges of the screen. */
private val MenuGap = 32.dp

/**
 * The menu of a home card: Move, the tile's [size] on the board, Remove from home, App info. It takes focus on its first item,
 * keeps D-pad focus inside, wrapping at its ends, and calls [onDismiss] on Back.
 */
@Composable
internal fun HomeMenu(
    card: HomeCard,
    onMove: () -> Unit,
    onRemove: () -> Unit,
    onInfo: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    size: TileSize? = null,
    onSize: (TileSize) -> Unit = {},
) {
    val after = if (size == null) 1 else 2
    CompositionLocalProvider(LocalAppColorScheme provides card.tones) {
    FocusTrappedMenu(card.label, card.icon, itemCount = after + 2, modifier = modifier, onBack = onDismiss) { focus ->
        MenuItem(
            icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_move),
            label = stringResource(R.string.home_menu_move),
            onClick = onMove,
            modifier = focus.item(0).testTag(HomeTags.MENU_MOVE),
        )
        if (size != null) {
            // OK goes on to the next size, and the board shows it at once behind the menu.
            MenuItem(
                icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_apps),
                label = stringResource(R.string.home_menu_size, stringResource(size.label)),
                onClick = { onSize(TileSize.entries[(size.ordinal + 1) % TileSize.entries.size]) },
                modifier = focus.item(1).testTag(HomeTags.MENU_SIZE),
            )
        }
        MenuItem(
            icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_remove),
            label = stringResource(R.string.home_menu_remove),
            onClick = onRemove,
            modifier = focus.item(after).testTag(HomeTags.MENU_REMOVE),
        )
        MenuItem(
            icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_info),
            label = stringResource(R.string.home_menu_info),
            onClick = onInfo,
            modifier = focus.item(after + 1).testTag(HomeTags.MENU_INFO),
        )
    }
    }
}

private val TileSize.label: Int
    get() = when (this) {
        TileSize.LARGE -> R.string.home_size_large
        TileSize.WIDE -> R.string.home_size_wide
        TileSize.SMALL -> R.string.home_size_small
    }

/**
 * Places a home menu by its app, [anchor]: above it, with their left edges in line, or where there is no room above, as
 * on most of the board, beside it, on the side that has the room. It never covers the app it is for.
 */
@Composable
internal fun HomeMenuOverlay(anchor: Rect, menu: @Composable () -> Unit) {
    MenuOverlay(
        place = { size, layer ->
            val gap = MenuGap.roundToPx()
            val margin = HomeMargin.roundToPx()
            val above = anchor.top.roundToInt() - gap - size.height
            if (above >= 0) {
                return@MenuOverlay IntOffset(anchor.left.roundToInt().coerceAtMost(layer.width - margin - size.width).coerceAtLeast(0), above)
            }
            val right = anchor.right.roundToInt() + gap
            val left = anchor.left.roundToInt() - gap - size.width
            val x = if (right + size.width <= layer.width - margin || left < 0) right.coerceAtMost(layer.width - size.width) else left
            val y = (anchor.center.y - size.height / 2f).roundToInt().coerceIn(gap, (layer.height - gap - size.height).coerceAtLeast(gap))
            IntOffset(x, y)
        },
        menu = menu,
    )
}
