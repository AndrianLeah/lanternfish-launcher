package io.github.andrianleah.lanternfish.designsystem.components

import android.content.Context
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import io.github.andrianleah.lanternfish.designsystem.R
import io.github.andrianleah.lanternfish.designsystem.components.StartScreenTokens as T
import kotlin.math.max
import kotlin.math.roundToInt

const val START_SCREEN_TAG = "start"

/**
 * What shows while the home loads. First a still: black with the launcher's name, the picture Android's starting window
 * shows while the process starts, so the one becomes the other unseen. Once the home is ready under it, Confluenza:
 * the name fades as two beams cross the screen and fold into Marea, which opens the home through a shape that grows
 * from its belly. The home lies under this screen and shows through the hole.
 *
 * [frame] is read while drawing, so a new frame of the start redraws this screen and composes nothing. The screen
 * has a layer of its own, with no buffer: a new frame records only its picture, not the home under it. The beams are
 * drawn in a [FishLayer], at no more than 1080p, and the name over them at the screen's own resolution.
 */
@Composable
fun StartScreen(frame: StartFrame, modifier: Modifier = Modifier) {
    val background = LauncherTheme.neutral.background.toArgb()
    val renderer = remember(background) { ConfluenzaRenderer(background) }
    val context = LocalContext.current
    val name = remember(context) { StartName(context) }
    val fish = remember { FishLayer() }
    DisposableEffect(fish) { onDispose { fish.release() } }
    Spacer(
        modifier
            .fillMaxSize()
            .testTag(START_SCREEN_TAG)
            .graphicsLayer()
            .drawBehind {
                drawIntoCanvas {
                    val canvas = it.nativeCanvas
                    if (frame.begun) {
                        fish.draw(canvas, size.width, size.height, renderer, frame.motion, frame.opening)
                    } else {
                        // The still, fading out by the colour's own alpha: no layer, so the home under it costs nothing more.
                        canvas.drawColor(withAlpha(background, frame.cover))
                    }
                    name.draw(canvas, size.width, size.height, frame.name)
                }
            },
    )
}

/**
 * What the start shows on a frame, as [StartTimeline] has it: whether the motion has [begun] (until then the still),
 * [motion], the picture's time in seconds, [opening], how far the home is open, [name], how much of the name shows,
 * and [cover], how much of the still's black does: all of it, but as a start without the motion fades out. Plain
 * values, read on every frame without boxing.
 */
interface StartFrame {
    val begun: Boolean
    val motion: Float
    val opening: Float
    val name: Float
    val cover: Float get() = 1f
}

/** [argb] with its alpha times [alpha] (1 to 0). */
private fun withAlpha(argb: Int, alpha: Float): Int {
    val a = ((argb ushr ALPHA_SHIFT) * alpha.coerceIn(0f, 1f)).roundToInt()
    return (argb and RGB) or (a shl ALPHA_SHIFT)
}

private const val ALPHA_SHIFT = 24
private const val RGB = 0x00FFFFFF

/**
 * The launcher's name, bottom right on the picture: the drawable the starting window shows too (`start_name`, made
 * from `design/marea/start-name.svg`), placed on the picture's space as the beams are, which covers the canvas.
 */
internal class StartName(context: Context) {
    private val words: Drawable = checkNotNull(context.getDrawable(R.drawable.start_name)).mutate()

    /** Draws the name on a [width] × [height] canvas, [shown] of it (1 to 0); nothing once it is gone. */
    fun draw(canvas: Canvas, width: Float, height: Float, shown: Float) {
        if (shown <= 0f || width <= 0f || height <= 0f) return
        val scale = max(width / T.SCREEN_WIDTH, height / T.SCREEN_HEIGHT)
        val left = (width - T.SCREEN_WIDTH * scale) / 2f
        val top = (height - T.SCREEN_HEIGHT * scale) / 2f
        words.setBounds(
            (left + T.NAME_LEFT * scale).roundToInt(),
            (top + T.NAME_TOP * scale).roundToInt(),
            (left + T.NAME_RIGHT * scale).roundToInt(),
            (top + T.NAME_BOTTOM * scale).roundToInt(),
        )
        words.alpha = (shown.coerceAtMost(1f) * OPAQUE).roundToInt()
        words.draw(canvas)
    }

    private companion object {
        const val OPAQUE = 255
    }
}
