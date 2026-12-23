package io.github.andrianleah.lanternfish.core.data

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.File

/**
 * The launcher's own preferences file [name]. Create it once per process: two stores on the same file fail. A file that
 * no longer parses starts again empty, instead of failing every read; the log says so under [tag].
 *
 * Every store of the launcher's comes from here, and may be read from any thread ([OffTheCaller]).
 */
fun preferencesFile(context: Context, name: String, tag: String): DataStore<Preferences> {
    val appContext = context.applicationContext
    return OffTheCaller(
        PreferenceDataStoreFactory.create(
            corruptionHandler = ReplaceFileCorruptionHandler { e ->
                Log.w(tag, "The file $name is corrupt, starting again without it", e)
                emptyPreferences()
            },
            produceFile = { File(appContext.filesDir, "datastore/$name.preferences_pb") },
        ),
    )
}

/**
 * [store] with all its work on the IO threads. The first to read a DataStore starts it, holding a lock that every other
 * reader waits for, and between the steps goes on in its own coroutine. On the main thread, busy while the launcher
 * starts, that would hold up all the others: here the caller only receives what was read.
 */
private class OffTheCaller(private val store: DataStore<Preferences>) : DataStore<Preferences> {
    override val data: Flow<Preferences> = store.data.flowOn(Dispatchers.IO)

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
        withContext(Dispatchers.IO) { store.updateData(transform) }
}
