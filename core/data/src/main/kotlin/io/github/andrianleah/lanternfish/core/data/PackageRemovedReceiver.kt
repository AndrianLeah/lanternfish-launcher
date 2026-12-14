package io.github.andrianleah.lanternfish.core.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import io.github.andrianleah.lanternfish.core.apps.HomeList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Takes an uninstalled app off the stored home list, from the manifest: it also runs when the launcher's process
 * is not, which the home store's own listener cannot. The settings come from the Application, a
 * [SettingsStoreHolder].
 */
class PackageRemovedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_PACKAGE_FULLY_REMOVED) return
        val pkg = intent.data?.schemeSpecificPart ?: return
        val holder = context.applicationContext as? SettingsStoreHolder
        if (holder == null) {
            Log.w(TAG, "The application holds no settings store, so $pkg stays on the home list")
            return
        }
        val store = holder.settingsStore
        val pending = goAsync()
        scope.launch {
            try {
                store.update { it.copy(homeApps = HomeList.remove(it.homeApps, pkg)) }
            } finally {
                pending.finish()
            }
        }
    }

    private companion object {
        const val TAG = "PackageRemovedReceiver"

        /** The write outlives onReceive: goAsync keeps the process for it, for a few seconds at most. */
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
