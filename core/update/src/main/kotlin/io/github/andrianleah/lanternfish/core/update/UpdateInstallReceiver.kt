package io.github.andrianleah.lanternfish.core.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.util.Log
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * The install session's status, passed on to the [Updater] in [events]. It opens nothing itself: by the time Android
 * asks for the user's OK another app may be in front, or this process may be a new one that nobody is waiting on.
 */
class UpdateInstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirm = confirmation(intent)
                val app = context.applicationContext
                val session = intent.getIntExtra(PackageInstaller.EXTRA_SESSION_ID, -1)
                _events.tryEmit(
                    InstallEvent.NeedsUser(session) {
                        runCatching { app.startActivity(checkNotNull(confirm).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                            .onFailure { Log.w("LauncherUpdate", "Android's install question did not open", it) }
                            .isSuccess
                    },
                )
            }
            else -> _events.tryEmit(InstallEvent.Finished(status))
        }
    }

    private fun confirmation(intent: Intent): Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
    } else {
        @Suppress("DEPRECATION")
        intent.getParcelableExtra(Intent.EXTRA_INTENT)
    }

    companion object {
        const val ACTION = "io.github.andrianleah.lanternfish.update.INSTALL_STATUS"
        private val _events = MutableSharedFlow<InstallEvent>(extraBufferCapacity = 4)

        val events: SharedFlow<InstallEvent> = _events.asSharedFlow()
    }
}
