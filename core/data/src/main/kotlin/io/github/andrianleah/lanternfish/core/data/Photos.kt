package io.github.andrianleah.lanternfish.core.data

import io.github.andrianleah.lanternfish.core.screensaver.Photo

/**
 * A folder that has pictures. Its [path] is what the settings keep: as MediaStore writes it, ending in a slash, for the
 * device's own storage, and with the volume before it, `//1a2b-3c4d/Pictures/`, for another, such as a USB drive.
 */
data class PictureFolder(val path: String, val count: Int) {
    companion object {
        private const val VOLUME_MARK = "//"

        /** The path of [folder], as MediaStore writes it, on a [volume] that is not the device's own storage. */
        fun onVolume(volume: String, folder: String) = "$VOLUME_MARK$volume/$folder"

        /** The volume in [path], or null for the device's own storage, and the folder on it. */
        fun split(path: String): Pair<String?, String> {
            if (!path.startsWith(VOLUME_MARK)) return null to path
            val rest = path.removePrefix(VOLUME_MARK)
            return rest.substringBefore('/') to rest.substringAfter('/')
        }
    }
}

/** The device's pictures, by folder: the user puts them wherever they like, and chooses the folder in the settings. */
interface Photos {
    /** Whether the launcher may read the photos. */
    fun hasPermission(): Boolean

    /**
     * The photos in [folder], not in its subfolders; none when no folder is chosen yet (an empty path), and null while
     * the photos cannot be read, as for a while after the device starts. Files just copied to the device, which
     * MediaStore does not list yet, are indexed first.
     */
    suspend fun photosIn(folder: String): List<Photo>?

    /** Whether [folder] holds a file MediaStore does not list yet, so that [photosIn] takes a while. */
    suspend fun isStale(folder: String): Boolean

    /** Every folder that has pictures, by path; also one just copied to the device. */
    suspend fun folders(): List<PictureFolder>
}
