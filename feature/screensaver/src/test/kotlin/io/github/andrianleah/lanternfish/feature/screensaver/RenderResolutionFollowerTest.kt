package io.github.andrianleah.lanternfish.feature.screensaver

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.core.data.CurrentSettings
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.settings.RenderResolution
import io.github.andrianleah.lanternfish.core.ui.fullres.FullResolutionHost
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class RenderResolutionFollowerTest {
    @Test
    fun theHostTakesTheStoredHeightAtOnceAndFollowsItsChanges() = runTest {
        val stored = MutableStateFlow(LauncherSettings(renderResolution = RenderResolution.FHD))
        val settings = object : CurrentSettings {
            override val settings: StateFlow<LauncherSettings> = stored
        }
        val host = FullResolutionHost(ApplicationProvider.getApplicationContext())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { followRenderResolution(settings, host) }
        assertEquals(1080, host.renderHeight)
        stored.value = LauncherSettings(renderResolution = RenderResolution.QHD)
        assertEquals(1440, host.renderHeight)
    }
}
