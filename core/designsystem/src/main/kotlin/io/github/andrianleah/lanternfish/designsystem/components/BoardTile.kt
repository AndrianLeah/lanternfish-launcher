package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.core.settings.TileSize
import io.github.andrianleah.lanternfish.designsystem.AppColorScheme
import io.github.andrianleah.lanternfish.designsystem.LauncherColors
import io.github.andrianleah.lanternfish.designsystem.LauncherMotion
import io.github.andrianleah.lanternfish.designsystem.LauncherType

/** The room a tile's name has, in every size the tile takes as the focus moves. */
internal object TileName {
    val Start = 46.dp
    val Bottom = 42.dp
    val LargeWidth = 410.dp
    val LargeHeight = 122.dp
    val WideWidth = 232.dp
}

/** Where a tile's shape is, and how large: always clear of the name, above it on a large tile and beside it on a wide one. */
internal class ShapeSpot(val centre: Offset, val radius: Float) {
    companion object {
        fun of(size: TileSize, tile: Size, focused: Boolean, density: Float): ShapeSpot {
            val w = tile.width
            val h = tile.height
            return when (size) {
                TileSize.LARGE -> if (focused) minOf(h * 0.305f, w * 0.43f).let { ShapeSpot(Offset(w - it * 1.1f, h * 0.325f), it) }
                else minOf(h * 0.26f, w * 0.38f).let { ShapeSpot(Offset(w - it * 1.2f, h * 0.35f), it) }
                TileSize.WIDE -> if (focused) ShapeSpot(Offset(w - h * 0.4f, h * 0.54f), h * 0.46f)
                else ShapeSpot(Offset(w - 116f * density, h / 2), 80f * density)
                TileSize.SMALL -> if (focused) ShapeSpot(Offset(w / 2, h * 0.41f), h * 0.27f)
                else ShapeSpot(Offset(w / 2, h / 2), 78f * density)
            }
        }
    }
}

/**
 * An app on the board, filling whatever place it is given: at rest in a dark tone of its colour, [open] a solid block.
 * A large tile has its name under the icon, a wide one beside it, and a small one shows it only when open. The name is
 * never over the icon's shape.
 */
@Composable
fun BoardTile(
    name: String,
    icon: IconSource,
    tones: AppColorScheme,
    size: TileSize,
    open: Boolean,
    moving: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    shapeKey: String = name,
) {
    val on = open || moving
    val colour = animateFloatAsState(if (on) 1f else 0f, LauncherMotion.settle(), label = "colour")
    val swell = animateFloatAsState(if (on) 1f else 0f, LauncherMotion.swell(), label = "swell")
    val turn = rememberSlowTurn(on, APP_SHAPE_TURN)
    val shape = rememberAppShape(shapeKey)
    val art = rememberIconArt(icon)
    val ink = { lerp(tones.dimText, tones.ink, colour.value) }
    FlatSurface(
        onClick = onClick,
        onLongClick = onLongClick,
        shape = RectangleShape,
        container = Color.Transparent,
        content = tones.ink,
        interactionSource = remember { MutableInteractionSource() },
        modifier = modifier.semantics { contentDescription = name },
    ) {
        Box(Modifier.fillMaxSize().roundTile(if (size == TileSize.SMALL) 100.dp else 84.dp, atRest = 60.dp, on = swell)) {
            Spacer(
                Modifier.fillMaxSize().drawBehind {
                    val p = colour.value
                    drawRect(lerp(tones.dim, tones.solid, p))
                    val rest = ShapeSpot.of(size, this.size, focused = false, density)
                    val focus = ShapeSpot.of(size, this.size, focused = true, density)
                    val centre = androidx.compose.ui.geometry.lerp(rest.centre, focus.centre, p)
                    val radius = lerp(rest.radius, focus.radius, swell.value)
                    val shapeColor = lerp(tones.dimShape, tones.solidShape, p)
                    with(shape) { drawShape(centre, radius, turn(), shapeColor) }
                    with(art) { drawIcon(centre, radius * 0.88f, lerp(tones.dimIcon, tones.ink, p), shapeColor) }
                },
            )
            when (size) {
                TileSize.LARGE -> FittingText(
                    name,
                    LauncherType.TileName,
                    width = TileName.LargeWidth,
                    height = TileName.LargeHeight,
                    smallest = 34.sp,
                    color = ink,
                    modifier = Modifier.fillMaxSize().wrapContentSize(Alignment.BottomStart, unbounded = true)
                        .padding(start = TileName.Start, bottom = TileName.Bottom),
                )
                TileSize.WIDE -> FittingText(
                    name,
                    LauncherType.TileName.copy(fontSize = 62.sp),
                    width = TileName.WideWidth,
                    smallest = 30.sp,
                    color = ink,
                    modifier = Modifier.fillMaxSize().wrapContentSize(Alignment.CenterStart, unbounded = true).padding(start = TileName.Start),
                )
                TileSize.SMALL -> SmallName(name, { tones.ink }, colour)
            }
            if (moving) MovingRing(if (size == TileSize.SMALL) 100.dp else 84.dp, tones.title)
        }
    }
}

