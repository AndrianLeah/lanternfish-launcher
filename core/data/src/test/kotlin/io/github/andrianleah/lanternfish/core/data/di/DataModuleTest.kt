package io.github.andrianleah.lanternfish.core.data.di

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import io.github.andrianleah.lanternfish.core.data.AppActions
import io.github.andrianleah.lanternfish.core.data.AppIcons
import io.github.andrianleah.lanternfish.core.data.AppRepository
import io.github.andrianleah.lanternfish.core.data.BrandColors
import io.github.andrianleah.lanternfish.core.data.CatalogStore
import io.github.andrianleah.lanternfish.core.data.DeviceInfo
import io.github.andrianleah.lanternfish.core.data.HomeAppsStore
import io.github.andrianleah.lanternfish.core.data.InstalledApps
import io.github.andrianleah.lanternfish.core.data.PhotoDecoder
import io.github.andrianleah.lanternfish.core.data.Photos
import io.github.andrianleah.lanternfish.core.data.SystemScreensaver
import io.github.andrianleah.lanternfish.core.data.UsageStatsSource
import io.github.andrianleah.lanternfish.core.settings.SettingsStore
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import javax.inject.Inject

/** The whole data graph builds from DataModule alone, with one instance of each store. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = HiltTestApplication::class)
class DataModuleTest {
    @get:Rule val hilt = HiltAndroidRule(this)

    @Inject lateinit var installedApps: InstalledApps
    @Inject lateinit var appActions: AppActions
    @Inject lateinit var usage: UsageStatsSource
    @Inject lateinit var appIcons: AppIcons
    @Inject lateinit var photos: Photos
    @Inject lateinit var photoDecoder: PhotoDecoder
    @Inject lateinit var systemScreensaver: SystemScreensaver
    @Inject lateinit var deviceInfo: DeviceInfo
    @Inject lateinit var settingsStore: SettingsStore
    @Inject lateinit var homeAppsStore: HomeAppsStore
    @Inject lateinit var catalogStore: CatalogStore
    @Inject lateinit var brandColors: BrandColors
    @Inject lateinit var otherHomeAppsStore: HomeAppsStore
    @Inject lateinit var otherAppIcons: AppIcons

    @Inject @ApplicationScope
    lateinit var scope: CoroutineScope

    @Inject @IoDispatcher
    lateinit var io: CoroutineDispatcher

    @Before fun setUp() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        // Declared in the merged manifest by androidx.core; AppRepository's receivers need it granted.
        shadowOf(app).grantPermissions("${app.packageName}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION")
        hilt.inject()
    }

    @After fun tearDown() {
        (installedApps as AppRepository).close()
        scope.cancel()
    }

    @Test
    fun graphProvidesOneInstanceOfEachStore() {
        assertSame(homeAppsStore, otherHomeAppsStore)
        assertSame(appIcons, otherAppIcons)
    }

    @Test
    fun blockingWorkRunsOnTheSystemsIoDispatcher() {
        assertSame(Dispatchers.IO, io)
    }
}
