package io.github.andrianleah.lanternfish.core.report

import android.app.Activity
import android.app.Application
import android.content.ComponentCallbacks2
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** The notes follow Lanternfish Launcher as it comes, shows its screens and goes. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class RunWatchTest {
    @get:Rule val folder = TemporaryFolder()
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val there = Thread.getDefaultUncaughtExceptionHandler()
    private val background = TestScope()
    private var free = 300
    private var hangs = false

    private fun notes() = RunNotes(folder.root, now = { 0 }, elapsed = { background.testScheduler.currentTime }).also { it.begin(1, "0.6.0", boot = 3) }

    /** What a start after this moment would read. */
    private fun written(): LastRun? {
        background.runCurrent()
        return notes().before
    }

    private lateinit var run: RunWatch

    @Before
    fun itFollows() {
        run = RunWatch(notes(), freeMb = { free }, answers = { if (hangs) awaitCancellation() }, background.backgroundScope).also { it.follow(app) }
    }

    @After fun asItWas() = Thread.setDefaultUncaughtExceptionHandler(there)

    @Test
    fun itIsThereFromTheFirstActivityBeforeAnyScreen() {
        assertNull(written())
        Robolectric.buildActivity(Activity::class.java).create()
        assertTrue(written()!!.onScreen)
    }

    @Test
    fun aScreenIsWrittenDownWithTheMemoryThereIs() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup()
        run.screen("All apps")
        assertEquals("All apps" to 300, written()!!.run { screen to freeMb })
        free = 200
        run.screen("Add to home")
        assertEquals("Add to home" to 200, written()!!.run { screen to freeMb })
        activity.pause().stop().destroy()
    }

    @Test
    fun theMemoryIsAskedForAgainEveryHalfMinuteAndWhenAndroidRunsShort() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup()
        written()
        free = 200
        background.advanceTimeBy(30_000)
        assertEquals(300, written()!!.freeMb)
        background.advanceTimeBy(1_001)
        assertEquals(200, written()!!.freeMb)
        free = 60
        app.onTrimMemory(ComponentCallbacks2.TRIM_MEMORY_BACKGROUND)
        assertEquals(60, written()!!.freeMb)
        activity.pause().stop().destroy()
    }

    /** The TV may be unplugged or started again at any time, and the way-out page must not come back after a home that opened. */
    @Test
    fun aHomeThatStaysIsWrittenDownAsSoonAsItHas() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup()
        run.notes.closings(2)
        background.advanceTimeBy(19_000) // Another page was there before it.
        run.screen("Home, Stage", home = true)
        background.advanceTimeBy(30_000)
        assertEquals(2, written()!!.closings)
        background.advanceTimeBy(1_001)
        assertEquals(0, written()!!.closings)
        activity.pause().stop().destroy()
    }

    @Test
    fun aHomeThatHangsAsItOpensHasntStayed() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup()
        run.notes.closings(2)
        run.screen("Home, Stage", home = true)
        hangs = true
        background.advanceTimeBy(120_000)
        assertEquals(2 to 0, written()!!.run { closings to seconds })
        activity.pause().stop().destroy()
    }

    @Test
    fun onceOffTheScreenItSaysSoAndAsksNoMore() {
        val activity = Robolectric.buildActivity(Activity::class.java).setup()
        run.screen("All apps")
        activity.pause().stop()
        assertFalse(written()!!.onScreen)
        free = 10
        background.advanceTimeBy(120_000)
        assertEquals(300, written()!!.freeMb)
        activity.restart().start().resume()
        assertTrue(written()!!.onScreen)
        activity.pause().stop().destroy()
    }

    @Test
    fun fromOneActivityToAnotherItStaysOnTheScreen() {
        val home = Robolectric.buildActivity(Activity::class.java).setup()
        home.pause()
        val saver = Robolectric.buildActivity(Activity::class.java).setup()
        home.stop()
        assertTrue(written()!!.onScreen)
        saver.pause().stop().destroy()
        assertFalse(written()!!.onScreen)
    }

    @Test
    fun oneThatClosesBeforeItShowsLeavesNothingOnTheScreen() {
        Robolectric.buildActivity(Activity::class.java).create().destroy()
        assertFalse(written()!!.onScreen)
    }

    @Test
    fun anAppThatIsWatchedWritesDownItsErrorsWithThisVersionAndProcess() {
        Thread.setDefaultUncaughtExceptionHandler { _, _ -> }
        watchRun(app, "0.6.0")
        Thread { throw IllegalStateException("com.netflix.ninja") }.apply { start() }.join()
        val kept = RunNotes(File(app.noBackupFilesDir, "report"), now = { 0 }, elapsed = { 0 }).also { it.begin(1, "0.6.0", boot = 3) }.before!!
        assertEquals("java.lang.IllegalStateException", kept.trace?.lines?.first())
        assertEquals(android.os.Process.myPid() to "0.6.0", kept.run { pid to version })
    }

    /** Android's own screensaver is no activity: nobody tells of it but itself. */
    @Test
    fun theScreensaverIsOnTheScreenByItself() {
        run.screensaver("Album")
        assertEquals("Screensaver, Album" to true, written()!!.run { screen to onScreen })
        free = 200
        background.advanceTimeBy(31_001)
        assertEquals("its memory is asked for too", 200, written()!!.freeMb)
        run.screensaver(null)
        assertFalse(written()!!.onScreen)
    }

    @Test
    fun overTheHomeTheScreensaverTakesItsPlaceUntilItEnds() {
        val home = Robolectric.buildActivity(Activity::class.java).setup()
        run.screen("Home, Stage", home = true)
        run.screensaver("Window")
        home.pause().stop()
        assertEquals("Screensaver, Window" to true, written()!!.run { screen to onScreen })
        assertNull(written()!!.home)
        run.screensaver(null)
        assertEquals("Home, Stage" to false, written()!!.run { screen to onScreen })
        home.restart().start().resume()
        assertEquals("Home, Stage" to true, written()!!.run { screen to onScreen })
        home.pause().stop().destroy()
    }

    @Test
    fun whicheverOfTheTwoTellsFirstTheHomeIsBack() {
        val home = Robolectric.buildActivity(Activity::class.java).setup()
        run.screen("Home, Stage", home = true)
        run.screensaver("Window")
        home.pause().stop().restart().start().resume()
        run.screensaver(null)
        assertEquals("Home, Stage" to true, written()!!.run { screen to onScreen })
        home.pause().stop().destroy()
    }

    /** A screen may change under the screensaver, as when the Home key ends it. */
    @Test
    fun aScreenThatComesUnderTheScreensaverIsNamedOnceThatEnds() {
        val home = Robolectric.buildActivity(Activity::class.java).setup()
        run.screen("All apps")
        run.screensaver("Window")
        run.screen("Home, Stage", home = true)
        assertEquals("Screensaver, Window", written()!!.screen)
        run.screensaver(null)
        assertEquals("Home, Stage", written()!!.screen)
        home.pause().stop().destroy()
    }
}
