package io.github.andrianleah.lanternfish.core.report

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/** What one run writes down for the next. */
class RunNotesTest {
    @get:Rule val folder = TemporaryFolder()

    private var clock = 1_798_355_760_000L
    private var up = 5_000L
    private val notes get() = File(folder.root, "report")

    private fun start(pid: Int = 1, version: String = "0.6.0", boot: Int = 3, into: File = notes) =
        RunNotes(into, now = { clock }, elapsed = { up }).also { it.begin(pid, version, boot) }

    private fun pass(seconds: Int) {
        clock += seconds * 1000
        up += seconds * 1000
    }

    @Test
    fun theFirstRunHasNoneBeforeIt() = assertNull(start().before)

    @Test
    fun itSaysWhoRanOnWhichScreenForHowLongAndWithHowMuchMemory() {
        start(pid = 7).apply {
            pass(2)
            screen("All apps")
            pass(11)
            memory(freeMb = 214)
            save()
        }
        val left = clock
        pass(60)
        assertEquals(LastRun(7, "0.6.0", boot = 3, "All apps", seconds = 13, freeMb = 214, at = left, onScreen = true, home = null, closings = 0, trace = null), start(pid = 8).before)
    }

    @Test
    fun oneThatLeftTheScreenSaysSoUntilItIsBack() {
        start().apply {
            screen("All apps")
            left()
            save()
        }
        assertFalse(start().apply { screen("All apps"); left(); screen("Settings, About"); save() }.before!!.onScreen)
        assertTrue(start().before!!.onScreen)
    }

    @Test
    fun oneThatIsStartingHasNoScreenYet() {
        start().apply {
            shown()
            save()
        }
        val before = start().before!!
        assertNull(before.screen)
        assertTrue(before.onScreen)
    }

    /** Android starts Lanternfish Launcher for its own work too, between the one that crashed and the one a person opens. */
    @Test
    fun oneThatShowsNothingLeavesWhatTheOneBeforeItWrote() {
        start(pid = 7).apply {
            screen("All apps")
            save()
        }
        start(pid = 8).apply {
            memory(freeMb = 100)
            left()
            save()
        }
        assertEquals(7, start(pid = 9).before?.pid)
    }

    @Test
    fun anErrorStaysWithWhatWasKnownAsItCame() {
        start().apply {
            screen("Settings, About")
            pass(5)
            crashed(Trace(listOf("java.lang.Error", "at com.example.Card.draw:12")), freeMb = 90)
            memory(freeMb = 500) // Another thread may still be at it.
            left()
            save()
        }
        val before = (start().apply { screen("All apps"); save() }.before)!!
        assertEquals(listOf("java.lang.Error", "at com.example.Card.draw:12"), before.trace?.lines)
        assertEquals(90, before.freeMb)
        assertTrue(before.onScreen)
        assertNull("and is the last run's alone", start().before?.trace)
    }

    /** A folder on a disk that takes its time, until [go]; [busy] once it is asked for. */
    private inner class SlowFolder : File(notes.path) {
        val busy = CountDownLatch(1)
        val go = CountDownLatch(1)

        override fun mkdirs(): Boolean {
            busy.countDown()
            go.await(10, TimeUnit.SECONDS)
            return super.mkdirs()
        }
    }

    /** The main thread says what shows, and it may be moving a screen. */
    @Test
    fun whatShowsNeverWaitsForTheDisk() {
        val slow = SlowFolder()
        val run = start(into = slow).apply { screen("All apps") }
        val saving = thread { run.save() }
        slow.busy.await()
        val showing = thread { run.screen("Settings, About") }
        showing.join(2_000)
        val waits = showing.isAlive
        slow.go.countDown()
        listOf(saving, showing).forEach(Thread::join)
        assertFalse(waits)
        run.save()
        assertEquals("Settings, About", start().before?.screen)
    }

