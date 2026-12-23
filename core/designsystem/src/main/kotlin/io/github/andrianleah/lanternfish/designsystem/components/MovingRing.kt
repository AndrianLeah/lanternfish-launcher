package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp

/** The outline of the app being moved, over the whole tile, whose corners are [radius]. */
@Composable
internal fun MovingRing(radius: Dp, color: Color) {
    Spacer(Modifier.fillMaxSize().drawBehind { drawMovingRing(radius.toPx(), color) })
}

/** The same outline, inside a drawing of the tile's own. */
internal fun DrawScope.drawMovingRing(radius: Float, color: Color) {
    val stroke = MovingRingTokens.Width.toPx()
    drawRoundRect(
        color,
        topLeft = Offset(stroke / 2, stroke / 2),
        size = Size(size.width - stroke, size.height - stroke),
        cornerRadius = CornerRadius(radius - stroke / 2),
        style = Stroke(stroke),
    )
}
