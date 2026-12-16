package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.material3.MaterialTheme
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
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme

/** The one action of a [PickerSheet] that offers no choices. */
@Composable
fun SheetButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val neutral = LauncherTheme.neutral
    val ink = if (focused) focusInk else neutral.onSurface
    val corner by animateDpAsState(if (focused) SheetButtonTokens.FocusCorner else SheetButtonTokens.RestCorner, LauncherMotion.settle(), label = "corner")
    FlatSurface(
        onClick = onClick,
        shape = RoundedCornerShape(corner),
        container = if (focused) focusFill else neutral.surfaceContainerHighest,
        content = ink,
        interactionSource = interaction,
        modifier = modifier.size(SheetButtonTokens.Width, SheetButtonTokens.Height),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.Center).fillMaxWidth().padding(horizontal = SheetButtonTokens.PaddingHorizontal),
        )
    }
}

/** How much of something is done, [fraction] from 0 to 1, across a sheet. */
@Composable
fun ProgressBar(fraction: Float, modifier: Modifier = Modifier) {
    val done = fraction.coerceIn(0f, 1f)
    val neutral = LauncherTheme.neutral
    Box(
        modifier
            .width(SheetButtonTokens.Width)
            .height(SheetButtonTokens.ProgressHeight)
            .background(neutral.surfaceContainerHigh, CircleShape)
            .semantics { progressBarRangeInfo = ProgressBarRangeInfo(done, 0f..1f) },
    ) {
        Box(Modifier.fillMaxWidth(done).fillMaxHeight().background(neutral.onSurface, CircleShape))
    }
}
