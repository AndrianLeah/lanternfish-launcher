package io.github.andrianleah.lanternfish

import io.github.andrianleah.lanternfish.core.ui.fullres.FullResolutionHost
import android.view.ViewGroup
import android.content.Context
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.android.testing.UninstallModules
import dagger.hilt.components.SingletonComponent
import io.github.andrianleah.lanternfish.core.settings.Background
import io.github.andrianleah.lanternfish.core.data.AppActions
import io.github.andrianleah.lanternfish.core.data.AppIcons
import io.github.andrianleah.lanternfish.core.data.CatalogStore
import io.github.andrianleah.lanternfish.core.data.CurrentSettings
import io.github.andrianleah.lanternfish.core.data.DeviceInfo
import io.github.andrianleah.lanternfish.core.data.HomeAppsStore
import io.github.andrianleah.lanternfish.core.data.InstalledApps
import io.github.andrianleah.lanternfish.core.data.PhotoDecoder
import io.github.andrianleah.lanternfish.core.data.PhotoThumbnails
import io.github.andrianleah.lanternfish.core.data.Photos
import io.github.andrianleah.lanternfish.core.data.StoredSettings
import io.github.andrianleah.lanternfish.core.data.SystemScreensaver
import io.github.andrianleah.lanternfish.core.data.UsageStatsSource
import io.github.andrianleah.lanternfish.core.data.di.ApplicationScope
import io.github.andrianleah.lanternfish.core.data.di.DataModule
import io.github.andrianleah.lanternfish.core.data.di.IconDispatcher
import io.github.andrianleah.lanternfish.core.data.di.IoDispatcher
import io.github.andrianleah.lanternfish.core.data.di.OwnPackage
import io.github.andrianleah.lanternfish.core.settings.AllAppsOrder
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.settings.SettingsStore
import io.github.andrianleah.lanternfish.core.testing.FakeAppActions
import io.github.andrianleah.lanternfish.core.testing.FakeAppIcons
import io.github.andrianleah.lanternfish.core.testing.FakeDeviceInfo
import io.github.andrianleah.lanternfish.core.testing.FakeInstalledApps
import io.github.andrianleah.lanternfish.core.testing.FakePhotos
import io.github.andrianleah.lanternfish.core.testing.FakeSystemScreensaver
import io.github.andrianleah.lanternfish.core.testing.FakeUsageStatsSource
import io.github.andrianleah.lanternfish.core.testing.inMemorySettingsStore
import io.github.andrianleah.lanternfish.core.testing.stillAnimations
import io.github.andrianleah.lanternfish.core.testing.testApp
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.concurrent.Executors
import javax.inject.Inject
import javax.inject.Singleton

/** The shell's resume refreshes the catalogue's last-used times, whatever screen shows, over a graph of fakes. */
@HiltAndroidTest
@UninstallModules(DataModule::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi", application = HiltTestApplication::class)
class MainActivityResumeTest {
    @get:Rule val hilt = HiltAndroidRule(this)

    /** The stage turns its shape for as long as it is there, and the looper would never be idle. */
    @Before fun still() = ApplicationProvider.getApplicationContext<Context>().stillAnimations()

    @Module
    @InstallIn(SingletonComponent::class)
    object TestDataModule {
        @Provides @Singleton @ApplicationScope
        fun scope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

        @Provides @Singleton @IconDispatcher
        fun iconDispatcher(): CoroutineDispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()

        @Provides @IoDispatcher
        fun ioDispatcher(): CoroutineDispatcher = Dispatchers.IO

        @Provides @OwnPackage
        fun ownPackage(): String = "launcher"

        @Provides @Singleton
        fun currentSettings(store: SettingsStore, @ApplicationScope scope: CoroutineScope): CurrentSettings =
            StoredSettings(store, scope)
    }

    private val usage = FakeUsageStatsSource()

    @BindValue @JvmField val usageStats: UsageStatsSource = usage
    @BindValue @JvmField val installedApps: InstalledApps = FakeInstalledApps(listOf(testApp("app.a"), testApp("app.b")))
    @BindValue @JvmField val appActions: AppActions = FakeAppActions()
    @BindValue @JvmField val appIcons: AppIcons = FakeAppIcons()
    @BindValue @JvmField val photos: Photos = FakePhotos()
    @BindValue @JvmField val decoder: PhotoDecoder = PhotoDecoder { _, _ -> null }
    @BindValue @JvmField val thumbnails: PhotoThumbnails = PhotoThumbnails { null }
    @BindValue @JvmField val screensaver: SystemScreensaver = FakeSystemScreensaver()
    @BindValue @JvmField val deviceInfo: DeviceInfo = FakeDeviceInfo()

    @BindValue @JvmField
    val settingsStore: SettingsStore =
        // On black, for the same reason: an animated background draws forever.
        inMemorySettingsStore(LauncherSettings(allAppsOrder = AllAppsOrder.RECENT, background = Background.BLACK))

    @Inject lateinit var homeAppsStore: HomeAppsStore
    @Inject lateinit var catalogStore: CatalogStore

    private fun idleUntil(condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 5_000
        while (!condition() && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(10)
        }
        assertTrue("Condition not met in time", condition())
    }

    private fun order() = catalogStore.apps.value?.map { it.packageName }

    @Test
    fun resumeReordersTheCatalogue_beforeAnyAppGridExists() {
        hilt.inject()
        Robolectric.buildActivity(MainActivity::class.java).setup().use { controller ->
            // The catalogue has started: no All apps screen has ever been opened.
            idleUntil { order() == listOf("app.a", "app.b") }

            // An app used while another one was in front: nothing changes until the launcher resumes.
            usage.lastUsed.value = mapOf("app.b" to 200L)
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(listOf("app.a", "app.b"), order())

            controller.pause().stop().restart().start().resume()
            idleUntil { order() == listOf("app.b", "app.a") }
        }
    }

    @Test
    fun drawsThroughTheFullResolutionHost() {
        hilt.inject()
        Robolectric.buildActivity(MainActivity::class.java).setup().use { controller ->
            val root = controller.get().findViewById<ViewGroup>(android.R.id.content)
            assertTrue(root.getChildAt(0) is FullResolutionHost)
        }
    }
}
