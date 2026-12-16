package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.designsystem.AppColorScheme
import io.github.andrianleah.lanternfish.designsystem.LauncherColors
import io.github.andrianleah.lanternfish.designsystem.LauncherMotion
import io.github.andrianleah.lanternfish.designsystem.LauncherType
import io.github.andrianleah.lanternfish.designsystem.R
import kotlin.math.roundToInt

/** A block's sizes, for keeping the open one whole on screen before it has finished opening. */
val BlockHeight = 400.dp
val BlockClosedWidth = 150.dp
val BlockOpenWidth = 744.dp
val BlockAddOpenWidth = 380.dp

/** Where the shape of an open block is, and the room its name has: the two never touch, however the shape is turned. */
internal object BlockShape {
    val FromRight = 148.dp
    val Radius = 228.dp
    val NameStart = 48.dp
    val NameWidth = BlockOpenWidth - FromRight - Radius - NameStart - NameGap
}

/** What stays free between a name and the shape beside it. */
internal val NameGap = 28.dp

/** How fast a focused app's shape turns, in radians a second: a turn takes a minute, and no light stays in one place. */
internal const val APP_SHAPE_TURN = 0.11f

/**
 * An app on the home's row of blocks: at rest a narrow tile in a dark tone of the app's colour, its icon on the app's
 * shape; [open], a wide solid block with the shape cut large, the app's name and [lastUsed]. A [moving] one is open,
 * with an outline.
 */
@Composable
fun BlockCard(
    name: String,
    lastUsed: String?,
    icon: IconSource,
    tones: AppColorScheme,
    open: Boolean,
    moving: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    shapeKey: String = name,
) {
    val on = open || moving
    // No overshoot: the block after a closing one rides its edge, and a bounce would make the row wobble.
    val width = animateFloatAsState(if (on) 1f else 0f, LauncherMotion.settle(), label = "width")
    val swell = animateFloatAsState(if (on) 1f else 0f, LauncherMotion.swell(), label = "swell")
    val turn = rememberSlowTurn(on, APP_SHAPE_TURN)
    val shape = rememberAppShape(shapeKey)
    val art = rememberIconArt(icon)
    val written by remember { derivedStateOf { width.value > 0.3f } }
    FlatSurface(
        onClick = onClick,
        onLongClick = onLongClick,
        shape = RectangleShape,
        container = Color.Transparent,
        content = tones.ink,
        interactionSource = remember { MutableInteractionSource() },
        modifier = modifier.semantics { contentDescription = name }.between(BlockClosedWidth, BlockOpenWidth, BlockHeight, width),
    ) {
        Box(Modifier.fillMaxSize().roundTile(60.dp, atRest = 75.dp, on = width)) {
            Spacer(
                Modifier.fillMaxSize().drawBehind {
                    val p = width.value
                    val s = swell.value
                    drawRect(lerp(tones.dim, tones.solid, p))
                    val centre = Offset(
                        lerp(size.width / 2, size.width - BlockShape.FromRight.toPx(), p),
                        size.height / 2,
                    )
                    val shapeColor = lerp(tones.dimShape, tones.solidShape, p)
                    with(shape) { drawShape(centre, lerp(54.dp.toPx(), BlockShape.Radius.toPx(), s), turn(), shapeColor) }
                    with(art) { drawIcon(centre, lerp(54.dp.toPx(), 190.dp.toPx(), s), lerp(tones.dimIcon, tones.ink, p), shapeColor) }
                },
            )
            if (written) {
                Box(Modifier.fillMaxSize().fading({ width.value * 2f - 1f })) {
                    val detail = if (moving) stringResource(R.string.app_card_moving) else lastUsed
                    if (detail != null) {
                        Chip(
                            detail,
                            tones.solidShape,
                            tones.ink,
                            Modifier.fillMaxSize().wrapContentSize(Alignment.TopStart, unbounded = true).offset(46.dp, 44.dp),
                        )
                    }
                    FittingText(
                        text = name,
                        style = LauncherType.BlockName,
                        width = BlockShape.NameWidth,
                        smallest = 34.sp,
                        color = { tones.ink },
                        modifier = Modifier.fillMaxSize().wrapContentSize(Alignment.BottomStart, unbounded = true).padding(start = BlockShape.NameStart, bottom = 42.dp),
                    )
                }
            }
            if (moving) MovingRing(60.dp, tones.title)
        }
    }
}

