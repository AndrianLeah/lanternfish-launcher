package io.github.andrianleah.lanternfish.feature.screensaver

import androidx.compose.ui.graphics.ImageBitmap
import io.github.andrianleah.lanternfish.core.data.PhotoDecoder
import io.github.andrianleah.lanternfish.core.screensaver.Photo
import io.github.andrianleah.lanternfish.core.screensaver.Slide
import io.github.andrianleah.lanternfish.core.screensaver.SlideshowPlanner
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import kotlin.random.Random

internal class LoadedPhoto(val photo: Photo, val bitmap: ImageBitmap) {
    val isPortrait: Boolean get() = bitmap.height > bitmap.width
}

internal class LoadedSlide(val photos: List<LoadedPhoto>)

/**
 * Goes round the planned slides, decoding each; a photo that fails to decode is left out from then on. The plan
 * is kept from round to round (a new shuffle could repeat the last photo) and made again only after a failure.
 */
internal class SlideSource(
    private val photos: List<Photo>,
    private val settings: LauncherSettings,
    private val decoder: PhotoDecoder,
    private val random: Random,
) {
    private val failed = mutableSetOf<String>()
    private var slides = emptyList<Slide>()
    private var plannedFailures = -1
    private var position = 0

    /** The next slide with at least one decoded photo, or null when no photo decodes. */
    suspend fun next(): LoadedSlide? {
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
                val bitmap = decoder.decode(photo.uri)
                if (bitmap == null) failed += photo.uri
                bitmap?.let { LoadedPhoto(photo, it) }
            }
            if (decoded.isNotEmpty()) return LoadedSlide(decoded)
        }
        return null
    }

    private fun Slide.photos(): List<Photo> = when (this) {
        is Slide.Single -> listOf(photo)
        is Slide.Duo -> listOf(left, right)
    }
}
