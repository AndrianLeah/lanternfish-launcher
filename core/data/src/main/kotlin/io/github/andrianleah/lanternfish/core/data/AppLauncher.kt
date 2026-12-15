package io.github.andrianleah.lanternfish.core.data

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** [AppActions] through activity intents, started in a new task. */
class AppLauncher @Inject constructor(@ApplicationContext private val context: Context) : AppActions {
    override fun launch(pkg: String): Boolean {
        val pm = context.packageManager
        val intent = pm.getLeanbackLaunchIntentForPackage(pkg) ?: pm.getLaunchIntentForPackage(pkg)
            ?: return false
        return start(intent)
    }

    override fun launchPackage(pkg: String): Boolean = launch(pkg)

    override fun openAppInfo(pkg: String) {
        startAlone(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", pkg, null)))
    }

    override fun uninstall(pkg: String) {
        start(Intent(Intent.ACTION_DELETE, Uri.fromParts("package", pkg, null)))
    }

    override fun openSystemSettings() {
        start(Intent(Settings.ACTION_SETTINGS))
    }

    override fun openUsageAccess() {
        if (!startAlone(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))) start(Intent(Settings.ACTION_SETTINGS))
    }

    /**
     * Android TV's screen by its name, as the standard action opens nothing there (Android 11), or a stub that only
     * says no app can do it; then that action, then the settings.
     */
    override fun openScreensaverSettings() {
        if (startAlone(Intent().setComponent(TV_SCREENSAVER_SETTINGS))) return
        if (startAlone(Intent(Settings.ACTION_DREAM_SETTINGS))) return
        start(Intent(Settings.ACTION_SETTINGS))
    }

    /** Sends [ACTION_START_SCREENSAVER] to the launcher itself: the activity that answers it lives elsewhere. */
    override fun startScreensaver() {
        start(Intent(ACTION_START_SCREENSAVER).setPackage(context.packageName))
    }

    /** One of Android's settings screens, with no other of them under it: Back returns to the launcher. */
    private fun startAlone(intent: Intent): Boolean = start(intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK))

    /** False when nothing handles [intent], or the activity is not exported or needs a permission we lack. */
    private fun start(intent: Intent): Boolean = try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }

    companion object {
        /** Start now: answered by the launcher's screensaver activity, and kept inside the launcher by its package. */
        const val ACTION_START_SCREENSAVER = "io.github.andrianleah.lanternfish.action.START_SCREENSAVER"

        private val TV_SCREENSAVER_SETTINGS =
            ComponentName("com.android.tv.settings", "com.android.tv.settings.device.display.daydream.DaydreamActivity")
    }
}
