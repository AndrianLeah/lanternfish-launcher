package io.github.andrianleah.lanternfish.feature.screensaver

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.andrianleah.lanternfish.core.data.PhotoDecoder
import io.github.andrianleah.lanternfish.core.data.Photos
import io.github.andrianleah.lanternfish.core.screensaver.BurnInGuard
import io.github.andrianleah.lanternfish.core.screensaver.BurnInGuard.Corner
import io.github.andrianleah.lanternfish.core.screensaver.NightWindow
import io.github.andrianleah.lanternfish.core.screensaver.Photo
import io.github.andrianleah.lanternfish.core.settings.ClockFormat
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.settings.SettingsStore
import io.github.andrianleah.lanternfish.core.text.ClockText
import io.github.andrianleah.lanternfish.core.ui.clockUses24Hour
import io.github.andrianleah.lanternfish.core.ui.rememberLocalizedText
import io.github.andrianleah.lanternfish.designsystem.Dimens
import io.github.andrianleah.lanternfish.designsystem.LauncherColors
import io.github.andrianleah.lanternfish.designsystem.components.AmbientClock
import io.github.andrianleah.lanternfish.designsystem.components.PhotoCaption
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlin.random.Random

object ScreensaverTags {
    const val PHOTO = "photo"
    const val CLOCK = "ambientClock"
    const val CAPTION = "photoCaption"
}

private const val FADE_MS = 500
private const val ZOOM = 0.08f
private const val DRIFT = 0.02f

/** The clock frame is drawn at 60 % in `Screensaver · clock`: a large static element stays dim on the OLED. */
private const val CLOCK_ALPHA = 0.6f
private const val GLOW_ALPHA = 0.16f
private const val CAPTION_SHADE_ALPHA = 0.6f
private val CaptionShadeHeight = 440.dp
private val CaptionTop = 96.dp
private val PortraitWidth = 720.dp
private val PortraitHeight = 960.dp
private val PortraitTop = 60.dp

/** On two portraits the caption sits inside a photo, this far from its edges, over a shade this high. */
private val DuoCaptionInset = 60.dp
private val DuoShadeHeight = 320.dp

private val night = NightWindow()

/**
 * The screensaver: [photos] as a slideshow with a fade through black, or the drifting clock when there is no
 * photo ([photos] is null without the permission), when none decodes, or at night with
 * [LauncherSettings.nightClockOnly]. The night is checked at the start and at every slide change.
 */
@Composable
fun ScreensaverContent(
    photos: List<Photo>?,
    settings: LauncherSettings,
    decoder: PhotoDecoder,
    now: () -> ZonedDateTime,
    random: Random,
) {
    val currentNow by rememberUpdatedState(now)
    val currentDecoder by rememberUpdatedState(decoder)
    val currentRandom by rememberUpdatedState(random)
    val time by rememberMinute(now)
    var scene by remember(photos, settings) {
        mutableStateOf(if (photos.isNullOrEmpty() || isNight(settings, now())) Scene.Clock else Scene.Blank)
    }
    val fade = remember { Animatable(0f) }
    val zoom = remember { Animatable(0f) }

    LaunchedEffect(photos, settings) {
        fade.snapTo(0f)
        if (photos.isNullOrEmpty()) return@LaunchedEffect
        val source = SlideSource(photos, settings, currentDecoder, currentRandom)
        val slideMs = settings.photoSeconds * 1000
        var shown = 0
        // The next slide decodes while the current one shows: at most two slides' bitmaps are held.
        var pending: Deferred<LoadedSlide?>? = null
        while (true) {
            if (isNight(settings, currentNow())) {
                pending?.cancel()
                pending = null
                scene = Scene.Clock
                delay(slideMs.toLong())
                continue
            }
            val slide = if (pending != null) pending.await() else source.next()
            if (slide == null) {
                scene = Scene.Clock
                return@LaunchedEffect
            }
            scene = Scene.Show(slide, shown)
            pending = async { source.next() }
            zoom.snapTo(0f)
            launch { zoom.animateTo(1f, tween(slideMs, easing = LinearEasing)) }
            fade.animateTo(1f, tween(FADE_MS, easing = LinearEasing))
            delay((slideMs - 2 * FADE_MS).toLong())
            fade.animateTo(0f, tween(FADE_MS, easing = LinearEasing))
            shown++
        }
    }

    Box(Modifier.fillMaxSize().background(LauncherColors.Background)) {
        when (val current = scene) {
            Scene.Blank -> Unit
            Scene.Clock -> ClockScene(time, settings.clock)
            is Scene.Show -> SlideScene(
                show = current,
                time = time,
                clock = settings.clock,
                captions = settings.captions,
                fade = { fade.value },
                zoom = { zoom.value },
            )
        }
    }
}

