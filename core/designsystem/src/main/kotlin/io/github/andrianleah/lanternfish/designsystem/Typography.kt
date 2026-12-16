package io.github.andrianleah.lanternfish.designsystem

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Typography
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlin.math.min

/** The launcher's two typefaces: Bricolage Grotesque for names, digits and titles, Rethink Sans for the rest. */
internal object LauncherFonts {
    /**
     * Without the only Cyrillic letters it came with, Я and я, both drawn as the capital: in Russian, every other letter
     * is the system font's, and so are these.
     */
    private val RethinkSans = FontFamily(
        Font(R.font.rethink_sans_medium, FontWeight.Medium),
        Font(R.font.rethink_sans_semibold, FontWeight.SemiBold),
        Font(R.font.rethink_sans_bold, FontWeight.Bold),
    )

    /** One variable font; each style gets its own family so weight and optical size are fixed. */
    private fun bricolage(weight: Int, size: Float) = FontFamily(
        Font(
            R.font.bricolage_grotesque,
            weight = FontWeight(weight),
            variationSettings = FontVariation.Settings(
                FontVariation.weight(weight),
                FontVariation.Setting("opsz", min(size, 96f)),
            ),
        ),
    )

    fun display(weight: Int, size: Float, lineHeight: TextUnit, tracking: Float) = TextStyle(
        fontFamily = bricolage(weight, size),
        fontWeight = FontWeight(weight),
        fontSize = size.sp,
        lineHeight = lineHeight,
        letterSpacing = tracking.sp,
    )

    fun text(weight: FontWeight, size: Float) = TextStyle(
        fontFamily = RethinkSans,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = TextUnit.Unspecified,
        letterSpacing = 0.sp,
        // The font joins more than fi and fl: "(1)" becomes a number in a circle, and "R>" its maker's logo.
        fontFeatureSettings = "\"liga\" 0",
    )

    /** Tight titles: the display weight, a line as tall as the size, and the launcher's tracking. */
    fun title(weight: Int, size: Float) = display(weight, size, 1.em, 0f).copy(letterSpacing = (-0.035).em)
}

private fun plain(size: Float) = LauncherFonts.text(FontWeight.Medium, size)

private fun emphasized(size: Float) = LauncherFonts.text(FontWeight.SemiBold, size)

/**
 * Material 3 Expressive's type scale, doubled for the 1920 grid. The roles the launcher uses carry its own faces,
 * weights and tracking; the others keep M3E's doubled sizes in Rethink Sans.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
val LauncherTypography: Typography = Typography(
    displayLarge = plain(114f),
    displayMedium = plain(90f),
    displaySmall = plain(72f),
    headlineLarge = plain(64f),
    headlineMedium = plain(56f),
    headlineSmall = plain(48f),
    titleLarge = plain(44f),
    // The date under the clock, on the home and on the screensavers.
    titleMedium = plain(32f),
    titleSmall = plain(28f),
    // A setting's label.
    bodyLarge = plain(32f),
    // Dates and small values.
    bodyMedium = plain(28f),
    // Descriptions and secondary lines.
    bodySmall = plain(24f),
    // A menu's items and the sheets' buttons.
    labelLarge = plain(28f),
    labelMedium = plain(24f),
    // A tile's name in All apps.
    labelSmall = plain(22f),
    displayLargeEmphasized = emphasized(114f),
    // The settings' title.
    displayMediumEmphasized = LauncherFonts.title(800, 90f),
    displaySmallEmphasized = emphasized(72f),
    // The clock on the stage.
    headlineLargeEmphasized = LauncherFonts.title(800, 64f),
    headlineMediumEmphasized = emphasized(56f),
    headlineSmallEmphasized = emphasized(48f),
    // A section's title in the settings and in the sheets.
    titleLargeEmphasized = LauncherFonts.display(700, 44f, TextUnit.Unspecified, -1f),
    titleMediumEmphasized = emphasized(32f),
    titleSmallEmphasized = emphasized(28f),
    bodyLargeEmphasized = emphasized(32f),
    bodyMediumEmphasized = emphasized(28f),
    bodySmallEmphasized = emphasized(24f),
    // Chips: "Last used", "Move", a photo's month.
    labelLargeEmphasized = emphasized(28f),
    // The toolbar's labels.
    labelMediumEmphasized = emphasized(24f),
    labelSmallEmphasized = emphasized(22f),
)

/** The launcher's own type, larger than any Material 3 role: the names on the home and the digits of the clocks. */
object HeroType {
    /** The name on a block, a tile and the stage: they shrink to fit, and the line height with them. */
    val StageName = LauncherFonts.display(800, 212f, 0.84.em, 0f).copy(letterSpacing = (-0.035).em)
    val Clock = LauncherFonts.title(800, 124f)
    val BlockName = LauncherFonts.display(800, 104f, 0.9.em, 0f).copy(letterSpacing = (-0.035).em)
    val TileName = LauncherFonts.display(800, 96f, 0.9.em, 0f).copy(letterSpacing = (-0.035).em)
    val TileNameWide = TileName.copy(fontSize = 62.sp)

    /**
     * The hour over the minutes, as large as the tile or the screen lets them. They are close, but none touches the next:
     * any closer, and two straight sides such as those of 17 meet with a hairline between them.
     */
    val Digits = LauncherFonts.display(800, 220f, 0.8.em, 0f).copy(letterSpacing = (-0.012).em)
    val NightDigits = LauncherFonts.display(600, 250f, 1.em, 0f).copy(letterSpacing = (-0.02).em)

    /** How tall the digits themselves are, for a size of 1. */
    const val DIGIT_HEIGHT = 0.67f
}

/** Text that stands on the home's background: a soft shadow keeps it readable over a photo, and is nothing on black. */
fun TextStyle.overBackground() = copy(shadow = Shadow(Color.Black.copy(alpha = 0.85f), blurRadius = 14f))
