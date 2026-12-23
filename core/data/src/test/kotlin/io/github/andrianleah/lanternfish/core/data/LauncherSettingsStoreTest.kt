package io.github.andrianleah.lanternfish.core.data

import android.content.Context
import android.content.ContextWrapper
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.CoroutineContext

@RunWith(RobolectricTestRunner::class)
class LauncherSettingsStoreTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val context: Context = ApplicationProvider.getApplicationContext()

    /**
     * The first to read a DataStore starts it, and every other reader waits until it is done. A first reader on a
     * thread that is then busy, as the main one is while the launcher starts, must not hold the others up, however far
     * it got.
     */
    @Test
    fun aFirstReaderWhoseThreadIsBlockedHoldsUpNoOther() {
        for (steps in 0..3) {
            val store = launcherSettingsStore(contextWithItsOwnFiles())
            CoroutineScope(BlockedAfter(steps)).launch { store.settings.first() }
            Thread.sleep(200)
            val read = runBlocking(Dispatchers.IO) { withTimeoutOrNull(2_000) { store.settings.first() } }
            assertNotNull("blocked after $steps steps, the first reader held up the next", read)
        }
    }

    /** Each store needs a file of its own: two on the same one fail. */
    private fun contextWithItsOwnFiles(): Context {
        val files = tmp.newFolder()
        return object : ContextWrapper(context) {
            override fun getApplicationContext(): Context = this
            override fun getFilesDir(): File = files
        }
    }

    /** Runs the first [steps] tasks it is given and none after them, as a thread that is blocked from then on. */
    private class BlockedAfter(private val steps: Int) : CoroutineDispatcher() {
        private val given = AtomicInteger()

        override fun dispatch(context: CoroutineContext, block: Runnable) {
            if (given.incrementAndGet() <= steps) Dispatchers.Default.dispatch(context, block)
        }
    }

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
