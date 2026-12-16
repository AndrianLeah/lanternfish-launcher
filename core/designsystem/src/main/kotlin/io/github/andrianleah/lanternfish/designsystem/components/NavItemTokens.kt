package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.andrianleah.lanternfish.designsystem.CornerTokens

/** A section of the settings' sidebar: square-ish at rest, a pill when selected or in focus. */
internal object NavItemTokens {
    val Width = 430.dp
    val Height = 92.dp
    val RestCorner = CornerTokens.Medium
    val FocusCorner = Height / 2
    val PaddingStart = 16.dp
    val PaddingEnd = 24.dp
    val Gap = 24.dp
    val BadgeSize = 58.dp

    /** Two lines of a long name fit the item. */
    val LabelLineHeight = 33.sp

    /** The dot that says something is new, this far after the name. */
    val DotSize = 12.dp
    val DotGap = 14.dp
}
