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
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.designsystem.LauncherMotion
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import io.github.andrianleah.lanternfish.designsystem.R

private val SheetShape = RoundedCornerShape(topStart = PickerSheetTokens.Corner, bottomStart = PickerSheetTokens.Corner)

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
    val slide by animateDpAsState(if (shown) 0.dp else PickerSheetTokens.Width, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "slide")
    val neutral = LauncherTheme.neutral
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
            .background(neutral.scrim.copy(alpha = PickerSheetTokens.SCRIM_ALPHA)),
    ) {
        // Takes focus when the content has none, so that D-pad keys never reach the screen under the sheet. It is a
        // sibling of the content, not the sheet's own focus target: with a focusable ancestor, a row (a tv Surface)
        // swallows the key down of Back, and Back then never reaches the dispatcher as a key.
        Spacer(Modifier.focusRequester(requester).focusable())
        Column(
            Modifier
                .align(Alignment.CenterEnd)
                .offset { IntOffset(slide.roundToPx(), 0) }
                .width(PickerSheetTokens.Width)
                .fillMaxHeight()
                .dropShadow(
                    SheetShape,
                    Shadow(
                        radius = PickerSheetTokens.ShadowRadius,
                        color = neutral.scrim.copy(alpha = PickerSheetTokens.SHADOW_ALPHA),
                        offset = PickerSheetTokens.ShadowOffset,
                    ),
                )
                .background(neutral.surfaceContainerLow, SheetShape)
                .padding(
                    start = PickerSheetTokens.Padding,
                    top = PickerSheetTokens.PaddingTop,
                    end = PickerSheetTokens.Padding,
                    bottom = PickerSheetTokens.Padding,
                ),
            verticalArrangement = Arrangement.spacedBy(PickerSheetTokens.Gap),
        ) {
            Text(title, style = MaterialTheme.typography.titleLargeEmphasized, color = neutral.onSurface)
            Text(description, style = MaterialTheme.typography.bodySmall, color = neutral.onSurfaceVariant)
            Spacer(Modifier.height(PickerSheetTokens.RowsTop))
            content()
        }
    }
}

/** One option of a picker: a radio and its label. */
@Composable
fun ChoiceRow(label: String, checked: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    SheetRow(onClick, modifier) { ink ->
        Canvas(Modifier.size(ChoiceRowTokens.IconSize)) {
            val ring = ChoiceRowTokens.RadioRing.toPx()
            drawCircle(ink, radius = (size.minDimension - ring) / 2, style = Stroke(ring))
            if (checked) drawCircle(ink, radius = ChoiceRowTokens.RadioDot.toPx())
        }
        Text(label, style = MaterialTheme.typography.labelLarge, color = ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
            modifier = Modifier.size(ChoiceRowTokens.IconSize),
        )
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(count.toString(), style = MaterialTheme.typography.bodySmall, color = ink, maxLines = 1)
        Icon(
            ImageVector.vectorResource(R.drawable.ic_set_ui_chevron),
            contentDescription = null,
            tint = ink,
            modifier = Modifier.size(ChoiceRowTokens.IconSize),
        )
    }
}

@Composable
private fun SheetRow(onClick: () -> Unit, modifier: Modifier, content: @Composable RowScope.(ink: Color) -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val neutral = LauncherTheme.neutral
    val ink = if (focused) focusInk else neutral.onSurface
    val corner by animateDpAsState(if (focused) ChoiceRowTokens.FocusCorner else ChoiceRowTokens.RestCorner, LauncherMotion.settle(), label = "corner")
    FlatSurface(
        onClick = onClick,
        shape = RoundedCornerShape(corner),
        container = if (focused) focusFill else neutral.surfaceContainerLow,
        content = ink,
        interactionSource = interaction,
        modifier = modifier.size(ChoiceRowTokens.Width, ChoiceRowTokens.Height),
    ) {
        // The row's content is centred in its height, as in the design.
        Row(
            Modifier.fillMaxSize().padding(horizontal = ChoiceRowTokens.PaddingHorizontal),
            horizontalArrangement = Arrangement.spacedBy(ChoiceRowTokens.Gap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            content(ink)
        }
    }
}
