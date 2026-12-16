package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.andrianleah.lanternfish.designsystem.CornerTokens

/** An app's long-press menu: its icon and name on top, then the actions. */
internal object AppMenuTokens {
    val Width = 492.dp
    val Corner = CornerTokens.Large
    val Padding = 16.dp
    val ItemGap = 4.dp

    /** Its shadow on whatever is under it. */
    val ShadowRadius = 64.dp
    val ShadowOffset = DpOffset(0.dp, 24.dp)
    const val SHADOW_ALPHA = 0.8f

    /** The header: 68 high, so its 40 icon keeps 12 above it and 16 under it. */
    val HeaderHeight = 68.dp
    val HeaderPaddingHorizontal = 24.dp
    val HeaderPaddingTop = 12.dp
    val HeaderPaddingBottom = 16.dp
    val HeaderIconSize = 40.dp
    val HeaderGap = 16.dp
}

/** One line of a menu or of the settings' sidebar: square-ish at rest, a pill in focus. */
internal object MenuItemTokens {
    val Width = 460.dp
    val Height = 70.dp
    val RestCorner = CornerTokens.Medium
    val FocusCorner = Height / 2
    val PaddingHorizontal = 24.dp
    val Gap = 16.dp
    val IconSize = 32.dp

    /** Two lines of a long label fit the row. */
    val LabelLineHeight = 29.sp

    /** The dot that says something is new, this far after the label. */
    val DotSize = 10.dp
    val DotGap = 12.dp
}
