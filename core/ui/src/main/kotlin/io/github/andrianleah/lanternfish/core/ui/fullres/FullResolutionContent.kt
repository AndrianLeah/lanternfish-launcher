package io.github.andrianleah.lanternfish.core.ui.fullres

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable

/**
 * In place of `setContent`: the activity's interface, drawn at the display's resolution where it is larger than the
 * window. Returns the host, whose [FullResolutionHost.renderHeight] lowers that resolution.
 */
fun ComponentActivity.setFullResolutionContent(content: @Composable () -> Unit): FullResolutionHost {
    val host = FullResolutionHost(this)
    host.setContent(content)
    // ComponentActivity's setContentView sets the lifecycle, saved-state and back owners the composition looks up.
    setContentView(host)
    return host
}
