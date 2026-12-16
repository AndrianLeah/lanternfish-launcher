package io.github.andrianleah.lanternfish.feature.settings

import android.graphics.BitmapFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.core.settings.Background
import io.github.andrianleah.lanternfish.designsystem.components.SettingRowWidth
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.ceil

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class BackgroundPicturesTest {
    // On the Shield at 4K a pixel of the 1920 design is two of the display's. Stretched further, a picture is soft.
    @Test
    fun everyPictureIsAsWideAsItsOptionOnTheShield() {
        val shown = ceil((SettingRowWidth / CHOICES_A_ROW).value * SHIELD_SCALE).toInt()
        val resources = ApplicationProvider.getApplicationContext<android.content.Context>().resources
        for (choice in Choices.filter { it.background !in Undecided }) {
            val picture = choice.preview ?: continue
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(resources, picture, bounds)
            assertTrue("${choice.background}: ${bounds.outWidth} px for $shown", bounds.outWidth >= shown)
        }
    }

    private companion object {
        const val SHIELD_SCALE = 2f

        /**
         * Soft scenes whose earlier pictures stay until a look is chosen for them: rendered sharp from today's shaders
         * they look quite unlike those pictures, which were made brighter and simpler.
         */
        val Undecided = setOf(Background.AURORA, Background.NEBULA, Background.MATRIX)
    }
}
