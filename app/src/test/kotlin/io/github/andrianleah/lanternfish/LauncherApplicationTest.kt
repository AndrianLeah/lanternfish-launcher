package io.github.andrianleah.lanternfish

import android.app.Instrumentation
import android.content.Intent
import android.net.Uri
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.Lazy
import io.github.andrianleah.lanternfish.core.data.CurrentSettings
import io.github.andrianleah.lanternfish.core.data.PackageRemovedReceiver
import io.github.andrianleah.lanternfish.core.report.RunNotes
import io.github.andrianleah.lanternfish.feature.screensaver.PhotoDreamService
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.util.ReflectionHelpers

/** The real Hilt application: one settings store for the process, which the uninstall receiver reaches. */
@RunWith(AndroidJUnit4::class)
class LauncherApplicationTest {
    private val app: LauncherApplication = ApplicationProvider.getApplicationContext()

    @Test
    fun uninstallLeavesTheStoredHome() {
        runBlocking { app.settingsStore.update { it.copy(homeApps = listOf("app.a", "app.b")) } }
        // Robolectric leaves the data scheme out of manifest filters when it delivers broadcasts (the test below
        // checks the filter), so this one is addressed to the receiver.
        val removed = Intent(Intent.ACTION_PACKAGE_FULLY_REMOVED, Uri.parse("package:app.a"))
        app.sendBroadcast(removed.setClassName(app, PackageRemovedReceiver::class.java.name))
        shadowOf(Looper.getMainLooper()).idle()
        val home = runBlocking { withTimeout(5_000) { app.settingsStore.settings.first { "app.a" !in it.homeApps } } }
        assertEquals(listOf("app.b"), home.homeApps)
    }

    @Test
    fun mergedManifestRoutesFullyRemovedToTheReceiver() {
        // The system's broadcast after an uninstall: the merged manifest sends it to core data's receiver, which runs
        // even while the launcher is not.
        val removed = Intent(Intent.ACTION_PACKAGE_FULLY_REMOVED, Uri.parse("package:app.a"))
        val receivers = app.packageManager.queryBroadcastReceivers(removed, 0).map { it.activityInfo }
        val receiver = receivers.single { it.name == PackageRemovedReceiver::class.java.name }
        assertTrue(receiver.exported)
    }

    /** After a crash the reports are asked first, and what crashed may be in anything made with the process. */
    @Test
    fun nothingIsMadeWithTheProcess() {
        val eager = LauncherApplication::class.java.declaredFields
            .filter { it.isAnnotationPresent(Inject::class.java) && it.type != Lazy::class.java }.map { it.name }
        assertEquals(emptyList<String>(), eager)
    }

    /** Whoever left the way-out page for Android's settings finds it again, and reading the settings may be what closes the home. */
    @Test
    fun theSettingsWaitForWhatThereIsToShowFirst() {
        assertTrue("they load with the process", app.currentSettings.isMade)
        val notes = RunNotes(File(app.noBackupFilesDir, "report"), now = { 0 }, elapsed = { 0 })
        notes.begin(1, versionNameOf(app), boot = 0)
        notes.shown()
        notes.closings(2)
        notes.left()
        notes.save()
        val next = Instrumentation.newApplication(LauncherApplication::class.java, app.baseContext) as LauncherApplication
        next.onCreate()
        assertTrue(next.reports.get().waiting)
        assertFalse(next.currentSettings.isMade)
    }

    /** Dagger keeps what it has made in this field of its own. */
    private val Lazy<*>.isMade get() = ReflectionHelpers.getField<Any>(this, "instance") is CurrentSettings

    @Test
    fun screensaverSharesTheSettingsStore() {
        val dream = Robolectric.buildService(PhotoDreamService::class.java).create().get()
        assertSame(app.settingsStore, dream.screensaver.settingsStore)
    }
}
