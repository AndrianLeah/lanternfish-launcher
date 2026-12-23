package io.github.andrianleah.lanternfish.core.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import io.github.andrianleah.lanternfish.designsystem.components.AppMenu
import io.github.andrianleah.lanternfish.designsystem.components.IconSource

/**
 * An [AppMenu] of [itemCount] items, each taking the [WrapFocus.item] of its index. It takes focus on the first
 * item and keeps D-pad focus inside, wrapping from one end to the other. With [onBack], Back calls it.
 */
@Composable
fun FocusTrappedMenu(
    title: String,
    icon: IconSource,
    itemCount: Int,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    items: @Composable ColumnScope.(focus: WrapFocus) -> Unit,
) {
    val focus = rememberWrapFocus(itemCount)
    LaunchedEffect(Unit) { focus.requestFocus(0) }
    BackHandler(enabled = onBack != null) { onBack?.invoke() }
    AppMenu(
        title = title,
        icon = icon,
        modifier = modifier.keepsDpadFocus(),
    ) { items(focus) }
}

/**
 * A full-screen layer that draws [menu] where [place] puts it: it gets the menu's size and the
 * layer's, and returns the menu's top-left. The screens fill the window, so root coordinates of
 * an anchor are this layer's own.
 */
@Composable
fun MenuOverlay(place: Density.(menu: IntSize, layer: IntSize) -> IntOffset, menu: @Composable () -> Unit) {
    Layout(menu, Modifier.fillMaxSize()) { measurables, constraints ->
        val placeable = measurables.first().measure(Constraints())
        layout(constraints.maxWidth, constraints.maxHeight) {
            val at = place(IntSize(placeable.width, placeable.height), IntSize(constraints.maxWidth, constraints.maxHeight))
            placeable.place(at)
        }
    }
}