/** The empty place at the end of the row: a plus on a shape, which opens into a button with its [label] on focus. */
@Composable
fun BlockAdd(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val on = animateFloatAsState(if (focused) 1f else 0f, LauncherMotion.settle(), label = "width")
    FlatSurface(
        onClick = onClick,
        shape = RectangleShape,
        container = Color.Transparent,
        content = LauncherColors.FocusOnSurface,
        interactionSource = interaction,
        modifier = modifier.semantics { contentDescription = label }.between(BlockClosedWidth, BlockAddOpenWidth, BlockHeight, on),
    ) {
        Box(Modifier.fillMaxSize().roundTile(60.dp, atRest = 75.dp, on = on)) {
            AddArt(on, Modifier.fillMaxSize()) { p -> Offset(size.width / 2, size.height / 2 - 34.dp.toPx() * p) }
            if (focused) {
                Text(
                    label,
                    style = LauncherType.Chip,
                    color = LauncherColors.FocusOnSurface,
                    maxLines = 1,
                    modifier = Modifier.fillMaxSize().wrapContentSize(Alignment.BottomCenter, unbounded = true).padding(bottom = 64.dp)
                        .fading({ on.value }),
                )
            }
        }
    }
}

/**
 * The fill of the Add tiles, with a plus on a shape at [centre]: from dark to white as they take focus, or only the shape
 * when the tile is [large], for so much white is too bright on a dark screen.
 */
@Composable
internal fun AddArt(on: State<Float>, modifier: Modifier, radius: Dp = 54.dp, large: Boolean = false, centre: DrawScope.(on: Float) -> Offset) {
    val plus = ImageVector.vectorResource(R.drawable.ic_set_ui_plus)
    val art = rememberIconArt(remember(plus) { IconSource.Glyph(plus) })
    val shape = rememberAppShape("add")
    Spacer(
        modifier.drawBehind {
            val p = on.value
            drawRect(if (large) LauncherColors.Tile else lerp(LauncherColors.Tile, LauncherColors.FocusSurface, p))
            val at = centre(p)
            val r = radius.toPx() * (1f + (if (large) 1.6f else 0.25f) * p)
            with(shape) { drawShape(at, r, 0f, lerp(LauncherColors.TileShape, if (large) LauncherColors.FocusSurface else LauncherColors.FocusShape, p)) }
            with(art) { drawIcon(at, r * 0.82f, lerp(LauncherColors.ContentIcon, LauncherColors.FocusOnSurface, p), Color.Black) }
        },
    )
}

/** A small label in a pill. */
@Composable
fun Chip(text: String, container: Color, content: Color, modifier: Modifier = Modifier) {
    Text(
        text,
        style = LauncherType.Chip,
        color = content,
        maxLines = 1,
        modifier = modifier
            .drawBehind { drawRoundRect(container, cornerRadius = CornerRadius(size.height / 2)) }
            .padding(horizontal = 26.dp, vertical = 13.dp),
    )
}

/** [closed] wide at 0 and [open] at 1, [height] tall: measured as it is laid out, with nothing composed again. */
internal fun Modifier.between(closed: Dp, open: Dp, height: Dp, on: State<Float>) = layout { measurable, _ ->
    val width = lerp(closed.toPx(), open.toPx(), on.value).roundToInt().coerceAtLeast(0)
    val placeable = measurable.measure(Constraints.fixed(width, height.roundToPx()))
    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
}

/** Cuts a tile to rounded corners: [atRest] at 0, [radius] at 1; a radius past half the tile makes it a pill. */
internal fun Modifier.roundTile(radius: Dp, atRest: Dp, on: State<Float>) = graphicsLayer {
    clip = true
    shape = androidx.compose.foundation.shape.RoundedCornerShape(lerp(atRest.toPx(), radius.toPx(), on.value.coerceIn(0f, 1f)))
}

/** The outline of the tile being moved. */
@Composable
internal fun MovingRing(radius: Dp, color: Color) {
    Spacer(Modifier.fillMaxSize().drawWithContent { ring(radius, color) })
}

private fun ContentDrawScope.ring(radius: Dp, color: Color) {
    val stroke = 7.dp.toPx()
    drawRoundRect(
        color,
        topLeft = Offset(stroke / 2, stroke / 2),
        size = Size(size.width - stroke, size.height - stroke),
        cornerRadius = CornerRadius(radius.toPx() - stroke / 2),
        style = Stroke(stroke),
    )
}
