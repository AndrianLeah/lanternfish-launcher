package io.github.andrianleah.lanternfish.core.data

import android.content.Context
import android.util.Log
import io.github.andrianleah.lanternfish.core.settings.SettingsStore

private const val TAG = "LauncherSettings"

/** The launcher's [SettingsStore] in its [preferencesFile]: create it once per process. */
fun launcherSettingsStore(context: Context): SettingsStore = SettingsStore(
    preferencesFile(context, "launcher", TAG),
    onError = { Log.w(TAG, "Settings not read or not saved", it) },
)
