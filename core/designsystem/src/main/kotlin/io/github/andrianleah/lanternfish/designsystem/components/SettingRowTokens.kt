package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import io.github.andrianleah.lanternfish.designsystem.CornerTokens
import io.github.andrianleah.lanternfish.designsystem.LayoutTokens

/** A row of the settings; the rows of a group are joined, and only the group's outer corners are round. */
internal object SettingRowTokens {
    val Width = 1214.dp
    val Height = 104.dp
    val OuterCorner = CornerTokens.LargeIncreased
    val InnerCorner = CornerTokens.Small
    val FocusCorner = Height / 2
    val GroupGap = LayoutTokens.ConnectedGap
    val PaddingStart = 24.dp
    val PaddingEnd = 32.dp
    val Gap = 24.dp
    val BadgeSize = 64.dp
    val ChevronSize = 32.dp
    val ValueMaxWidth = 640.dp
}

/** A choice with what it does under it, joined and in focus as the rows of the settings are. */
internal object WayOutRowTokens {
    val Size = DpSize(776.dp, 136.dp)
    val PaddingHorizontal = 32.dp
    val TextGap = 4.dp
}

/** The joined options of a segment row: the selected one a pill, the ends round outside. */
internal object SegmentTokens {
    val Height = 68.dp
    val MinWidth = 80.dp
    val Gap = LayoutTokens.ConnectedGap
    val RoundCorner = Height / 2
    val InnerCorner = CornerTokens.Small
    val SelectedPadding = 32.dp
    val Padding = 24.dp
}

/** The switch of a row: a pill, with a thumb that grows as it turns on. */
internal object SwitchTokens {
    val Width = 106.dp
    val Height = 62.dp
    val Corner = Height / 2
    val ThumbOn = 48.dp
    val ThumbOff = 36.dp
    val ThumbOnX = 50.dp
    val ThumbOffX = 13.dp
}

/** A note under a group of rows: an icon and a line or two, in a pill. */
internal object InfoBoxTokens {
    val Corner = CornerTokens.LargeIncreased
    val PaddingHorizontal = 40.dp
    val PaddingVertical = 24.dp
    val Gap = 24.dp
    val IconSize = 32.dp
}
