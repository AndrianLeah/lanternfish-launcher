package io.github.andrianleah.lanternfish.core.data

import android.content.Context
import android.util.Log
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import io.github.andrianleah.lanternfish.core.settings.SettingsStore
import java.io.File

private const val TAG = "LauncherSettings"

/**
 * The launcher's [SettingsStore] in its preferences file. Create it once per process: two stores on the same
 * file fail.
 */
fun launcherSettingsStore(context: Context): SettingsStore {
    val appContext = context.applicationContext
    return SettingsStore(
        PreferenceDataStoreFactory.create(
            // A file that no longer parses starts again from the defaults, instead of failing every read.
            corruptionHandler = ReplaceFileCorruptionHandler { e ->
                Log.w(TAG, "Settings file corrupt, starting from the defaults", e)
                emptyPreferences()
            },
            produceFile = { File(appContext.filesDir, "datastore/launcher.preferences_pb") },
        ),
        onError = { Log.w(TAG, "Settings not read or not saved", it) },
    )
}
