package io.github.andrianleah.lanternfish.feature.background

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import io.github.andrianleah.lanternfish.core.data.PhotoDecoder
import io.github.andrianleah.lanternfish.core.data.Photos
import io.github.andrianleah.lanternfish.core.screensaver.PhotoRotation
import io.github.andrianleah.lanternfish.core.settings.Intensity
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.designsystem.LauncherMotion
import io.github.andrianleah.lanternfish.designsystem.LayoutTokens
import kotlinx.coroutines.delay
import java.time.ZonedDateTime

/** How soon an empty folder is read again, then twice as long each time, up to how often the clock is looked at. */
private const val FIRST_RETRY_MS = 2_000L
private const val CLOCK_CHECK_MS = 60_000L

/** A photo that is ready to draw. */
internal class ShownPhoto(val uri: String, val bitmap: ImageBitmap, val edge: Int)

/**
 * The user's photos behind the home, as [settings] choose them, dimmed so that the clock and the cards stay readable.
 * While [running] it reads the folder again each time it starts, and changes photo when the next one's turn comes.
 * The last photo is kept while another screen shows, and drawn only while the home is [visible].
 */
@Composable
internal fun PhotoLayer(
    settings: LauncherSettings,
    visible: Boolean,
    running: Boolean,
    photos: Photos,
    decoder: PhotoDecoder,
    now: () -> ZonedDateTime = ZonedDateTime::now,
) {
    val folder = settings.backgroundFolder
    val minutes = settings.backgroundPhotoMinutes
    val chosen = settings.backgroundPhoto
    var shown by remember { mutableStateOf<ShownPhoto?>(null) }
    // Decoded as large as the screen shows it: its width in the display's pixels, under a host that draws at its size.
    val edge = with(LocalDensity.current) { LayoutTokens.ScreenWidth.roundToPx() }
    // Photos that could not be drawn: kept while other screens show, or the turn would change on the way back.
    val broken = remember(folder) { HashSet<String>() }
    // Started again at a new edge, as when the TV goes back to 4K: the photo shown is then decoded again at its size.
    LaunchedEffect(folder, minutes, chosen, running, edge) {
        if (!running) return@LaunchedEffect
        var retry = FIRST_RETRY_MS
        while (true) {
            val turn = PhotoRotation.turn(minutes, now())
            val listed = photos.photosIn(folder)
            while (listed != null) {
                val photo = PhotoRotation.pick(listed, minutes, chosen, now(), broken)
                if (photo == null) shown = null
                if (photo == null || (photo.uri == shown?.uri && shown?.edge == edge)) break
                val bitmap = decoder.decode(photo.uri, edge)
                if (bitmap != null) shown = ShownPhoto(photo.uri, bitmap, edge) else broken += photo.uri
            }
            if (listed.isNullOrEmpty()) {
                // Nothing there yet: the storage or a USB drive may come a while after the home, when the device starts.
                if (folder.isEmpty()) return@LaunchedEffect
                delay(retry)
                retry = (retry * 2).coerceAtMost(CLOCK_CHECK_MS)
                continue
            }
            retry = FIRST_RETRY_MS
            // Until the next turn. Not one long wait: the clock may be set right in the meantime, as after a start.
            while (PhotoRotation.turn(minutes, now()) == turn) {
                delay(PhotoRotation.millisToNext(minutes, now())?.coerceIn(1L, CLOCK_CHECK_MS) ?: return@LaunchedEffect)
            }
        }
    }
    if (!visible) return
    Crossfade(shown, animationSpec = tween(LauncherMotion.BACKGROUND_FADE_MS), label = "photo") { photo ->
        if (photo == null) return@Crossfade
        Box(Modifier.fillMaxSize().dimmed(settings.intensity).testTag(BackgroundTags.PHOTO)) {
            Image(
                bitmap = photo.bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().testTag(BackgroundTags.photo(photo.uri)),
            )
        }
    }
}

/**
 * Darkens the photo: as a whole, for the OLED screen and the [intensity], more under the row, and most around the clock,
 * whose date is grey. Each pass multiplies the picture by a grey that changes along a smooth curve, so no edge shows.
 */
private fun Modifier.dimmed(intensity: Intensity) = drawWithCache {
    val level = when (intensity) {
        Intensity.LOW -> 0.86f
        Intensity.MEDIUM -> 1.04f
        Intensity.HIGH -> 1.24f
    }
    val down = Brush.verticalGradient(*greys(from = 0.78f * level, to = 0.30f * level, start = 0.38f, end = 0.88f))
    val clock = Brush.radialGradient(
        *greys(from = 0.34f, to = 1f, start = 0.12f, end = 1f),
        center = Offset(size.width * 0.07f, size.height * 0.16f),
        radius = size.width * 0.55f,
    )
    onDrawWithContent {
        drawContent()
        drawRect(down, blendMode = BlendMode.Modulate)
        drawRect(clock, blendMode = BlendMode.Modulate)
    }
}

/** The stops of a gradient of greys that stays [from] until [start], and eases to [to] at [end]. */
private fun greys(from: Float, to: Float, start: Float, end: Float): Array<Pair<Float, Color>> = Array(EASE_STOPS + 1) {
    val x = it / EASE_STOPS.toFloat()
    val v = (from + (to - from) * x * x * (3f - 2f * x)).coerceIn(0f, 1f)
    start + (end - start) * x to Color(v, v, v)
}

private const val EASE_STOPS = 12
