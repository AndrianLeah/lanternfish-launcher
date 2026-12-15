package io.github.andrianleah.lanternfish.feature.screensaver

import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.Shader
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asAndroidBitmap
import kotlin.math.max

/**
 * A photo as something to fill a shape with. A clip cut to a shape that changes every frame is slow on the Shield, and
 * its edge is rough; a shape filled with the photo is neither.
 */
internal class PhotoFill(bitmap: ImageBitmap) {
    private val width = bitmap.width.toFloat()
    private val height = bitmap.height.toFloat()
    private val matrix = Matrix()
    private val shader = BitmapShader(bitmap.asAndroidBitmap(), Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    private val brush = object : ShaderBrush() {
        override fun createShader(size: Size): Shader = shader
    }

    /** The photo cut to cover [box] from its middle, [zoom] times larger, moved by [drift]. */
    fun over(box: Rect, zoom: Float = 1f, drift: Offset = Offset.Zero): ShaderBrush {
        shader(box, zoom, drift)
        return brush
    }

    /** The same, for a shape. */
    fun shader(box: Rect, zoom: Float = 1f, drift: Offset = Offset.Zero): Shader {
        val scale = max(box.width / width, box.height / height) * zoom
        matrix.setScale(scale, scale)
        matrix.postTranslate(box.center.x - width * scale / 2 + drift.x, box.center.y - height * scale / 2 + drift.y)
        shader.setLocalMatrix(matrix)
        return shader
    }
}
