package io.github.andrianleah.lanternfish.designsystem

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MotionScheme

/** Material 3 Expressive's springs: `defaultSpatialSpec()` moves and resizes, `defaultEffectsSpec()` fades colours. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val LauncherMotionScheme: MotionScheme = MotionScheme.expressive()

/** The launcher's own springs, which no Material 3 Expressive spec matches. */
object LauncherMotion {
    /** A little overshoot, like cubic-bezier(.3,1.12,.6,1). */
    fun <T> spring(): SpringSpec<T> = spring(dampingRatio = 0.8f, stiffness = 380f)

    /** The same pace with no overshoot: for a shape's morph, which must never pass its target. */
    fun <T> settle(): SpringSpec<T> = spring(dampingRatio = 1f, stiffness = 380f)

    /** A shape that swells as its tile takes the focus: it goes a little past, and comes back. */
    fun <T> swell(): SpringSpec<T> = spring(dampingRatio = 0.62f, stiffness = 210f)

    const val COLOR_FADE_MS = 250
    const val BACKGROUND_FADE_MS = 600
}
