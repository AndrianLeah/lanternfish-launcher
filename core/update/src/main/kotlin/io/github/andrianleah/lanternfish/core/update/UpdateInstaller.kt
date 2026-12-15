package io.github.andrianleah.lanternfish.core.update

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.provider.Settings
import android.util.Log
import androidx.core.net.toUri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

/**
 * Hands a downloaded APK to Android's `PackageInstaller`. The system then asks the user to confirm, on its own screen,
 * and checks that the APK is signed with the same key as the launcher.
 */
class UpdateInstaller @Inject constructor(@ApplicationContext private val context: Context) : ApkInstaller {
    override val events: Flow<InstallEvent> get() = UpdateInstallReceiver.events

    override fun canInstall(): Boolean = context.packageManager.canRequestPackageInstalls()

    /** Copies [apk] into an install session and commits it, off the main thread; the file is deleted either way. */
    override suspend fun install(apk: File): InstallResult = withContext(Dispatchers.IO) { installNow(apk) }

    private fun installNow(apk: File): InstallResult {
        if (!canInstall()) {
            apk.delete()
            return InstallResult.NeedsPermission
        }
        val installer = context.packageManager.packageInstaller
        var sessionId = -1
        return try {
            val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
                setAppPackageName(context.packageName)
                setSize(apk.length())
            }
            sessionId = installer.createSession(params)
            installer.openSession(sessionId).use { session ->
                apk.inputStream().use { input ->
                    session.openWrite("base.apk", 0, apk.length()).use { output ->
                        input.copyTo(output)
                        session.fsync(output)
                    }
                }
                val status = Intent(context, UpdateInstallReceiver::class.java).setAction(UpdateInstallReceiver.ACTION)
                // Mutable: the system adds the session's status and, when it must ask the user, its confirmation screen.
                val sender = PendingIntent.getBroadcast(
                    context, sessionId, status, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
                )
                session.commit(sender.intentSender)
            }
            InstallResult.Started
        } catch (e: Exception) {
            Log.w(TAG, "The update was not handed to Android", e)
            if (sessionId >= 0) {
                runCatching { installer.abandonSession(sessionId) }
                    .onFailure { Log.w(TAG, "The failed install session could not be abandoned", it) }
            }
            InstallResult.Failed(e.message ?: e.javaClass.simpleName)
        } finally {
            apk.delete()
        }
    }

    override fun abandon(sessionId: Int) {
        runCatching { context.packageManager.packageInstaller.abandonSession(sessionId) }
            .onFailure { Log.w(TAG, "The install session was already gone", it) }
    }

    override fun openPermissionSettings() {
        val screens = listOf(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${context.packageName}".toUri()),
            Intent(Settings.ACTION_SECURITY_SETTINGS),
            Intent(Settings.ACTION_SETTINGS),
        )
        // A TV may lack the first ones: the settings themselves are always there.
        for (screen in screens) {
            val opened = runCatching { context.startActivity(screen.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                .onFailure { Log.w(TAG, "No screen for ${screen.action}") }
                .isSuccess
            if (opened) return
        }
    }

    private companion object {
        const val TAG = "LauncherUpdate"
    }
}
