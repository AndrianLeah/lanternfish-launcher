package io.github.andrianleah.lanternfish.core.apps

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeListTest {
    @Test
    fun addAppendsOnce() {
        assertEquals(listOf("a", "b"), HomeList.add(listOf("a"), "b"))
        assertEquals(listOf("a", "b"), HomeList.add(listOf("a", "b"), "a"))
    }

    @Test
    fun removeDrops() {
        assertEquals(listOf("a", "c"), HomeList.remove(listOf("a", "b", "c"), "b"))
    }

    @Test
    fun moveRight() {
        assertEquals(listOf("b", "a", "c"), HomeList.move(listOf("a", "b", "c"), 0, 1))
    }

    @Test
    fun moveToEnd() {
        assertEquals(listOf("b", "c", "a"), HomeList.move(listOf("a", "b", "c"), 0, 2))
    }

    @Test
    fun moveLeft() {
        assertEquals(listOf("c", "a", "b"), HomeList.move(listOf("a", "b", "c"), 2, 0))
    }

    @Test
    fun moveOutOfRangeLeavesListUnchanged() {
        val list = listOf("a", "b", "c")
        assertEquals(list, HomeList.move(list, -1, 1))
        assertEquals(list, HomeList.move(list, 3, 0))
        assertEquals(list, HomeList.move(list, 0, 3))
        assertEquals(list, HomeList.move(list, 0, -1))
    }

    @Test
    fun moveShownKeepsHiddenAppsInTheirSlots() {
        // b is hidden: the row shows a, c, d, and moving d to the front leaves b in the second slot.
        val stored = listOf("a", "b", "c", "d")
        assertEquals(listOf("d", "b", "a", "c"), HomeList.moveShown(stored, setOf("a", "c", "d"), 2, 0))
        assertEquals(listOf("c", "b", "a", "d"), HomeList.moveShown(stored, setOf("a", "c", "d"), 0, 1))
    }

    @Test
    fun moveShownOutOfRangeLeavesListUnchanged() {
        val stored = listOf("a", "b", "c")
        assertEquals(stored, HomeList.moveShown(stored, setOf("a", "c"), 0, 2))
        assertEquals(stored, HomeList.moveShown(stored, emptySet(), 0, 0))
    }

    @Test
    fun pruneDropsUninstalled() {
        assertEquals(listOf("a", "c"), HomeList.prune(listOf("a", "b", "c"), setOf("a", "c")))
    }

    @Test
    fun decodeTrimsAndDedups() {
        assertEquals(listOf("a", "b"), HomeList.decode(" a\n\nb\na "))
    }

    @Test
    fun decodeBlankIsEmpty() {
        assertEquals(emptyList<String>(), HomeList.decode(null))
        assertEquals(emptyList<String>(), HomeList.decode("  \n "))
    }

    @Test
    fun encodeDecodeRoundTrip() {
        val list = listOf("x.y", "z.w", "q")
        assertEquals(list, HomeList.decode(HomeList.encode(list)))
    }
}
