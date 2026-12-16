package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.unit.dp
import io.github.andrianleah.lanternfish.designsystem.CornerTokens
import io.github.andrianleah.lanternfish.designsystem.LayoutTokens

/** The home's toolbar: buttons joined in a pair, round on the outside, which widen into a pill on focus. */
internal object ToolbarTokens {
    val Height = 78.dp
    val IconSize = 30.dp
    val Padding = 24.dp
    val FocusPadding = PaddingValues(start = 24.dp, top = 24.dp, end = 32.dp, bottom = 24.dp)
    val IconLabelGap = 16.dp

    /** Outside and in focus, the corner is half the button: a pill. Towards its neighbour, square-ish. */
    val FocusCorner = Height / 2
    val InnerCorner = CornerTokens.Small
    val PairGap = LayoutTokens.ConnectedGap

    /** The dot over the icon's top right corner, in a ring of the button's own colour. */
    val DotX = 19.dp
    val DotY = (-7).dp
    val DotSize = 18.dp
    val DotRing = 3.dp
}
