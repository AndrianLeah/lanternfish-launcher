package io.github.andrianleah.lanternfish.core.update

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.os.Looper
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/** The platform's side: the permission, its screen, and the installed versions. */
@RunWith(RobolectricTestRunner::class)
class UpdateInstallerTest {
    private val context: Application = ApplicationProvider.getApplicationContext()
    private val installer = UpdateInstaller(context)

    @Test
    fun withoutPermissionNothingIsInstalledAndNoFileStays() = runTest {
        shadowOf(context.packageManager).setCanRequestPackageInstalls(false)
        val apk = File.createTempFile("update", ".apk")
        assertEquals(InstallResult.NeedsPermission, installer.install(apk))
        assertFalse(apk.exists())
        assertEquals(emptyList<Any>(), context.packageManager.packageInstaller.mySessions)
    }

    @Test
    fun allowOpensTheLaunchersOwnPermissionScreen() {
        installer.openPermissionSettings()
        val screen = shadowOf(context).nextStartedActivity
        assertEquals(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, screen.action)
        assertEquals("package:${context.packageName}", screen.dataString)
    }

    @Test
    fun allowFallsBackWhereThatScreenIsMissing() {
        shadowOf(context).checkActivities(true)
        val settings = ComponentName("com.android.settings", "Settings")
        val packages = shadowOf(context.packageManager)
        packages.addActivityIfNotPresent(settings)
        packages.addIntentFilterForActivity(settings, IntentFilter(Settings.ACTION_SETTINGS).apply { addCategory("android.intent.category.DEFAULT") })
        installer.openPermissionSettings()
        assertEquals(Settings.ACTION_SETTINGS, shadowOf(context).nextStartedActivity.action)
    }

    @Test
    fun versionsComeFromThePackageManager() {
        val versions = PackageVersions(context)
        assertNull(versions.pack())
        fun install(version: String) = shadowOf(context.packageManager).installPackage(
            PackageInfo().apply {
                packageName = LauncherSettings.DEFAULT_ICON_PACK
                versionName = version
            },
        )
        install("1.1.3")
        assertEquals(Version(1, 1, 3), versions.pack())
        // A local build: older than any release.
        install("1.0")
        assertEquals(Version(0, 0, 0), versions.pack())
    }

    /** What the receiver passes on while [send] runs. */
    private fun events(send: () -> Unit): List<InstallEvent> = runBlocking {
        val seen = mutableListOf<InstallEvent>()
        val job = launch(Dispatchers.Unconfined) { installer.events.collect { seen += it } }
        send()
        job.cancel()
        seen
    }

    @Test
    fun aCommittedSessionReportsThroughTheReceiver() = runBlocking {
        shadowOf(context.packageManager).setCanRequestPackageInstalls(true)
        val apk = File.createTempFile("update", ".apk").apply { writeText("apk") }
        assertEquals(InstallResult.Started, installer.install(apk))
        assertFalse(apk.exists())
        val packages = context.packageManager.packageInstaller
        val session = packages.mySessions.single()
        assertEquals(context.packageName, session.appPackageName)
        // Through the PendingIntent the session was committed with, as the system answers.
        val seen = events {
            shadowOf(packages).setSessionFails(session.sessionId)
            shadowOf(Looper.getMainLooper()).idle()
        }
        assertEquals(PackageInstaller.STATUS_FAILURE, (seen.single() as InstallEvent.Finished).status)
    }

    @Test
    fun theUsersOkIsAskedForOnlyWhenTheUpdaterSaysSo() {
        val confirm = Intent("android.content.pm.action.CONFIRM_INSTALL")
        val seen = events {
            UpdateInstallReceiver().onReceive(
                context,
                Intent(UpdateInstallReceiver.ACTION)
                    .putExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_PENDING_USER_ACTION)
                    .putExtra(PackageInstaller.EXTRA_SESSION_ID, 42)
                    .putExtra(Intent.EXTRA_INTENT, confirm),
            )
        }
        assertNull(shadowOf(context).nextStartedActivity)
        val question = seen.single() as InstallEvent.NeedsUser
        assertEquals(42, question.sessionId)
        assertTrue(question.ask())
        assertEquals(confirm.action, shadowOf(context).nextStartedActivity.action)
    }

    @Test
    fun theManifestHasBothReceivers() {
        val packages = context.packageManager
        assertFalse(packages.getReceiverInfo(ComponentName(context, UpdateInstallReceiver::class.java), 0).exported)
        val replaced = Intent(Intent.ACTION_MY_PACKAGE_REPLACED).setPackage(context.packageName)
        assertEquals(
            listOf(UpdatedReceiver::class.java.name),
            packages.queryBroadcastReceivers(replaced, 0).map { it.activityInfo.name },
        )
    }

    /** Android takes a profile for the app in the same session, as base.dm next to base.apk. */
    @Test
    fun theSessionGetsTheApkThenTheDexMetadata() {
        val apk = File("a.apk")
        val dm = File("a.dm")
        assertEquals(listOf("base.apk" to apk, "base.dm" to dm), sessionFiles(apk, dm))
        assertEquals(listOf("base.apk" to apk), sessionFiles(apk, null))
    }

    @Test
    fun bothFilesAreDeletedOnceHandedOver() = runBlocking {
        shadowOf(context.packageManager).setCanRequestPackageInstalls(true)
        val apk = File.createTempFile("update", ".apk").apply { writeText("apk") }
        val dm = File.createTempFile("update", ".dm").apply { writeText("dm") }
        assertEquals(InstallResult.Started, installer.install(apk, dm))
        assertFalse(apk.exists())
        assertFalse(dm.exists())
    }
}

