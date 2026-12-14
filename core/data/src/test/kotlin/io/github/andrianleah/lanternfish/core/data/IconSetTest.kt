package io.github.andrianleah.lanternfish.core.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class IconSetTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun onlyInterfaceIconsRemain() {
        val drawables = IconSet.drawables(context.resources)
        assertEquals(13, drawables.size)
        assertTrue(drawables.keys.all { it == "launcher" || it.startsWith("ui_") })
        assertTrue(drawables.values.all { it != 0 })
    }

    @Test
    fun systemIconsMapTheSettingsApp() {
        val systemIcons = IconSet.systemIcons(context.assets)
        assertEquals(mapOf("com.android.tv.settings" to "ui_settings"), systemIcons)
        assertTrue(systemIcons.values.all { it in IconSet.drawables(context.resources) })
    }
}