    @Test
    fun anErrorThatComesWhileSomethingIsBeingWrittenStays() {
        val slow = SlowFolder()
        val run = start(into = slow).apply { screen("All apps") }
        val saving = thread { run.save() }
        slow.busy.await()
        val crashing = thread { run.crashed(Trace(listOf("java.lang.Error")), 90) }
        slow.go.countDown()
        listOf(saving, crashing).forEach(Thread::join)
        assertEquals(listOf("java.lang.Error"), start().before?.trace?.lines)
    }

    @Test
    fun anErrorBeforeAnythingShowsIsWrittenDownToo() {
        start().crashed(Trace(listOf("java.lang.Error")), 90)
        val before = start().before!!
        assertEquals(listOf("java.lang.Error"), before.trace?.lines)
        assertFalse(before.onScreen)
    }

    @Test
    fun ofTwoErrorsTheFirstCounts() {
        start().apply {
            crashed(Trace(listOf("java.lang.Error")), 90)
            crashed(Trace(listOf("java.lang.IllegalStateException")), 80)
        }
        assertEquals(listOf("java.lang.Error"), start().before?.trace?.lines)
    }

    @Test
    fun aFileThatIsEmptyCutOrOfAnotherKindIsAsNone() {
        start().apply {
            screen("All apps")
            memory(300)
            save()
        }
        val file = notes.listFiles()!!.single()
        val whole = file.readText()
        for (text in listOf("", "\n", whole.take(whole.length / 2), "9\n" + whole.substringAfter('\n'), "\u0000".repeat(200), whole.replace("300", "much"))) {
            file.writeText(text)
            assertNull(text, start().apply { screen("All apps"); save() }.before)
            start().before!!
        }
    }

    @Test
    fun whereNothingCanBeWrittenNothingBreaks() {
        val taken = folder.newFile("taken") // A file where the folder should be.
        start(into = taken).apply {
            screen("All apps")
            save()
            crashed(Trace(listOf("java.lang.Error")), 90)
        }
        assertNull(start(into = taken).before)
    }

    /** The run before this one, after what [goesOn] in a run that began with [closings] of them in a row. */
    private fun after(closings: Int, goesOn: RunNotes.() -> Unit): LastRun {
        start().apply {
            closings(closings)
            screen("Report")
            goesOn()
            save()
        }
        return start().before!!
    }

    @Test
    fun itSaysWhenTheHomeCameInWhileItShows() {
        assertEquals(4, after(0) { pass(4); screen("Home", home = true); pass(6) }.home)
        assertEquals("under another name it is the same", 4, after(0) { pass(4); screen("Home", home = true); pass(6); screen("Home, Stage", home = true) }.home)
        assertNull(after(0) { screen("Home", home = true); screen("All apps") }.home)
        assertEquals("each time anew", 9, after(0) { screen("Home", home = true); pass(5); left(); pass(4); shown() }.home)
    }

    @Test
    fun runsThatClosedAsTheHomeOpenedAreKeptCountOfFromRunToRun() {
        assertEquals(2, after(2) { }.closings)
        assertEquals("its next run begins with them", 2, start().apply { screen("Report"); save() }.run { start().before!!.closings })
        assertEquals(2, after(2) { screen("Home", home = true); pass(30); memory(freeMb = 214) }.closings)
        assertEquals("another app in front of another screen says nothing of the home", 2, after(2) { screen("Settings, About"); pass(300); left() }.closings)
    }

    @Test
    fun onceTheHomeHasStayedOrWasLeftForAnotherAppNoneCounts() {
        assertEquals(0, after(2) { screen("Home", home = true); pass(31); memory(freeMb = 214) }.closings)
        assertEquals(0, after(2) { screen("Home", home = true); pass(5); left() }.closings)
        assertEquals("a crash long after it opened", 0, after(2) { screen("Home", home = true); pass(31); crashed(Trace(listOf("java.lang.Error")), 90) }.closings)
    }

    /** An update may be what mends it. */
    @Test
    fun ofAnotherVersionNoneCounts() {
        after(2) { }
        start(version = "0.7.0").apply { screen("Report"); save() }
        assertEquals(0, start(version = "0.7.0").before!!.closings)
    }
}
