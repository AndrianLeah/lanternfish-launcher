package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.andrianleah.lanternfish.designsystem.CornerTokens

/** The blocks of the home's row, and the Add block at its end. */
internal object BlockCardTokens {
    val Height = 400.dp
    val RestWidth = 150.dp
    val OpenWidth = 744.dp
    val AddOpenWidth = 380.dp

    /** At rest a pill; open, a block with Material 3 Expressive's extra-large-increased corners. */
    val RestCorner = RestWidth / 2
    val OpenCorner = CornerTokens.ExtraLargeIncreased

    /** The app's shape: at rest in the middle; open, this far from the right edge and this large. */
    val RestShapeRadius = 54.dp
    val ShapeFromRight = 148.dp
    val OpenShapeRadius = 228.dp
    val OpenIconSize = 190.dp

    /** The name, from the left and bottom edges, and what stays free between it and the shape. */
    val NameStart = 48.dp
    val NameBottom = 42.dp
    val NameGap = 28.dp
    val NameWidth = OpenWidth - ShapeFromRight - OpenShapeRadius - NameStart - NameGap
    val NameSmallest = 34.sp

    /** Where the chip with when the app was last used sits, from the top left corner. */
    val ChipOffset = DpOffset(46.dp, 44.dp)

    /** How far the Add block's plus rises as it opens, and where its label is. */
    val AddLift = 34.dp
    val AddLabelBottom = 64.dp

    /** The outline of a tile being moved, on the row and on the board. */
    val MovingRingWidth = 7.dp
}

/** A small label in a pill. */
internal object ChipTokens {
    val PaddingHorizontal = 24.dp
    val PaddingVertical = 16.dp
}
