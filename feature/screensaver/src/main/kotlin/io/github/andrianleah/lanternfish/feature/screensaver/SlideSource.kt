package io.github.andrianleah.lanternfish.feature.screensaver

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Picture
import android.graphics.Rect
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.core.graphics.scale
import io.github.andrianleah.lanternfish.core.color.Hue
import io.github.andrianleah.lanternfish.core.data.PhotoDecoder
import io.github.andrianleah.lanternfish.core.screensaver.DecodeSize
import io.github.andrianleah.lanternfish.core.screensaver.Photo
import io.github.andrianleah.lanternfish.core.screensaver.Slide
import io.github.andrianleah.lanternfish.core.screensaver.SlideshowPlanner
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.settings.PhotoOrder
import io.github.andrianleah.lanternfish.core.settings.PortraitMode
import io.github.andrianleah.lanternfish.core.settings.ScreensaverStyle
import io.github.andrianleah.lanternfish.designsystem.AppColorScheme
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A photo ready to draw, with the [tones] of its own colour for what is around it. */
internal class LoadedPhoto(val photo: Photo, val bitmap: ImageBitmap, val tones: AppColorScheme) {
    val isPortrait: Boolean get() = bitmap.height > bitmap.width
}

/** What shows until the next change: one photo, a pair of portraits, or an album's three. */
internal class LoadedSlide(val photos: List<LoadedPhoto>)

/** Photos ready to draw: decoded at [edge] on their long side, as large as they are drawn, with the colour [colourOf] gives. */
internal class PhotoLoader(
    private val decoder: PhotoDecoder,
    private val edge: Int = DecodeSize.FULL_SCREEN_EDGE,
    private val colourOf: suspend (ImageBitmap) -> Hue = ::hueOf,
) {
    /** Null when [photo] does not decode. */
    suspend fun load(photo: Photo): LoadedPhoto? =
        decoder.decode(photo.uri, edge)?.let { LoadedPhoto(photo, it, AppColorScheme(colourOf(it))) }
}

/** The slides of a screensaver, one after the other without end; null when no photo can be drawn. */
internal fun interface Slides {
    suspend fun next(): LoadedSlide?
}

/**
 * The slides that [settings]' style shows; [colourOf] gives a decoded photo's colour. Photos are decoded as large as
 * they are drawn, in the pixels the interface is laid out in: [fullEdge] for a full-screen photo, [albumEdge] for one in
 * the album's tiles.
 */
internal fun slidesOf(
    photos: List<Photo>,
    settings: LauncherSettings,
    decoder: PhotoDecoder,
    random: Random,
    colourOf: suspend (ImageBitmap) -> Hue = ::hueOf,
    fullEdge: Int,
    albumEdge: Int,
): Slides {
    val full = PhotoLoader(decoder, fullEdge, colourOf)
    return when (settings.screensaverStyle) {
        // A shape holds one photo, whichever way it is turned. Its frame is narrower than the screen, but a wide photo
        // covering it is about as wide as the screen.
        ScreensaverStyle.WINDOW -> SlideSource(photos, settings.copy(portraits = PortraitMode.SINGLE), full, random)
        ScreensaverStyle.OPENING -> SlideSource(photos, settings, full, random)
        ScreensaverStyle.ALBUM -> AlbumSource(photos, settings.photoOrder, PhotoLoader(decoder, albumEdge, colourOf), random)
    }
}

/**
 * Goes round the planned slides, decoding each; a photo that fails to decode is left out from then on. The plan
 * is kept from round to round (a new shuffle could repeat the last photo) and made again only after a failure.
 */
internal class SlideSource(
    private val photos: List<Photo>,
    private val settings: LauncherSettings,
    private val loader: PhotoLoader,
    private val random: Random,
) : Slides {
    private val failed = mutableSetOf<String>()
    private var slides = emptyList<Slide>()
    private var plannedFailures = -1
    private var position = 0

    /** The next slide with at least one decoded photo, or null when no photo decodes. */
    override suspend fun next(): LoadedSlide? {
        while (photos.any { it.uri !in failed }) {
            if (position >= slides.size) {
                if (plannedFailures != failed.size) {
                    val usable = photos.filter { it.uri !in failed }
                    slides = SlideshowPlanner.plan(usable, settings.photoOrder, settings.portraits, random)
                    plannedFailures = failed.size
                }
                position = 0
            }
            val decoded = slides[position++].photos().filter { it.uri !in failed }.mapNotNull { photo ->
                loader.load(photo).also { if (it == null) failed += photo.uri }
            }
            if (decoded.isNotEmpty()) return LoadedSlide(decoded)
        }
        return null
    }
}

