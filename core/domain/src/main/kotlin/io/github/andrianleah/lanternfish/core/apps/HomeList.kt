package io.github.andrianleah.lanternfish.core.apps

object HomeList {
    fun add(list: List<String>, pkg: String): List<String> =
        if (pkg in list) list else list + pkg

    fun remove(list: List<String>, pkg: String): List<String> = list.filter { it != pkg }

    /** Removes the element at [from] and inserts it at [to], an index in the resulting list. */
    fun move(list: List<String>, from: Int, to: Int): List<String> {
        if (from !in list.indices || to !in list.indices) return list
        val result = list.toMutableList()
        result.add(to, result.removeAt(from))
        return result
    }

    /**
     * [move] within the apps of [list] that are [shown], [from] and [to] being indices in the row as shown; the
     * others, hidden while they are missing, keep their slots.
     */
    fun moveShown(list: List<String>, shown: Set<String>, from: Int, to: Int): List<String> {
        val slots = list.indices.filter { list[it] in shown }
        val moved = move(prune(list, shown), from, to)
        val result = list.toMutableList()
        slots.forEachIndexed { i, slot -> result[slot] = moved[i] }
        return result
    }

    fun prune(list: List<String>, installed: Set<String>): List<String> =
        list.filter { it in installed }

    fun encode(list: List<String>): String = list.joinToString("\n")

    fun decode(s: String?): List<String> =
        s.orEmpty().lines().map { it.trim() }.filter { it.isNotEmpty() }.distinct()
}
