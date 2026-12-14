package io.github.andrianleah.lanternfish.core.data

import android.content.ActivityNotFoundException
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
        start(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", pkg, null)))
    }

    override fun uninstall(pkg: String) {
        start(Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg")))
    }

    override fun openSystemSettings() {
        start(Intent(Settings.ACTION_SETTINGS))
    }

    /** Sends [ACTION_START_SCREENSAVER] to the launcher itself: the activity that answers it lives elsewhere. */
    override fun startScreensaver() {
        start(Intent(ACTION_START_SCREENSAVER).setPackage(context.packageName))
    }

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
    }
}
