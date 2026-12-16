package io.github.andrianleah.lanternfish.designsystem.components

import java.time.LocalTime
import io.github.andrianleah.lanternfish.core.text.ClockText
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import io.github.andrianleah.lanternfish.core.color.Hue
import io.github.andrianleah.lanternfish.core.settings.HomeStyle
import io.github.andrianleah.lanternfish.core.settings.ScreensaverStyle
import io.github.andrianleah.lanternfish.designsystem.AppColorScheme
import io.github.andrianleah.lanternfish.designsystem.LauncherColors
import io.github.andrianleah.lanternfish.designsystem.LauncherType
import io.github.andrianleah.lanternfish.designsystem.R
import io.github.andrianleah.lanternfish.designsystem.color
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

private val Violet = AppColorScheme.Own
private val Red = AppColorScheme(Hue(0.1515f, 0.0772f))
private val Green = AppColorScheme(Hue(-0.1386f, 0.08f))
private val Amber = AppColorScheme(Hue(0.0209f, 0.1485f))
private val Blue = AppColorScheme(Hue(-0.0671f, -0.0995f))

/** The time in the previews, quarter to ten at night, as the clock says it: "21:47" with [h24], else "9:47". */
private class PreviewTime(h24: Boolean) {
    val whole = ClockText.time(LocalTime.of(21, 47), h24)
    val hour = whole.substringBefore(':')
    val minute = whole.substringAfter(':')
}

/**
 * A small drawing of the home in [style], with no app's own mark in it. The same screen as the real one, in its pixels,
 * with the time as the clock has it, of 24 hours with [h24].
 */
@Composable
fun HomeStylePreview(style: HomeStyle, h24: Boolean, modifier: Modifier = Modifier) {
    val time = remember(h24) { PreviewTime(h24) }
    val digits = rememberTextMeasurer()
    val shape = remember { PreviewShapes() }
    Spacer(
        modifier.drawBehind {
            screen {
                when (style) {
                    HomeStyle.BLOCKS -> {
                        drawRect(Color.Black, size = SCREEN)
                        // The mosaic, as it is behind the real ones.
                        for (row in 0..3) for (column in 0..6) {
                            val far = hypot(6f - column, row.toFloat()) / 8f
                            val tone = Violet.hue.color((0.36f * (1f - far)).coerceAtLeast(0.03f), 0.6f)
                            shape.draw(this, (column * 2 + row * 3) % 12, Offset(137f + column * 274f, 110f + row * 274f), 124f, tone)
                        }
                        digits(digits, time.whole, Offset(96f, 110f), 200f, LauncherColors.ContentPrimary)
                        tile(Violet.solid, 96f, 560f, 720f, 420f, 70f) {
                            shape.draw(this, 6, Offset(620f, 790f), 250f, Violet.solidShape)
                            shape.draw(this, 0, Offset(620f, 790f), 90f, Violet.ink)
                        }
                        listOf(Red to 8, Green to 3, Amber to 11, Blue to 5).forEachIndexed { i, (tones, kind) ->
                            val x = 840f + i * 240f
                            tile(tones.dim, x, 560f, 216f, 420f, 108f) { shape.draw(this, kind, Offset(x + 108f, 770f), 78f, tones.dimIcon) }
                        }
                    }
                    HomeStyle.STAGE -> {
                        drawRect(Violet.night, size = SCREEN)
                        shape.draw(this, 6, Offset(1380f, 430f), 720f, Violet.nightShape)
                        shape.draw(this, 6, Offset(1380f, 430f), 450f, Violet.solid)
                        shape.draw(this, 0, Offset(1380f, 430f), 170f, Violet.ink)
                        tile(Violet.title, 110f, 380f, 620f, 130f, 65f)
                        tile(Violet.title, 110f, 550f, 420f, 130f, 65f)
                        tile(LauncherColors.FocusSurface, 110f, 830f, 290f, 160f, 80f)
                        listOf(8, 3, 11, 5).forEachIndexed { i, kind -> shape.draw(this, kind, Offset(510f + i * 190f, 910f), 80f, Violet.label) }
                    }
                    HomeStyle.BOARD -> {
                        drawRect(Color.Black, size = SCREEN)
                        tile(Violet.night, 90f, 84f, 480f, 590f, 80f)
                        digits(digits, time.hour, Offset(140f, 150f), 290f, Violet.title)
                        digits(digits, time.minute, Offset(140f, 385f), 290f, Violet.solidShape)
                        tile(Violet.solid, 594f, 84f, 620f, 590f, 80f) { shape.draw(this, 6, Offset(980f, 330f), 260f, Violet.solidShape) }
                        tile(Red.dim, 1238f, 84f, 590f, 283f, 80f) { shape.draw(this, 8, Offset(1400f, 225f), 90f, Red.dimIcon) }
                        tile(Green.dim, 1238f, 391f, 283f, 283f, 80f) { shape.draw(this, 3, Offset(1380f, 532f), 84f, Green.dimIcon) }
                        tile(Amber.dim, 1545f, 391f, 283f, 283f, 80f) { shape.draw(this, 11, Offset(1686f, 532f), 84f, Amber.dimIcon) }
                        tile(LauncherColors.Tile, 90f, 698f, 228f, 298f, 80f)
                        tile(LauncherColors.Tile, 342f, 698f, 228f, 298f, 80f)
                        tile(Blue.dim, 594f, 698f, 298f, 298f, 80f) { shape.draw(this, 5, Offset(743f, 847f), 88f, Blue.dimIcon) }
                        tile(Red.dim, 916f, 698f, 912f, 298f, 80f) { shape.draw(this, 10, Offset(1070f, 847f), 88f, Red.dimIcon) }
                    }
                }
            }
        },
    )
}

