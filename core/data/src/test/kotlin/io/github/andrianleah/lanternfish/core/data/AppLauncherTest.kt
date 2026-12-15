package io.github.andrianleah.lanternfish.core.data

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class AppLauncherTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun launchReturnsFalseWhenNoIntent() {
        assertFalse(AppLauncher(context).launch("no.such.package"))
    }

    @Test
    fun launchReturnsFalseWhenStartIsDenied() {
        val pm = shadowOf(context.packageManager)
        pm.installPackage(
            PackageInfo().apply {
                packageName = "locked.app"
                applicationInfo = ApplicationInfo().apply { packageName = "locked.app"; name = "locked.app" }
            },
        )
        val activity = ComponentName("locked.app", "locked.app.Main")
        pm.addActivityIfNotPresent(activity)
        pm.addIntentFilterForActivity(
            activity,
            IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) },
        )
        // An activity that is not exported, or asks for a permission the launcher lacks.
        val denying = object : ContextWrapper(context) {
            override fun startActivity(intent: Intent) = throw SecurityException("Permission denial")
        }
        assertFalse(AppLauncher(denying).launch("locked.app"))
    }

    private fun installWith(pkg: String, vararg categories: String) {
        val pm = shadowOf(context.packageManager)
        pm.installPackage(
            PackageInfo().apply {
                packageName = pkg
                applicationInfo = ApplicationInfo().apply { packageName = pkg; name = pkg }
            },
        )
        for (category in categories) {
            val activity = ComponentName(pkg, "$pkg.$category")
            pm.addActivityIfNotPresent(activity)
            pm.addIntentFilterForActivity(
                activity,
                IntentFilter(Intent.ACTION_MAIN).apply { addCategory(category) },
            )
        }
    }

    @Test
    fun launchPackagePrefersLeanback() {
        installWith("both.app", Intent.CATEGORY_LAUNCHER, Intent.CATEGORY_LEANBACK_LAUNCHER)
        assertTrue(AppLauncher(context).launchPackage("both.app"))
        val intent = shadowOf(context as Application).nextStartedActivity
        assertEquals("both.app.${Intent.CATEGORY_LEANBACK_LAUNCHER}", intent.component?.className)
        assertTrue(intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
    }

    @Test
    fun launchPackageFallsBackToThePlainLaunchIntent() {
        installWith("phone.app", Intent.CATEGORY_LAUNCHER)
        assertTrue(AppLauncher(context).launchPackage("phone.app"))
        val intent = shadowOf(context as Application).nextStartedActivity
        assertEquals("phone.app.${Intent.CATEGORY_LAUNCHER}", intent.component?.className)
    }

    @Test
    fun launchPackageReturnsFalseWithoutAnyLaunchIntent() {
        installWith("silent.app")
        assertFalse(AppLauncher(context).launchPackage("silent.app"))
        assertFalse(AppLauncher(context).launchPackage("no.such.package"))
    }

    /** The system as [handlers] make it: what each opens, by class name or action; anything else finds no activity. */
    private fun screensaverSettingsOpen(install: () -> Unit): Intent {
        val app = context as Application
        shadowOf(app).checkActivities(true)
        install()
        AppLauncher(context).openScreensaverSettings()
        return shadowOf(app).nextStartedActivity
    }

    private fun installActivity(component: ComponentName, action: String? = null) {
        val pm = shadowOf(context.packageManager)
        pm.addActivityIfNotPresent(component)
        action?.let {
            pm.addIntentFilterForActivity(component, IntentFilter(it).apply { addCategory(Intent.CATEGORY_DEFAULT) })
        }
    }

    private val tvScreensaver = ComponentName("com.android.tv.settings", "com.android.tv.settings.device.display.daydream.DaydreamActivity")

    @Test
    fun screensaverSettingsAreTheTvsOwn() {
        // Some TVs answer DREAM_SETTINGS with a stub that only says no app can do it: the TV's screen comes first.
        val intent = screensaverSettingsOpen {
            installActivity(tvScreensaver)
            installActivity(ComponentName("stub", "stub.Stub"), Settings.ACTION_DREAM_SETTINGS)
        }
        assertEquals(tvScreensaver, intent.component)
        assertTrue(intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
    }

    @Test
    fun screensaverSettingsFallBackToTheStandardScreen() {
        val intent = screensaverSettingsOpen {
            installActivity(ComponentName("settings", "settings.Dream"), Settings.ACTION_DREAM_SETTINGS)
            installActivity(ComponentName("settings", "settings.Main"), Settings.ACTION_SETTINGS)
        }
        assertEquals(Settings.ACTION_DREAM_SETTINGS, intent.action)
    }

    @Test
    fun screensaverSettingsFallBackToTheSettings() {
        val intent = screensaverSettingsOpen {
            installActivity(ComponentName("settings", "settings.Main"), Settings.ACTION_SETTINGS)
        }
        assertEquals(Settings.ACTION_SETTINGS, intent.action)
    }

    @Test
    fun usageAccessOpensAndroidsList() {
        val app = context as Application
        shadowOf(app).checkActivities(true)
        installActivity(ComponentName("settings", "settings.Usage"), Settings.ACTION_USAGE_ACCESS_SETTINGS)
        AppLauncher(context).openUsageAccess()
        val intent = shadowOf(app).nextStartedActivity
        assertEquals(Settings.ACTION_USAGE_ACCESS_SETTINGS, intent.action)
        // Back returns to the launcher, not to the settings screen that was open before.
        assertTrue(intent.flags and Intent.FLAG_ACTIVITY_CLEAR_TASK != 0)
    }

    @Test
    fun startScreensaverSendsAction() {
        AppLauncher(context).startScreensaver()
        // The launcher's own explicit action, kept inside the app by the package, not the activity's class.
        val intent = shadowOf(context as Application).nextStartedActivity
        assertEquals("io.github.andrianleah.lanternfish.action.START_SCREENSAVER", intent.action)
        assertEquals(context.packageName, intent.`package`)
        assertNull(intent.component)
        assertTrue(intent.flags and Intent.FLAG_ACTIVITY_NEW_TASK != 0)
    }
}
