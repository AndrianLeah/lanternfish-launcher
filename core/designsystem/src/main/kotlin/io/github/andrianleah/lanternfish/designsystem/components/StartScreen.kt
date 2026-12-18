package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme

const val START_SCREEN_TAG = "start"

/**
 * What shows while the home loads, Confluenza: two beams cross the screen and fold into Marea, which swims until the
 * home is ready, then opens it through a shape that grows from its belly. The home lies under this screen and shows
 * through the hole.
 *
 * [frame] is read while drawing, so a new frame of the start redraws this screen and composes nothing. The screen
 * has a layer of its own, with no buffer: a new frame records only its picture, not the home under it.
 */
@Composable
fun StartScreen(frame: StartFrame, modifier: Modifier = Modifier) {
    val background = LauncherTheme.neutral.background.toArgb()
    val renderer = remember(background) { ConfluenzaRenderer(background) }
    Spacer(
        modifier
            .fillMaxSize()
            .testTag(START_SCREEN_TAG)
            .graphicsLayer()
            .drawBehind {
                drawIntoCanvas { renderer.draw(it.nativeCanvas, size.width, size.height, frame.motion, frame.opening) }
            },
    )
}

/**
 * What the start shows on a frame: [motion], the picture's time in seconds, and [opening], how far the home is open,
 * both as [StartTimeline] has them. Plain floats, read on every frame without boxing.
 */
interface StartFrame {
    val motion: Float
    val opening: Float
}
