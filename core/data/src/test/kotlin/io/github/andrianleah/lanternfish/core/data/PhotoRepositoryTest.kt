package io.github.andrianleah.lanternfish.core.data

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
    private val folder = "/storage/emulated/0/Pictures/Lanternfish"
    private val scanned = mutableListOf<List<String>>()

    @Before fun setUp() {
        FakeMediaStore.indexed = emptyList()
        Robolectric.setupContentProvider(FakeMediaStore::class.java, MediaStore.AUTHORITY)
    }

    /** A repository over [files] on disk; its scanner indexes every file it is given, but hidden ones. */
    private fun repository(files: List<String>) = PhotoRepository(
        ApplicationProvider.getApplicationContext(),
        folderFiles = { files },
        scan = { paths ->
            scanned += paths
            val names = paths.map { File(it).name }.filterNot { it.startsWith(".") }
            FakeMediaStore.indexed = (FakeMediaStore.indexed + names).distinct()
        },
    )

    private fun names(count: Int) = List(count) { "photo$it.jpg" }

    private fun files(names: List<String>) = names.map { "$folder/$it" }

    @Test
    fun filesMediaStoreDoesNotListYetAreScanned() = runTest {
        // Pushed from the PC: on disk, not yet in MediaStore.
        val pushed = files(names(2))
        val photos = repository(pushed).freshPhotos()
        assertEquals(listOf(pushed), scanned)
        assertEquals(2, photos.size)
    }

    @Test
    fun folderThatMediaStoreAlreadyListsIsOnlyRead() = runTest {
        FakeMediaStore.indexed = names(2)
        val photos = repository(files(names(2))).freshPhotos()
        assertEquals(emptyList<List<String>>(), scanned)
        assertEquals(2, photos.size)
    }

    @Test
    fun manualRescanScansEvenWhenCountsMatch() = runTest {
        FakeMediaStore.indexed = names(2)
        repository(files(names(2))).rescan()
        assertEquals(listOf(files(names(2))), scanned)
    }

    @Test
    fun nameMismatchTriggersRescanOnce() = runTest {
        // As many entries as files, but b.jpg is not listed: MediaStore still holds a photo deleted from disk.
        // ._a.jpg, the Mac's shadow of a.jpg, is never indexed, so it must not ask for a scan every time.
        FakeMediaStore.indexed = listOf("a.jpg", "deleted.jpg", "old.jpg")
        val onDisk = files(listOf("a.jpg", "b.jpg", "._a.jpg"))
        val repository = repository(onDisk)

        repository.freshPhotos()
        repository.freshPhotos()
        assertEquals(listOf(onDisk), scanned)
    }
}

/** MediaStore's images, one per name in [indexed], all in the screensaver folder. */
class FakeMediaStore : ContentProvider() {
    override fun onCreate() = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor = MatrixCursor(projection).apply {
        indexed.forEachIndexed { i, name ->
            addRow(
                projection!!.map { column ->
                    when (column) {
                        MediaStore.Images.Media._ID -> i + 1L
                        MediaStore.Images.Media.DISPLAY_NAME -> name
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
        @Volatile var indexed: List<String> = emptyList()
    }
}
