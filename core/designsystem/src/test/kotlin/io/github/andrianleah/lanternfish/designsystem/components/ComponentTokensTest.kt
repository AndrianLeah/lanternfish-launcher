package io.github.andrianleah.lanternfish.designsystem.components

import io.github.andrianleah.lanternfish.designsystem.CornerTokens
import io.github.andrianleah.lanternfish.designsystem.LayoutTokens
import org.junit.Assert.assertEquals
import org.junit.Test

/** The components' own tokens: their corners on the M3E scale, and a pill always half its height. */
class ComponentTokensTest {
    @Test
    fun homePillsStayRound() {
        assertEquals(ToolbarTokens.Height / 2, ToolbarTokens.FocusCorner)
        assertEquals(BlockCardTokens.RestWidth / 2, BlockCardTokens.RestCorner)
    }

    @Test
    fun homeCornersAreOnTheScale() {
        assertEquals(CornerTokens.ExtraLargeIncreased, BlockCardTokens.OpenCorner)
        assertEquals(CornerTokens.ExtraLargeIncreased, BoardTileTokens.RestCorner)
        assertEquals(CornerTokens.ExtraExtraLarge, BoardTileTokens.FocusCorner)
        assertEquals(CornerTokens.ExtraExtraLarge, BoardTileTokens.SmallFocusCorner)
        assertEquals(LayoutTokens.ConnectedGap, ToolbarTokens.PairGap)
    }
}
