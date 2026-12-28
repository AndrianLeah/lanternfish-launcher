package io.github.andrianleah.lanternfish.core.report

import android.app.ActivityManager
import android.app.ActivityManager.RunningAppProcessInfo
import android.app.Application
import android.app.ApplicationExitInfo
import android.app.ApplicationExitInfo.REASON_ANR
import android.app.ApplicationExitInfo.REASON_CRASH
import android.app.ApplicationExitInfo.REASON_CRASH_NATIVE
import android.app.ApplicationExitInfo.REASON_EXIT_SELF
import android.app.ApplicationExitInfo.REASON_LOW_MEMORY
import android.app.ApplicationExitInfo.REASON_OTHER
import android.app.ApplicationExitInfo.REASON_SIGNALED
import android.app.ApplicationExitInfo.REASON_USER_REQUESTED
import android.app.ApplicationExitInfo.REASON_USER_STOPPED
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowActivityManager.ApplicationExitInfoBuilder

/** What Android says of how a process ended. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [30])
class ExitReasonsTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val last = LastRun(7, "0.6.0", boot = 3, "All apps", seconds = 13, freeMb = 214, at = 1_000, onScreen = true, home = null, closings = 0, trace = null)
    private var log = ""
    private var logRead = 0

    private fun ended(
        reason: Int, status: Int = 0, pid: Int = 7, trace: String? = null, at: Long = 9_000, importance: Int = RunningAppProcessInfo.IMPORTANCE_FOREGROUND,
    ) {
        val info = ApplicationExitInfoBuilder.newBuilder().setPid(pid).setReason(reason).setStatus(status).setTimestamp(at).setImportance(importance)
            .setProcessName(app.packageName).setTraceInputStream(trace?.byteInputStream()).build()
        shadowOf(app.getSystemService(ActivityManager::class.java)).addApplicationExitInfo(info)
    }

    /** How a run went on in Android's words, in the boot of the TV that this one is in too. */
    private fun ending(run: LastRun = last, boot: Int = 3): Ending {
        lateinit var ending: Ending
        runTest { ending = endings(boot).of(run) }
        return ending
    }

    private fun endings(boot: Int = 3) = AndroidEndings(app, boot, readLog = { log.also { logRead++ } })
    private fun Ending.crash() = (this as Ending.Crash).run { trace.lines to at }

    private val nativeLog = """
        12-27 09:05:47.983     7     7 F libc    : Fatal signal 11 (SIGSEGV), code 0, fault addr 0xd70 in tid 7 (ah.lanternfish)
        12-27 09:05:47.995  3508  3508 F DEBUG   : pid: 7, tid: 7, name: ah.lanternfish  >>> io.github.andrianleah.lanternfish <<<
        12-27 09:05:47.995  3508  3508 F DEBUG   : signal 11 (SIGSEGV), code 0 (SI_USER), fault addr --------
        12-27 09:05:48.116  3508  3508 F DEBUG   :     #00 pc 0001ef88  /system/lib/libc.so (syscall+40)
    """.trimIndent()

    @Test
    fun anErrorInNativeCodeHasItsLinesFromTheLogOrAtLeastItsSignal() {
        ended(REASON_CRASH_NATIVE, status = 11)
        assertEquals(listOf("SIGSEGV") to 9_000L, ending().crash())
        log = nativeLog
        assertEquals(listOf("SIGSEGV", "at libc.so syscall+40") to 9_000L, ending().crash())
    }

    @Test
    fun noAnswerHasTheLinesTheMainThreadWasAt() {
        ended(REASON_ANR, trace = ANSWERLESS)
        assertEquals(listOf(
                "Not answering", "at android.os.BinderProxy.transactNative:native", "at android.os.BinderProxy.transact:540",
                "at com.example.Card\$Look.draw", "at android.os.Looper.loop:223",
            ) to 9_000L, ending().crash())
    }

    @Test
    fun noAnswerWithoutLinesIsStillOne() {
        ended(REASON_ANR)
        assertEquals(listOf("Not answering") to 9_000L, ending().crash())
    }

    @Test
    fun noMemoryLeftIsOneWhereTheTVSaysSo() {
        ended(REASON_LOW_MEMORY)
        assertEquals(listOf("Closed for lack of memory") to 9_000L, ending().crash())
    }

    /** The list outlives a restart of the TV, after which another process can have the same number. */
    @Test
    fun whatEndedBeforeTheRunBeganIsOfAnother() {
        val began = 10_000_000L
        val run = last.copy(at = began + last.seconds * 1_000)
        ended(REASON_LOW_MEMORY, at = began - 3_600_000)
        assertEquals(Ending.Unknown, ending(run))
        ended(REASON_LOW_MEMORY, at = began + 20_000)
        assertEquals(listOf("Closed for lack of memory") to began + 20_000, ending(run).crash())
    }

    @Test
    fun closedByAPersonOrByItselfIsNone() {
        for (reason in listOf(REASON_USER_REQUESTED, REASON_USER_STOPPED, REASON_EXIT_SELF)) {
            ended(reason, pid = 100 + reason)
            assertEquals(Ending.Meant, ending(last.copy(pid = 100 + reason)))
        }
    }

    @Test
    fun whatMayBeAnythingIsNotKnown() {
        for (reason in listOf(REASON_SIGNALED, REASON_OTHER)) {
            ended(reason, status = 9, pid = 100 + reason)
            assertEquals(Ending.Unknown, ending(last.copy(pid = 100 + reason)))
        }
    }

    /** With no memory left, or no room on the disk. */
    @Test
    fun anErrorThatCouldntBeWrittenDownIsStillOne() {
        ended(REASON_CRASH)
        assertEquals(listOf("Error not written down") to 9_000L, ending().crash())
    }

    @Test
    fun onlyNoAnswerIsAHang() {
        ended(REASON_ANR)
        ended(REASON_CRASH, pid = 8)
        assertEquals(listOf(true, false), listOf(7, 8).map { (ending(last.copy(pid = it)) as Ending.Crash).hung })
    }

    private fun inARow(vararg ends: Pair<Int, Long>, bootedAt: Long = 0): Int {
        ends.forEachIndexed { index, (reason, seconds) -> ended(reason, pid = 200 + index, at = seconds * 1_000) }
        return endings().crashesInARow(bootedAt = bootedAt * 1_000)
    }

    /** Between one end and the next there is at least the run that the second one ended. */
    @Test
    fun crashesInARowAreThoseThatCameSoonAfterAnotherByAndroidsList() =
        assertEquals(3, inARow(REASON_CRASH to 100, REASON_CRASH to 500, REASON_CRASH_NATIVE to 530, REASON_ANR to 540, REASON_CRASH to 541))

    @Test
    fun oneThatEndedAsItShouldOrRanForLongEndsTheRow() {
        assertEquals("none at all", 0, inARow())
        assertEquals(0, inARow(REASON_CRASH to 100, REASON_CRASH to 101, REASON_USER_REQUESTED to 102))
        assertEquals(1, inARow(REASON_CRASH to 200, REASON_CRASH to 231, REASON_CRASH to 232))
    }

    @Test
    fun crashesOfBeforeTheTVStartedAreInNoRow() = assertEquals(1, inARow(REASON_CRASH to 100, REASON_CRASH to 101, REASON_CRASH to 102, bootedAt = 101))

    @Test
    fun onlyTheLastRunsProcessCounts() {
        ended(REASON_LOW_MEMORY, pid = 8)
        assertEquals(Ending.Unknown, ending())
    }

    /** Android closes a home as any other app while a video needs the memory. */
    @Test
    fun noMemoryLeftIsNoneWhereNobodyWatched() {
        ended(REASON_LOW_MEMORY, importance = RunningAppProcessInfo.IMPORTANCE_CACHED)
        assertEquals(Ending.Meant, ending())
        ended(REASON_LOW_MEMORY, pid = 8, importance = RunningAppProcessInfo.IMPORTANCE_VISIBLE)
        assertEquals(listOf("Closed for lack of memory") to 9_000L, ending(last.copy(pid = 8)).crash())
    }

    /** Which app it was may not have reached Android's list when the next start asks, a moment later. */
    @Test
    fun whatAndroidHasYetToWriteDownIsWaitedForAMoment() = runTest {
        val asked = async { endings().of(last) }
        advanceTimeBy(150)
        assertFalse(asked.isCompleted)
        ended(REASON_CRASH_NATIVE, status = 11)
        assertEquals(listOf("SIGSEGV") to 9_000L, asked.await().crash())
        assertTrue("$currentTime", currentTime < 500)
        assertEquals("or it isn't known", Ending.Unknown, endings().of(last.copy(pid = 8)))
        assertTrue("$currentTime", currentTime < 1_000)
    }

    /** After the TV was unplugged there is nothing to wait for, and the log has gone. */
    @Test
    fun inAnotherBootNothingIsWaitedForNorIsTheLogRead() = runTest {
        assertEquals(Ending.Unknown, endings(boot = 4).of(last))
        assertEquals(0, currentTime)
        ended(REASON_CRASH_NATIVE, status = 11)
        log = nativeLog
        assertEquals(listOf("SIGSEGV") to 9_000L, endings(boot = 4).of(last).crash())
        assertEquals(0, logRead)
    }

    @Test
    fun theLogIsReadForNothingElse() {
        log = nativeLog
        ended(REASON_LOW_MEMORY)
        ending()
        ending(last.copy(pid = 8))
        assertEquals(0, logRead)
    }

    /** Android may say of an error in native code only which signal closed it. */
    @Test
    fun aSignalThatOnlyAnErrorGivesIsOne() {
        ended(REASON_SIGNALED, status = 6)
        assertEquals(listOf("SIGABRT") to 9_000L, ending().crash())
    }

    @Test
    fun anErrorOfKotlinsWhichWasWrittenDownNeedsNobody() {
        val trace = Trace(listOf("java.lang.Error"))
        assertEquals(listOf("java.lang.Error") to 1_000L, ending(last.copy(trace = trace)).crash())
    }

    private companion object {
        val ANSWERLESS = """
            ----- pid 7 at 2026-12-27 09:05:47 -----
            Cmd line: io.github.andrianleah.lanternfish

            suspend all histogram:	Sum: 161us 99% C.I. 1us-43us Avg: 10.062us Max: 43us
            DALVIK THREADS (31):
            "Signal Catcher" daemon prio=10 tid=6 Runnable
              at com.example.Wrong.one(Wrong.java:1)

            "main" prio=5 tid=1 Native
              | group="main" sCount=1 dsCount=0 flags=1 obj=0x72c5e7d8 self=0xe7105410
              | held mutexes=
              native: #00 pc 000b2a75  /apex/com.android.runtime/lib/bionic/libc.so (__ioctl+37)
              at android.os.BinderProxy.transactNative(Native method)
              at android.os.BinderProxy.transact(BinderProxy.java:540)
              - waiting to lock <0x0a> (a java.lang.Object) held by thread 12
              at com.example.Card${'$'}Look.draw(Unknown Source)
              at android.os.Looper.loop(Looper.java:223)

            "OkHttp https://service.example/..." prio=5 tid=12 Native
              at com.example.Wrong.two(Wrong.java:2)
        """.trimIndent()
    }
}