private fun Slide.photos(): List<Photo> = when (this) {
    is Slide.Single -> listOf(photo)
    is Slide.Duo -> listOf(left, right)
}

/**
 * The album's slides: always three photos, for its wide frame, its tall one and the shape, in this order, and three others
 * at each change. Each photo shows once before any comes back, in [order]; among those whose turn it is, a frame takes
 * the first that is turned its way. With too few photos for that, the ones seen longest ago come back.
 */
internal class AlbumSource(
    photos: List<Photo>,
    order: PhotoOrder,
    private val loader: PhotoLoader,
    random: Random,
) : Slides {
    /** From the one to show first: a photo goes to the end as it shows, and for good when it does not decode. */
    private val waiting = SlideshowPlanner.plan(photos, order, PortraitMode.SINGLE, random).flatMap { it.photos() }.toMutableList()
    private val times = HashMap<String, Int>()
    private var shown = emptyList<LoadedPhoto>()

    override suspend fun next(): LoadedSlide? {
        val next = ArrayList<LoadedPhoto>(AlbumFrame.entries.size)
        for (frame in AlbumFrame.entries) next += photoFor(frame, next) ?: return null
        shown = next
        return LoadedSlide(next)
    }

    private suspend fun photoFor(frame: AlbumFrame, beside: List<LoadedPhoto>): LoadedPhoto? {
        while (waiting.isNotEmpty()) {
            val photo = waiting.minWith(
                compareBy(
                    { photo -> beside.any { it.photo.uri == photo.uri } },
                    { photo -> shown.any { it.photo.uri == photo.uri } },
                    { photo -> times[photo.uri] ?: 0 },
                    { photo -> frame.portrait != null && photo.isPortrait != frame.portrait },
                ),
            )
            waiting -= photo
            val loaded = (beside + shown).firstOrNull { it.photo.uri == photo.uri }
                ?: loader.load(photo)
                ?: continue
            waiting += photo
            times[photo.uri] = (times[photo.uri] ?: 0) + 1
            return loaded
        }
        return null
    }
}

/** The album's frames, and which way the photos they look best with are turned: any for the shape. */
internal enum class AlbumFrame(val portrait: Boolean?) { WIDE(false), TALL(true), SHAPE(null) }

/**
 * The colour of a photo, from a small copy of it: the photo itself is in the GPU's memory, where nothing can read it. The
 * GPU makes the copy too: to scale the photo here it would have to be read back whole, and the GPU keeps a picture as
 * large as the screen for every size of photo it reads back.
 */
internal suspend fun hueOf(bitmap: ImageBitmap): Hue = withContext(Dispatchers.Default) {
    try {
        val photo = bitmap.asAndroidBitmap()
        val small = if (photo.config == Bitmap.Config.HARDWARE) photo.smallOnGpu() else photo.scale(HUE_WIDTH, HUE_HEIGHT)
        val readable = if (small.config == Bitmap.Config.HARDWARE) small.copy(Bitmap.Config.ARGB_8888, false) else small
        val pixels = IntArray(HUE_WIDTH * HUE_HEIGHT)
        readable.getPixels(pixels, 0, HUE_WIDTH, 0, 0, HUE_WIDTH, HUE_HEIGHT)
        Hue.ofPhoto(pixels)
    } catch (e: RuntimeException) {
        // The photo shows all the same, in grey surroundings.
        Log.w("LauncherSaver", "No colour from a photo", e)
        Hue.Grey
    } catch (e: OutOfMemoryError) {
        Log.w("LauncherSaver", "No memory for a photo's colour", e)
        Hue.Grey
    }
}

private fun Bitmap.smallOnGpu(): Bitmap {
    val picture = Picture()
    picture.beginRecording(HUE_WIDTH, HUE_HEIGHT).drawBitmap(this, null, Rect(0, 0, HUE_WIDTH, HUE_HEIGHT), Paint(Paint.FILTER_BITMAP_FLAG))
    picture.endRecording()
    return Bitmap.createBitmap(picture, HUE_WIDTH, HUE_HEIGHT, Bitmap.Config.HARDWARE)
}

private const val HUE_WIDTH = 48
private const val HUE_HEIGHT = 32
