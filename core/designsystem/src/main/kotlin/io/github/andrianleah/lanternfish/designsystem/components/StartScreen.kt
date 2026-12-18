package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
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
 * [motion] is the picture's time and [opening] how far the home is open, both as [StartTimeline] has them. They are
 * read while drawing, so a new frame of the start redraws this screen and composes nothing.
 */
@Composable
fun StartScreen(motion: () -> Float, opening: () -> Float, modifier: Modifier = Modifier) {
    val background = LauncherTheme.neutral.background.toArgb()
    val renderer = remember(background) { ConfluenzaRenderer(background) }
    Spacer(
        modifier
            .fillMaxSize()
            .testTag(START_SCREEN_TAG)
            .drawBehind {
                drawIntoCanvas { renderer.draw(it.nativeCanvas, size.width, size.height, motion(), opening()) }
            },
    )
}
