package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
class ShapeTableTest {
    private fun row(index: Int) = ShapeTable.radii.copyOfRange(index * ShapeTable.ANGLES, (index + 1) * ShapeTable.ANGLES)

    /** Every shape is there, round enough to be one line seen from its centre, and reaches 1 somewhere. */
    @Test
    fun everyShapeHasItsDistances() {
        assertEquals(ShapeTable.count * ShapeTable.ANGLES, ShapeTable.radii.size)
        for (i in 0 until ShapeTable.count) {
            val r = row(i)
            assertTrue("shape $i: ${r.min()}", r.min() > 0.5f)
            assertTrue("shape $i: ${r.max()}", r.max() in 0.99f..1.0001f)
            // No jump between neighbours, the last and the first included: an edge in one piece.
            r.indices.forEach { a -> assertEquals("shape $i at $a", r[a], r[(a + 1) % r.size], 0.08f) }
        }
    }

    /** Twelve lobes are twelve peaks in a turn. */
    @Test
    fun theLobesAreWhereTheyShouldBe() {
        val r = row(IconShapes.focus.indexOf(MaterialShapes.Cookie12Sided))
        val peaks = r.indices.count { r[it] > r[(it + r.size - 1) % r.size] && r[it] >= r[(it + 1) % r.size] && r[it] > 0.95f }
        assertEquals(12, peaks)
    }
}