/** A small drawing of the screensaver in [style], with the launcher's own picture for a photo, and the time as in [HomeStylePreview]. */
@Composable
fun ScreensaverStylePreview(style: ScreensaverStyle, h24: Boolean, modifier: Modifier = Modifier) {
    val time = remember(h24) { PreviewTime(h24) }
    val digits = rememberTextMeasurer()
    val shape = remember { PreviewShapes() }
    val photo = ImageBitmap.imageResource(R.drawable.thumb_photo)
    val tones = remember { AppColorScheme(Hue(0.09f, -0.06f)) }
    Spacer(
        modifier.drawBehind {
            screen {
                when (style) {
                    ScreensaverStyle.WINDOW -> {
                        drawRect(tones.night, size = SCREEN)
                        shape.draw(this, 3, Offset(1290f, 540f), 680f, tones.nightShape)
                        clipPath(shape.path(3, Offset(1290f, 540f), 520f)) { photo(photo, Rect(740f, 20f, 1840f, 1060f)) }
                        digits(digits, time.hour, Offset(100f, 200f), 440f, tones.title)
                        digits(digits, time.minute, Offset(100f, 550f), 440f, tones.solidShape)
                    }
                    ScreensaverStyle.OPENING -> {
                        drawRect(Blue.nightShape, size = SCREEN)
                        shape.draw(this, 4, Offset(330f, 780f), 1330f, tones.solid)
                        clipPath(shape.path(4, Offset(330f, 780f), 1130f)) { photo(photo, Rect(Offset.Zero, SCREEN)) }
                        shape.draw(this, 4, Offset(330f, 780f), 250f, tones.solid)
                        digits(digits, time.whole, Offset(330f, 722f), 170f, tones.ink, centred = true)
                    }
                    ScreensaverStyle.ALBUM -> {
                        drawRect(Color.Black, size = SCREEN)
                        val window = Path()
                        fun frame(x: Float, y: Float, w: Float, h: Float, r: Float) {
                            window.rewind()
                            window.addRoundRect(RoundRect(Rect(x, y, x + w, y + h), CornerRadius(r)))
                            clipPath(window) { photo(photo, Rect(x, y, x + w, y + h)) }
                        }
                        frame(48f, 48f, 1040f, 984f, 90f)
                        frame(1112f, 48f, 360f, 984f, 180f)
                        tile(tones.nightShape, 1496f, 48f, 376f, 480f, 90f)
                        clipPath(shape.path(6, Offset(1684f, 288f), 160f)) { photo(photo, Rect(1500f, 100f, 1868f, 476f)) }
                        tile(tones.solid, 1496f, 552f, 376f, 480f, 90f)
                        digits(digits, time.hour, Offset(1540f, 620f), 220f, tones.ink)
                        digits(digits, time.minute, Offset(1540f, 805f), 220f, tones.ink)
                    }
                }
            }
        },
    )
}

private val SCREEN = Size(1920f, 1080f)

/** Draws in the pixels of a 1920 × 1080 screen, whatever the size of the preview. */
private fun DrawScope.screen(draw: DrawScope.() -> Unit) = scale(size.width / SCREEN.width, size.height / SCREEN.height, Offset.Zero) { draw() }

private fun DrawScope.tile(color: Color, x: Float, y: Float, w: Float, h: Float, radius: Float, inside: (DrawScope.() -> Unit)? = null) {
    drawRoundRect(color, Offset(x, y), Size(w, h), CornerRadius(radius))
    if (inside != null) {
        val edge = Path().apply { addRoundRect(RoundRect(Rect(x, y, x + w, y + h), CornerRadius(radius))) }
        clipPath(edge) { inside() }
    }
}

private fun DrawScope.photo(photo: ImageBitmap, into: Rect) {
    val scale = max(into.width / photo.width, into.height / photo.height)
    val w = (into.width / scale).roundToInt()
    val h = (into.height / scale).roundToInt()
    drawImage(
        photo,
        IntOffset((photo.width - w) / 2, (photo.height - h) / 2),
        IntSize(w, h),
        IntOffset(into.left.roundToInt(), into.top.roundToInt()),
        IntSize(into.width.roundToInt(), into.height.roundToInt()),
    )
}

/** [text] with the top left corner of its first digit [at] a pixel of the screen, or the middle of its top when [centred], in this [size]. */
private fun DrawScope.digits(measurer: TextMeasurer, text: String, at: Offset, size: Float, color: Color, centred: Boolean = false) {
    val layout = measurer.measure(text, LauncherType.Digits.copy(fontSize = 100.sp), softWrap = false, maxLines = 1)
    val measured = 100.sp.toPx()
    val scale = size / measured
    scale(scale, scale, at) { drawText(layout, color, at - Offset(if (centred) layout.size.width / 2f else 0f, layout.firstBaseline - measured * LauncherType.DIGIT_HEIGHT)) }
}

private class PreviewShapes {
    private val shapes = HashMap<Int, LiveShape>()
    private val path = Path()

    fun path(kind: Int, centre: Offset, radius: Float): Path = shapes.getOrPut(kind) { LiveShape(kind) }.outline(path, centre, radius)

    fun draw(scope: DrawScope, kind: Int, centre: Offset, radius: Float, color: Color) = scope.drawPath(path(kind, centre, radius), color)
}
