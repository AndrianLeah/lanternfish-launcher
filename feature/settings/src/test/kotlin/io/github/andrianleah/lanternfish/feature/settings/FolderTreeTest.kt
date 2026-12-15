package io.github.andrianleah.lanternfish.feature.settings

import io.github.andrianleah.lanternfish.core.data.PictureFolder
import org.junit.Assert.assertEquals
import org.junit.Test

class FolderTreeTest {
    private val tree = FolderTree(
        listOf(
            PictureFolder("//1a2b-3c4d//", 2),
            PictureFolder("//1a2b-3c4d/Film/Posters/", 5),
            PictureFolder("/", 1),
            PictureFolder("DCIM/Camera/", 3),
            PictureFolder("Pictures/", 4),
            PictureFolder("Pictures/Trips/", 12),
            PictureFolder("Pictures/Trips/2026/Iceland/", 7),
            PictureFolder("Pictures/albums/", 6),
        ),
    )

    private fun rows(level: String) = tree.rows(level) { "USB $it" }.map { "${it.name ?: "-"} ${it.count}${if (it.opens) " >" else ""}" }

    @Test
    fun theTopHasItsOwnPicturesTheFoldersAndTheOtherVolumes() {
        assertEquals(listOf("- 1", "DCIM 3 >", "Pictures 29 >", "USB 1a2b-3c4d 7 >"), rows(""))
    }

    @Test
    fun aFolderHasItsOwnPicturesThenWhatIsInIt() {
        assertEquals(listOf("- 4", "albums 6", "Trips 19 >"), rows("Pictures/"))
        assertEquals(listOf("- 12", "2026 7 >"), rows("Pictures/Trips/"))
        assertEquals(listOf("Iceland 7"), rows("Pictures/Trips/2026/"))
        assertEquals(listOf("- 2", "Film 5 >"), rows("//1a2b-3c4d/"))
        assertEquals(listOf("Posters 5"), rows("//1a2b-3c4d/Film/"))
    }

    /** What is chosen is the path the photos are read with. */
    @Test
    fun aRowToChooseHasTheFoldersPath() {
        fun paths(level: String) = tree.rows(level) { it }.filterNot { it.opens }.map { it.path }
        assertEquals(listOf("/"), paths(""))
        assertEquals(listOf("//1a2b-3c4d//"), paths("//1a2b-3c4d/"))
        assertEquals(listOf("//1a2b-3c4d/Film/Posters/"), paths("//1a2b-3c4d/Film/"))
        assertEquals(listOf("Pictures/", "Pictures/albums/"), paths("Pictures/"))
    }

    @Test
    fun aVolumeWithPicturesOnlyAtItsTopIsAChoice() {
        val row = FolderTree(listOf(PictureFolder("//1a2b-3c4d//", 2))).rows("") { "USB" }.single()
        assertEquals(FolderRow("//1a2b-3c4d//", "USB", 2, opens = false), row)
    }

    @Test
    fun eachLevelIsInTheOneAbove() {
        val up = generateSequence("//1a2b-3c4d/Film/Posters/") { level -> FolderTree.above(level).takeIf { level.isNotEmpty() } }
        assertEquals(listOf("//1a2b-3c4d/Film/Posters/", "//1a2b-3c4d/Film/", "//1a2b-3c4d/", ""), up.toList())
        assertEquals("Pictures/", FolderTree.above("Pictures/Trips/"))
        assertEquals("", FolderTree.above("Pictures/"))
    }

    @Test
    fun itOpensWhereTheChosenFolderIs() {
        assertEquals("DCIM/", tree.levelOf("DCIM/Camera/"))
        // With more folders in it, the choice is on its own level.
        assertEquals("Pictures/", tree.levelOf("Pictures/"))
        assertEquals("Pictures/Trips/", tree.levelOf("Pictures/Trips/"))
        assertEquals("//1a2b-3c4d/", tree.levelOf("//1a2b-3c4d//"))
        assertEquals("", tree.levelOf("/"))
    }
}
