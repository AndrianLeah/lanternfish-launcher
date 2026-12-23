package io.github.andrianleah.lanternfish.core.data

import io.github.andrianleah.lanternfish.core.screensaver.Photo
import org.junit.Assert.assertNull
import org.junit.rules.TemporaryFolder
import org.junit.Rule
import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.provider.MediaStore
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class PhotoRepositoryTest {
    private val scanned = mutableListOf<List<String>>()

    @Before fun setUp() {
        FakeMediaStore.images = emptyMap()
        FakeMediaStore.failure = null
        Robolectric.setupContentProvider(FakeMediaStore::class.java, MediaStore.AUTHORITY)
    }

    /** A repository over a [disk] of folders with files; its scanner indexes every file it is given, but hidden ones. */
    private fun repository(disk: Map<String, List<String>>) = PhotoRepository(
        ApplicationProvider.getApplicationContext(),
        filesIn = { folder -> disk[folder].orEmpty().map { "$STORAGE$folder$it" } },
        foldersOnDisk = { disk.mapValues { it.value.size } },
        scan = { paths ->
            scanned += paths
            for (path in paths) {
                val name = File(path).name
                val folder = path.removePrefix(STORAGE).removeSuffix(name)
                if (!name.startsWith(".")) {
                    val listed = FakeMediaStore.images[folder].orEmpty()
                    FakeMediaStore.images += folder to (listed + name).distinct()
                }
            }
        },
    )

    @Test
    fun filesMediaStoreDoesNotListYetAreScanned() = runTest {
        // Just copied from a PC or a USB drive: on disk, not yet in MediaStore.
        val photos = repository(mapOf(TRIPS to listOf("a.jpg", "b.jpg"))).photosIn(TRIPS)
        assertEquals(listOf(listOf("$STORAGE${TRIPS}a.jpg", "$STORAGE${TRIPS}b.jpg")), scanned)
        assertEquals(listOf("a.jpg", "b.jpg"), photos?.map { it.name })
    }

    /** The scanner answers for each file: asked about none, it never would, and the photos would wait for its timeout. */
    @Test
    fun filesGoneBeforeTheScanAskForNone() = runTest {
        val looks = ArrayDeque(listOf(listOf("$STORAGE${TRIPS}a.jpg")))
        val photos = PhotoRepository(
            ApplicationProvider.getApplicationContext(),
            filesIn = { looks.removeFirstOrNull().orEmpty() },
            foldersOnDisk = { emptyMap() },
            scan = { scanned += it },
        ).photosIn(TRIPS)
        assertEquals(emptyList<List<String>>(), scanned)
        assertEquals(emptyList<Photo>(), photos)
    }

    @Test
    fun folderThatMediaStoreAlreadyListsIsOnlyRead() = runTest {
        FakeMediaStore.images = mapOf(TRIPS to listOf("a.jpg", "b.jpg"), "DCIM/Camera/" to listOf("me.jpg"))
        val photos = repository(FakeMediaStore.images).photosIn(TRIPS)
        assertEquals(emptyList<List<String>>(), scanned)
        assertEquals(listOf("a.jpg", "b.jpg"), photos?.map { it.name })
    }

    @Test
    fun nameMismatchTriggersRescanOnce() = runTest {
        // As many entries as files, but b.jpg is not listed: MediaStore still holds a photo deleted from disk.
        // ._a.jpg, the Mac's shadow of a.jpg, is never indexed, so it must not ask for a scan every time.
        FakeMediaStore.images = mapOf(TRIPS to listOf("a.jpg", "deleted.jpg", "old.jpg"))
        val repository = repository(mapOf(TRIPS to listOf("a.jpg", "b.jpg", "._a.jpg")))
        repository.photosIn(TRIPS)
        repository.photosIn(TRIPS)
        assertEquals(1, scanned.size)
    }

    @Test
    fun noFolderChosenMeansNoPhotos() = runTest {
        // Not every picture of the device: those could be private ones, on a USB drive.
        FakeMediaStore.images = mapOf(TRIPS to listOf("a.jpg"))
        val repository = repository(FakeMediaStore.images)
        assertEquals(emptyList<String>(), repository.photosIn("")?.map { it.name })
        assertEquals(false, repository.isStale(""))
    }

    /** A folder just copied to the device can be chosen at once; one on another volume only MediaStore knows. */
    @Test
    fun foldersAreThoseOnDiskAndThoseMediaStoreLists() = runTest {
        FakeMediaStore.images = mapOf(TRIPS to listOf("a.jpg", "deleted.jpg"), "//1a2b-3c4d/USB photos/" to listOf("x.jpg", "y.jpg"))
        val repository = repository(mapOf(TRIPS to listOf("a.jpg"), "Pictures/New/" to listOf("1.jpg", "2.jpg", "3.jpg")))
        assertEquals(
            listOf(PictureFolder("//1a2b-3c4d/USB photos/", 2), PictureFolder("Pictures/New/", 3), PictureFolder(TRIPS, 1)),
            repository.folders(),
        )
    }

    /** The same folder on a USB drive is another folder: its photos never show in place of the device's, or among them. */
    @Test
    fun aFolderOfTheSameNameOnAUsbDriveIsAnotherOne() = runTest {
        FakeMediaStore.images = mapOf(TRIPS to listOf("a.jpg"), "//1a2b-3c4d/$TRIPS" to listOf("private.jpg"))
        val repository = repository(mapOf(TRIPS to listOf("a.jpg")))
        assertEquals(listOf("a.jpg"), repository.photosIn(TRIPS)?.map { it.name })
        assertEquals(listOf("private.jpg"), repository.photosIn("//1a2b-3c4d/$TRIPS")?.map { it.name })
        assertEquals(2, repository.folders().size)
    }

    /**
     * MediaProvider throws until the device has attached its storage, a while after the home shows: an exception here
     * would end the launcher, and a home that crashes twice loses its place as the default one.
     */
    @Test
    fun storageThatIsNotThereYetIsNoCrash() = runTest {
        val repository = repository(emptyMap())
        for (failure in listOf(IllegalArgumentException("Volume external_primary not found"), SecurityException("no permission"))) {
            FakeMediaStore.failure = failure
            assertNull(repository.photosIn(TRIPS))
            assertEquals(emptyList<PictureFolder>(), repository.folders())
            assertEquals(false, repository.isStale(TRIPS))
        }
    }

    @Test
    fun picturesAreFoundInSubfoldersButNotInTheAppsOwn() = runTest {
        fun put(path: String) = File(tmp.root, path).apply { parentFile!!.mkdirs(); writeText("") }
        listOf(
            "Pictures/Trips/a.jpg", "Pictures/Trips/b.jpg", "Pictures/Trips/notes.txt", "Pictures/Trips/2026/Iceland/c.jpg",
            "root.jpg", "Android/data/some.app/cache/x.jpg", "Pictures/.thumbnails/1.jpg", "Music/cover.mp3", "Pictures/._a.jpg",
        ).forEach(::put)
        assertEquals(
            mapOf("/" to 1, "Pictures/Trips/" to 2, "Pictures/Trips/2026/Iceland/" to 1),
            imageFolders(tmp.root) { it.extension == "jpg" },
        )
    }

    @get:Rule
    val tmp = TemporaryFolder()

    private companion object {
        const val STORAGE = "/storage/emulated/0/"
        const val TRIPS = "Pictures/Trips/"
    }
}

/** MediaStore's [images]: the names it lists, by folder, as [PictureFolder] writes it; or the [failure] it answers with. */
class FakeMediaStore : ContentProvider() {
    override fun onCreate() = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor = MatrixCursor(projection).apply {
        failure?.let { throw it }
        val all = images.flatMap { (folder, names) -> names.map { PictureFolder.split(folder) to it } }
        all.forEachIndexed { i, (place, name) ->
            val (volume, path) = place.let { (volume, path) -> (volume ?: MediaStore.VOLUME_EXTERNAL_PRIMARY) to path }
            if (selectionArgs == null || selectionArgs.toList() == listOf(path, volume)) addRow(
                projection!!.map { column ->
                    when (column) {
                        MediaStore.Images.Media._ID -> i + 1L
                        MediaStore.Images.Media.DISPLAY_NAME -> name
                        MediaStore.Images.Media.RELATIVE_PATH -> path
                        MediaStore.Images.Media.VOLUME_NAME -> volume
                        else -> 0
                    }
                },
            )
        }
    }

    override fun getType(uri: Uri): String? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?) = 0

    companion object {
        @Volatile var images: Map<String, List<String>> = emptyMap()
        @Volatile var failure: RuntimeException? = null
    }
}
