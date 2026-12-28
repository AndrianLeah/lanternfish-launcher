package io.github.andrianleah.lanternfish.feature.screensaver

import org.junit.Assert.assertTrue
import io.github.andrianleah.lanternfish.core.ui.fullres.FullResolutionHost
import android.view.ViewGroup
import org.junit.Before
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import io.github.andrianleah.lanternfish.core.testing.stillAnimations
import android.app.Activity
import android.os.Looper
import android.service.dreams.DreamService
import androidx.compose.runtime.Recomposer
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.findViewTreeCompositionContext
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.testing.BindValue
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import dagger.hilt.android.testing.HiltTestApplication
import dagger.hilt.android.testing.UninstallModules
import io.github.andrianleah.lanternfish.core.data.CurrentSettings
import io.github.andrianleah.lanternfish.core.data.PhotoDecoder
import io.github.andrianleah.lanternfish.core.data.Photos
import io.github.andrianleah.lanternfish.core.data.di.DataModule
import io.github.andrianleah.lanternfish.core.screensaver.Photo
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.settings.RenderResolution
import io.github.andrianleah.lanternfish.core.settings.ScreensaverStyle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import io.github.andrianleah.lanternfish.core.settings.SettingsStore
import io.github.andrianleah.lanternfish.core.report.ScreenWatch
import io.github.andrianleah.lanternfish.core.testing.FakePhotos
import io.github.andrianleah.lanternfish.core.testing.FakeScreenWatch
import io.github.andrianleah.lanternfish.core.testing.inMemorySettingsStore
import io.github.andrianleah.lanternfish.core.ui.R
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration

/** The system dream over Hilt's graph, with the platform replaced by fakes. */
@HiltAndroidTest
@UninstallModules(DataModule::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi", application = HiltTestApplication::class)
class PhotoDreamServiceTest {
    @get:Rule val hilt = HiltAndroidRule(this)

    @Before fun still() = ApplicationProvider.getApplicationContext<Context>().stillAnimations()

    private fun landscape(id: Long) = Photo(id, "content://media/external/images/media/$id", 1920, 1080, null)

    /** One photo MediaStore lists, and one just copied to the device that it does not list yet. */
    private val fakePhotos = FakePhotos(indexed = listOf(landscape(1)), pending = listOf(landscape(2)))
    private val decoded = mutableListOf<String>()

    @BindValue @JvmField
    val photos: Photos = fakePhotos

    @BindValue @JvmField
    val decoder: PhotoDecoder = PhotoDecoder { uri, _ ->
        decoded += uri
        ImageBitmap(4, 4)
    }

    /** No night clock: the slideshow runs at whatever hour the test does. */
    @BindValue @JvmField
    val settingsStore: SettingsStore = inMemorySettingsStore(LauncherSettings(photoFolder = FakePhotos.FOLDER, nightClockOnly = false))

    /** The launcher's settings as the process keeps them, which the dream reads its resolution from. */
    private val current = MutableStateFlow(LauncherSettings())

    @BindValue @JvmField
    val currentSettings: CurrentSettings = object : CurrentSettings {
        override val settings: StateFlow<LauncherSettings> = current
    }

    private val watch = FakeScreenWatch()

    @BindValue @JvmField
    val screens: ScreenWatch = watch

    private var host: ActivityController<Activity>? = null
    private var dream: PhotoDreamService? = null

    /**
     * Starts the dream as the system does, on a window of its own. Robolectric hosts no dreams, so the window is a
     * bare activity's, set where DreamService keeps it; the dream's own callbacks do the rest.
     */
    private fun startDream(): PhotoDreamService {
        val host = Robolectric.buildActivity(Activity::class.java).setup().also { this.host = it }
        val dream = Robolectric.buildService(PhotoDreamService::class.java).create().get().also { this.dream = it }
        DreamService::class.java.getDeclaredField("mWindow").apply { isAccessible = true }.set(dream, host.get().window)
        dream.onAttachedToWindow()
        dream.onDreamingStarted()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
        return dream
    }

    /** Lets the dream go on until [done]: the settings and a photo's colour are read on other threads, in their own time. */
    private fun until(done: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 10_000
        while (!done() && System.currentTimeMillis() < deadline) {
            Thread.sleep(10)
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(10))
        }
    }

    /**
     * Ends the dream as the system does, and its window with it, then lets the work it started on other threads come
     * back and end. A photo's colour is worked out on another thread, and ends on this one even once the dream is gone.
     * Robolectric empties this thread's queue between tests: a call to Compose still in it would be lost, and Compose,
     * waiting for it, would run nothing more in the tests after.
     */
    @After fun stopDream() {
        val compose = dream?.window?.findViewById<ViewGroup>(android.R.id.content)?.getChildAt(0)
            ?.findViewTreeCompositionContext() as? Recomposer
        dream?.run {
            onDreamingStopped()
            onDetachedFromWindow()
        }
        host?.pause()?.stop()?.destroy()
        shadowOf(Looper.getMainLooper()).idle()
        if (compose != null) {
            until { compose.currentState.value == Recomposer.State.ShutDown }
            assertEquals("The dream's work outlived it", Recomposer.State.ShutDown, compose.currentState.value)
        }
    }

    @Test
    fun dreamGetsInjectedDependencies() {
        val dream = startDream()
        assertSame(settingsStore, dream.screensaver.settingsStore)
        // The slideshow draws from the photos and the decoder: both photos decoded, the one on screen and the next.
        until { decoded.size >= 2 }
        assertEquals(setOf(landscape(1).uri, landscape(2).uri), decoded.toSet())
    }

    /** The system starts it by itself, and no activity of the launcher tells of it. */
    @Test
    fun aReportKnowsWhichScreensaverIsOn() {
        current.value = LauncherSettings(screensaverStyle = ScreensaverStyle.ALBUM)
        val dream = startDream()
        assertEquals(listOf<String?>("Album"), watch.screensavers)
        dream.onDreamingStopped()
        dream.onDetachedFromWindow()
        this.dream = null
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(listOf("Album", null), watch.screensavers)
    }

    @Test
    @Config(qualifiers = "it-rIT-w960dp-h540dp-xhdpi")
    fun dreamFollowsTheDeviceLanguage() {
        val dream = startDream()
        assertEquals("it", dream.baseContext.getString(R.string.ui_language))
    }

    @Test
    fun dreamSurvivesTheWindowDetachingBeforeItStops() {
        val dream = startDream()
        // API 30's order: the window detaches first, then the dream reports it stopped. stopDream() repeats both.
        dream.onDetachedFromWindow()
        dream.onDreamingStopped()
    }

    @Test
    fun theChosenFolderIsReadAtStart() {
        startDream()
        until { fakePhotos.reads.isNotEmpty() }
        assertEquals(listOf(FakePhotos.FOLDER), fakePhotos.reads)
        // The photo just copied there was scanned, once.
        assertEquals(1, fakePhotos.scans)
    }

    @Test
    fun drawsAtTheResolutionChosenInTheSettings() {
        current.value = LauncherSettings(renderResolution = RenderResolution.FHD)
        val dream = startDream()
        val root = dream.window.findViewById<ViewGroup>(android.R.id.content)
        assertEquals(1080, (root.getChildAt(0) as FullResolutionHost).renderHeight)
    }

    @Test
    fun drawsThroughTheFullResolutionHost() {
        val dream = startDream()
        val root = dream.window.findViewById<ViewGroup>(android.R.id.content)
        assertTrue(root.getChildAt(0) is FullResolutionHost)
    }
}
