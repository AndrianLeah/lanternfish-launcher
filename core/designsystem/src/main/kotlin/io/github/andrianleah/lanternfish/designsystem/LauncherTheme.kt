package io.github.andrianleah.lanternfish.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme as TvMaterialTheme
import androidx.tv.material3.darkColorScheme as tvDarkColorScheme
import io.github.andrianleah.lanternfish.core.screen.ScreenGrid

/**
 * Makes 1 dp = 1 sp = 1 design px on a 1920 px wide screen, whatever the real resolution, and gives the content the
 * launcher's tokens: Material 3 Expressive's colour roles, type scale, shapes and motion. The width comes from the
 * configuration, so a size change the activity handles itself recomposes with the new density.
 */
// The width is needed in the very first composition, before the window has a measured size to read.
@Suppress("ConfigurationScreenWidthHeight")
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LauncherTheme(content: @Composable () -> Unit) {
    // Under a host that draws at the display's resolution, the grid is laid out across the display.
    val widthPx = LocalConfiguration.current.screenWidthDp * LocalDensity.current.density * LocalDisplayScale.current
    val tvScheme = tvDarkColorScheme(
        background = NeutralColorScheme.background,
        surface = NeutralColorScheme.surface,
        onBackground = NeutralColorScheme.onBackground,
        onSurface = NeutralColorScheme.onSurface,
    )
    CompositionLocalProvider(LocalDensity provides Density(widthPx / ScreenGrid.WIDTH, fontScale = 1f)) {
        MaterialExpressiveTheme(
            colorScheme = NeutralColorScheme,
            motionScheme = LauncherMotionScheme,
            shapes = LauncherShapes,
            typography = LauncherTypography,
        ) {
            TvMaterialTheme(colorScheme = tvScheme) {
                CompositionLocalProvider(LocalContentColor provides NeutralColorScheme.onSurface, content = content)
            }
        }
    }
}

/** The launcher's own colours, the same inside an [AppTheme], where `MaterialTheme.colorScheme` is the app's. */
object LauncherTheme {
    val neutral: ColorScheme
        @Composable @ReadOnlyComposable
        get() = NeutralColorScheme
}
