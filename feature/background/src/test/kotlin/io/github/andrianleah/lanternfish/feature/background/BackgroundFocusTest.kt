package io.github.andrianleah.lanternfish.feature.background

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.core.color.Argb
import io.github.andrianleah.lanternfish.core.color.ShaderPoint
import io.github.andrianleah.lanternfish.core.navigation.FocusedAppState
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackgroundFocusTest {
    private fun card(pkg: String, centre: Offset) = FocusedAppState(pkg, brand = null, centre = centre)

    @Test
    fun addCardKeepsTheLastCard() {
        val focus = BackgroundFocus()
        focus.onHomeFocus(card("app.x", Offset(100f, 100f)))
        assertEquals("app.x", focus.focusKey)

        // X, then the Add card, then X again: the key never changes, so Matrix's ripple does not restart.
        focus.onHomeFocus(FocusedAppState(packageName = null, brand = null, centre = null))
        assertEquals("app.x", focus.focusKey)
        assertEquals("app.x", focus.card?.packageName)

        focus.onHomeFocus(card("app.y", Offset(300f, 100f)))
        assertEquals("app.y", focus.focusKey)
    }

    /** A focus whose root is the 1920 × 1080 screen, so that centres become shader points. */
    private fun onScreen() = BackgroundFocus().apply { rootSize = IntSize(1920, 1080) }

    private fun shaderPoint(centre: Offset) = ShaderPoint.of(centre.x, centre.y, 1920f, 1080f)

    @Test
    fun repeatReportMovesOnlyThePoint() {
        val blue = Argb(0xFF1E88E5.toInt())
        val focus = onScreen()
        focus.onHomeFocus(FocusedAppState("app.x", blue, Offset(480f, 760f)))

        // The same card again, its centre moved as it opens: the glow follows, the key and the tint stay.
        focus.onHomeFocus(FocusedAppState("app.x", blue, Offset(700f, 760f)))
        assertEquals(shaderPoint(Offset(700f, 760f)), focus.point)
        assertEquals("app.x", focus.focusKey)
        assertEquals(blue, focus.card?.brand)
    }

    @Test
    fun nullCentreKeepsTheLastCentre() {
        val focus = onScreen()
        focus.onHomeFocus(card("app.x", Offset(480f, 760f)))

        // Another card, not laid out yet: it becomes the card, and the glow stays where it was.
        focus.onHomeFocus(FocusedAppState("app.y", brand = null, centre = null))
        assertEquals("app.y", focus.focusKey)
        assertEquals(shaderPoint(Offset(480f, 760f)), focus.point)
    }
}
