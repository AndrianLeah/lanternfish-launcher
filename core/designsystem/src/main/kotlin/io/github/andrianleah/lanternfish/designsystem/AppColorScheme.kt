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

    @Deprecated("Use colors.primaryContainer", ReplaceWith("colors.primaryContainer"))
    val dim: Color get() = colors.primaryContainer

    @Deprecated("Use shapeAtRest", ReplaceWith("shapeAtRest"))
    val dimShape: Color get() = shapeAtRest

    @Deprecated("Use colors.primaryFixed", ReplaceWith("colors.primaryFixed"))
    val dimIcon: Color get() = colors.primaryFixed

    @Deprecated("Use colors.onPrimaryContainer", ReplaceWith("colors.onPrimaryContainer"))
    val dimText: Color get() = colors.onPrimaryContainer

    @Deprecated("Use colors.primary", ReplaceWith("colors.primary"))
    val solid: Color get() = colors.primary

    @Deprecated("Use shapeInFocus", ReplaceWith("shapeInFocus"))
    val solidShape: Color get() = shapeInFocus

    @Deprecated("Use colors.onPrimary", ReplaceWith("colors.onPrimary"))
    val ink: Color get() = colors.onPrimary

    @Deprecated("Use colors.surface", ReplaceWith("colors.surface"))
    val night: Color get() = colors.surface

    @Deprecated("Use colors.surfaceContainerHigh", ReplaceWith("colors.surfaceContainerHigh"))
    val nightShape: Color get() = colors.surfaceContainerHigh

    @Deprecated("Use colors.onSurface", ReplaceWith("colors.onSurface"))
    val title: Color get() = colors.onSurface

    @Deprecated("Use colors.secondaryContainer", ReplaceWith("colors.secondaryContainer"))
    val label: Color get() = colors.secondaryContainer

    @Deprecated("Use colors.onSecondaryContainer", ReplaceWith("colors.onSecondaryContainer"))
    val onLabel: Color get() = colors.onSecondaryContainer

    companion object {
        /** An app with no colour of its own, or one not read yet. */
        val Grey = AppColorScheme(Hue.Grey)

        /** The launcher's own colour, for the settings. */
        val Own = AppColorScheme(Hue(0.0487f, -0.1205f))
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
