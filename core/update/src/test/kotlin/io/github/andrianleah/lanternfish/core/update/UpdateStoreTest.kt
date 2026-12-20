package io.github.andrianleah.lanternfish.core.update

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.andrianleah.lanternfish.core.testing.InMemoryPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException

class UpdateStoreTest {
    private val record = UpdateRecord(
        checkedAt = 1_000,
        launcher = Release(Version(0, 2, 0), listOf("One", "Two"), "https://x/a.apk", 600_000),
        pack = Version(1, 1, 4),
        handedOver = HandedOver(Version(0, 2, 0), 1_500),
    )

    @Test
    fun roundTrips() = runTest {
        val store = UpdateStore(InMemoryPreferences())
        assertEquals(UpdateRecord(), store.load())
        store.save(record)
        assertEquals(record, store.load())
        // Nothing of the earlier release stays.
        store.save(UpdateRecord(checkedAt = 2_000))
        assertEquals(UpdateRecord(checkedAt = 2_000), store.load())
        val bare = record.copy(launcher = record.launcher!!.copy(notes = emptyList()))
        store.save(bare)
        assertEquals(bare, store.load())
    }

    @Test
    fun halfARecordIsNoRelease() = runTest {
        val store = UpdateStore(InMemoryPreferences(preferencesOf(stringPreferencesKey("version") to "0.2.0")))
        assertEquals(UpdateRecord(), store.load())
    }

    @Test
    fun storageErrorsAreReportedNotThrown() = runTest {
        val broken = object : DataStore<Preferences> {
            override val data: Flow<Preferences> = flow { throw IOException("full") }
            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences = throw IOException("full")
        }
        val errors = mutableListOf<IOException>()
        val store = UpdateStore(broken, errors::add)
        assertEquals(UpdateRecord(), store.load())
        store.save(record)
        assertEquals(2, errors.size)
    }

    @Test
    fun theDexMetadataRoundTrips() = runTest {
        val store = UpdateStore(InMemoryPreferences())
        val withDm = record.copy(launcher = record.launcher!!.copy(dexMetadata = ReleaseFile("https://x/a-sdk28-30.dm", 40_000)))
        store.save(withDm)
        assertEquals(withDm, store.load())
    }

    /** A pending update saved by 0.5.2 has no dex metadata: it loads, and installs without one. */
    @Test
    fun aRecordWithoutDexMetadataLoadsWithNone() = runTest {
        val saved = preferencesOf(
            stringPreferencesKey("version") to "0.6.0",
            stringPreferencesKey("notes") to "One",
            stringPreferencesKey("url") to "https://x/a.apk",
            longPreferencesKey("size") to 600_000L,
        )
        val store = UpdateStore(InMemoryPreferences(saved))
        assertEquals(Release(Version(0, 6, 0), listOf("One"), "https://x/a.apk", 600_000), store.load().launcher)
    }
}
