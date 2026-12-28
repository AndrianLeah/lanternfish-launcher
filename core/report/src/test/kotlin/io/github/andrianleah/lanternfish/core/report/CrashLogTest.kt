package io.github.andrianleah.lanternfish.core.report

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Android's own log of crashes, as an emulator wrote it. */
class CrashLogTest {
    private fun log(name: String) = javaClass.getResource("/$name")!!.readText()
    private val eleven = log("crash-log-11.txt")

    /** The line in which a process says itself which signal closes it. */
    private fun fatal(pid: Int, signal: String) = "12-27 09:09:02.100  $pid  $pid F libc    : Fatal signal 6 ($signal), code -6 in tid $pid (main)"

    @Test
    fun ofTheProcessThatIsAskedForWhicheverWroteLast() {
        val log = listOf(fatal(3080, "SIGSYS"), eleven.trimEnd(), fatal(3200, "SIGABRT")).joinToString("\n")
        assertEquals("whose lines Android could not get", listOf("SIGSYS"), nativeTrace(log, pid = 3080)?.lines)
        assertEquals(nativeTrace(eleven, pid = 3045)?.lines, nativeTrace(log, pid = 3045)?.lines)
        assertNull(nativeTrace(log, pid = 304))
        assertNull(nativeTrace("", pid = 3045))
    }

    @Test
    fun anErrorInNativeCodeIsItsSignalAndItsLibrariesWithoutTheirFoldersOrBuilds() {
        val lines = nativeTrace(eleven, pid = 3045)!!.lines
        assertEquals("SIGSEGV", lines.first())
        assertEquals("at libart.so MterpInvokeStatic+1860", lines[2])
        assertEquals("at framework.jar android.view.Choreographer\$CallbackRecord.run+24", lines[16])
        assertEquals("at classes21.dex androidx.compose.ui.platform.AndroidUiFrameClock\$withFrameNanos\$2\$callback\$1.doFrame+34", lines[4])
        assertEquals("at its first line", "at classes21.dex androidx.compose.ui.platform.AndroidUiDispatcher.access\$performFrameDispatch", lines[10])
        assertNull(lines.find { "BuildId" in it || "/" in it })
    }

    @Test
    fun whatTheCodeSaidAsItGaveUpIsDroppedAndSoIsWhereTheAppLives() {
        val log = """
            12-27 09:05:47.983  3448  3470 F libc    : Fatal signal 6 (SIGABRT), code -6 in tid 3470 (Photo Sardinia)
            12-27 09:05:47.994  3508  3508 F DEBUG   : *** *** *** *** *** *** *** *** *** *** *** *** *** *** *** ***
            12-27 09:05:47.995  3508  3508 F DEBUG   : pid: 3448, tid: 3470, name: Photo Sardinia  >>> io.github.andrianleah.lanternfish <<<
            12-27 09:05:47.995  3508  3508 F DEBUG   : signal 6 (SIGABRT), code -6 (SI_TKILL), fault addr --------
            12-27 09:05:47.995  3508  3508 F DEBUG   : Abort message: 'no value for "Sardinia 2025"'
            12-27 09:05:48.116  3508  3508 F DEBUG   : backtrace:
            12-27 09:05:48.116  3508  3508 F DEBUG   :     #00 pc 0001a2b4  /data/app/io.example-kPq3==/lib/arm/libplayer.so
            12-27 09:05:48.116  3508  3508 F DEBUG   :     #01 pc 0001a2b8  /data/app/~~kPq3==/io.example-aa==/base.apk!libplayer.so (offset 0x1000) (Player::open(char const*, int)+12)
            12-27 09:05:48.116  3508  3508 F DEBUG   :     #02 pc 0001a2bc  <anonymous:b1de3000>
        """.trimIndent()
        assertEquals(listOf("SIGABRT", "at libplayer.so 0001a2b4", "at libplayer.so Player::open(char const*, int)+12", "at an unknown place 0001a2bc"), nativeTrace(log, pid = 3448)?.lines)
    }

    @Test
    fun aLogThatStopsHalfWayGivesWhatItHas() {
        assertEquals(listOf("SIGSEGV"), nativeTrace(eleven.lines().take(3).joinToString("\n"), pid = 3045)?.lines)
        assertEquals(listOf("SIGSEGV"), nativeTrace(eleven.lines().take(13).joinToString("\n"), pid = 3045)?.lines)
        val cut = eleven.take(eleven.indexOf("(MterpInvokeStatic") + 12)
        assertEquals(2, nativeTrace(cut, pid = 3045)?.lines?.size)
    }
}
