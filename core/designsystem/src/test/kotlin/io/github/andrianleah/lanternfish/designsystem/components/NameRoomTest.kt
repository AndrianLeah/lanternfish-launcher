package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Dp
import io.github.andrianleah.lanternfish.core.settings.TileSize
import kotlin.math.hypot
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * An app's name is never over its icon's shape, nor against it. The shape is taken as the circle around it, as it turns,
 * and a little larger, as it swells past its size when it takes the focus.
 */
class NameRoomTest {
    private fun ShapeSpot.edge() = Rect(centre, radius * 1.06f)

    private fun assertClear(what: String, name: Rect, shape: ShapeSpot) {
        val circle = shape.edge()
        val x = shape.centre.x.coerceIn(name.left, name.right)
        val y = shape.centre.y.coerceIn(name.top, name.bottom)
        val between = hypot(shape.centre.x - x, shape.centre.y - y) - circle.width / 2
        assertTrue("$what: $between between $name and ${shape.centre} ${shape.radius}", between >= 8f)
    }

    private val Dp.px: Float get() = value

    @Test
    fun onABlock() {
        val right = BlockCardTokens.NameStart.px + BlockCardTokens.NameWidth.px
        assertTrue("$right", right >= 260f)
        val shape = ShapeSpot(Offset(BlockOpenWidth.px - BlockCardTokens.ShapeFromRight.px, BlockHeight.px / 2), BlockCardTokens.OpenShapeRadius.px)
        assertClear("block", Rect(BlockCardTokens.NameStart.px, 0f, right, BlockHeight.px), shape)
    }

    /** In every size a tile takes: at rest beside a focused one, focused, and the tall one of a home with one app. */
    @Test
    fun onEveryTileOfTheBoard() {
        for (width in listOf(500f, 510f, 560f, 620f, 675f)) {
            for (height in listOf(510f, 560f, 624f, 640f, 912f)) {
                val top = height - BoardTileTokens.NameBottom.px - BoardTileTokens.LargeNameHeight.px
                val name = Rect(BoardTileTokens.NameStart.px, top, BoardTileTokens.NameStart.px + BoardTileTokens.LargeNameWidth.px, height - BoardTileTokens.NameBottom.px)
                for (focused in listOf(false, true)) {
                    assertClear("large $width x $height $focused", name, ShapeSpot.of(TileSize.LARGE, Size(width, height), focused, 1f))
                }
            }
            for (height in listOf(249f, 293f, 381f)) {
                val name = Rect(BoardTileTokens.NameStart.px, 0f, BoardTileTokens.NameStart.px + BoardTileTokens.WideNameWidth.px, height)
                val rest = ShapeSpot.of(TileSize.WIDE, Size(width, height), focused = false, 1f)
                assertClear("wide $width x $height", name, rest)
            }
        }
        // A large shape stays inside its tile, also in one that is as tall as the board.
        for (focused in listOf(false, true)) {
            val shape = ShapeSpot.of(TileSize.LARGE, Size(510f, 912f), focused, 1f)
            assertTrue("$focused", shape.centre.x - shape.radius >= 0f && shape.centre.y - shape.radius >= 0f)
        }
        // A focused wide tile has two wide columns and a tall row.
        assertClear("wide, focused", Rect(BoardTileTokens.NameStart.px, 0f, BoardTileTokens.NameStart.px + BoardTileTokens.WideNameWidth.px, 381f), ShapeSpot.of(TileSize.WIDE, Size(675f, 381f), focused = true, 1f))
    }
}
