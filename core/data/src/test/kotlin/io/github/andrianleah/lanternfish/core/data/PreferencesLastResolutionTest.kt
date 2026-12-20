package io.github.andrianleah.lanternfish.core.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider

import io.github.andrianleah.lanternfish.core.settings.RenderResolution
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PreferencesLastResolutionTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun nothingIsRememberedAtFirst() = assertNull(PreferencesLastResolution(context).read())

    @Test
    fun aWrittenResolutionIsReadByTheNextProcess() {
        PreferencesLastResolution(context).write(RenderResolution.FHD)
        assertEquals(RenderResolution.FHD, PreferencesLastResolution(context).read())
    }

    /** A resolution a later version wrote and this one doesn't know: the default, until the settings are read. */
    @Test
    fun anUnknownResolutionReadsAsNone() {
        context.getSharedPreferences(PreferencesLastResolution.FILE, Context.MODE_PRIVATE).edit()
            .putString(PreferencesLastResolution.KEY, "UHD8K").commit()
        assertNull(PreferencesLastResolution(context).read())
    }
}
