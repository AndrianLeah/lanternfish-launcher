package io.github.andrianleah.lanternfish.designsystem

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import kotlin.math.min

object LauncherType {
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
    )

    val Clock = display(700, 104f, 104.sp, -3f)
    val AppName = display(700, 64f, 67.2.sp, -2f)
    val ScreenTitle = display(700, 64f, 67.2.sp, -2f)
    val SectionTitle = display(700, 44f, TextUnit.Unspecified, -1f)
    val ScreensaverTime = display(700, 72f, 72.sp, -2f)
    val AmbientClock = display(600, 220f, 220.sp, -8f)
    val Date = text(FontWeight.Medium, 26f)
    val Secondary = text(FontWeight.Medium, 24f)
    val Menu = text(FontWeight.Medium, 26f)
    val Toolbar = text(FontWeight.SemiBold, 23f)
    val Tile = text(FontWeight.Medium, 22f)
}
