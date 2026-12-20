package io.github.andrianleah.lanternfish.feature.screensaver

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.andrianleah.lanternfish.core.color.Hue
import io.github.andrianleah.lanternfish.designsystem.CornerTokens
import io.github.andrianleah.lanternfish.designsystem.color

/** Every screensaver: how one scene gives way to the next. */
internal object ScreensaverTokens {
    fun <T> sceneFade(): TweenSpec<T> = tween(900)
}

/** The album: photos in tiles that rearrange themselves, and the clock in one of them. */
internal object AlbumSaverTokens {
    /** A tile's corners, unless it is a pill. */
    val TileCorner = CornerTokens.ExtraLargeIncreased

    /** The shape in the held tile stays this far inside it. */
    val ShapeInset = 18.dp

    /** The long edge a photo is decoded for: the largest tile's, 1330, with the 3 % a photo is drawn over its tile. */
    val PhotoEdge = 1370.dp

    /** The digits in the clock's tile, stacked in a tall one and on a line in a wide one, and the date under them. */
    val TallDigitsStart = 34.dp
    val WideDigitsStart = 60.dp
    val TallDigitsTop = 50.dp
    val WideDigitsLift = 24.dp
    val TallDateStart = 40.dp
    val WideDateStart = 68.dp
    val TallDateBottom = 68.dp
    val WideDateBottom = 70.dp

    /**
     * The digits are measured once at this size and scaled to their tile; in each of the three arrangements they are
     * this large.
     */
    val Digits = 230.sp
    val DigitSizes = listOf(208.dp, 216.dp, 248.dp)

    /** The digits grow or shrink to the clock's next tile. */
    val DigitsSpring: SpringSpec<Float> = spring(dampingRatio = 0.7f, stiffness = 70f)

    /** Each tile goes at its own pace: the later ones a little faster. */
    fun tileSpring(index: Int): SpringSpec<Float> = spring(dampingRatio = 0.68f, stiffness = 75f + 6f * index)
}

/** The opening: a photo opens through the app's shape, with the time on a badge and the date beside it. */
internal object OpeningSaverTokens {
    /** How large the clock is: its shape, and the digits on it. */
    val Badge = 226.dp
    val BadgeDigits = 132.sp

    /** How fast the clock's shape turns, in radians a second. */
    const val BADGE_TURN = 0.06f

    /** How long a photo takes to open over the one before it. */
    const val OPENING_MS = 1_900
    val Opening: TweenSpec<Float> = tween(OPENING_MS, easing = LinearEasing)

    /** The badge's centre, on the left of the screen and on the right: it crosses from one to the other. */
    val BadgeLeft = 292.dp
    val BadgeRight = 1628.dp

    /** Where a portrait on its own starts, and a pair of them. */
    val PortraitStart = 600.dp
    val PairStarts = listOf(220.dp, 980.dp)

    /** The hole the next photo opens through starts this large, when there are captions, and grows this far. */
    val HoleStart = 60.dp
    val HoleReach = 2900.dp

    /** The caption: the date in white over the photo, and the photo's month under it. */
    val Caption = Color.White
    val CaptionSide = 556.dp
    val CaptionBottom = 250.dp
    val CaptionBottomWithChip = 206.dp
    val CaptionGap = 16.dp
    const val CORNER_SHADE_ALPHA = 0.62f

    /** The portraits that come in one by one. */
    val PortraitTop = 60.dp
    val PortraitRise = 60.dp
    val PortraitWidth = 720.dp
    val PortraitHeight = 960.dp
    val PortraitCorner = CornerTokens.ExtraLargeIncreased

    val BadgeDigitsWidth = 420.dp

    /** The badge swells as a photo opens, and crosses the screen to the photo's other side. */
    val BadgeSwell: SpringSpec<Float> = spring(dampingRatio = 0.45f, stiffness = 120f)
    val Crossing: SpringSpec<Float> = spring(dampingRatio = 0.8f, stiffness = 36f)

    /** How far down the screen the badge's centre is, when there are captions. */
    val BadgeY = 806.dp
}

/** The window: a photo in a frame, the clock beside it. */
internal object WindowSaverTokens {
    /** The shape's centre on the left of the screen, and how far it goes to the right. */
    val ShapeLeft = 650.dp
    val ShapeTravel = 620.dp
    val ShapeRadius = 520.dp
    val FrameHalfWidth = 820.dp
    val FrameHalfHeight = 560.dp

    /** With each photo the window crosses to the other side, its shape turns on and swells back. */
    val Crossing: SpringSpec<Float> = spring(dampingRatio = 0.8f, stiffness = 40f)
    val Turn: SpringSpec<Float> = spring(dampingRatio = 0.7f, stiffness = 60f)
    val Swell: SpringSpec<Float> = spring(dampingRatio = 0.55f, stiffness = 70f)

    /** The words beside the shape: from this far right, as the shape is on the left, as far left as it goes right. */
    val WordsRight = 1290.dp
    val WordsTravel = 1178.dp
    val WordsInset = 10.dp

    /** The hour and the minutes as large as the screen is high, and the date and the photo's month under them. */
    val Digits = 430.sp
    val HourTop = 186.dp
    val MinuteTop = HourTop + Digits.value.dp * 0.76f
    val DateTop = 862.dp
    val ChipTop = 932.dp

    /** One photo gives way to the next. */
    val PhotoFade: TweenSpec<Float> = tween(900, easing = LinearEasing)
}

/** The clock on its own at night: warm and dim on black, its seconds going round a shape. */
internal object NightClockTokens {
    private val Ember = Hue(0.045f, 0.0779f)
    val Line = Ember.color(0.24f, 0.8f)
    val Digits = Ember.color(0.5f)
    val Date = Ember.color(0.4f, 0.8f)

    /** How large the shape is, and how thick its line: each of its shapes has room for any time. */
    val Ring = 470.dp
    val Stroke = 16.dp

    /** Where the time and the date are, before the clock drifts. */
    val DigitsTop = 420.dp
    val DateTop = 648.dp

    /** With each minute the clock drifts a little. */
    val Drift: TweenSpec<Float> = tween(4_000)
}