/** A small tile's name, which comes in under the icon as the tile opens. */
@Composable
private fun SmallName(name: String, color: () -> Color, on: State<Float>) {
    // At rest it is not there at all: the tile is too small for it.
    val shows by remember(on) { derivedStateOf { on.value > 0.4f } }
    if (!shows) return
    Box(Modifier.fillMaxSize().fading({ on.value * 2f - 1f })) {
        Text(
            name,
            style = LauncherType.Chip,
            color = color(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxSize().wrapContentSize(Alignment.BottomCenter).padding(start = 28.dp, end = 28.dp, bottom = 34.dp),
        )
    }
}

/**
 * One of the launcher's own tiles, All apps or Settings: grey at rest, white when [focused], where its [label] shows. A
 * [dot] says there is something new behind it.
 */
@Composable
fun BoardButton(icon: ImageVector, label: String, focused: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, dot: Boolean = false) {
    val on = animateFloatAsState(if (focused) 1f else 0f, LauncherMotion.settle(), label = "colour")
    val shape = rememberAppShape(label)
    val art = rememberIconArt(remember(icon) { IconSource.Glyph(icon) })
    FlatSurface(
        onClick = onClick,
        shape = RectangleShape,
        container = Color.Transparent,
        content = LauncherColors.FocusOnSurface,
        interactionSource = remember { MutableInteractionSource() },
        modifier = modifier.semantics { contentDescription = label },
    ) {
        Box(Modifier.fillMaxSize().roundTile(100.dp, atRest = 60.dp, on = on)) {
            Spacer(
                Modifier.fillMaxSize().drawBehind {
                    val p = on.value
                    drawRect(lerp(LauncherColors.Tile, LauncherColors.FocusSurface, p))
                    val at = Offset(size.width / 2, lerp(size.height / 2, size.height * 0.41f, p))
                    with(shape) { drawShape(at, lerp(78.dp.toPx(), size.height * 0.27f, p), 0f, lerp(LauncherColors.TileShape, LauncherColors.FocusShape, p)) }
                    with(art) { drawIcon(at, 64.dp.toPx(), lerp(LauncherColors.ContentIcon, LauncherColors.FocusOnSurface, p), Color.Black) }
                    if (dot) drawCircle(lerp(LauncherColors.ContentPrimary, LauncherColors.FocusOnSurface, p), 10.dp.toPx(), at + Offset(44.dp.toPx(), -44.dp.toPx()))
                },
            )
            SmallName(label, { LauncherColors.FocusOnSurface }, on)
            if (dot) Spacer(Modifier.testTag(DOT_TAG))
        }
    }
}

/** The Add tile of the board, as large as what is left of it: [tall] when that is more than a row. */
@Composable
fun BoardAdd(label: String, focused: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, tall: Boolean = false) {
    val on = animateFloatAsState(if (focused) 1f else 0f, LauncherMotion.settle(), label = "colour")
    FlatSurface(
        onClick = onClick,
        shape = RectangleShape,
        container = Color.Transparent,
        content = LauncherColors.FocusOnSurface,
        interactionSource = remember { MutableInteractionSource() },
        modifier = modifier.semantics { contentDescription = label },
    ) {
        Box(Modifier.fillMaxSize().roundTile(100.dp, atRest = 60.dp, on = on)) {
            AddArt(on, Modifier.fillMaxSize(), radius = 62.dp, large = tall) { p -> Offset(size.width / 2, size.height / 2 - 28.dp.toPx() * p) }
            SmallName(label, { if (tall) LauncherColors.ContentPrimary else LauncherColors.FocusOnSurface }, on)
        }
    }
}
