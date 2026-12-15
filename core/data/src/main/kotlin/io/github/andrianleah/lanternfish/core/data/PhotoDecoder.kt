package io.github.andrianleah.lanternfish.core.data

import android.content.ContentResolver
import android.content.Context
import android.graphics.ImageDecoder
import android.util.Log
import android.util.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.net.toUri
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.andrianleah.lanternfish.core.screensaver.DecodeSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

fun interface PhotoDecoder {
    /** The photo at [uri], or null when it cannot be decoded. */
    suspend fun decode(uri: String): ImageBitmap?
}

/** Small copies of photos, for choosing one. */
fun interface PhotoThumbnails {
    /** The photo at [uri], about as large as a tile of the picker; null when it cannot be read. */
    suspend fun load(uri: String): ImageBitmap?
}

/** The system's own thumbnails, which it keeps once made. */
class SystemPhotoThumbnails @Inject constructor(@ApplicationContext private val context: Context) : PhotoThumbnails {
    override suspend fun load(uri: String): ImageBitmap? = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.loadThumbnail(uri.toUri(), Size(WIDTH, HEIGHT), null).asImageBitmap()
        } catch (e: Exception) {
            Log.w("LauncherPhotos", "No thumbnail of $uri", e)
            null
        }
    }

    private companion object {
        const val WIDTH = 384
        const val HEIGHT = 216
    }
}

/** Decodes at most [DecodeSize.target] on the IO dispatcher, so a huge photo arrives small. */
class ImageDecoderPhotoDecoder(private val contentResolver: ContentResolver) : PhotoDecoder {
    @Inject constructor(@ApplicationContext context: Context) : this(context.contentResolver)

    override suspend fun decode(uri: String): ImageBitmap? = withContext(Dispatchers.IO) {
        try {
            val source = ImageDecoder.createSource(contentResolver, uri.toUri())
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val (width, height) = DecodeSize.target(info.size.width, info.size.height)
                decoder.setTargetSize(width, height)
            }.asImageBitmap()
        } catch (e: Exception) {
            Log.w(TAG, "Cannot decode $uri", e)
            null
        } catch (e: OutOfMemoryError) {
            // On a device short of memory the home goes on without this photo.
            Log.w(TAG, "No memory for $uri", e)
            null
        }
    }

    private companion object {
        const val TAG = "LauncherSaver"
    }
}
