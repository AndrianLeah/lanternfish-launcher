package io.github.andrianleah.lanternfish.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import io.github.andrianleah.lanternfish.core.color.Hue

/** The tone of this hue as a colour to draw with. */
fun Hue.color(lightness: Float, strong: Float = 1f): Color = Color(tone(lightness, strong).value)

/** The tones an app's, or a photo's, [hue] is used in: each one for one thing, the same in every style of the home. */
@Immutable
data class AppTones(val hue: Hue) {
    /** A tile at rest, the shape on it, and the icon on that. */
    val dim = hue.color(0.25f, 0.42f)
    val dimShape = hue.color(0.42f, 0.7f)
    val dimIcon = hue.color(0.88f, 0.7f)
    val dimText = hue.color(0.93f, 0.3f)

    /** The focused tile, a solid block: the shape on it, and what is written on both. */
    val solid = hue.color(0.84f)
    val solidShape = hue.color(0.73f, 1.12f)
    val ink = hue.color(0.2f, 0.5f)

    /** A screen of the colour: the dark behind it all, a large shape on that, the title, and small labels. */
    val night = hue.color(0.17f, 0.38f)
    val nightShape = hue.color(0.235f, 0.5f)
    val title = hue.color(0.95f, 0.2f)
    val label = hue.color(0.34f, 0.6f)
    val onLabel = hue.color(0.93f, 0.35f)

    companion object {
        /** An app with no colour of its own, or one not read yet. */
        val Grey = AppTones(Hue.Grey)

        /** The launcher's own colour, for the settings. */
        val Own = AppTones(Hue(0.0487f, -0.1205f))
    }
}
