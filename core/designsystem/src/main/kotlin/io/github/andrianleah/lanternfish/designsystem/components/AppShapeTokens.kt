package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.Color

/** An app's shape: how it turns into the next one, and what a photo drawn in it is tinted with, which is nothing. */
internal object AppShapeTokens {
    val Morph: SpringSpec<Float> = spring(dampingRatio = 0.55f, stiffness = 120f)
    val Untinted = Color.White

    /** A slow turn moves on every this many frames: 30 times a second at 60 Hz, which looks the same at its speed and costs half. */
    const val SLOW_TURN_FRAMES = 2
}
