package io.github.andrianleah.lanternfish.feature.screensaver

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.andrianleah.lanternfish.designsystem.CornerTokens

/** The album: photos in tiles that rearrange themselves, and the clock in one of them. */
internal object AlbumSaverTokens {
    /** A tile's corners, unless it is a pill. */
    val TileCorner = CornerTokens.ExtraLargeIncreased

    /** The shape in the held tile stays this far inside it. */
    val ShapeInset = 18.dp

    /** The digits in the clock's tile, stacked in a tall one and on a line in a wide one, and the date under them. */
    val TallDigitsStart = 34.dp
    val WideDigitsStart = 60.dp
    val TallDigitsTop = 50.dp
    val WideDigitsLift = 24.dp
    val TallDateStart = 40.dp
    val WideDateStart = 68.dp
    val TallDateBottom = 68.dp
    val WideDateBottom = 70.dp

    /** The digits grow or shrink to the clock's next tile. */
    val DigitsSpring: SpringSpec<Float> = spring(dampingRatio = 0.7f, stiffness = 70f)

    /** Each tile goes at its own pace: the later ones a little faster. */
    fun tileSpring(index: Int): SpringSpec<Float> = spring(dampingRatio = 0.68f, stiffness = 75f + 6f * index)
}

/** The opening: a photo opens through the app's shape, with the time on a badge and the date beside it. */
internal object OpeningSaverTokens {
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
    val ShapeRadius = 520.dp
    val FrameHalfWidth = 820.dp
    val FrameHalfHeight = 560.dp

    /** With each photo the window crosses to the other side, its shape turns on and swells back. */
    val Crossing: SpringSpec<Float> = spring(dampingRatio = 0.8f, stiffness = 40f)
    val Turn: SpringSpec<Float> = spring(dampingRatio = 0.7f, stiffness = 60f)
    val Swell: SpringSpec<Float> = spring(dampingRatio = 0.55f, stiffness = 70f)
}
