package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.designsystem.AppColors
import io.github.andrianleah.lanternfish.designsystem.LauncherColors
import io.github.andrianleah.lanternfish.designsystem.LauncherMotion
import io.github.andrianleah.lanternfish.designsystem.LauncherType
import io.github.andrianleah.lanternfish.designsystem.R

private val TileShape = RoundedCornerShape(40.dp)

/** The square the icon's shape sits in: the circle at rest is smaller, the open shape fills it. */
private val GlyphBox = 140.dp

/**
 * An app on the home grid: its icon in a circle and its name, on up to two lines. The [open] tile (the current one)
 * takes the app's colours, and its icon's circle morphs into the Material 3 Expressive shape that [shapeKey] picks, as
 * on the row's cards. A [moving] tile is open too, with a ring and a glow in the app's colour.
 */
@Composable
fun HomeTile(
    name: String,
    icon: IconSource,
    colors: AppColors,
    open: Boolean,
    moving: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    shapeKey: String = name,
) {
    val interaction = remember { MutableInteractionSource() }
    val on = open || moving
    val shapeSize by animateDpAsState(if (on) GlyphBox else 120.dp, LauncherMotion.settle(), label = "shapeSize")
    val glyphSize by animateDpAsState(if (on) 72.dp else 56.dp, LauncherMotion.settle(), label = "glyphSize")
    val morph = remember(shapeKey) { IconShapes.morphFor(shapeKey) }
    val progress by animateFloatAsState(if (on) 1f else 0f, LauncherMotion.settle(), label = "shapeProgress")
    val fade = tween<Color>(LauncherMotion.COLOR_FADE_MS)
    val shapeColor by animateColorAsState(if (on) colors.shape else LauncherColors.SurfaceShape, fade, label = "shape")
    val glyphColor by animateColorAsState(if (on) colors.onShape else LauncherColors.ContentIcon, fade, label = "glyph")
    val textColor = if (on) colors.text else LauncherColors.ContentPrimary

    var tile = modifier.semantics { contentDescription = name }
    if (moving) {
        tile = tile
            .dropShadow(TileShape, Shadow(radius = 56.dp, color = colors.brand))
            .border(3.dp, colors.shape, TileShape)
    }
    FlatSurface(
        onClick = onClick,
        onLongClick = onLongClick,
        shape = TileShape,
        container = if (on) colors.container else LauncherColors.SurfaceContainer,
        content = textColor,
        interactionSource = interaction,
        modifier = tile,
    ) {
        Column(
            Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(GlyphBox), contentAlignment = Alignment.Center) {
                Box(Modifier.size(shapeSize).background(shapeColor, MorphShape(morph, progress)))
                AppIcon(icon, glyphSize, glyphColor, shapeColor)
            }
            Text(
                text = name,
                color = textColor,
                style = LauncherType.Tile,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

/** The last tile of the home grid: a dashed outline with a plus and its label, filled while focused. */
@Composable
fun AddTile(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val ink by animateColorAsState(
        if (focused) LauncherColors.FocusOnSurface else LauncherColors.ContentSecondary,
        tween(LauncherMotion.COLOR_FADE_MS),
        label = "ink",
    )
    val plus = ImageVector.vectorResource(R.drawable.ic_set_ui_plus)
    FlatSurface(
        onClick = onClick,
        shape = TileShape,
        container = if (focused) LauncherColors.FocusSurface else LauncherColors.FocusSurface.copy(alpha = 0f),
        content = ink,
        interactionSource = interaction,
        modifier = modifier,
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
            Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(GlyphBox), contentAlignment = Alignment.Center) {
                Icon(plus, contentDescription = null, tint = ink, modifier = Modifier.size(56.dp))
            }
            Text(label, style = LauncherType.Tile, color = ink, maxLines = 2, textAlign = TextAlign.Center)
        }
    }
}
