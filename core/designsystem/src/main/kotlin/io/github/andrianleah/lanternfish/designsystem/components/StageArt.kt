package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import io.github.andrianleah.lanternfish.core.icons.IconSource
import kotlinx.coroutines.launch

/**
 * The picture of the stage: an app's [icon] on its shape, as tall as the screen, over a larger one that turns the other
 * way. When the app changes, the shape becomes the next one's and its icon springs in. The colours are read as they are
 * drawn.
 */
@Composable
fun StageArt(
    icon: IconSource,
    shapeKey: String,
    night: () -> Color,
    nightShape: () -> Color,
    solid: () -> Color,
    ink: () -> Color,
    modifier: Modifier = Modifier,
) {
    val art = rememberIconArt(icon, large = StageArtTokens.IconSize)
    val shape = remember { LiveShape(ShapeTable.indexFor(shapeKey)) }
    val swell = remember { Animatable(1f) }
    val arrival = remember { Animatable(1f) }
    val turn = rememberSlowTurn(running = true, STAGE_TURN)
    val first = remember { booleanArrayOf(true) }
    LaunchedEffect(shapeKey) {
        // The app the stage opens on is simply there.
        if (first[0]) {
            first[0] = false
            return@LaunchedEffect
        }
        launch { shape.become(ShapeTable.indexFor(shapeKey)) }
        launch {
            arrival.snapTo(0f)
            arrival.animateTo(1f, StageArtTokens.Arrival)
        }
        swell.snapTo(0.92f)
        swell.animateTo(1f, StageArtTokens.Swell, initialVelocity = 1.5f)
    }
    Spacer(
        modifier.drawBehind {
            val centre = Offset(StageArtTokens.Centre.x.toPx(), StageArtTokens.Centre.y.toPx())
            val grown = swell.value
            drawRect(night())
            with(shape) {
                drawShape(centre, StageArtTokens.OuterShapeRadius.toPx() * grown, -0.6f * turn(), nightShape())
                drawShape(centre, StageArtTokens.InnerShapeRadius.toPx() * grown, turn(), solid())
            }
            with(art) { drawIcon(centre, StageArtTokens.IconSize.toPx() * arrival.value.coerceAtLeast(0f), ink(), solid()) }
        },
    )
}

/** In radians a second: the light of the stage never stays in one place, and the eye hardly sees it move. */
private const val STAGE_TURN = 0.07f
