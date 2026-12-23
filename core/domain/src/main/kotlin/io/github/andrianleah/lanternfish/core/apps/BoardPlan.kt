package io.github.andrianleah.lanternfish.core.apps

import io.github.andrianleah.lanternfish.core.settings.TileSize
import kotlin.math.abs

/** A tile's place on the board, in cells. */
data class Cell(val column: Int, val row: Int, val width: Int, val height: Int) {
    val columns: IntRange get() = column until column + width
    val rows: IntRange get() = row until row + height

    internal fun overlaps(other: Cell) =
        column < other.column + other.width && other.column < column + width && row < other.row + other.height && other.row < row + height
}

/**
 * Where every app's tile goes, in the home's order, and its size, then the Add tile, on a board this many [columns] wide.
 */
data class BoardPlan(val tiles: List<Cell>, val sizes: List<TileSize>, val add: Cell, val columns: Int) {
    companion object {
        const val ROWS = 3

        /** What the screen shows at a time. */
        const val COLUMNS = 6

        /** The first columns, for the clock, All apps and Settings. */
        const val HEAD = 2

        /** The apps come in blocks of this many columns after the [HEAD]: one more block when the last is full. */
        const val BLOCK = COLUMNS - HEAD

        val CLOCK = Cell(0, 0, 2, 2)
        val ALL_APPS = Cell(0, 2, 1, 1)
        val SETTINGS = Cell(1, 2, 1, 1)

        /** Seven tiles of these sizes fill a block. */
        private val Pattern = listOf(
            TileSize.LARGE, TileSize.WIDE, TileSize.SMALL, TileSize.SMALL, TileSize.SMALL, TileSize.WIDE, TileSize.SMALL,
        )

        /** The size of the app at [index] when the user has not chosen one. */
        fun usualSize(index: Int): TileSize = Pattern[index % Pattern.size]

        /** The block [column] is in; the head goes with the first. */
        fun blockOf(column: Int): Int = ((column - HEAD) / BLOCK).coerceAtLeast(0)

        /**
         * Each app's tile in the first place it fits, row by row and block by block: of the size the user [chose], or the
         * usual one for null. There are no holes: in the last block the last tile grows into the room beside it and under
         * it, unless its size was chosen, and the Add tile takes the most that is left.
         */
        fun of(chose: List<TileSize?>): BoardPlan {
            val taken = ArrayList<Cell>()
            val sizes = chose.mapIndexed { i, size -> size ?: usualSize(i) }.toMutableList()
            val tiles = sizes.map { size -> place(size.columns, size.rows, taken).also(taken::add) }.toMutableList()
            val end = tiles.maxOfOrNull { blockOf(it.column) } ?: 0
            val last = tiles.lastOrNull()?.takeIf { chose.last() == null && blockOf(it.column) == end }
            if (last != null) {
                val others = taken.dropLast(1)
                val grown = TileSize.entries.firstOrNull { size ->
                    val cell = last.copy(width = size.columns, height = size.rows)
                    cell.width >= last.width && cell.height >= last.height && inBlock(cell, end) && free(cell, others) && largest(end, others + cell) != null
                }
                if (grown != null) {
                    sizes[sizes.lastIndex] = grown
                    tiles[tiles.lastIndex] = last.copy(width = grown.columns, height = grown.rows)
                    taken[taken.lastIndex] = tiles.last()
                }
            }
            // After a full block it stands at the end on its own, as tall as the board.
            val add = largest(end, taken) ?: Cell(HEAD + (end + 1) * BLOCK, 0, 1, ROWS)
            // A single app in its block, beside the Add tile: it goes down to the edge as that does.
            if (last != null && tiles.count { blockOf(it.column) == end } == 1) {
                val tall = tiles.last().copy(height = ROWS)
                if (free(tall, listOf(add))) tiles[tiles.lastIndex] = tall
            }
            return BoardPlan(tiles, sizes, add, (tiles + add).maxOf { it.column + it.width }.coerceAtLeast(COLUMNS))
        }

        private fun firstColumn(block: Int) = HEAD + block * BLOCK

        private fun inBlock(cell: Cell, block: Int) =
            cell.column >= firstColumn(block) && cell.column + cell.width <= firstColumn(block + 1) && cell.row + cell.height <= ROWS

        private fun free(cell: Cell, taken: List<Cell>) = taken.none(cell::overlaps)

        /** The largest free place in [block], the first of them when there are more; null when it is full. */
        private fun largest(block: Int, taken: List<Cell>): Cell? {
            val all = ArrayList<Cell>()
            for (row in 0 until ROWS) for (column in firstColumn(block) until firstColumn(block + 1)) {
                for (height in 1..ROWS - row) for (width in 1..firstColumn(block + 1) - column) all += Cell(column, row, width, height)
            }
            return all.filter { free(it, taken) }.maxByOrNull { it.width * it.height }
        }

        private fun place(width: Int, height: Int, taken: List<Cell>): Cell {
            var block = 0
            while (true) {
                for (row in 0..ROWS - height) for (column in firstColumn(block)..firstColumn(block + 1) - width) {
                    val cell = Cell(column, row, width, height)
                    if (free(cell, taken)) return cell
                }
                block++
            }
        }

        /**
         * Which of [cells] the D-pad goes to from [from], [dx] or [dy] being the direction: the nearest that way, a cell
         * further on counting as much as two out of line; null at the edge.
         */
        fun neighbour(cells: List<Cell>, from: Int, dx: Int, dy: Int): Int? {
            val c = cells[from]
            return cells.indices.filter { it != from }.mapNotNull { i ->
                val q = cells[i]
                val gap = when {
                    dx > 0 -> q.column - c.column - c.width
                    dx < 0 -> c.column - q.column - q.width
                    dy > 0 -> q.row - c.row - c.height
                    else -> c.row - q.row - q.height
                }
                if (gap < 0) return@mapNotNull null
                // Twice the distance between centres across the direction, to stay in whole numbers.
                val off = if (dx != 0) (2 * q.row + q.height) - (2 * c.row + c.height) else (2 * q.column + q.width) - (2 * c.column + c.width)
                i to gap * 4 + abs(off)
            }.minByOrNull { it.second }?.first
        }
    }
}
