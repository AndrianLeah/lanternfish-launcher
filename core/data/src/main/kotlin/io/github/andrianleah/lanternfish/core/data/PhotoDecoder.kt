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
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

fun interface PhotoDecoder {
    /**
     * The photo at [uri], decoded as large as it is drawn: [drawnEdge] is its long edge on the screen, in the pixels
     * the interface is laid out in (the display's, under a host that draws at its resolution). Null when it cannot be
     * decoded.
     */
    suspend fun decode(uri: String, drawnEdge: Int): ImageBitmap?
}

/** Small copies of photos, for choosing one. */
fun interface PhotoThumbnails {
    /** The photo at [uri], about as large as a tile of the picker; null when it cannot be read. */
    suspend fun load(uri: String): ImageBitmap?
}

/** The system's own thumbnails, which it keeps once made. */
class SystemPhotoThumbnails @Inject constructor(
    @ApplicationContext private val context: Context,
    private val screenScale: ScreenScale,
) : PhotoThumbnails {
    /** A picker tile's size, in the display's pixels. */
    internal fun size(): Size {
        val scale = screenScale.current().coerceAtLeast(1f)
        return Size((WIDTH * scale).roundToInt(), (HEIGHT * scale).roundToInt())
    }

    override suspend fun load(uri: String): ImageBitmap? = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.loadThumbnail(uri.toUri(), size(), null).asImageBitmap()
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
class ImageDecoderPhotoDecoder(
    private val contentResolver: ContentResolver,
    private val screenScale: ScreenScale,
) : PhotoDecoder {
    @Inject constructor(@ApplicationContext context: Context, screenScale: ScreenScale) : this(context.contentResolver, screenScale)

    override suspend fun decode(uri: String, drawnEdge: Int): ImageBitmap? = withContext(Dispatchers.IO) {
        try {
            val source = ImageDecoder.createSource(contentResolver, uri.toUri())
            val maxEdge = DecodeSize.edge(drawnEdge, screenScale.current())
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val (width, height) = DecodeSize.target(info.size.width, info.size.height, maxEdge)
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
