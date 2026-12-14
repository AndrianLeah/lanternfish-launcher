package io.github.andrianleah.lanternfish.core.ui

import android.content.Context
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import io.github.andrianleah.lanternfish.core.settings.ClockFormat
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Uses24HourTest {
    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private var recompose by mutableIntStateOf(0)
    private var seen = emptyList<Boolean>()

    private fun device(setting: String) {
        Settings.System.putString(context.contentResolver, Settings.System.TIME_12_24, setting)
    }

    @Composable
    private fun Probe(format: ClockFormat) {
        recompose // read, so that a change recomposes
        seen = seen + clockUses24Hour(format)
    }

    @Test
    fun automaticReadsTheDeviceOnEveryComposition() {
        device("12")
        rule.setContent { Probe(ClockFormat.AUTO) }
        device("24")
        recompose++
        rule.waitForIdle()
        device("12")
        recompose++
        rule.waitForIdle()
        assertEquals(listOf(false, true, false), seen)
    }

    @Test
    fun anExplicitFormatIgnoresTheDevice() {
        device("12")
        rule.setContent {
            LocalContext.current
            Probe(ClockFormat.H24)
        }
        device("24")
        recompose++
        rule.waitForIdle()
        assertEquals(listOf(true, true), seen)
    }
}
