package io.github.andrianleah.lanternfish.feature.screensaver

import androidx.compose.ui.platform.LocalDensity
import io.github.andrianleah.lanternfish.core.color.Hue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import io.github.andrianleah.lanternfish.core.data.PhotoDecoder
import io.github.andrianleah.lanternfish.core.data.Photos
import io.github.andrianleah.lanternfish.core.screensaver.NightWindow
import io.github.andrianleah.lanternfish.core.screensaver.Photo
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.settings.ScreensaverStyle
import io.github.andrianleah.lanternfish.core.settings.SettingsStore
import io.github.andrianleah.lanternfish.core.text.ClockText
import io.github.andrianleah.lanternfish.core.ui.LocalizedText
import io.github.andrianleah.lanternfish.core.ui.clockUses24Hour
import io.github.andrianleah.lanternfish.core.ui.rememberLocalizedText
import io.github.andrianleah.lanternfish.designsystem.AppColorScheme
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import io.github.andrianleah.lanternfish.designsystem.LayoutTokens
import java.time.Duration
import java.time.Instant
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlin.random.Random
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

object ScreensaverTags {
    /** On the screen while a photo is: one for each. */
    const val PHOTO = "photo"
    const val CLOCK = "ambientClock"
    fun style(style: ScreensaverStyle) = "screensaver.${style.name}"
}

/** From photos to the clock and back, through black. */

private val night = NightWindow()

/**
 * The screensaver: [photos] one after the other in the style the settings say, or the clock when there is no photo
 * ([photos] is null without the permission), when none decodes, or at night with [LauncherSettings.nightClockOnly]. The
 * night is checked at the start and at every change. [colourOf] gives each photo's colour, for what is around it.
 */
@Composable
fun ScreensaverContent(
    photos: List<Photo>?,
    settings: LauncherSettings,
    decoder: PhotoDecoder,
    now: () -> ZonedDateTime,
    random: Random,
    colourOf: suspend (ImageBitmap) -> Hue = ::hueOf,
) {
    val currentNow by rememberUpdatedState(now)
    val currentDecoder by rememberUpdatedState(decoder)
    val currentRandom by rememberUpdatedState(random)
    val time by rememberMinute(now)
    var scene by remember(photos, settings) { mutableStateOf(if (photos.isNullOrEmpty() || isNight(settings, now())) Scene.CLOCK else Scene.BLANK) }
    var show by remember(photos, settings) { mutableStateOf<Show?>(null) }
    // Photos are decoded as large as they are drawn: in the display's pixels, under a host that draws at its size.
    val fullEdge = with(LocalDensity.current) { LayoutTokens.ScreenWidth.roundToPx() }
    val albumEdge = with(LocalDensity.current) { AlbumSaverTokens.PhotoEdge.roundToPx() }

    LaunchedEffect(photos, settings) {
        if (photos.isNullOrEmpty()) return@LaunchedEffect
        val slides = slidesOf(photos, settings, currentDecoder, currentRandom, colourOf, fullEdge = fullEdge, albumEdge = albumEdge)
        val slideMs = settings.photoSeconds * 1000L
        var index = 0
        // The next slide decodes while the current one shows: at most two slides' bitmaps are held.
        var pending: Deferred<LoadedSlide?>? = null
        while (true) {
            if (isNight(settings, currentNow())) {
                scene = Scene.CLOCK
                delay(slideMs)
                continue
            }
            val slide = if (pending != null) pending.await() else slides.next()
            if (slide == null) {
                scene = Scene.CLOCK
                return@LaunchedEffect
            }
            show = Show(slide, index++)
            scene = Scene.PHOTOS
            pending = async { slides.next() }
            delay(slideMs)
        }
    }

    val text = rememberLocalizedText()
    val h24 = clockUses24Hour(settings.clock)
    val words = remember(time, text, h24) { SaverWords(time, text, h24) }
    Box(Modifier.fillMaxSize().background(LauncherTheme.neutral.background)) {
        Crossfade(scene, animationSpec = ScreensaverTokens.sceneFade(), label = "scene") { current ->
            when (current) {
                Scene.BLANK -> Unit
                Scene.CLOCK -> NightClock(time, words, now)
                Scene.PHOTOS -> show?.let { shown ->
                    Box(Modifier.fillMaxSize().testTag(ScreensaverTags.style(settings.screensaverStyle))) {
                        when (settings.screensaverStyle) {
                            ScreensaverStyle.WINDOW -> WindowSaver(shown, words)
                            ScreensaverStyle.OPENING -> OpeningSaver(shown, words, settings.captions, settings.photoSeconds * 1000)
                            ScreensaverStyle.ALBUM -> AlbumSaver(shown, words)
                        }
                        shown.slide.photos.forEach { _ -> Spacer(Modifier.testTag(ScreensaverTags.PHOTO)) }
                    }
                }
            }
        }
    }
}

