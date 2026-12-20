package io.github.andrianleah.lanternfish.core.data.di

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.andrianleah.lanternfish.core.data.AboutReader
import io.github.andrianleah.lanternfish.core.data.AppActions
import io.github.andrianleah.lanternfish.core.data.AppIcons
import io.github.andrianleah.lanternfish.core.data.AppLauncher
import io.github.andrianleah.lanternfish.core.data.AppRepository
import io.github.andrianleah.lanternfish.core.data.CurrentSettings
import io.github.andrianleah.lanternfish.core.data.DeviceInfo
import io.github.andrianleah.lanternfish.core.data.DisplayScreenScale
import io.github.andrianleah.lanternfish.core.data.IconRepository
import io.github.andrianleah.lanternfish.core.data.ImageDecoderPhotoDecoder
import io.github.andrianleah.lanternfish.core.data.InstalledApps
import io.github.andrianleah.lanternfish.core.data.PhotoDecoder
import io.github.andrianleah.lanternfish.core.data.PhotoRepository
import io.github.andrianleah.lanternfish.core.data.PhotoThumbnails
import io.github.andrianleah.lanternfish.core.data.ScreenScale
import io.github.andrianleah.lanternfish.core.data.SystemPhotoThumbnails
import io.github.andrianleah.lanternfish.core.data.Photos
import io.github.andrianleah.lanternfish.core.data.ScreensaverSystemSettings
import io.github.andrianleah.lanternfish.core.data.LastResolution
import io.github.andrianleah.lanternfish.core.data.PreferencesLastResolution
import io.github.andrianleah.lanternfish.core.data.StoredSettings
import io.github.andrianleah.lanternfish.core.data.SystemScreensaver
import io.github.andrianleah.lanternfish.core.data.UsageRepository
import io.github.andrianleah.lanternfish.core.data.UsageStatsSource
import io.github.andrianleah.lanternfish.core.data.launcherSettingsStore
import io.github.andrianleah.lanternfish.core.data.serialIconDispatcher
import io.github.andrianleah.lanternfish.core.settings.SettingsStore
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Singleton

/** The platform behind its interfaces, the settings, the process-wide scope and the dispatchers. */
@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {
    @Binds abstract fun installedApps(impl: AppRepository): InstalledApps

    @Binds abstract fun appActions(impl: AppLauncher): AppActions

    @Binds abstract fun usageStatsSource(impl: UsageRepository): UsageStatsSource

    @Binds abstract fun appIcons(impl: IconRepository): AppIcons

    @Binds abstract fun photos(impl: PhotoRepository): Photos

    @Binds abstract fun photoDecoder(impl: ImageDecoderPhotoDecoder): PhotoDecoder

    @Binds abstract fun photoThumbnails(impl: SystemPhotoThumbnails): PhotoThumbnails

    @Binds abstract fun screenScale(impl: DisplayScreenScale): ScreenScale

    @Binds abstract fun systemScreensaver(impl: ScreensaverSystemSettings): SystemScreensaver

    @Binds abstract fun currentSettings(impl: StoredSettings): CurrentSettings

    @Binds abstract fun lastResolution(impl: PreferencesLastResolution): LastResolution

    @Binds abstract fun deviceInfo(impl: AboutReader): DeviceInfo

    companion object {
        @Provides
        @Singleton
        fun settingsStore(@ApplicationContext context: Context): SettingsStore = launcherSettingsStore(context)

        @Provides
        @Singleton
        @ApplicationScope
        fun applicationScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

        @Provides
        @Singleton
        @IconDispatcher
        fun iconDispatcher(): CoroutineDispatcher = serialIconDispatcher()

        @Provides
        @IoDispatcher
        fun ioDispatcher(): CoroutineDispatcher = Dispatchers.IO

        @Provides
        @OwnPackage
        fun ownPackage(@ApplicationContext context: Context): String = context.packageName
    }
}
