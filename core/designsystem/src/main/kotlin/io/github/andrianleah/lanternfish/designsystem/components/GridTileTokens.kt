package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.ui.unit.dp
import io.github.andrianleah.lanternfish.designsystem.CornerTokens

/** An app in All apps: its icon on its shape, and its name under it. */
internal object GridTileTokens {
    val Width = 204.dp
    val Height = 196.dp
    val Corner = CornerTokens.LargeIncreased

    /**
     * Two lines of the name need 58 of the 196: 16 above the icon, 8 under it and 16 at the bottom leave them 60, and
     * 8 at the sides leave a name 188 wide.
     */
    val PaddingVertical = 16.dp
    val PaddingHorizontal = 8.dp
    val SpotSize = 96.dp
    val RestShapeRadius = 42.dp
    val FocusShapeRadius = 50.dp
    val IconSize = 50.dp
    val NameGap = 8.dp
}
