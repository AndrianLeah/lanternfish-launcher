package io.github.andrianleah.lanternfish.designsystem

import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlin.math.min

object LauncherType {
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

    private fun display(weight: Int, size: Float, lineHeight: TextUnit, tracking: Float) = TextStyle(
        fontFamily = bricolage(weight, size),
        fontWeight = FontWeight(weight),
        fontSize = size.sp,
        lineHeight = lineHeight,
        letterSpacing = tracking.sp,
    )

    private fun text(weight: FontWeight, size: Float) = TextStyle(
        fontFamily = RethinkSans,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = TextUnit.Unspecified,
        letterSpacing = 0.sp,
        // The font joins more than fi and fl: "(1)" becomes a number in a circle, and "R>" its maker's logo.
        fontFeatureSettings = "\"liga\" 0",
    )

    val Clock = display(800, 124f, 1.em, 0f).copy(letterSpacing = (-0.035).em)
    val SaverDate = text(FontWeight.Medium, 36f)
    val HomeDate = text(FontWeight.Medium, 30f)
    val SectionTitle = display(700, 44f, TextUnit.Unspecified, -1f)
    val SettingsTitle = display(800, 88f, 1.em, 0f).copy(letterSpacing = (-0.035).em)

    /** The name on a block, a tile and the stage: they shrink to fit, and the line height with them. */
    val BlockName = display(800, 104f, 0.9.em, 0f).copy(letterSpacing = (-0.035).em)
    val StageName = display(800, 212f, 0.84.em, 0f).copy(letterSpacing = (-0.035).em)
    val TileName = display(800, 96f, 0.9.em, 0f).copy(letterSpacing = (-0.035).em)
    val StageClock = display(800, 64f, 1.em, 0f).copy(letterSpacing = (-0.035).em)

    /**
     * The hour over the minutes, as large as the tile or the screen lets them. They are close, but none touches the next:
     * any closer, and two straight sides such as those of 17 meet with a hairline between them.
     */
    val Digits = display(800, 220f, 0.8.em, 0f).copy(letterSpacing = (-0.012).em)
    val NightDigits = display(600, 250f, 1.em, 0f).copy(letterSpacing = (-0.02).em)

    /** How tall the digits themselves are, for a size of 1. */
    const val DIGIT_HEIGHT = 0.67f
    val Chip = text(FontWeight.SemiBold, 26f)
    val Date = text(FontWeight.Medium, 26f)
    val Secondary = text(FontWeight.Medium, 24f)
    val Menu = text(FontWeight.Medium, 26f)
    val Row = text(FontWeight.Medium, 30f)
    val Toolbar = text(FontWeight.SemiBold, 23f)
    val Tile = text(FontWeight.Medium, 22f)
}

/** Text that stands on the home's background: a soft shadow keeps it readable over a photo, and is nothing on black. */
fun TextStyle.overBackground() = copy(shadow = Shadow(Color.Black.copy(alpha = 0.85f), blurRadius = 14f))
