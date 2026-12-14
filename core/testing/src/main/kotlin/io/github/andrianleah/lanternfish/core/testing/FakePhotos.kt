package io.github.andrianleah.lanternfish.core.testing

import io.github.andrianleah.lanternfish.core.data.Photos
import io.github.andrianleah.lanternfish.core.screensaver.Photo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/**
 * [Photos] over two lists: [indexed], what MediaStore lists, and [pending], photos on disk that MediaStore does not
 * list yet (pushed from the PC). A [rescan] moves the pending photos to the indexed ones. Calls are counted.
 */
class FakePhotos(indexed: List<Photo> = emptyList(), pending: List<Photo> = emptyList()) : Photos {
    val indexed = MutableStateFlow(indexed)
    val pending = MutableStateFlow(pending)
    val permission = MutableStateFlow(true)

    var photosCalls = 0
        private set
    var freshPhotosCalls = 0
        private set
    var rescans = 0
        private set

    override fun hasPermission(): Boolean = permission.value

    override suspend fun photos(): List<Photo> {
        photosCalls++
        return indexed.value
    }

    override suspend fun freshPhotos(): List<Photo> {
        freshPhotosCalls++
        return if (isStale()) rescan() else photos()
    }

    override suspend fun isStale(): Boolean = pending.value.isNotEmpty()

    override suspend fun rescan(): List<Photo> {
        rescans++
        indexed.update { it + pending.value }
        pending.value = emptyList()
        return photos()
    }
}
