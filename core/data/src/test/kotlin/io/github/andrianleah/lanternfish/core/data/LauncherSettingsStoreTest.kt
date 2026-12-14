package io.github.andrianleah.lanternfish.core.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class LauncherSettingsStoreTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun corruptSettingsFileIsReplaced() {
        File(context.filesDir, "datastore/launcher.preferences_pb").apply {
            parentFile?.mkdirs()
            // Not a preferences proto: a varint that never ends.
            writeBytes(ByteArray(16) { 0xFF.toByte() })
        }
        val store = launcherSettingsStore(context)
        runBlocking {
            store.update { it.copy(showLastUsed = false) }
            assertFalse(store.settings.first().showLastUsed)
        }
    }
}
