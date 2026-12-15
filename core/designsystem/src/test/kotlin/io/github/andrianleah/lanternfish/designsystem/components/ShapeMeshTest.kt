package io.github.andrianleah.lanternfish.designsystem.components

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Shader
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShapeMeshTest {
    private val centre = Offset(200f, 200f)

    private fun picture(draw: DrawScope.() -> Unit): Bitmap {
        val image = ImageBitmap(400, 400)
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), Size(400f, 400f)) {
            drawRect(Color.Black)
            draw()
        }
        return image.asAndroidBitmap()
    }

    private fun Bitmap.red(x: Int, y: Int) = android.graphics.Color.red(getPixel(x, y))

    /** Every shape looks as its path does: not one pixel is another colour, but for how its edge is softened. */
    @Test
    fun aShapeIsThePathOfItsOutline() {
        for (kind in 0 until ShapeTable.count) {
            val shape = LiveShape(kind)
            val drawn = picture { with(shape) { drawShape(centre, 180f, 0f, Color.Red) } }
            val expected = picture { drawPath(shape.outline(Path(), centre, 180f), Color.Red) }
            var off = 0L
            for (x in 0 until 400) for (y in 0 until 400) {
                val difference = abs(drawn.red(x, y) - expected.red(x, y))
                assertTrue("shape $kind at $x, $y: $difference", difference < 200)
                off += difference
            }
            // As if a few dozen whole pixels were wrong, along an edge of more than a thousand.
            assertTrue("shape $kind: ${off / 255}", off / 255 < 200)
        }
    }

    @Test
    fun aPhotoFillsAShapeWhereItIs() {
        val photo = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888)
        for (x in 0 until 400) for (y in 0 until 400) photo.setPixel(x, y, if (x < 200) 0xFFFF0000.toInt() else 0xFF0000FF.toInt())
        val shape = LiveShape(0)
        val drawn = picture { with(shape) { drawShape(centre, 150f, 0.3f, BitmapShader(photo, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)) } }
        assertEquals(0xFFFF0000.toInt(), drawn.getPixel(150, 200))
        assertEquals(0xFF0000FF.toInt(), drawn.getPixel(250, 200))
        assertEquals(0xFF000000.toInt(), drawn.getPixel(10, 10))
    }

    /** Of a circle's outline: the first half is there, and the rest is not. */
    @Test
    fun partOfAnOutlineEndsWhereItShould() {
        val mesh = ShapeMesh(256)
        for (i in 0 until 256) {
            mesh.points[2 * i] = 100f * cos(i * 2 * PI / 256).toFloat()
            mesh.points[2 * i + 1] = 100f * sin(i * 2 * PI / 256).toFloat()
        }
        assertEquals(2 * PI.toFloat() * 100f, mesh.length(256), 0.1f)
        mesh.line(256, mesh.length(256) / 2, width = 10f, pixel = 1f)
        assertEquals(-100f, mesh.endX, 0.1f)
        assertEquals(0f, mesh.endY, 0.1f)
        assertEquals(128 * 18, mesh.indexCount)
        mesh.line(256, Float.MAX_VALUE, width = 10f, pixel = 1f)
        assertEquals(100f, mesh.endX, 0.1f)
        assertEquals(256 * 18, mesh.indexCount)
        assertTrue((0 until mesh.indexCount).all { mesh.indices[it] < mesh.vertexCount })
    }
}
