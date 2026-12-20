package io.github.andrianleah.lanternfish.feature.screensaver

import io.github.andrianleah.lanternfish.core.data.CurrentSettings
import io.github.andrianleah.lanternfish.core.ui.fullres.FullResolutionHost
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Draws the screensaver at the resolution chosen in the launcher's settings: the stored one from the start when the
 * settings are already read, as they are while the launcher runs, else as soon as they are.
 */
internal suspend fun followRenderResolution(settings: CurrentSettings, host: FullResolutionHost) {
    settings.settings.map { it.renderResolution.height }.distinctUntilChanged().collect { host.renderHeight = it }
}
