package io.github.andrianleah.lanternfish.core.data

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Looper
import android.util.Log
import androidx.test.core.app.ApplicationProvider
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.settings.TileSize
import io.github.andrianleah.lanternfish.core.testing.inMemorySettingsStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog

/** The launcher's Application as the receiver sees it: it holds the settings. */
class HolderApplication : Application(), SettingsStoreHolder {
    override val settingsStore = inMemorySettingsStore(
        LauncherSettings(homeApps = listOf("app.a", "app.b"), tileSizes = mapOf("app.a" to TileSize.WIDE, "app.b" to TileSize.SMALL)),
    )
}

@RunWith(RobolectricTestRunner::class)
@Config(application = HolderApplication::class)
class PackageRemovedReceiverTest {
    private val app: HolderApplication by lazy { ApplicationProvider.getApplicationContext() }

    @Test
    fun fullyRemovedWhileClosedLeavesHome() {
        val removed = Intent(Intent.ACTION_PACKAGE_FULLY_REMOVED, Uri.parse("package:app.a"))
        // The manifest declares the receiver for the system's broadcast, so it runs without the launcher's process.
        val receivers = app.packageManager.queryBroadcastReceivers(removed, 0).map { it.activityInfo.name }
        assertEquals(listOf(PackageRemovedReceiver::class.java.name), receivers)

        // No store or repository is running. Robolectric leaves the data scheme out of manifest filters when it
        // delivers broadcasts, so this one is addressed to the receiver.
        app.sendBroadcast(Intent(removed).setClassName(app, PackageRemovedReceiver::class.java.name))
        shadowOf(Looper.getMainLooper()).idle()
        val home = runBlocking { withTimeout(5_000) { app.settingsStore.settings.first { "app.a" !in it.homeApps } } }
        assertEquals(listOf("app.b"), home.homeApps)
        // Its tile's size goes with it, as when the launcher is running: installed again, it starts anew.
        assertEquals(mapOf("app.b" to TileSize.SMALL), home.tileSizes)
    }

    @Test
    @Config(application = Application::class)
    fun missingHolderIsLogged() {
        val removed = Intent(Intent.ACTION_PACKAGE_FULLY_REMOVED, Uri.parse("package:app.a"))
        val plain: Application = ApplicationProvider.getApplicationContext()
        plain.sendBroadcast(Intent(removed).setClassName(plain, PackageRemovedReceiver::class.java.name))
        shadowOf(Looper.getMainLooper()).idle()
        val warnings = ShadowLog.getLogsForTag("PackageRemovedReceiver").filter { it.type == Log.WARN }
        assertTrue("no warning logged", warnings.any { "app.a" in it.msg })
    }
}
