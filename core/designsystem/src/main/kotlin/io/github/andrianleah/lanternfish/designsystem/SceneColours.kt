package io.github.andrianleah.lanternfish.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.graphics.Color

/** The colours of a scene that takes them from what it shows, an app or a photo, each on its way to the next one's. */
class SceneColours internal constructor(
    val night: State<Color>,
    val nightShape: State<Color>,
    val solid: State<Color>,
    val solidShape: State<Color>,
    val ink: State<Color>,
    val title: State<Color>,
    val label: State<Color>,
    val onLabel: State<Color>,
)

/** The scene's colours from [tones]; when those change, they move to the new ones as [fade] says. */
@Composable
fun sceneColours(tones: AppColorScheme, fade: AnimationSpec<Color>): SceneColours {
    @Composable
    fun to(color: Color) = animateColorAsState(color, fade, label = "scene")
    val colors = tones.colors
    return SceneColours(
        night = to(colors.surface),
        nightShape = to(colors.surfaceContainerHigh),
        solid = to(colors.primary),
        solidShape = to(tones.shapeInFocus),
        ink = to(colors.onPrimary),
        title = to(colors.onSurface),
        label = to(colors.secondaryContainer),
        onLabel = to(colors.onSecondaryContainer),
    )
}
