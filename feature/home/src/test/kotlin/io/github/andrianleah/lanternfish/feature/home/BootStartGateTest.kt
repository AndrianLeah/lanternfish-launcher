package io.github.andrianleah.lanternfish.feature.home

import android.content.Context
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** The gate over the device's boot count and the count it stored: the motion once per boot, across processes. */
@RunWith(AndroidJUnit4::class)
class BootStartGateTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    private fun boot(count: Int) = Settings.Global.putInt(context.contentResolver, Settings.Global.BOOT_COUNT, count)

    @Test
    fun theMotionPlaysOncePerBoot() {
        boot(5)
        assertTrue(BootStartGate(context).take())
        // A new process on the same boot, as after Android closed the launcher.
        assertFalse(BootStartGate(context).take())
        boot(6)
        assertTrue(BootStartGate(context).take())
        assertFalse(BootStartGate(context).take())
    }

    @Test
    fun aBootThatShowedSomethingElseFirstHasHadItsMotion() {
        boot(5)
        BootStartGate(context).passed()
        assertFalse(BootStartGate(context).take())
        boot(6)
        assertTrue(BootStartGate(context).take())
    }
}
