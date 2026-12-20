package io.github.andrianleah.lanternfish.core.update

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import java.io.IOException

/**
 * What the last check that worked found: when, the launcher's newest release and the pack's newest version. And the
 * update last [handedOver] to Android, when the user asked for one.
 */
data class UpdateRecord(
    val checkedAt: Long? = null,
    val launcher: Release? = null,
    val pack: Version? = null,
    val handedOver: HandedOver? = null,
)

/** The [version] given to Android to install, and when. */
data class HandedOver(val version: Version, val at: Long)

/**
 * The last [UpdateRecord], kept across restarts: Android closes the launcher when it is allowed to install, and the
 * offer has to be there when it comes back. A storage error means no record, never a crash.
 */
class UpdateStore(private val dataStore: DataStore<Preferences>, private val onError: (IOException) -> Unit = {}) {
    suspend fun load(): UpdateRecord = try {
        dataStore.data.first().toRecord()
    } catch (e: IOException) {
        onError(e)
        UpdateRecord()
    }

    suspend fun save(record: UpdateRecord) {
        try {
            dataStore.edit { prefs ->
                prefs.clear()
                record.checkedAt?.let { prefs[Keys.checkedAt] = it }
                record.pack?.let { prefs[Keys.pack] = it.toString() }
                record.handedOver?.let {
                    prefs[Keys.handedOver] = it.version.toString()
                    prefs[Keys.handedOverAt] = it.at
                }
                record.launcher?.let {
                    prefs[Keys.version] = it.version.toString()
                    prefs[Keys.notes] = it.notes.joinToString("\n")
                    prefs[Keys.url] = it.apkUrl
                    prefs[Keys.size] = it.apkSize
                    it.dexMetadata?.let { dm ->
                        prefs[Keys.dmUrl] = dm.url
                        prefs[Keys.dmSize] = dm.size
                    }
                }
            }
        } catch (e: IOException) {
            onError(e)
        }
    }

    private fun Preferences.toRecord(): UpdateRecord {
        val version = this[Keys.version]?.let(Version::parse)
        val url = this[Keys.url]
        val size = this[Keys.size]
        val dmUrl = this[Keys.dmUrl]
        val dmSize = this[Keys.dmSize]
        // Saved by 0.5.2 or earlier, a release has no dex metadata.
        val dexMetadata = if (dmUrl != null && dmSize != null) ReleaseFile(dmUrl, dmSize) else null
        val release = if (version != null && url != null && size != null) {
            Release(version, this[Keys.notes].orEmpty().lines().filter { it.isNotEmpty() }, url, size, dexMetadata)
        } else {
            null
        }
        val handedOver = this[Keys.handedOver]?.let(Version::parse)
        val handedOverAt = this[Keys.handedOverAt]
        return UpdateRecord(
            checkedAt = this[Keys.checkedAt],
            launcher = release,
            pack = this[Keys.pack]?.let(Version::parse),
            handedOver = if (handedOver != null && handedOverAt != null) HandedOver(handedOver, handedOverAt) else null,
        )
    }

    private object Keys {
        val checkedAt = longPreferencesKey("checked_at")
        val version = stringPreferencesKey("version")
        val notes = stringPreferencesKey("notes")
        val url = stringPreferencesKey("url")
        val size = longPreferencesKey("size")
        val dmUrl = stringPreferencesKey("dm_url")
        val dmSize = longPreferencesKey("dm_size")
        val pack = stringPreferencesKey("pack")
        val handedOver = stringPreferencesKey("handed_over")
        val handedOverAt = longPreferencesKey("handed_over_at")
    }
}
