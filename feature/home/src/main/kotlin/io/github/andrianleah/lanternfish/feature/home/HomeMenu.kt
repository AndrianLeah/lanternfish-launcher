package io.github.andrianleah.lanternfish.feature.home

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
import io.github.andrianleah.lanternfish.designsystem.Dimens
import io.github.andrianleah.lanternfish.designsystem.components.MenuItem
import kotlin.math.roundToInt
import io.github.andrianleah.lanternfish.designsystem.R as DsR

/** Space between the menu's bottom and the top of the row. */
private val MenuGap = 32.dp

/**
 * The menu of a home card: Move, Remove from home, App info. It takes focus on its first item,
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
) {
    FocusTrappedMenu(card.label, card.icon, itemCount = 3, modifier = modifier, onBack = onDismiss) { focus ->
        MenuItem(
            icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_move),
            label = stringResource(R.string.home_menu_move),
            onClick = onMove,
            modifier = focus.item(0).testTag(HomeTags.MENU_MOVE),
        )
        MenuItem(
            icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_remove),
            label = stringResource(R.string.home_menu_remove),
            onClick = onRemove,
            modifier = focus.item(1).testTag(HomeTags.MENU_REMOVE),
        )
        MenuItem(
            icon = ImageVector.vectorResource(DsR.drawable.ic_set_ui_info),
            label = stringResource(R.string.home_menu_info),
            onClick = onInfo,
            modifier = focus.item(2).testTag(HomeTags.MENU_INFO),
        )
    }
}

/** Places a home menu with its left edge at [anchor]'s left and its bottom [MenuGap] above its top. */
@Composable
internal fun HomeMenuOverlay(anchor: Rect, menu: @Composable () -> Unit) {
    MenuOverlay(
        place = { size, layer ->
            val maxX = layer.width - Dimens.Margin.roundToPx() - size.width
            val x = anchor.left.roundToInt().coerceAtMost(maxX).coerceAtLeast(0)
            // Above the card; below it when there is no room above (the grid's top row).
            val above = (anchor.top - MenuGap.toPx()).roundToInt() - size.height
            val y = if (above >= 0) above else (anchor.bottom + MenuGap.toPx()).roundToInt().coerceAtMost(layer.height - size.height)
            IntOffset(x, y.coerceAtLeast(0))
        },
        menu = menu,
    )
}
