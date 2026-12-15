package io.github.andrianleah.lanternfish.core.apps

import io.github.andrianleah.lanternfish.core.settings.TileSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BoardPlanTest {
    private fun usual(count: Int) = BoardPlan.of(List(count) { null })

    @Test
    fun sixAppsAndTheAddTileFillTheScreen() {
        val plan = usual(6)
        assertEquals(
            listOf(Cell(2, 0, 2, 2), Cell(4, 0, 2, 1), Cell(4, 1, 1, 1), Cell(5, 1, 1, 1), Cell(2, 2, 1, 1), Cell(3, 2, 2, 1)),
            plan.tiles,
        )
        assertEquals(Cell(5, 2, 1, 1), plan.add)
        assertEquals(6, plan.columns)
    }

    @Test
    fun theAddTileTakesWhatIsLeft() {
        assertEquals(Cell(2, 0, 4, 3), usual(0).add)
        assertEquals(Cell(4, 0, 2, 3), usual(1).add)
        assertEquals(Cell(2, 2, 4, 1), usual(4).add)
    }

    /** With any number of apps, there is no hole on the board. */
    @Test
    fun theLastTileGrowsIntoTheRoomLeft() {
        for (count in 0..30) {
            val plan = usual(count)
            val cells = (plan.columns - BoardPlan.HEAD) * BoardPlan.ROWS
            assertEquals("$count apps", cells, (plan.tiles + plan.add).sumOf { it.width * it.height })
        }
        assertEquals(listOf(TileSize.LARGE, TileSize.LARGE), usual(2).sizes)
        assertEquals(listOf(TileSize.LARGE, TileSize.WIDE, TileSize.LARGE), usual(3).sizes)
        assertEquals(Cell(2, 0, 2, 3), usual(1).tiles.single())
    }

    /** A size the user chose is the size it has. */
    @Test
    fun aChosenSizeStays() {
        val plan = BoardPlan.of(listOf(null, TileSize.SMALL))
        assertEquals(listOf(TileSize.LARGE, TileSize.SMALL), plan.sizes)
        assertEquals(Cell(4, 0, 1, 1), plan.tiles[1])
    }

    /** After a full block the Add tile stands on its own; with one more app another block begins, as the first. */
    @Test
    fun moreAppsGoOnToTheRight() {
        assertEquals(Cell(6, 0, 1, 3), usual(7).add)
        assertEquals(7, usual(7).columns)
        val plan = usual(12)
        assertEquals(Cell(6, 0, 2, 2), plan.tiles[7])
        assertEquals(10, plan.columns)
        assertEquals(listOf(0, 0, 0, 1, 1, 2), listOf(0, 2, 5, 6, 9, 10).map(BoardPlan::blockOf))
    }

    @Test
    fun noTwoTilesShareACell() {
        for (sizes in listOf(List(20) { TileSize.entries[it % 3] }, List(9) { TileSize.LARGE }, List(15) { TileSize.WIDE })) {
            val plan = BoardPlan.of(sizes)
            val all = plan.tiles + plan.add + listOf(BoardPlan.CLOCK, BoardPlan.ALL_APPS, BoardPlan.SETTINGS)
            for (i in all.indices) for (j in 0 until i) assertTrue("${all[i]} and ${all[j]}", !all[i].overlaps(all[j]))
            assertTrue(all.all { it.row + it.height <= BoardPlan.ROWS && it.column + it.width <= plan.columns })
        }
    }

    @Test
    fun theDpadGoesToTheNearestTile() {
        val plan = usual(6)
        val cells = plan.tiles + plan.add + BoardPlan.ALL_APPS + BoardPlan.SETTINGS
        fun from(i: Int, dx: Int, dy: Int) = BoardPlan.neighbour(cells, i, dx, dy)
        assertEquals(1, from(0, 1, 0)) // the large one to the wide one
        assertEquals(2, from(1, 0, 1))
        assertEquals(3, from(2, 1, 0))
        assertEquals(6, from(5, 1, 0)) // the Add tile
        assertEquals(8, from(4, -1, 0)) // Settings
        assertEquals(7, from(8, -1, 0))
        assertEquals(null, from(7, -1, 0))
        assertEquals(null, from(0, 0, -1))
    }

    /** Wherever focus is, every other tile can be reached. */
    @Test
    fun everyTileCanBeReached() {
        for (count in 0..24) {
            val plan = usual(count)
            val cells = plan.tiles + plan.add + BoardPlan.ALL_APPS + BoardPlan.SETTINGS
            val seen = hashSetOf(0)
            val next = ArrayDeque(listOf(0))
            while (next.isNotEmpty()) {
                val at = next.removeFirst()
                for ((dx, dy) in listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)) {
                    BoardPlan.neighbour(cells, at, dx, dy)?.let { if (seen.add(it)) next += it }
                }
            }
            assertEquals("$count apps", cells.indices.toSet(), seen)
        }
    }
}
