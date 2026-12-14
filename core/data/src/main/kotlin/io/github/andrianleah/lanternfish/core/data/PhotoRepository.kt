package io.github.andrianleah.lanternfish.core.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.webkit.MimeTypeMap
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.andrianleah.lanternfish.core.screensaver.Photo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import javax.inject.Inject
import kotlin.coroutines.resume

private const val FOLDER = "Lanternfish"

/**
 * The photos of the device folder Pictures/Lanternfish, read through MediaStore. [folderFiles] lists the image
 * files on disk and [scan] has the media scanner index paths; tests replace both.
 */
class PhotoRepository internal constructor(
    context: Context,
    private val folderFiles: () -> List<String>,
    private val scan: suspend (List<String>) -> Unit,
) : Photos {
    @Inject constructor(@ApplicationContext context: Context) : this(
        context,
        folderFiles = ::listFolder,
        scan = { mediaScan(context.applicationContext, it) },
    )

    private val context = context.applicationContext

    override fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, PERMISSION) == PackageManager.PERMISSION_GRANTED

    override suspend fun photos(): List<Photo> = withContext(Dispatchers.IO) {
        val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.WIDTH,
            MediaStore.Images.Media.HEIGHT,
            MediaStore.Images.Media.ORIENTATION,
            MediaStore.Images.Media.DATE_TAKEN,
        )
        try {
            context.contentResolver.query(
                collection,
                projection,
                "${MediaStore.Images.Media.RELATIVE_PATH} = ?",
                arrayOf(RELATIVE_PATH),
                null,
            )?.use { cursor ->
                val id = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val width = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH)
                val height = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT)
                val orientation = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.ORIENTATION)
                val taken = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
                buildList {
                    while (cursor.moveToNext()) {
                        val photoId = cursor.getLong(id)
                        val rotation = cursor.getInt(orientation)
                        val sideways = rotation == 90 || rotation == 270
                        val w = cursor.getInt(width)
                        val h = cursor.getInt(height)
                        add(
                            Photo(
                                id = photoId,
                                uri = ContentUris.withAppendedId(collection, photoId).toString(),
                                width = if (sideways) h else w,
                                height = if (sideways) w else h,
                                takenAtMillis = cursor.getLong(taken).takeIf { it != 0L },
                            ),
                        )
                    }
                }
            }.orEmpty()
        } catch (e: SecurityException) {
            Log.w(TAG, "No permission to read the photos", e)
            emptyList()
        }
    }

    /**
     * The photos, after a [rescan] when the folder holds files MediaStore does not list yet: photos added with
     * `adb push` are not indexed until something scans them.
     */
    override suspend fun freshPhotos(): List<Photo> = if (isStale()) rescan() else photos()

    /**
     * Whether the folder holds an image file whose name MediaStore does not list. Names, not counts: a photo
     * deleted from disk can stay listed. Hidden files (`._x.jpg`, left by a Mac) are never indexed, so they
     * would ask for a scan every time: they are left out.
     */
    override suspend fun isStale(): Boolean = withContext(Dispatchers.IO) {
        val onDisk = folderFiles().map { File(it).name }.filterNot { it.startsWith(".") }
        if (onDisk.isEmpty()) return@withContext false
        val indexed = indexedNames()
        onDisk.any { it !in indexed }
    }

    /** The file names MediaStore lists in the folder. */
    private fun indexedNames(): Set<String> = try {
        context.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            arrayOf(MediaStore.Images.Media.DISPLAY_NAME),
            "${MediaStore.Images.Media.RELATIVE_PATH} = ?",
            arrayOf(RELATIVE_PATH),
            null,
        )?.use { cursor ->
            val name = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            buildSet { while (cursor.moveToNext()) cursor.getString(name)?.let(::add) }
        }.orEmpty()
    } catch (e: SecurityException) {
        Log.w(TAG, "No permission to read the photos", e)
        emptySet()
    }

    /** Asks the media scanner to index the folder (after an `adb push`), then reads the photos again. */
    override suspend fun rescan(): List<Photo> {
        val files = withContext(Dispatchers.IO) { folderFiles() }
        if (files.isNotEmpty()) withTimeoutOrNull(SCAN_TIMEOUT_MS) { scan(files) }
        return photos()
    }

    companion object {
        const val RELATIVE_PATH = "Pictures/Lanternfish/"

        /** The runtime permission that reads the photos: READ_MEDIA_IMAGES from Android 13. */
        val PERMISSION: String = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        private const val SCAN_TIMEOUT_MS = 10_000L
        private const val TAG = "LauncherSaver"
    }
}

/** The image files in the folder, as the media scanner would index them. */
private fun listFolder(): List<String> {
    @Suppress("DEPRECATION")
    val pictures = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
    return File(pictures, FOLDER).listFiles()
        ?.filter { it.isFile && it.isImage() }
        ?.map { it.absolutePath }
        .orEmpty()
}

private fun File.isImage(): Boolean =
    MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension.lowercase())?.startsWith("image/") == true

/** Has the media scanner index [files]; returns once every file is done. */
private suspend fun mediaScan(context: Context, files: List<String>) = suspendCancellableCoroutine { continuation ->
    val pending = AtomicInteger(files.size)
    MediaScannerConnection.scanFile(context, files.toTypedArray(), null) { _, _ ->
        if (pending.decrementAndGet() == 0) continuation.resume(Unit)
    }
}
