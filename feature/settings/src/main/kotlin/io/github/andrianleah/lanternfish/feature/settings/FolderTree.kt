package io.github.andrianleah.lanternfish.feature.settings

import io.github.andrianleah.lanternfish.core.data.PictureFolder

/**
 * A row of one level of the folders: a folder that [opens] onto those inside it, or one to choose. The level's own
 * folder, with no [name], is the first row when it has pictures itself.
 */
internal data class FolderRow(val path: String, val name: String?, val count: Int, val opens: Boolean)

/**
 * The folders with pictures as the tree they are in, so that choosing one is opening folders from the storage down. A
 * level is a path: empty for the device's storage, where other volumes, such as USB drives, show as folders too.
 */
internal class FolderTree(private val folders: List<PictureFolder>) {
    /** What is at [level]: its own pictures, the folders in it by name, then the other volumes, [volumeName]d by id. */
    fun rows(level: String, volumeName: (id: String) -> String): List<FolderRow> {
        val own = folders.filter { place(it.path) == level }.map { FolderRow(it.path, null, it.count, opens = false) }
        val inside = folders.filter { place(it.path).let { place -> place != level && place.startsWith(level) } }
            .filter { level.isNotEmpty() || it.volume == null }
            .groupBy { level + place(it.path).removePrefix(level).substringBefore('/') + "/" }
            .map { (path, within) -> row(path, path.removePrefix(level).trimEnd('/'), within) }
            .sortedBy { it.name?.lowercase() }
        val volumes = if (level.isNotEmpty()) emptyList() else folders.filter { it.volume != null }
            .groupBy { checkNotNull(it.volume) }
            .map { (id, within) -> row(PictureFolder.onVolume(id, ""), volumeName(id), within) }
        return own + inside + volumes
    }

    private fun row(path: String, name: String, within: List<PictureFolder>): FolderRow {
        val only = within.singleOrNull()?.takeIf { place(it.path) == path }
        return FolderRow(only?.path ?: path, name, within.sumOf { it.count }, opens = only == null)
    }

    /** The level where [folder] is a choice: its own when there are more folders in it, or else the one it is in. */
    fun levelOf(folder: String): String {
        val place = place(folder)
        return if (folders.any { place(it.path) != place && place(it.path).startsWith(place) }) place else above(place)
    }

    /** The other volumes' ids. */
    val volumes: List<String> get() = folders.mapNotNull { it.volume }.distinct()

    companion object {
        private val PictureFolder.volume: String? get() = PictureFolder.split(path).first

        /** A folder's path in the tree: MediaStore calls the top of a volume "/", and here it is empty. */
        private fun place(path: String): String {
            val (volume, folder) = PictureFolder.split(path)
            val inside = if (folder == "/") "" else folder
            return if (volume == null) inside else PictureFolder.onVolume(volume, inside)
        }

        /** The level [level] is in. */
        fun above(level: String): String {
            val (volume, folder) = PictureFolder.split(level)
            if (folder.isEmpty()) return ""
            val up = folder.trimEnd('/').substringBeforeLast('/', "").let { if (it.isEmpty()) it else "$it/" }
            return if (volume == null) up else PictureFolder.onVolume(volume, up)
        }
    }
}
