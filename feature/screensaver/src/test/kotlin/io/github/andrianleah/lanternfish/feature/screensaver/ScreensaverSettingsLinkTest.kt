package io.github.andrianleah.lanternfish.feature.screensaver

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.core.navigation.EXTRA_SETTINGS_SECTION
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf

@RunWith(AndroidJUnit4::class)
class ScreensaverSettingsLinkTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    /** Stands in for the app's launcher activity, which this module cannot see: it answers the leanback launch. */
    private val launcher = ComponentName(context, "${context.packageName}.LauncherActivity")

    @Before fun setUp() {
        val packageManager = shadowOf(context.packageManager)
        packageManager.addActivityIfNotPresent(launcher)
        val leanbackLaunch = IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER) }
        packageManager.addIntentFilterForActivity(launcher, leanbackLaunch)
    }

    @Test
    fun opensScreensaverSettingsAndFinishes() {
        Robolectric.buildActivity(ScreensaverSettingsLink::class.java).create().use { controller ->
            val link = controller.get()
            val started = shadowOf(link).nextStartedActivity
            assertEquals(launcher, started.component)
            assertEquals("SCREENSAVER", started.getStringExtra(EXTRA_SETTINGS_SECTION))
            val flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            assertEquals(flags, started.flags and flags)
            assertTrue(link.isFinishing)
        }
    }
}
