package io.github.andrianleah.lanternfish.designsystem

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em

/** The launcher's styles by where they are used; they give way to [LauncherTypography] and [HeroType]. */
object LauncherType {
    val Clock = LauncherFonts.display(800, 124f, 1.em, 0f).copy(letterSpacing = (-0.035).em)
    val SaverDate = LauncherFonts.text(FontWeight.Medium, 36f)
    val HomeDate = LauncherFonts.text(FontWeight.Medium, 30f)
    val SectionTitle = LauncherFonts.display(700, 44f, TextUnit.Unspecified, -1f)
    val SettingsTitle = LauncherFonts.display(800, 88f, 1.em, 0f).copy(letterSpacing = (-0.035).em)

    /** The name on a block, a tile and the stage: they shrink to fit, and the line height with them. */
    val BlockName = LauncherFonts.display(800, 104f, 0.9.em, 0f).copy(letterSpacing = (-0.035).em)
    val StageName = LauncherFonts.display(800, 212f, 0.84.em, 0f).copy(letterSpacing = (-0.035).em)
    val TileName = LauncherFonts.display(800, 96f, 0.9.em, 0f).copy(letterSpacing = (-0.035).em)
    val StageClock = LauncherFonts.display(800, 64f, 1.em, 0f).copy(letterSpacing = (-0.035).em)

    /**
     * The hour over the minutes, as large as the tile or the screen lets them. They are close, but none touches the next:
     * any closer, and two straight sides such as those of 17 meet with a hairline between them.
     */
    val Digits = LauncherFonts.display(800, 220f, 0.8.em, 0f).copy(letterSpacing = (-0.012).em)
    val NightDigits = LauncherFonts.display(600, 250f, 1.em, 0f).copy(letterSpacing = (-0.02).em)

    /** How tall the digits themselves are, for a size of 1. */
    const val DIGIT_HEIGHT = 0.67f
    val Chip = LauncherFonts.text(FontWeight.SemiBold, 26f)
    val Date = LauncherFonts.text(FontWeight.Medium, 26f)
    val Secondary = LauncherFonts.text(FontWeight.Medium, 24f)
    val Menu = LauncherFonts.text(FontWeight.Medium, 26f)
    val Row = LauncherFonts.text(FontWeight.Medium, 30f)
    val Toolbar = LauncherFonts.text(FontWeight.SemiBold, 23f)
    val Tile = LauncherFonts.text(FontWeight.Medium, 22f)
}
