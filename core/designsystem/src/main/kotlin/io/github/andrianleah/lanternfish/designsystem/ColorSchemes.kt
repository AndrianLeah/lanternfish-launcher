package io.github.andrianleah.lanternfish.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

/**
 * The launcher's own colours as Material 3 colour roles: black for the OLED, greys for its surfaces and the near-white
 * that marks focus. The launcher is dark only.
 */
val NeutralColorScheme: ColorScheme = darkColorScheme(
    background = Color(0xFF000000),
    onBackground = Color(0xFFEDEDF0),
    surface = Color(0xFF000000),
    onSurface = Color(0xFFEDEDF0),
    onSurfaceVariant = Color(0xFF8E8E96),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF141416),
    surfaceContainer = Color(0xFF1A1A1E),
    surfaceContainerHigh = Color(0xFF26262A),
    surfaceContainerHighest = Color(0xFF2E2E34),
    inverseSurface = Color(0xFFEDEDF0),
    inverseOnSurface = Color(0xFF111113),
    scrim = Color(0xFF000000),
)

/** The launcher's colours that are no Material 3 role: what its own tiles and toolbar draw with. */
object ComponentColors {
    /** An icon on one of the launcher's own tiles, at rest. */
    val TileIcon = Color(0xFFB4B4BC)

    /** The toolbar's icons and the values on the settings' rows. */
    val ToolbarIcon = Color(0xFFA8A8B0)

    /** The shape on a focused tile of the launcher's own, which is white. */
    val FocusShape = Color(0xFFD2D2D8)
}
