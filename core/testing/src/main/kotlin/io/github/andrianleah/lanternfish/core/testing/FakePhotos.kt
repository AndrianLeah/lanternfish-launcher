package io.github.andrianleah.lanternfish.core.testing

import io.github.andrianleah.lanternfish.core.data.Photos
import io.github.andrianleah.lanternfish.core.data.PictureFolder
import io.github.andrianleah.lanternfish.core.screensaver.Photo
import java.util.Collections
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/**
 * [Photos] over the folder [FOLDER], with two lists: [indexed], what MediaStore lists, and [pending], photos just copied
 * there that it does not list yet, and over the folders [elsewhere]. Reading the folder moves the pending photos to the
 * indexed ones, as a scan does.
 */
class FakePhotos(indexed: List<Photo> = emptyList(), pending: List<Photo> = emptyList()) : Photos {
    val indexed = MutableStateFlow(indexed)
    val pending = MutableStateFlow(pending)
    val permission = MutableStateFlow(true)

    /** The other folders' photos, by path. */
    val elsewhere = MutableStateFlow<Map<String, List<Photo>>>(emptyMap())

    /** Every folder read, in order. Written on the reader's thread and read on the test's. */
    val reads: MutableList<String> = Collections.synchronizedList(mutableListOf())

    /** How many times pending photos were indexed. */
    @Volatile
    var scans = 0
        private set

    /** Whether the photos can be read at all, as they cannot for a while after the device starts. */
    val ready = MutableStateFlow(true)

    override fun hasPermission(): Boolean = permission.value

    override suspend fun photosIn(folder: String): List<Photo>? {
        reads += folder
        if (!ready.value) return null
        if (folder != FOLDER) return elsewhere.value[folder].orEmpty()
        if (isStale(folder)) {
            scans++
            indexed.update { it + pending.value }
            pending.value = emptyList()
        }
        return indexed.value
    }

    override suspend fun isStale(folder: String): Boolean = folder == FOLDER && pending.value.isNotEmpty()

    override suspend fun folders(): List<PictureFolder> =
        (elsewhere.value + (FOLDER to indexed.value + pending.value))
            .filterValues { it.isNotEmpty() }
            .map { (path, photos) -> PictureFolder(path, photos.size) }
            .sortedBy { it.path }

    companion object {
        const val FOLDER = "Pictures/Trips/"
    }
}
