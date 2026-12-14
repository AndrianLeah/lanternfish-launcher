package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.designsystem.LauncherColors
import io.github.andrianleah.lanternfish.designsystem.LauncherMotion
import io.github.andrianleah.lanternfish.designsystem.LauncherType
import io.github.andrianleah.lanternfish.designsystem.R

private val AddShape = RoundedCornerShape(40.dp)

/** The Add card's width when focused, for keeping it inside the screen's margins as it opens. */
val AddCardOpenWidth = 360.dp

/** The empty slot at the end of the home row: a dashed outline that opens into a button on focus. */
@Composable
fun AddCard(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val width by animateDpAsState(if (focused) AddCardOpenWidth else AppCardClosedWidth, LauncherMotion.settle(), label = "width")
    val ink by animateColorAsState(
        if (focused) LauncherColors.FocusOnSurface else LauncherColors.ContentIcon,
        tween(LauncherMotion.COLOR_FADE_MS),
        label = "ink",
    )
    val plus = ImageVector.vectorResource(R.drawable.ic_set_ui_plus)
    FlatSurface(
        onClick = onClick,
        shape = AddShape,
        container = if (focused) LauncherColors.FocusSurface else LauncherColors.FocusSurface.copy(alpha = 0f),
        content = ink,
        interactionSource = interaction,
        modifier = modifier.width(width).height(360.dp),
    ) {
        if (!focused) {
            Box(
                Modifier.fillMaxSize().drawBehind {
                    val stroke = 2.dp.toPx()
                    drawRoundRect(
                        color = LauncherColors.ContentSecondary,
                        topLeft = Offset(stroke / 2, stroke / 2),
                        size = Size(size.width - stroke, size.height - stroke),
                        cornerRadius = CornerRadius(40.dp.toPx() - stroke / 2),
                        style = Stroke(stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10.dp.toPx(), 5.dp.toPx()))),
                    )
                },
            )
        }
        Column(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(plus, contentDescription = null, tint = ink, modifier = Modifier.size(46.dp))
            if (focused) Text(label, style = LauncherType.Toolbar, color = ink, maxLines = 1)
        }
    }
}
