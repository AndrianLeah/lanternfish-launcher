package io.github.andrianleah.lanternfish.feature.home

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.andrianleah.lanternfish.designsystem.LayoutTokens

/** The home in every style: where the clock, the toolbar, the rows and the hints are. */
internal object HomeScreenTokens {
    val ClockTop = 70.dp
    val ToolbarTop = 84.dp

    /** The row of blocks and the dock: their top, and the gap between their items, as the design draws them. */
    val BlocksTop = 584.dp
    val BlocksGap = 14.dp
    val DockTop = 852.dp
    val DockGap = 16.dp

    /** A line of help: a little inside the margin, never wider than this. */
    val HintIndent = 8.dp
    val HintMaxWidth = 1400.dp
    val EmptyHintTop = 500.dp
    val MoveHintTop = 1010.dp

    /** Space between an app's menu and its app, and between it and the edges of the screen. */
    val MenuGap = 32.dp

    /** How far the home's items rise as they come in. */
    val EntranceRise = 70.dp

    /** When the home begins to come in, in seconds after it is ready: the start screen has begun to open it. */
    const val ENTRANCE_AFTER = 0.24f

    /** When the start is over: the home is open and every card is in its place. It has the focus from the beginning. */
    const val STARTED = ENTRANCE_AFTER + Entrance.SECONDS

    /** The start's own clock, in seconds, from the home's first frame to [STARTED]. */
    val Opening: TweenSpec<Float> = tween((STARTED * 1000).toInt(), easing = LinearEasing)
}

/** The stage: the app's name large on the left, its art on the right, the clock and the dock around them. */
internal object StageHomeTokens {
    val NameStart = 14.dp

    /** From the name's start to the stage's shape at its widest (440 around a centre at 1400), with room between them. */
    val NameWidth = 1400.dp - 440.dp - (LayoutTokens.MarginHorizontal + NameStart) - 44.dp
    val NameBottom = 396.dp
    val NameSmallest = 60f

    val ClockStart = 20.dp
    val ClockTop = 88.dp
    val ClockGap = 24.dp
    val DateBottom = 8.dp

    val DetailTop = 722.dp
    val HintWidth = 820.dp

    /** How long the stage takes to turn to the next app's colour. */
    val Fade: TweenSpec<Color> = tween(320)

    /** The next app's name slides in from the side it comes from, as the last one fades out. */
    val NameSlide: SpringSpec<IntOffset> = spring(dampingRatio = 0.75f, stiffness = 260f)
    val NameFadeIn: TweenSpec<Float> = tween(160)
    val NameFadeOut: TweenSpec<Float> = tween(70)
}

/** The board: the apps in a grid of cells between the margins, and the clock in the current app's colour. */
internal object BoardHomeTokens {
    val Top = 84.dp
    val Height = 912.dp
    val Gap = 16.dp
    val ScreenWidth = 1920.dp
    val MoveHintTop = 1012.dp

    val ClockCorner = 64.dp
    val ClockDigitsStart = 44.dp
    val ClockDigitsTop = 58f
    val ClockDateStart = 48.dp
    val ClockDateEnd = 24.dp
    val ClockDateBottom = 40.dp
    val ClockFade: TweenSpec<Color> = tween(400)

    /**
     * The clock's digits are measured once at this size and scaled to the tile: the hour takes this share of its height
     * or width, whichever is less, and the minutes start this far down the size.
     */
    val ClockDigits = 280.sp
    const val CLOCK_HEIGHT_SHARE = 0.46f
    const val CLOCK_WIDTH_SHARE = 0.56f
    const val MINUTE_DROP = 0.78f

    /** How the tiles move as the focus resizes them. */
    fun <T> tileSpring(): SpringSpec<T> = spring(dampingRatio = 0.68f, stiffness = 200f)
}
