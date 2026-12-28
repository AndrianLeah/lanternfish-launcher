package io.github.andrianleah.lanternfish.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import io.github.andrianleah.lanternfish.core.color.Hue

/** The tone of this hue as a colour to draw with. */
fun Hue.color(lightness: Float, strong: Float = 1f): Color = Color(tone(lightness, strong).value)

/**
 * An app's (or a photo's) colours, as Material 3 makes a colour scheme from one colour: the roles below are tones of
 * its [hue], the same in every style of the home, and every other role is the launcher's own ([NeutralColorScheme]).
 * Draw an app inside [AppTheme], and read its roles from `MaterialTheme.colorScheme`.
 */
@Immutable
data class AppColorScheme(val hue: Hue) {
    val colors: ColorScheme = NeutralColorScheme.copy(
        primary = hue.color(0.84f),
        onPrimary = hue.color(0.2f, 0.5f),
        primaryContainer = hue.color(0.25f, 0.42f),
        onPrimaryContainer = hue.color(0.93f, 0.3f),
        primaryFixed = hue.color(0.88f, 0.7f),
        surface = hue.color(0.17f, 0.38f),
        surfaceContainerHigh = hue.color(0.235f, 0.5f),
        onSurface = hue.color(0.95f, 0.2f),
        secondaryContainer = hue.color(0.34f, 0.6f),
        onSecondaryContainer = hue.color(0.93f, 0.35f),
    )

    /** The app's shape on a tile at rest, and on a tile in focus: no Material 3 role is a shape on a container. */
    val shapeAtRest: Color = hue.color(0.42f, 0.7f)
    val shapeInFocus: Color = hue.color(0.73f, 1.12f)

    /** The title of a settings section drawn in these colours. */
    val heading: Color = hue.color(0.9f, 0.5f)

    companion object {
        /** An app with no colour of its own, or one not read yet. */
        val Grey = AppColorScheme(Hue.Grey)

        /** The launcher's own colour, for the settings. */
        val Own = AppColorScheme(Hue(0.0487f, -0.1205f))

        /** What the launcher says of itself: About in the settings, and a report. */
        val About = AppColorScheme(Hue(0.1158f, 0.059f))
    }
}

/** The app whose colours the content is drawn in; null outside any [AppTheme]. */
val LocalAppColorScheme = compositionLocalOf<AppColorScheme?> { null }

/** Draws [content] in [scheme]'s colours: its roles in `MaterialTheme.colorScheme`, the launcher's own in [LauncherTheme.neutral]. */
@Composable
fun AppTheme(scheme: AppColorScheme, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalAppColorScheme provides scheme) {
        MaterialTheme(colorScheme = scheme.colors, content = content)
    }
}