private enum class Scene { BLANK, CLOCK, PHOTOS }

/** The [index]-th slide shown: it picks the shape, the side and the arrangement. */
internal class Show(val slide: LoadedSlide, val index: Int)

/** The time and the dates, as the screensaver writes them. */
internal class SaverWords(private val now: ZonedDateTime, private val text: LocalizedText, h24: Boolean) {
    val time: String = ClockText.time(now.toLocalTime(), h24)
    val hour: String = time.substringBefore(':')
    val minute: String = time.substringAfter(':')
    val date: String = text.homeDate(now.toLocalDate())

    /** The month [photo] was taken in, or null when it doesn't say. */
    fun taken(photo: LoadedPhoto): String? = photo.photo.takenAtMillis
        ?.let { text.monthYear(Instant.ofEpochMilli(it).atZone(now.zone).toLocalDate()).replaceFirstChar { c -> c.titlecase(text.locale) } }
}

/** The colours around a photo, moving to the next one's. */
internal class SaverColours(
    val night: State<Color>,
    val nightShape: State<Color>,
    val solid: State<Color>,
    val solidShape: State<Color>,
    val ink: State<Color>,
    val title: State<Color>,
    val label: State<Color>,
    val onLabel: State<Color>,
)

@Composable
internal fun saverColours(tones: AppColorScheme): SaverColours {
    @Composable
    fun to(color: Color) = animateColorAsState(color, ScreensaverTokens.sceneFade(), label = "colour")
    return SaverColours(
        to(tones.colors.surface),
        to(tones.colors.surfaceContainerHigh),
        to(tones.colors.primary),
        to(tones.shapeInFocus),
        to(tones.colors.onPrimary),
        to(tones.colors.onSurface),
        to(tones.colors.secondaryContainer),
        to(tones.colors.onSecondaryContainer),
    )
}

/**
 * Reads the settings and the chosen folder's photos once, then shows [ScreensaverContent]; black until both are read.
 * When the folder holds photos just copied to the device, which MediaStore does not list yet, the clock shows while
 * they are scanned, then the slideshow starts.
 */
@Composable
internal fun DeviceScreensaver(settingsStore: SettingsStore, repository: Photos, decoder: PhotoDecoder) {
    val input by produceState<ScreensaverInput?>(null) {
        val settings = settingsStore.settings.first()
        if (!repository.hasPermission()) {
            value = ScreensaverInput(null, settings)
            return@produceState
        }
        // Photos not listed yet: the clock, until photosIn() has the folder scanned or gives up after its timeout.
        if (repository.isStale(settings.photoFolder)) value = ScreensaverInput(null, settings)
        var photos = repository.photosIn(settings.photoFolder)
        // Nothing there: the clock, and another look now and then, as a USB drive or the storage may still come.
        while (photos.isNullOrEmpty() && settings.photoFolder.isNotEmpty()) {
            value = ScreensaverInput(null, settings)
            delay(LOOK_AGAIN_MS)
            photos = repository.photosIn(settings.photoFolder)
        }
        value = ScreensaverInput(photos, settings)
    }
    when (val loaded = input) {
        null -> Box(Modifier.fillMaxSize().background(LauncherTheme.neutral.background))
        else -> ScreensaverContent(loaded.photos, loaded.settings, decoder, ZonedDateTime::now, Random.Default)
    }
}

/** How often an empty folder is looked at again. */
private const val LOOK_AGAIN_MS = 30_000L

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