/**
 * Reads the settings and the photo list once, then shows [ScreensaverContent]; black until both are read. When
 * the folder holds photos MediaStore does not list yet, as after an `adb push`, the clock shows while the folder
 * is scanned, then the slideshow starts.
 */
@Composable
internal fun DeviceScreensaver(settingsStore: SettingsStore, repository: Photos, decoder: PhotoDecoder) {
    val input by produceState<ScreensaverInput?>(null) {
        val settings = settingsStore.settings.first()
        if (!repository.hasPermission()) {
            value = ScreensaverInput(null, settings)
            return@produceState
        }
        // Photos not listed yet: the clock, until freshPhotos() has the folder scanned or gives up after its timeout.
        if (repository.isStale()) value = ScreensaverInput(null, settings)
        value = ScreensaverInput(repository.freshPhotos(), settings)
    }
    when (val loaded = input) {
        null -> Box(Modifier.fillMaxSize().background(LauncherColors.Background))
        else -> ScreensaverContent(loaded.photos, loaded.settings, decoder, ZonedDateTime::now, Random.Default)
    }
}

private class ScreensaverInput(val photos: List<Photo>?, val settings: LauncherSettings)

private fun isNight(settings: LauncherSettings, now: ZonedDateTime) =
    settings.nightClockOnly && night.contains(now.toLocalTime())

/** The current time, updated on every minute boundary. */
@Composable
private fun rememberMinute(now: () -> ZonedDateTime): State<ZonedDateTime> {
    val currentNow by rememberUpdatedState(now)
    return produceState(remember { now() }) {
        while (true) {
            val t = currentNow()
            value = t
            val next = t.truncatedTo(ChronoUnit.MINUTES).plusMinutes(1)
            delay(Duration.between(t, next).toMillis().coerceAtLeast(1))
        }
    }
}

private sealed interface Scene {
    data object Blank : Scene

    data object Clock : Scene

    /** The [index]-th slide shown: it picks the caption's corner and the drift direction. */
    class Show(val slide: LoadedSlide, val index: Int) : Scene
}

@Composable
private fun ClockScene(time: ZonedDateTime, clock: ClockFormat) {
    val (dx, dy) = BurnInGuard.clockOffset(time.toEpochSecond() / 60)
    val text = rememberLocalizedText()
    val h24 = clockUses24Hour(clock)
    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier
                .offset((900 + dx).dp, (120 + dy).dp)
                .size(1100.dp, 760.dp)
                .drawBehind { drawGlow() },
        )
        AmbientClock(
            time = ClockText.time(time.toLocalTime(), h24 = h24),
            date = text.homeDate(time.toLocalDate()),
            modifier = Modifier
                .offset((560 + dx).dp, (330 + dy).dp)
                .alpha(CLOCK_ALPHA)
                .testTag(ScreensaverTags.CLOCK),
        )
    }
}

/** A radial glow, [LauncherColors.Glow] at 16 % to transparent, stretched to fill the box as an ellipse. */
private fun DrawScope.drawGlow() {
    val radius = size.width / 2
    val colors = listOf(LauncherColors.Glow.copy(alpha = GLOW_ALPHA), Color.Transparent)
    val brush = Brush.radialGradient(colors, center, radius)
    scale(scaleX = 1f, scaleY = size.height / size.width) { drawCircle(brush, radius, center) }
}

