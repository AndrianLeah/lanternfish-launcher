package io.github.andrianleah.lanternfish.core.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import dagger.hilt.android.AndroidEntryPoint
import io.github.andrianleah.lanternfish.core.data.di.ApplicationScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * The first thing a new version runs. Android removes the old one from the screen and shows the app that was open
 * before it, so after an update the user confirmed this brings the launcher back. After any other update, such as one
 * from a PC, it leaves the screen alone: someone may be watching something.
 *
 * Android 12 and later let the home app do this; Android 11 ignores it, and the Updates sheet says to press Home.
 */
@AndroidEntryPoint
class UpdatedReceiver : BroadcastReceiver() {
    @Inject lateinit var updates: LauncherUpdates

    @Inject @ApplicationScope lateinit var scope: CoroutineScope

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val pending: PendingResult? = goAsync()
        scope.launch {
            try {
                if (updates.justUpdated()) bringBack(context.applicationContext)
            } finally {
                pending?.finish()
            }
        }
    }

    private fun bringBack(context: Context) {
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val isHome = context.packageManager.resolveActivity(home, PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo?.packageName == context.packageName
        // Where another launcher is the home, this one opens as the app it was.
        val screen = if (isHome) home else context.packageManager.getLeanbackLaunchIntentForPackage(context.packageName)
        runCatching { context.startActivity(screen?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) ?: return) }
            .onFailure { Log.w("LauncherUpdate", "The launcher did not come back after its update", it) }
    }
}
