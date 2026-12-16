package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.andrianleah.lanternfish.designsystem.CornerTokens

/** The board's tiles: the apps, the launcher's own two and the Add tile. */
internal object BoardTileTokens {
    val RestCorner = CornerTokens.ExtraLargeIncreased
    val FocusCorner = CornerTokens.ExtraExtraLarge

    /** A small tile, and the launcher's own and the Add tile, which are small too. */
    val SmallFocusCorner = CornerTokens.ExtraExtraLarge

    /** The room a tile's name has, in every size the tile takes as the focus moves. */
    val NameStart = 46.dp
    val NameBottom = 42.dp
    val LargeNameWidth = 410.dp
    val LargeNameHeight = 122.dp
    val WideNameWidth = 232.dp
    val LargeNameSmallest = 34.sp
    val WideNameSmallest = 30.sp

    /** A small tile's name, which comes in under the icon as the tile opens. */
    val SmallNamePaddingHorizontal = 28.dp
    val SmallNameBottom = 34.dp

    /** Where the shape of a tile at rest is: a wide tile's this far from its right edge, and how large. */
    val WideRestShapeFromRight = 116.dp
    val WideRestShapeRadius = 80.dp
    val SmallRestShapeRadius = 78.dp

    /** The launcher's own tiles: the glyph, and the dot that says something is new. */
    val ButtonIconSize = 64.dp
    val DotRadius = 10.dp
    val DotOffset = 44.dp

    /** The Add tile's plus on its shape, and how far it rises as the tile opens. */
    val AddShapeRadius = 62.dp
    val AddLift = 28.dp
}
