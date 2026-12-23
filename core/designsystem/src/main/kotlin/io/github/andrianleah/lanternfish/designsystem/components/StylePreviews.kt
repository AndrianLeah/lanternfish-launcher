package io.github.andrianleah.lanternfish.designsystem.components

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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import io.github.andrianleah.lanternfish.core.color.Hue
import io.github.andrianleah.lanternfish.core.screen.ScreenGrid
import io.github.andrianleah.lanternfish.core.settings.HomeStyle
import io.github.andrianleah.lanternfish.core.settings.ScreensaverStyle
import io.github.andrianleah.lanternfish.core.text.ClockText
import io.github.andrianleah.lanternfish.designsystem.AppColorScheme
import io.github.andrianleah.lanternfish.designsystem.HeroType
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import io.github.andrianleah.lanternfish.designsystem.color
import java.time.LocalTime
import kotlin.math.hypot
import kotlin.math.max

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
    val neutral = LauncherTheme.neutral
    Spacer(
        modifier.drawBehind {
            screen {
                when (style) {
                    HomeStyle.BLOCKS -> {
                        drawRect(neutral.background, size = SCREEN)
                        // The mosaic, as it is behind the real ones.
                        for (row in 0..3) for (column in 0..6) {
                            val far = hypot(6f - column, row.toFloat()) / 8f
                            val tone = Violet.hue.color((0.36f * (1f - far)).coerceAtLeast(0.03f), 0.6f)
                            shape.draw(this, (column * 2 + row * 3) % 12, Offset(137f + column * 274f, 110f + row * 274f), 124f, tone)
                        }
                        digits(digits, time.whole, Offset(96f, 110f), 200f, neutral.onSurface)
                        tile(Violet.colors.primary, 96f, 560f, 720f, 420f, 70f) {
                            shape.draw(this, 6, Offset(620f, 790f), 250f, Violet.shapeInFocus)
                            shape.draw(this, 0, Offset(620f, 790f), 90f, Violet.colors.onPrimary)
                        }
                        listOf(Red to 8, Green to 3, Amber to 11, Blue to 5).forEachIndexed { i, (scheme, kind) ->
                            val x = 840f + i * 240f
                            tile(scheme.colors.primaryContainer, x, 560f, 216f, 420f, 108f) { shape.draw(this, kind, Offset(x + 108f, 770f), 78f, scheme.colors.primaryFixed) }
                        }
                    }
                    HomeStyle.STAGE -> {
                        drawRect(Violet.colors.surface, size = SCREEN)
                        shape.draw(this, 6, Offset(1380f, 430f), 720f, Violet.colors.surfaceContainerHigh)
                        shape.draw(this, 6, Offset(1380f, 430f), 450f, Violet.colors.primary)
                        shape.draw(this, 0, Offset(1380f, 430f), 170f, Violet.colors.onPrimary)
                        tile(Violet.colors.onSurface, 110f, 380f, 620f, 130f, 65f)
                        tile(Violet.colors.onSurface, 110f, 550f, 420f, 130f, 65f)
                        tile(neutral.inverseSurface, 110f, 830f, 290f, 160f, 80f)
                        listOf(8, 3, 11, 5).forEachIndexed { i, kind -> shape.draw(this, kind, Offset(510f + i * 190f, 910f), 80f, Violet.colors.secondaryContainer) }
                    }
                    HomeStyle.BOARD -> {
                        drawRect(neutral.background, size = SCREEN)
                        tile(Violet.colors.surface, 90f, 84f, 480f, 590f, 80f)
                        digits(digits, time.hour, Offset(140f, 150f), 290f, Violet.colors.onSurface)
                        digits(digits, time.minute, Offset(140f, 385f), 290f, Violet.shapeInFocus)
                        tile(Violet.colors.primary, 594f, 84f, 620f, 590f, 80f) { shape.draw(this, 6, Offset(980f, 330f), 260f, Violet.shapeInFocus) }
                        tile(Red.colors.primaryContainer, 1238f, 84f, 590f, 283f, 80f) { shape.draw(this, 8, Offset(1400f, 225f), 90f, Red.colors.primaryFixed) }
                        tile(Green.colors.primaryContainer, 1238f, 391f, 283f, 283f, 80f) { shape.draw(this, 3, Offset(1380f, 532f), 84f, Green.colors.primaryFixed) }
                        tile(Amber.colors.primaryContainer, 1545f, 391f, 283f, 283f, 80f) { shape.draw(this, 11, Offset(1686f, 532f), 84f, Amber.colors.primaryFixed) }
                        tile(neutral.surfaceContainer, 90f, 698f, 228f, 298f, 80f)
                        tile(neutral.surfaceContainer, 342f, 698f, 228f, 298f, 80f)
                        tile(Blue.colors.primaryContainer, 594f, 698f, 298f, 298f, 80f) { shape.draw(this, 5, Offset(743f, 847f), 88f, Blue.colors.primaryFixed) }
                        tile(Red.colors.primaryContainer, 916f, 698f, 912f, 298f, 80f) { shape.draw(this, 10, Offset(1070f, 847f), 88f, Red.colors.primaryFixed) }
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
    val scheme = remember { AppColorScheme(Hue(0.09f, -0.06f)) }
    val neutral = LauncherTheme.neutral
    Spacer(
        modifier.drawBehind {
            screen {
                when (style) {
                    ScreensaverStyle.WINDOW -> {
                        drawRect(scheme.colors.surface, size = SCREEN)
                        shape.draw(this, 3, Offset(1290f, 540f), 680f, scheme.colors.surfaceContainerHigh)
                        clipPath(shape.path(3, Offset(1290f, 540f), 520f)) { landscape(Rect(740f, 20f, 1840f, 1060f)) }
                        digits(digits, time.hour, Offset(100f, 200f), 440f, scheme.colors.onSurface)
                        digits(digits, time.minute, Offset(100f, 550f), 440f, scheme.shapeInFocus)
                    }
                    ScreensaverStyle.OPENING -> {
                        drawRect(Blue.colors.surfaceContainerHigh, size = SCREEN)
                        shape.draw(this, 4, Offset(330f, 780f), 1330f, scheme.colors.primary)
                        clipPath(shape.path(4, Offset(330f, 780f), 1130f)) { landscape(Rect(Offset.Zero, SCREEN)) }
                        shape.draw(this, 4, Offset(330f, 780f), 250f, scheme.colors.primary)
                        digits(digits, time.whole, Offset(330f, 722f), 170f, scheme.colors.onPrimary, centred = true)
                    }
                    ScreensaverStyle.ALBUM -> {
                        drawRect(neutral.background, size = SCREEN)
                        val window = Path()
                        fun frame(x: Float, y: Float, w: Float, h: Float, r: Float) {
                            window.rewind()
                            window.addRoundRect(RoundRect(Rect(x, y, x + w, y + h), CornerRadius(r)))
                            clipPath(window) { landscape(Rect(x, y, x + w, y + h)) }
                        }
                        frame(48f, 48f, 1040f, 984f, 90f)
                        frame(1112f, 48f, 360f, 984f, 180f)
                        tile(scheme.colors.surfaceContainerHigh, 1496f, 48f, 376f, 480f, 90f)
                        clipPath(shape.path(6, Offset(1684f, 288f), 160f)) { landscape(Rect(1500f, 100f, 1868f, 476f)) }
                        tile(scheme.colors.primary, 1496f, 552f, 376f, 480f, 90f)
                        digits(digits, time.hour, Offset(1540f, 620f), 220f, scheme.colors.onPrimary)
                        digits(digits, time.minute, Offset(1540f, 805f), 220f, scheme.colors.onPrimary)
                    }
                }
            }
        },
    )
}

private val SCREEN = Size(ScreenGrid.WIDTH.toFloat(), ScreenGrid.HEIGHT.toFloat())

/** Draws in the pixels of a 1920 × 1080 screen, whatever the size of the preview. */
private fun DrawScope.screen(draw: DrawScope.() -> Unit) = scale(size.width / SCREEN.width, size.height / SCREEN.height, Offset.Zero) { draw() }

private fun DrawScope.tile(color: Color, x: Float, y: Float, w: Float, h: Float, radius: Float, inside: (DrawScope.() -> Unit)? = null) {
    drawRoundRect(color, Offset(x, y), Size(w, h), CornerRadius(radius))
    if (inside != null) {
        val edge = Path().apply { addRoundRect(RoundRect(Rect(x, y, x + w, y + h), CornerRadius(radius))) }
        clipPath(edge) { inside() }
    }
}

/**
 * The launcher's own picture for a photo: mountains at dusk under a low sun. It is drawn rather than a picture, so it is
 * as sharp as everything around it at any size: a small picture, stretched to the previews of a 4K screen, was soft.
 */
@Composable
fun PreviewLandscape(modifier: Modifier = Modifier) = Spacer(modifier.drawBehind { landscape(Rect(Offset.Zero, size)) })

/** The landscape covering [into], as a photo fills its frame: centred, its sides or its top and bottom cut. */
private fun DrawScope.landscape(into: Rect) {
    val scale = max(into.width / SCREEN.width, into.height / SCREEN.height)
    clipRect(into.left, into.top, into.right, into.bottom) {
        translate(into.center.x - SCREEN.width * scale / 2, into.center.y - SCREEN.height * scale / 2) {
            scale(scale, scale, Offset.Zero) {
                drawRect(Landscape.sky, size = SCREEN)
                drawCircle(Landscape.SUN, 105f, Offset(1297f, 471f))
                drawPath(Landscape.backRange, Landscape.BACK_RANGE)
                drawPath(Landscape.frontRange, Landscape.FRONT_RANGE)
                drawRect(Landscape.GROUND, Offset(0f, 972f), Size(SCREEN.width, SCREEN.height - 972f))
            }
        }
    }
}

/** The landscape's colours and ridges, in the pixels of a 1920 × 1080 photo. */
private object Landscape {
    val SUN = Color(0xFFFFE1AA)
    val BACK_RANGE = Color(0xFF4A3E6F)
    val FRONT_RANGE = Color(0xFF252243)
    val GROUND = Color(0xFF161527)
    val sky = Brush.verticalGradient(
        0f to Color(0xFF2B2557),
        0.114f to Color(0xFF453165),
        0.229f to Color(0xFF614278),
        0.343f to Color(0xFF7C5188),
        0.429f to Color(0xFF925A8F),
        0.5f to Color(0xFFA7678F),
        0.571f to Color(0xFFBF7A8C),
        0.643f to Color(0xFFD28E8A),
        0.686f to Color(0xFFE0947B),
        startY = 0f,
        endY = SCREEN.height,
    )
    val backRange = ridge(0f to 779f, 263f to 579f, 418f to 656f, 774f to 332f, 1006f to 548f, 1146f to 478f, 1502f to 717f, 1734f to 609f, 1920f to 733f)
    val frontRange = ridge(0f to 887f, 372f to 764f, 805f to 910f, 1270f to 741f, 1641f to 887f, 1920f to 795f)

    /** A range whose crest runs through [crest], filled down to the bottom of the photo. */
    private fun ridge(vararg crest: Pair<Float, Float>) = Path().apply {
        moveTo(0f, SCREEN.height)
        crest.forEach { (x, y) -> lineTo(x, y) }
        lineTo(SCREEN.width, SCREEN.height)
        close()
    }
}

/** [text] with the top left corner of its first digit [at] a pixel of the screen, or the middle of its top when [centred], in this [size]. */
private fun DrawScope.digits(measurer: TextMeasurer, text: String, at: Offset, size: Float, color: Color, centred: Boolean = false) {
    val layout = measurer.measure(text, HeroType.Digits.copy(fontSize = 100.sp), softWrap = false, maxLines = 1)
    val measured = 100.sp.toPx()
    val scale = size / measured
    scale(scale, scale, at) { drawText(layout, color, at - Offset(if (centred) layout.size.width / 2f else 0f, layout.firstBaseline - measured * HeroType.DIGIT_HEIGHT)) }
}

private class PreviewShapes {
    private val shapes = HashMap<Int, LiveShape>()
    private val path = Path()

    fun path(kind: Int, centre: Offset, radius: Float): Path = shapes.getOrPut(kind) { LiveShape(kind) }.outline(path, centre, radius)

    fun draw(scope: DrawScope, kind: Int, centre: Offset, radius: Float, color: Color) = scope.drawPath(path(kind, centre, radius), color)
}