@Composable
private fun SlideScene(
    show: Scene.Show,
    time: ZonedDateTime,
    clock: ClockFormat,
    captions: Boolean,
    fade: () -> Float,
    zoom: () -> Float,
) {
    val photos = show.slide.photos
    val text = rememberLocalizedText()
    val h24 = clockUses24Hour(clock)
    val corner = BurnInGuard.cornerFor(show.index)
    val caption = if (captions) {
        val takenAt = photos.firstNotNullOfOrNull { it.photo.takenAtMillis }
            ?.let { Instant.ofEpochMilli(it).atZone(time.zone).toLocalDate() }
        CaptionText(
            ClockText.time(time.toLocalTime(), h24 = h24),
            text.caption(time.toLocalDate(), takenAt),
        )
    } else {
        null
    }
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = fade() }) {
        if (photos.size > 1) {
            // The caption goes inside the photo on its corner's side: start corners left, end corners right.
            val right = corner == Corner.BOTTOM_END || corner == Corner.TOP_END
            PortraitPhoto(photos[0], x = 220.dp, caption = caption?.takeIf { !right }, corner = corner)
            PortraitPhoto(photos[1], x = 980.dp, caption = caption?.takeIf { right }, corner = corner)
        } else {
            if (photos[0].isPortrait) {
                PortraitPhoto(photos[0], x = 600.dp)
            } else {
                LandscapePhoto(photos[0], direction = if (show.index % 2 == 0) 1f else -1f, zoom = zoom)
            }
            caption?.let { ScreenCaption(corner, it) }
        }
    }
}

private class CaptionText(val time: String, val details: String)

private val Corner.isTop: Boolean get() = this == Corner.TOP_START || this == Corner.TOP_END

/** A black shade, at 60 % on the [top] or bottom edge, fading out over the box's height. */
private fun captionShade(top: Boolean): Brush {
    val fromEdge = listOf(LauncherColors.Background.copy(alpha = CAPTION_SHADE_ALPHA), Color.Transparent)
    return Brush.verticalGradient(if (top) fromEdge else fromEdge.reversed())
}

/** Full screen; over the slide it zooms from 1 to 1.08 and drifts 2 % of the width towards [direction]. */
@Composable
private fun LandscapePhoto(photo: LoadedPhoto, direction: Float, zoom: () -> Float) {
    Image(
        bitmap = photo.bitmap,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val progress = zoom()
                val scale = 1f + ZOOM * progress
                scaleX = scale
                scaleY = scale
                translationX = direction * DRIFT * progress * size.width
            }
            .testTag(ScreensaverTags.PHOTO),
    )
}

/**
 * A portrait photo with rounded corners; with a [caption], it shows the caption inside, at its left edge and
 * at the bottom or top as [corner] says, over a shade clipped to the photo.
 */
@Composable
private fun PortraitPhoto(
    photo: LoadedPhoto,
    x: Dp,
    caption: CaptionText? = null,
    corner: Corner = Corner.BOTTOM_START,
) {
    Box(
        Modifier
            .offset(x, PortraitTop)
            .size(PortraitWidth, PortraitHeight)
            .clip(RoundedCornerShape(Dimens.RadiusCard)),
    ) {
        Image(
            bitmap = photo.bitmap,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().testTag(ScreensaverTags.PHOTO),
        )
        if (caption != null) {
            val top = corner.isTop
            Box(
                Modifier
                    .align(if (top) Alignment.TopCenter else Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(DuoShadeHeight)
                    .background(captionShade(top)),
            )
            PhotoCaption(
                time = caption.time,
                details = caption.details,
                modifier = Modifier
                    .align(if (top) Alignment.TopStart else Alignment.BottomStart)
                    .padding(DuoCaptionInset)
                    .testTag(ScreensaverTags.CAPTION),
            )
        }
    }
}

/** The caption in the screen's [corner], over a black shade that rises from that edge. */
@Composable
private fun BoxScope.ScreenCaption(corner: Corner, caption: CaptionText) {
    val top = corner.isTop
    Box(
        Modifier
            .align(if (top) Alignment.TopCenter else Alignment.BottomCenter)
            .fillMaxWidth()
            .height(CaptionShadeHeight)
            .background(captionShade(top)),
    )
    val alignment = when (corner) {
        Corner.BOTTOM_START -> Alignment.BottomStart
        Corner.BOTTOM_END -> Alignment.BottomEnd
        Corner.TOP_END -> Alignment.TopEnd
        Corner.TOP_START -> Alignment.TopStart
    }
    PhotoCaption(
        time = caption.time,
        details = caption.details,
        modifier = Modifier
            .align(alignment)
            .padding(start = Dimens.Margin, end = Dimens.Margin, top = CaptionTop, bottom = Dimens.Margin)
            .testTag(ScreensaverTags.CAPTION),
    )
}
