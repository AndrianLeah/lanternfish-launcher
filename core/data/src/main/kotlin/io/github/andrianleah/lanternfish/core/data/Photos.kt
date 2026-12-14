package io.github.andrianleah.lanternfish.core.data

import io.github.andrianleah.lanternfish.core.screensaver.Photo

/** The screensaver's photos, from the folder Pictures/Lanternfish. */
interface Photos {
    /** Whether the launcher may read the photos. */
    fun hasPermission(): Boolean

    /** The photos MediaStore lists in the folder. */
    suspend fun photos(): List<Photo>

    /** The photos, after a [rescan] when the folder holds files MediaStore does not list yet. */
    suspend fun freshPhotos(): List<Photo>

    /** Whether the folder holds a file MediaStore does not list yet, by name. */
    suspend fun isStale(): Boolean

    /** Has the media scanner index the folder, then reads the photos again. */
    suspend fun rescan(): List<Photo>
}
