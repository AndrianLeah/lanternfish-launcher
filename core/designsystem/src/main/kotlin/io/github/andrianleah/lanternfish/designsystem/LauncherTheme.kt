package io.github.andrianleah.lanternfish.designsystem

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme

/**
 * Makes 1 dp = 1 sp = 1 design px on a 1920 px wide screen, whatever the real resolution. The width comes from
 * the configuration, so a size change the activity handles itself recomposes with the new density.
 */
// The width is needed in the very first composition, before the window has a measured size to read.
@Suppress("ConfigurationScreenWidthHeight")
@Composable
fun LauncherTheme(content: @Composable () -> Unit) {
    val widthPx = LocalConfiguration.current.screenWidthDp * LocalDensity.current.density
    val scheme = darkColorScheme(
        background = LauncherColors.Background,
        surface = LauncherColors.Background,
        onBackground = LauncherColors.ContentPrimary,
        onSurface = LauncherColors.ContentPrimary,
    )
    CompositionLocalProvider(LocalDensity provides Density(widthPx / 1920f, fontScale = 1f)) {
        MaterialTheme(colorScheme = scheme) {
            CompositionLocalProvider(LocalContentColor provides LauncherColors.ContentPrimary, content = content)
        }
    }
}
