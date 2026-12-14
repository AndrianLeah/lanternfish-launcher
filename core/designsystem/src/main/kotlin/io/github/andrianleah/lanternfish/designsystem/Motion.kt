package io.github.andrianleah.lanternfish.designsystem

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring

object LauncherMotion {
    /** A little overshoot, like cubic-bezier(.3,1.12,.6,1). */
    fun <T> spring(): SpringSpec<T> = spring(dampingRatio = 0.8f, stiffness = 380f)

    const val COLOR_FADE_MS = 250
    const val BACKGROUND_FADE_MS = 600
}
