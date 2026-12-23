package io.github.andrianleah.lanternfish.core.data

import org.junit.Assert.assertEquals
import org.junit.Test

class FolderPlaceTest {
    @Test
    fun aPathOnTheDevicesOwnStorageHasNoVolume() {
        assertEquals(FolderPlace(null, "DCIM/Camera/"), FolderPlace.of("DCIM/Camera/"))
        assertEquals(FolderPlace(null, ""), FolderPlace.of(""))
        assertEquals(FolderPlace(null, "/"), FolderPlace.of("/"))
    }

    @Test
    fun aPathOnAnotherVolumeNamesIt() {
        assertEquals(FolderPlace("1a2b-3c4d", "Pictures/Trips/"), FolderPlace.of("//1a2b-3c4d/Pictures/Trips/"))
    }

    /** The path is what the settings keep: written back, it must be the one that was read. */
    @Test
    fun aPlaceGivesBackThePathItCameFrom() {
        for (path in listOf("", "/", "DCIM/Camera/", "//1a2b-3c4d/", "//1a2b-3c4d//", "//1a2b-3c4d/Pictures/")) {
            assertEquals(path, FolderPlace.of(path).path)
        }
    }
}
