package io.github.andrianleah.lanternfish.designsystem.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.designsystem.LauncherColors
import io.github.andrianleah.lanternfish.designsystem.LauncherMotion
import io.github.andrianleah.lanternfish.designsystem.LauncherType
import io.github.andrianleah.lanternfish.designsystem.R
import io.github.andrianleah.lanternfish.designsystem.stateOnMenu
import io.github.andrianleah.lanternfish.designsystem.stateToolbarItem

private val SheetShape = RoundedCornerShape(topStart = 32.dp, bottomStart = 32.dp)

/** A full-screen overlay with a side sheet of choices. Back closes it. */
@Composable
fun PickerSheet(
    title: String,
    description: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    var shown by remember { mutableStateOf(false) }
    var hasFocus by remember { mutableStateOf(false) }
    val requester = remember { FocusRequester() }
    val slide by animateDpAsState(if (shown) 0.dp else 620.dp, LauncherMotion.spring(), label = "slide")
    // Back arrives on the activity's dispatcher, as a key or, from Android 16, as a callback only.
    BackHandler(onBack = onDismiss)
    LaunchedEffect(Unit) {
        shown = true
        // Keep D-pad focus inside the sheet when its content has no focused item yet.
        if (!hasFocus) requester.requestFocus()
    }
    Box(
        Modifier
            .fillMaxSize()
            .onFocusChanged { hasFocus = it.hasFocus }
            .focusGroup()
            .background(Color.Black.copy(alpha = 0.6f)),
    ) {
        // Takes focus when the content has none, so that D-pad keys never reach the screen under the sheet. It is a
        // sibling of the content, not the sheet's own focus target: with a focusable ancestor, a row (a tv Surface)
        // swallows the key down of Back, and Back then never reaches the dispatcher as a key.
        Spacer(Modifier.focusRequester(requester).focusable())
        Column(
            Modifier
                .align(Alignment.CenterEnd)
                .offset { IntOffset(slide.roundToPx(), 0) }
                .width(620.dp)
                .fillMaxHeight()
                .dropShadow(SheetShape, Shadow(radius = 80.dp, color = Color.Black.copy(alpha = 0.8f), offset = DpOffset((-24).dp, 0.dp)))
                .background(LauncherColors.SurfaceContainerHigh, SheetShape)
                .padding(start = 40.dp, top = 96.dp, end = 40.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title, style = LauncherType.SectionTitle, color = LauncherColors.ContentPrimary)
            Text(description, style = LauncherType.Secondary, color = LauncherColors.ContentSecondary)
            Spacer(Modifier.height(20.dp))
            content()
        }
    }
}

/** One option of a picker: a radio and its label. */
@Composable
fun ChoiceRow(label: String, checked: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    SheetRow(onClick, modifier) { ink ->
        Canvas(Modifier.size(28.dp)) {
            val ring = 2.5.dp.toPx()
            drawCircle(ink, radius = (size.minDimension - ring) / 2, style = Stroke(ring))
            if (checked) drawCircle(ink, radius = 6.dp.toPx())
        }
        Text(label, style = LauncherType.Menu, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** A folder that opens onto what is in it: its name, and how many there are in all. */
@Composable
fun OpenRow(label: String, count: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    SheetRow(onClick, modifier) { ink ->
        Icon(
            ImageVector.vectorResource(R.drawable.ic_set_ui_folder),
            contentDescription = null,
            tint = ink,
            modifier = Modifier.size(28.dp),
        )
        Text(
            label,
            style = LauncherType.Menu,
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(count.toString(), style = LauncherType.Secondary, color = ink, maxLines = 1)
        Icon(
            ImageVector.vectorResource(R.drawable.ic_set_ui_chevron),
            contentDescription = null,
            tint = ink,
            modifier = Modifier.size(28.dp),
        )
    }
}

@Composable
private fun SheetRow(onClick: () -> Unit, modifier: Modifier, content: @Composable RowScope.(ink: Color) -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val ink = if (focused) focusInk else LauncherColors.ContentPrimary
    val corner by animateDpAsState(if (focused) 37.dp else 20.dp, LauncherMotion.settle(), label = "corner")
    FlatSurface(
        onClick = onClick,
        shape = RoundedCornerShape(corner),
        container = if (focused) focusFill else LauncherColors.SurfaceContainerHigh,
        content = ink,
        interactionSource = interaction,
        modifier = modifier.size(540.dp, 74.dp),
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            content(ink)
        }
    }
}
