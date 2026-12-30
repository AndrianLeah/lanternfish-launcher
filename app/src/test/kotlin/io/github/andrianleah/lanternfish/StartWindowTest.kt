package io.github.andrianleah.lanternfish

import android.app.Application
import android.content.ComponentName
import android.view.ContextThemeWrapper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * While Android 11 installs an update of the only home, it opens that home over and over, and it can't start until the
 * install ends. On a Shield that was 224 times in 15 seconds: a window of 8 MB for each filled the memory, and the TV
 * turned green and hung (0.5.4 to 0.6.0, 2026-12-30).
 */
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class StartWindowTest {
    @Test
    fun androidPutsUpNoWindowForAHomeThatHasNotStarted() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val home = context.packageManager.getActivityInfo(ComponentName(context, MainActivity::class.java), 0)
        val values = ContextThemeWrapper(context, home.themeResource)
            .obtainStyledAttributes(intArrayOf(android.R.attr.windowDisablePreview))
        try {
            assertTrue(values.getBoolean(0, false))
        } finally {
            values.recycle()
        }
    }
}
