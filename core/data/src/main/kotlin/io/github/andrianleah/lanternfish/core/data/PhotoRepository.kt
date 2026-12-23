package io.github.andrianleah.lanternfish.core.data

import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.currentCoroutineContext
import android.net.Uri
import android.database.Cursor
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

/**
 * The device's photos, read through MediaStore. What was just copied to the device is on disk before MediaStore lists
 * it: [filesIn] lists a folder's image files on disk, [foldersOnDisk] the folders that have any, with how many, and
 * [scan] has the media scanner index paths; tests replace the three.
 */
class PhotoRepository internal constructor(
    context: Context,
    private val filesIn: (folder: String) -> List<String>,
    private val foldersOnDisk: suspend () -> Map<String, Int>,
    private val scan: suspend (List<String>) -> Unit,
) : Photos {
    @Inject constructor(@ApplicationContext context: Context) : this(
        context,
        filesIn = { folder -> imagesIn(File(storage(), folder)).map { it.absolutePath } },
        foldersOnDisk = { imageFolders(storage()) },
        scan = { mediaScan(context.applicationContext, it) },
    )

    private val context = context.applicationContext

    override fun hasPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, PERMISSION) == PackageManager.PERMISSION_GRANTED

    override suspend fun photosIn(folder: String): List<Photo>? {
        if (folder.isEmpty()) return emptyList()
        if (isStale(folder)) {
            val files = withContext(Dispatchers.IO) { filesOnDisk(folder) }
            // They may be gone since the look, and the scanner says nothing about none.
            if (files.isNotEmpty()) withTimeoutOrNull(SCAN_TIMEOUT_MS) { scan(files) }
        }
        return read(folder)
    }

    override suspend fun folders(): List<PictureFolder> = withContext(Dispatchers.IO) {
        val counts = sortedMapOf<String, Int>()
        query(arrayOf(MediaStore.Images.Media.RELATIVE_PATH, MediaStore.Images.Media.VOLUME_NAME)) { cursor ->
            val path = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.RELATIVE_PATH)
            val volume = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.VOLUME_NAME)
            while (cursor.moveToNext()) {
                val folder = cursor.getString(path) ?: continue
                val on = cursor.getString(volume)
                counts.merge(if (on == null || on == OWN_VOLUME) folder else PictureFolder.onVolume(on, folder), 1, Int::plus)
            }
        }
        // The disk knows best where it can be read: new files, and those deleted since. Other volumes are MediaStore's.
        counts.putAll(foldersOnDisk())
        counts.map { (folder, count) -> PictureFolder(folder, count) }
    }

    private suspend fun read(folder: String): List<Photo>? = withContext(Dispatchers.IO) {
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.WIDTH,
            MediaStore.Images.Media.HEIGHT,
            MediaStore.Images.Media.ORIENTATION,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.DISPLAY_NAME,
        )
        query(projection, folder) { cursor ->
            val id = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val width = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH)
            val height = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT)
            val orientation = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.ORIENTATION)
            val taken = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
            val name = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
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
                            uri = ContentUris.withAppendedId(COLLECTION, photoId).toString(),
                            width = if (sideways) h else w,
                            height = if (sideways) w else h,
                            takenAtMillis = cursor.getLong(taken).takeIf { it != 0L },
                            name = cursor.getString(name).orEmpty(),
                        ),
                    )
                }
            }
        }
    }

    /**
     * Whether the folder holds an image file whose name MediaStore does not list. Names, not counts: a photo
     * deleted from disk can stay listed. Hidden files (`._x.jpg`, left by a Mac) are never indexed, so they
     * would ask for a scan every time: they are left out.
     */
    override suspend fun isStale(folder: String): Boolean = withContext(Dispatchers.IO) {
        if (folder.isEmpty()) return@withContext false
        val onDisk = filesOnDisk(folder).map { File(it).name }.filterNot { it.startsWith(".") }
        if (onDisk.isEmpty()) return@withContext false
        val indexed = query(arrayOf(MediaStore.Images.Media.DISPLAY_NAME), folder) { cursor ->
            val name = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            buildSet<String> { while (cursor.moveToNext()) cursor.getString(name)?.let(::add) }
        } ?: return@withContext false
        onDisk.any { it !in indexed }
    }

    /** The image files of [folder] when it is on the device's own storage; another volume's are only MediaStore's. */
    private fun filesOnDisk(folder: String): List<String> {
        val (volume, path) = PictureFolder.split(folder)
        return if (volume == null) filesIn(path) else emptyList()
    }

    /**
     * What [read] makes of MediaStore's images, all of them or those of one [folder], or null when they cannot be read.
     * This runs on the home, so nothing it throws may get through: besides a missing permission, MediaProvider throws
     * "Volume external_primary not found" until the device has attached its storage, a while after the home shows.
     */
    private fun <T> query(projection: Array<String>, folder: String? = null, read: (Cursor) -> T): T? {
        val (volume, path) = folder?.let(PictureFolder::split) ?: (null to null)
        return try {
            context.contentResolver.query(
                COLLECTION,
                projection,
                path?.let { "${MediaStore.Images.Media.RELATIVE_PATH} = ? AND ${MediaStore.Images.Media.VOLUME_NAME} = ?" },
                path?.let { arrayOf(it, volume ?: OWN_VOLUME) },
                null,
            )?.use(read)
        } catch (e: RuntimeException) {
            Log.w(TAG, "The photos cannot be read now", e)
            null
        }
    }

    companion object {
        /** The runtime permission that reads the photos: READ_MEDIA_IMAGES from Android 13. */
        val PERMISSION: String = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        private val COLLECTION: Uri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        private const val OWN_VOLUME = MediaStore.VOLUME_EXTERNAL_PRIMARY
        private const val SCAN_TIMEOUT_MS = 10_000L
        private const val TAG = "LauncherSaver"
    }
}

/** The device's own storage, as paths in MediaStore are relative to it. */
@Suppress("DEPRECATION")
private fun storage(): File = Environment.getExternalStorageDirectory()

/** The image files in [folder], as the media scanner would index them. */
private fun imagesIn(folder: File): List<File> = folder.listFiles()?.filter { it.isFile && it.isImage() }.orEmpty()

/** How deep under the storage a folder of pictures is looked for: Pictures/Trips/2026/Iceland. */
private const val MAX_DEPTH = 4

/**
 * The folders under [root] with images, by their path in MediaStore's form, and how many each has. Hidden folders and
 * Android/, the apps' own, are left out, as the media scanner leaves them. It stops when its caller does: a large
 * storage takes a while.
 */
internal suspend fun imageFolders(root: File, isImage: (File) -> Boolean = File::isImage): Map<String, Int> {
    val caller = currentCoroutineContext()
    return root.walkTopDown()
        .maxDepth(MAX_DEPTH + 1)
        .onEnter {
            caller.ensureActive()
            it == root || (!it.name.startsWith(".") && it != File(root, "Android"))
        }
        .filter { it.isFile && !it.name.startsWith(".") && isImage(it) }
        .groupingBy { checkNotNull(it.parentFile).relativeTo(root).invariantSeparatorsPath + "/" }
        .eachCount()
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
