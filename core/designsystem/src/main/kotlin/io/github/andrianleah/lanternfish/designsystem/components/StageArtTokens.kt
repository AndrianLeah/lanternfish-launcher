package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp

/** The stage's art: the app's shape twice, large and turning, and its icon; a new app's arrives with a bounce. */
internal object StageArtTokens {
    val Centre = DpOffset(1400.dp, 430.dp)
    val OuterShapeRadius = 690.dp
    val InnerShapeRadius = 440.dp
    val IconSize = 390.dp
    val Arrival: SpringSpec<Float> = spring(dampingRatio = 0.55f, stiffness = 260f)
    val Swell: SpringSpec<Float> = spring(dampingRatio = 0.5f, stiffness = 150f)
}
