package io.github.andrianleah.lanternfish.designsystem.components

import io.github.andrianleah.lanternfish.designsystem.LauncherMotion
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.designsystem.LauncherColors
import io.github.andrianleah.lanternfish.designsystem.LauncherType
import io.github.andrianleah.lanternfish.designsystem.stateOnMenu

/** The one action of a [PickerSheet] that offers no choices. */
@Composable
fun SheetButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val ink = if (focused) focusInk else LauncherColors.ContentPrimary
    val corner by animateDpAsState(if (focused) 37.dp else 20.dp, LauncherMotion.settle(), label = "corner")
    FlatSurface(
        onClick = onClick,
        shape = RoundedCornerShape(corner),
        container = if (focused) focusFill else LauncherColors.TileShape,
        content = ink,
        interactionSource = interaction,
        modifier = modifier.size(540.dp, 74.dp),
    ) {
        Text(
            label,
            style = LauncherType.Menu,
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = 24.dp),
        )
    }
}

/** How much of something is done, [fraction] from 0 to 1, across a sheet. */
@Composable
fun ProgressBar(fraction: Float, modifier: Modifier = Modifier) {
    val done = fraction.coerceIn(0f, 1f)
    Box(
        modifier
            .width(540.dp)
            .height(8.dp)
            .background(LauncherColors.SurfaceShape, CircleShape)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(done, 0f..1f) },
    ) {
        Box(Modifier.fillMaxWidth(done).fillMaxHeight().background(LauncherColors.ContentPrimary, CircleShape))
    }
}
