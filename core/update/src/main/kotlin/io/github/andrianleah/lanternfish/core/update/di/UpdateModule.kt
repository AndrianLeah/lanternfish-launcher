package io.github.andrianleah.lanternfish.core.update.di

import android.content.Context
import android.util.Log
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.emptyPreferences
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.andrianleah.lanternfish.core.data.di.ApplicationScope
import io.github.andrianleah.lanternfish.core.settings.SettingsStore
import io.github.andrianleah.lanternfish.core.update.ApkDownloader
import io.github.andrianleah.lanternfish.core.update.BuildConfig
import io.github.andrianleah.lanternfish.core.update.GitHubReleases
import io.github.andrianleah.lanternfish.core.update.LauncherUpdates
import io.github.andrianleah.lanternfish.core.update.PackageVersions
import io.github.andrianleah.lanternfish.core.update.UpdateInstaller
import io.github.andrianleah.lanternfish.core.update.UpdateStore
import io.github.andrianleah.lanternfish.core.update.Updater
import kotlinx.coroutines.CoroutineScope
import java.io.File
import javax.inject.Singleton

private const val TAG = "LauncherUpdate"

/** The updater over GitHub, the package manager and its own preferences file. */
@Module
@InstallIn(SingletonComponent::class)
object UpdateModule {
    @Provides
    @Singleton
    fun launcherUpdates(
        @ApplicationContext context: Context,
        @ApplicationScope scope: CoroutineScope,
        settings: SettingsStore,
        versions: PackageVersions,
        installer: UpdateInstaller,
    ): LauncherUpdates {
        val userAgent = "LanternfishLauncher/${versions.launcher()}"
        return Updater(
            launcherReleases = GitHubReleases(userAgent, BuildConfig.LAUNCHER_RELEASE),
            packReleases = GitHubReleases(userAgent, BuildConfig.PACK_RELEASE),
            versions = versions,
            store = updateStore(context),
            downloader = ApkDownloader(File(context.cacheDir, "updates"), userAgent),
            installer = installer,
            automatic = { settings.read()?.checkUpdates ?: false },
            scope = scope,
        )
    }

    private fun updateStore(context: Context) = UpdateStore(
        PreferenceDataStoreFactory.create(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
            produceFile = { File(context.filesDir, "datastore/updates.preferences_pb") },
        ),
        onError = { Log.w(TAG, "The last check was not read or not saved", it) },
    )
}
