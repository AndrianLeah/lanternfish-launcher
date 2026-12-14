package io.github.andrianleah.lanternfish.feature.apps

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.core.data.CatalogApp
import io.github.andrianleah.lanternfish.core.ui.DpadDirections
import io.github.andrianleah.lanternfish.core.ui.LongPressOkGate
import io.github.andrianleah.lanternfish.core.ui.MenuOverlay
import io.github.andrianleah.lanternfish.designsystem.Dimens
import io.github.andrianleah.lanternfish.designsystem.LauncherColors
import io.github.andrianleah.lanternfish.designsystem.LauncherType
import io.github.andrianleah.lanternfish.designsystem.components.GridTile
import kotlinx.coroutines.flow.first
import kotlin.math.min
import kotlin.math.roundToInt

/** Test tags of the grids' focusable parts. */
internal object AppsTags {
    const val MENU = "apps.menu"
    const val MENU_ADD = "apps.menu.add"
    const val MENU_REMOVE = "apps.menu.remove"
    const val MENU_INFO = "apps.menu.info"
    const val MENU_UNINSTALL = "apps.menu.uninstall"
    fun tile(packageName: String) = "apps.tile.$packageName"
}

private const val COLUMNS = 7
private val TileWidth = 204.dp
private val MenuOffsetX = 24.dp
private val MenuOffsetY = 40.dp
private val MenuRightLimit = 1800.dp
private val OkKeys = setOf(Key.DirectionCenter, Key.Enter, Key.NumPadEnter)

/** Which tile has focus, and which one last had it; plain fields, as nothing draws from them. */
private class FocusTracker {
    val longPress = LongPressOkGate()
    var lastKey: String? = null
    var lastIndex = 0
    var focusedKey: String? = null
}

/**
 * The grid shared by All apps and Add to home: title, subtitle and seven columns of
 * tiles. The first tile takes focus on open; when the focused tile leaves the list, focus moves
 * to the tile that took its place, or to the previous one when it was last.
 *
 * With a [menu], a long press on OK opens it beside the tile; Back closes it, and otherwise calls
 * [onBack].
 */
@Composable
internal fun AppGrid(
    title: String,
    subtitle: String,
    items: List<CatalogApp>,
    onClick: (CatalogApp) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    menu: (@Composable (item: CatalogApp, dismiss: () -> Unit) -> Unit)? = null,
) {
    val keys = items.map { it.packageName }
    val gridState = rememberLazyGridState()
    val tracker = remember { FocusTracker() }
    val requesters = remember { HashMap<String, FocusRequester>() }
    fun requester(key: String) = requesters.getOrPut(key) { FocusRequester() }
    val bounds = remember { mutableStateMapOf<String, Rect>() }
    var menuFor by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(keys) {
        bounds.keys.retainAll(keys.toSet())
        requesters.keys.retainAll(keys.toSet())
        if (menuFor !in keys) menuFor = null
        if (keys.isEmpty()) return@LaunchedEffect
        val last = tracker.lastKey
        val index = when {
            last == null -> 0
            last !in keys -> min(tracker.lastIndex, keys.lastIndex)
            else -> return@LaunchedEffect
        }
        val key = keys[index]
        if (gridState.layoutInfo.visibleItemsInfo.none { it.key == key }) gridState.scrollToItem(index)
        snapshotFlow { gridState.layoutInfo.visibleItemsInfo.any { it.key == key } }.first { it }
        requester(key).requestFocus()
    }

    fun dismissMenu() {
        val key = menuFor ?: return
        menuFor = null
        requesters[key]?.requestFocus()
    }

    // The menu first, then the screen; on the dispatcher, so that it works with or without a key event.
    BackHandler { if (menuFor != null) dismissMenu() else onBack() }

    fun onOk(event: KeyEvent): Boolean {
        val key = tracker.focusedKey
        return tracker.longPress.handle(event, canOpen = menu != null && menuFor == null && key != null) { menuFor = key }
    }

    Box(
        modifier
            .fillMaxSize()
            .onPreviewKeyEvent { event ->
                if (event.key in OkKeys) onOk(event) else false
            },
    ) {
        Text(
            title,
            style = LauncherType.ScreenTitle,
            color = LauncherColors.ContentPrimary,
            modifier = Modifier.padding(start = 120.dp, top = 92.dp),
        )
        Text(
            subtitle,
            style = LauncherType.Secondary,
            color = LauncherColors.ContentSecondary,
            modifier = Modifier.padding(start = 122.dp, top = 178.dp),
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(COLUMNS),
            state = gridState,
            modifier = Modifier
                .padding(start = Dimens.Margin, top = 260.dp)
                .width(TileWidth * COLUMNS + Dimens.Gap * (COLUMNS - 1))
                .fillMaxHeight()
                .focusProperties { onExit = { if (menuFor != null && requestedFocusDirection in DpadDirections) cancelFocusChange() } }
                .focusGroup(),
            contentPadding = PaddingValues(bottom = 40.dp),
            horizontalArrangement = Arrangement.spacedBy(Dimens.Gap),
            verticalArrangement = Arrangement.spacedBy(Dimens.Gap),
        ) {
            items(items, key = { it.packageName }) { item ->
                val key = item.packageName
                GridTile(
                    label = item.label,
                    icon = item.icon,
                    onClick = { onClick(item) },
                    onLongClick = { if (menu != null) menuFor = key },
                    modifier = Modifier
                        .focusRequester(requester(key))
                        .onFocusChanged { state ->
                            if (state.isFocused) {
                                tracker.focusedKey = key
                                tracker.lastKey = key
                                tracker.lastIndex = keys.indexOf(key)
                            } else if (tracker.focusedKey == key) {
                                tracker.focusedKey = null
                            }
                        }
                        .testTag(AppsTags.tile(key))
                        .onGloballyPositioned {
                            val box = Rect(it.positionInRoot(), it.size.toSize())
                            if (bounds[key] != box) bounds[key] = box
                        },
                )
            }
        }

        val menuItem = menuFor?.let { key -> items.firstOrNull { it.packageName == key } }
        val anchor = menuFor?.let { bounds[it] }
        if (menu != null && menuItem != null && anchor != null) {
            GridMenuOverlay(anchor) { menu(menuItem, ::dismissMenu) }
        }
    }
}

/** Places a menu at the right of [anchor], 24 beyond it and 40 above its top; at the left past x 1800. */
@Composable
private fun GridMenuOverlay(anchor: Rect, menu: @Composable () -> Unit) {
    MenuOverlay(
        place = { size, layer ->
            val right = anchor.right + MenuOffsetX.toPx()
            val x = if (right + size.width > MenuRightLimit.toPx()) anchor.left - MenuOffsetX.toPx() - size.width else right
            val y = (anchor.top - MenuOffsetY.toPx()).coerceAtMost((layer.height - size.height).toFloat())
            IntOffset(x.roundToInt().coerceAtLeast(0), y.roundToInt().coerceAtLeast(0))
        },
        menu = menu,
    )
}
