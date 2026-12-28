package io.github.andrianleah.lanternfish.core.report

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.Instant
import java.util.TimeZone
import kotlin.coroutines.CoroutineContext

/** Which crash a start shows, once, and what Settings has. */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class AndroidReportsTest {
    @get:Rule val folder = TemporaryFolder()
    private val links = ReportLinks(File("../../site/report/words/words-1.txt").readBytes())
    private val zone = TimeZone.getDefault()

    @Before fun inItaly() = TimeZone.setDefault(TimeZone.getTimeZone("Europe/Rome"))
    @After fun asItWas() = TimeZone.setDefault(zone)

    private val crashedAt = Instant.parse("2026-12-27T07:16:30Z").toEpochMilli()
    private val fine = LastRun(7, "0.6.0", boot = 3, "All apps", seconds = 13, freeMb = 214, at = crashedAt, onScreen = false, home = null, closings = 0, trace = null)
    private val cut = fine.copy(onScreen = true)
    private fun crash(error: String = "java.lang.Error", place: String = "at com.example.Card.draw:12") =
        fine.copy(trace = Trace(listOf(error, place, "at com.example.Row.show:30")))

    private val asked = mutableListOf<LastRun>()

    /** What this run is told of how many before it closed as the home opened. */
    private val counted = mutableListOf<Int>()

    /** A start after a run that went like [before]. */
    private fun TestScope.start(
        before: LastRun?,
        version: String = "0.6.0",
        background: CoroutineScope = backgroundScope,
        crashesByAndroid: Int? = null,
        ending: suspend (LastRun) -> Ending = { run -> run.trace?.let { Ending.Crash(it, run.at) } ?: Ending.Unknown },
    ) = AndroidReports(
        folder = File(folder.root, "report"),
        before = before,
        version = version,
        device = { Device("NVIDIA SHIELD Android TV", "11", 64, freeMb = 500, totalMb = 1946) },
        endingOf = {
            asked += it
            ending(it)
        },
        count = { counted += it },
        hasRoom = crashesByAndroid == null,
        crashesInARow = { crashesByAndroid ?: error("the notes are enough") },
        links = { links },
        clock = { Instant.parse("2026-12-27T20:40:00Z").toEpochMilli() },
        background = background,
    )

    private val Report?.text get() = links.textIn(this!!.link)!!
    private suspend fun Reports.crashToShow(): Report? = (toShow() as Notice.Crash?)?.report
    private fun Reports.shown(report: Report) = shown(Notice.Crash(report))
    private fun Reports.left(report: Report) = left(Notice.Crash(report))

    @Test
    fun aCrashIsShownByTheNextStartWithWhatWasKnownAsItCame() = runTest {
        val reports = start(crash())
        assertTrue(reports.waiting)
        val report = reports.crashToShow()
        assertEquals("""
            Lanternfish Launcher 0.6.0
            TV: NVIDIA SHIELD Android TV, Android 11, 64-bit
            Memory: 214 MB free of 1.9 GB
            Screen: All apps, 13 s after the start
            When: 27 Dec 2026, 08:16

            java.lang.Error
            at com.example.Card.draw:12
            at com.example.Row.show:30
            """.trimIndent(), report.text)
        assertEquals(Instant.ofEpochMilli(crashedAt), report?.crashedAt)
        assertEquals(report?.link, reports.last.value?.link)
    }

    @Test
    fun aRunThatEndedAsItShouldIsAskedNothing() = runTest {
        for (before in listOf(null, fine)) {
            val reports = start(before)
            assertFalse(reports.waiting)
            assertNull(reports.crashToShow())
            assertNull(reports.last.value)
        }
        assertEquals(emptyList<LastRun>(), asked)
    }

    @Test
    fun onceShownItIsntAgainAndStaysForSettings() = runTest {
        start(crash()).run { shown(crashToShow()!!) }
        runCurrent()
        val next = start(fine)
        assertFalse(next.waiting)
        assertNull(next.crashToShow())
        next.last
        runCurrent()
        assertContains(next.last.value.text, "java.lang.Error")
    }

    @Test
    fun aStartThatShowsNoneLeavesItForTheNext() = runTest {
        start(crash())
        runCurrent()
        val next = start(fine)
        assertTrue(next.waiting)
        assertContains(next.crashToShow().text, "java.lang.Error")
    }

    @Test
    fun theSameErrorInTheSamePlaceIsntShownTwiceButTakesTheOthersPlace() = runTest {
        start(crash("java.lang.IndexOutOfBoundsException: Index: 5, Size: 3")).run { shown(crashToShow()!!) }
        runCurrent()
        val again = start(crash("java.lang.IndexOutOfBoundsException: Index: 9, Size: 2"))
        assertNull(again.crashToShow())
        assertContains(again.last.value.text, "Index: 9")
        assertFalse(again.waiting)
    }

    @Test
    fun anotherErrorAnotherPlaceOrAnotherVersionIsShown() = runTest {
        start(crash()).run { shown(crashToShow()!!) }
        runCurrent()
        assertContains(start(crash("java.lang.IllegalStateException")).run { crashToShow().also { shown(it!!) } }.text, "IllegalState")
        runCurrent()
        assertContains(start(crash(place = "at com.example.Card.measure:9")).run { crashToShow().also { shown(it!!) } }.text, "measure")
        runCurrent()
        assertContains(start(crash().copy(version = "0.7.0"), version = "0.7.0").run { crashToShow().also { shown(it!!) } }.text, "Lanternfish Launcher 0.7.0")
        runCurrent()
        assertNull(start(crash()).crashToShow())
    }

    /** Every error that native code gives up on stops in the same place: who called says which it is. */
    @Test
    fun twoThatStopInTheSamePlaceAreTwoWhenOthersHadCalledIt() = runTest {
        fun abort(caller: String) = fine.copy(trace = Trace(listOf("SIGABRT", "at libc.so abort+63", caller)))
        start(abort("at libGLESv2_mtk.so 0001f3c2")).run { shown(crashToShow()!!) }
        runCurrent()
        assertContains(start(abort("at libwebviewchromium.so 00a1b2c3")).run { crashToShow().also { shown(it!!) } }.text, "webview")
        runCurrent()
        assertNull(start(abort("at libGLESv2_mtk.so 0001f3c2")).crashToShow())
    }

    @Test
    fun whoHadCalledLongBeforeMakesNoOther() = runTest {
        fun deep(first: String) = fine.copy(trace = Trace(listOf("java.lang.Error") + (1..5).map { "at com.example.Card.draw:$it" } + first))
        start(deep("at com.example.Home.show:1")).run { shown(crashToShow()!!) }
        runCurrent()
        assertNull(start(deep("at com.example.Search.show:1")).crashToShow())
    }

    @Test
    fun oneThatWasShownMakesWayForOtherProblemsOnceTheVersionChanges() = runTest {
        start(crash(), version = "0.7.0").run {
            shown(crashToShow()!!)
            last.value!!
        }
        runCurrent()
        val next = start(fine.copy(version = "0.7.0"), version = "0.7.0")
        assertContains(next.now().text, "Lanternfish Launcher 0.7.0")
        assertNull(next.last.value)
    }

    @Test
    fun whereLookingFailsTheStartGoesOnWithoutAReport() = runTest {
        val reports = start(cut) { throw SecurityException("Android says no") }
        assertNull(reports.crashToShow())
        assertNull(reports.last.value)
        assertContains(reports.now().text, "Lanternfish Launcher 0.6.0")
    }

    @Test
    fun oneFromBeforeAnUpdateSaysTheVersionThatCrashed() = runTest {
        assertContains(start(crash(), version = "0.7.0").crashToShow().text, "Lanternfish Launcher 0.6.0\n")
    }

    /** The report's own page may be what crashes, or what comes before it. */
    @Test
    fun oneThatWasAboutToShowAndNeverDidIsntTriedAgain() = runTest {
        start(crash()).crashToShow()
        runCurrent()
        val next = start(crash("java.lang.IllegalStateException", "at com.example.ReportScreen.draw:1"))
        assertNull(next.crashToShow())
        assertContains(next.last.value.text, "ReportScreen")
        runCurrent()
        assertFalse(start(fine).waiting)
    }

    @Test
    fun onTheScreenWithoutAnErrorItShowsNothingAndSaysSoInAReportOfSettings() = runTest {
        val reports = start(cut)
        assertTrue(reports.waiting)
        assertNull(reports.crashToShow())
        assertNull(reports.last.value)
        assertEquals("""
            Lanternfish Launcher 0.6.0
            TV: NVIDIA SHIELD Android TV, Android 11, 64-bit
            Memory: 500 MB free of 1.9 GB
            When: 27 Dec 2026, 21:40
            Last time: stopped on All apps, no error found
            """.trimIndent(), reports.now().text)
        assertNull(reports.now().crashedAt)
        assertContains(start(cut.copy(screen = null)).now().text, "Last time: stopped before its first screen, no error found")
    }

    @Test
    fun itSaysNothingOfTheLastTimeAfterAnUpdateOrWhenSomebodyClosedIt() = runTest {
        assertFalse("Last time" in start(cut, version = "0.7.0").now().text)
        assertFalse("Last time" in start(cut) { Ending.Meant }.now().text)
        assertFalse("Last time" in start(fine).now().text)
        assertFalse("Last time" in start(crash()).now().text)
    }

    @Test
    fun whatAndroidSaysOfTheEndCountsAtItsOwnTime() = runTest {
        val reports = start(cut) { Ending.Crash(Trace(listOf("SIGSEGV", "at libc.so abort+63")), crashedAt + 60_000) }
        assertContains(reports.crashToShow().text, "When: 27 Dec 2026, 08:17\n\nSIGSEGV\nat libc.so abort+63")
    }

    @Test
    fun howLongItRanGoesOnToTheEndThatAndroidTells() = runTest {
        suspend fun screen(later: Long): String {
            val reports = start(cut, ending = { Ending.Crash(Trace(listOf("SIGSEGV", "at libc.so abort+$later")), crashedAt + later) })
            val report = reports.crashToShow()!!
            reports.shown(report)
            runCurrent()
            return report.text.lines()[3]
        }
        assertEquals("Screen: All apps, 34 s after the start", screen(later = 21_000))
        // The TV's clock was set meanwhile, one way or the other.
        assertEquals("Screen: All apps, 13 s after the start", screen(later = 3_600_000))
        assertEquals("Screen: All apps, 13 s after the start", screen(later = -21_000))
    }

    @Test
    fun afterASecondTheStartGoesOnWithoutItAndTheNextOneHasIt() = runTest {
        val reports = start(cut) {
            delay(5_000)
            Ending.Crash(Trace(listOf("SIGSEGV")), null)
        }
        assertNull(reports.crashToShow())
        assertEquals(1_000, currentTime)
        delay(5_000)
        assertContains(reports.last.value.text, "SIGSEGV")
        assertContains(start(fine).crashToShow().text, "SIGSEGV")
    }

    /** Android makes the screen again when what the TV is plugged into changes, and the phone may be about to read the code. */
    @Test
    fun itStaysTheOneToShowUntilItIsLeft() = runTest {
        val reports = start(crash())
        val report = reports.crashToShow()!!
        reports.shown(report)
        runCurrent()
        assertTrue(reports.waiting)
        assertEquals(report, reports.crashToShow())
        reports.left(report)
        assertFalse(reports.waiting)
        assertNull(reports.crashToShow())
    }

    /** It wasn't on the screen: nothing says that its page fails. */
    @Test
    fun oneThatIsReadyTooLateIsShownByTheNextStart() = runTest {
        var slow = false
        val late = mutableListOf<Runnable>()
        val disk = object : CoroutineDispatcher() {
            override fun dispatch(context: CoroutineContext, block: Runnable) {
                if (slow) late += block else backgroundScope.launch { block.run() }
            }
        }
        val reports = start(crash(), background = backgroundScope + disk)
        runCurrent()
        slow = true
        assertNull(reports.crashToShow())
        slow = false
        late.forEach(Runnable::run)
        runCurrent()
        assertContains(start(fine).crashToShow().text, "java.lang.Error")
    }

    /** Lanternfish Launcher was left just as it was about to show: that says nothing against it either. */
    @Test
    fun oneThatNobodyWaitedForIsShownByTheNextStart() = runTest {
        val reports = start(crash())
        runCurrent()
        val opened = launch(start = CoroutineStart.UNDISPATCHED) { reports.crashToShow() }
        opened.cancel()
        runCurrent()
        assertContains(start(fine).crashToShow().text, "java.lang.Error")
    }

    /** Or every start would show it, and one whose page fails would never get further. */
    @Test
    fun whereItsKindCantBeWrittenDownItIsShownOnceAllTheSame() = runTest {
        for (pageFails in listOf(false, true)) {
            val report = start(crash()).run { crashToShow()!!.also { if (!pageFails) shown(it) } }
            File(folder.root, "report/seen/full").mkdirs()
            runCurrent()
            val next = start(fine)
            assertNull(next.crashToShow())
            assertEquals(report.link, next.last.also { runCurrent() }.value?.link)
            assertFalse(start(fine).waiting)
            folder.root.resolve("report").deleteRecursively()
        }
    }

    @Test
    fun oneThatCantBeReadIsntWaitedForAgain() = runTest {
        File(folder.root, "report").mkdirs()
        File(folder.root, "report/new").writeText("half of")
        assertNull(start(fine).crashToShow())
        runCurrent()
        assertFalse(start(fine).waiting)
    }

    @Test
    fun filesThatSayNothingAreAsNone() = runTest {
        start(crash()).run { shown(crashToShow()!!) }
        runCurrent()
        val files = File(folder.root, "report").walk().filter(File::isFile).toList()
        assertTrue(files.isNotEmpty())
        for (text in listOf("", "\n\n", "9\nx\ny\nz", "\u0000".repeat(50))) {
            files.forEach { it.writeText(text) }
            assertNull(start(fine).crashToShow())
            start(fine).now()
        }
    }

    /** Were the report's page to crash then, the next start would show it again, and the one after. */
    @Test
    fun whereItCantBeWrittenDownThatOneIsAboutToShowOnlySettingsHasIt() = runTest {
        File(folder.root, "report").writeText("a file where the folder should be")
        val reports = start(crash())
        assertNull(reports.crashToShow())
        assertContains(reports.last.value.text, "java.lang.Error")
    }

    /** A run that crashed as the home opened, after [closings] that did too. */
    private fun atHome(closings: Int, seconds: Int = 9, home: Int? = 4) =
        crash().copy(screen = "Home, Stage", onScreen = true, seconds = seconds, home = home, closings = closings)

    @Test
    fun theHomeThatClosedTwiceInARowIsKeptFromOpeningOnceItsCrashHasBeenShown() = runTest {
        val first = start(atHome(closings = 0))
        first.shown(first.crashToShow()!!)
        first.left(first.last.value!!)
        assertFalse(first.waiting)
        assertNull(first.toShow())
        runCurrent()
        val second = start(atHome(closings = 1))
        assertEquals(Notice.KeepsClosing, second.toShow())
        assertEquals(listOf(1, 2), counted)
        assertTrue("until it is left", second.waiting)
        assertEquals(Notice.KeepsClosing, second.toShow())
        second.left(Notice.KeepsClosing)
        assertFalse(second.waiting)
        assertNull(second.toShow())
        assertContains(second.last.value.text, "java.lang.Error")
    }

    @Test
    fun aCrashThatHasntBeenShownComesFirst() = runTest {
        val reports = start(atHome(closings = 1))
        val crash = reports.crashToShow()!!
        reports.shown(crash)
        reports.left(crash)
        assertTrue(reports.waiting)
        assertEquals(Notice.KeepsClosing, reports.toShow())
    }

    /** Android's settings may be all that was opened since. */
    @Test
    fun itIsKeptFromOpeningForAsLongAsItHasntStayed() = runTest {
        val reports = start(fine.copy(closings = 2))
        assertTrue(reports.waiting)
        assertEquals(Notice.KeepsClosing, reports.toShow())
        assertEquals("nothing is known of how that run ended", emptyList<LastRun>(), asked)
        assertFalse(start(fine.copy(closings = 1)).waiting)
        assertFalse("another version may have mended it", start(fine.copy(closings = 2), version = "0.7.0").waiting)
    }

    @Test
    fun aCrashElsewhereOrLongAfterTheHomeOpenedDoesntCount() = runTest {
        start(atHome(closings = 1, home = null)).run { crashToShow() }
        assertEquals("on another screen", emptyList<Int>(), counted)
        start(atHome(closings = 1, seconds = 34)).run { crashToShow() }
        assertEquals(listOf(2), counted)
        counted.clear()
        start(atHome(closings = 1, seconds = 35)).run { crashToShow() }
        assertEquals(listOf(0), counted)
    }

    /** The notes are of a moment before: Android's own time says how long the home had stayed. */
    @Test
    fun anErrorInNativeCodeCountsByAndroidsTime() = runTest {
        val run = atHome(closings = 1).copy(trace = null)
        for ((later, count) in listOf(20_000L to 2, 30_000L to 0)) {
            counted.clear()
            start(run) { Ending.Crash(Trace(listOf("SIGSEGV")), crashedAt + later) }.toShow()
            assertEquals(listOf(count), counted)
        }
    }

    /** Android waits for a key before it asks what to do, and then for the person: that isn't a home that stayed. */
    @Test
    fun aHomeThatHangsCountsByWhenItLastAnswered() = runTest {
        for ((lastAnswer, count) in listOf(9 to 2, 40 to 0)) {
            counted.clear()
            val run = atHome(closings = 1, seconds = lastAnswer).copy(trace = null)
            start(run) { Ending.Crash(Trace(listOf("Not answering")), crashedAt + 50_000, hung = true) }.toShow()
            assertEquals(listOf(count), counted)
        }
    }

    /** Nothing may be written down, so the notes are of a run long gone, and a crash may come of just that. */
    @Test
    fun onAFullDiskAndroidsListSaysWhetherTheHomeKeepsClosing() = runTest {
        File(folder.root, "report").writeText("a file where the folder should be")
        assertNull(start(fine, crashesByAndroid = 1).toShow())
        val reports = start(fine, crashesByAndroid = 2)
        assertTrue(reports.waiting)
        assertEquals(Notice.KeepsClosing, reports.toShow())
        reports.left(Notice.KeepsClosing)
        assertNull(reports.toShow())
    }

    /** A TV that has just started may be slow to answer, and what is known already is enough. */
    @Test
    fun whereLookingTakesTooLongAHomeThatKeepsClosingStaysClosedAllTheSame() = runTest {
        val reports = start(atHome(closings = 2)) {
            delay(5_000)
            Ending.Unknown
        }
        assertEquals(Notice.KeepsClosing, reports.toShow())
        assertEquals(1_000, currentTime)
    }

    @Test
    fun closedByAPersonWithTheHomeOpenItCountsNoMore() = runTest {
        start(cut.copy(home = 4, closings = 1)) { Ending.Meant }.toShow()
        assertEquals(listOf(0), counted)
        counted.clear()
        start(cut.copy(home = 4, closings = 1)) { Ending.Unknown }.toShow()
        assertEquals("a TV that was unplugged says nothing", emptyList<Int>(), counted)
    }

    /** Neither may become a loop of its own. */
    @Test
    fun aPageThatWasAboutToShowAndNeverDidLetsTheHomeOpen() = runTest {
        assertEquals(Notice.KeepsClosing, start(fine.copy(closings = 2)).toShow())
        runCurrent()
        val next = start(crash("java.lang.IllegalStateException", "at com.example.KeepsClosing.draw:1").copy(closings = 2))
        assertNull(next.toShow())
        runCurrent()
        val after = start(atHome(closings = 2))
        after.left(after.crashToShow()!!)
        assertEquals("the one after may try again", Notice.KeepsClosing, after.toShow())
    }

    @Test
    fun aPageThatCrashesOnceItShowedLetsTheHomeOpen() = runTest {
        val page = crash("java.lang.IllegalStateException", "at com.example.KeepsClosing.draw:1")
            .copy(screen = Notice.KeepsClosing.SCREEN, onScreen = true, closings = 2)
        val next = start(page)
        next.left(next.crashToShow()!!)
        assertNull("its code, then the home", next.toShow())
        assertNull("the home alone, once that code was shown", start(page).also { runCurrent() }.toShow())
        assertEquals("no home closed", emptyList<Int>(), counted)
    }

    /** Android's settings were opened from it. */
    @Test
    fun aCrashBehindThePageSaysNothingAgainstIt() = runTest {
        val behind = crash().copy(screen = Notice.KeepsClosing.SCREEN, onScreen = false, closings = 2)
        val next = start(behind)
        next.left(next.crashToShow()!!)
        assertEquals(Notice.KeepsClosing, next.toShow())
    }

    @Test
    fun aPageThatShowedMayShowAgain() = runTest {
        val reports = start(fine.copy(closings = 2))
        reports.toShow()
        reports.shown(Notice.KeepsClosing)
        runCurrent()
        assertEquals(Notice.KeepsClosing, start(fine.copy(closings = 2)).toShow())
    }
}

private fun assertContains(text: String, part: String) = assertTrue("$part isn't in\n$text", part in text)
