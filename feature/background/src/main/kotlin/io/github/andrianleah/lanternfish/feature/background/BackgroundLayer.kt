package io.github.andrianleah.lanternfish.feature.background

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import io.github.andrianleah.lanternfish.core.color.BackgroundTint
import io.github.andrianleah.lanternfish.core.color.ShaderPoint
import io.github.andrianleah.lanternfish.core.settings.Background
import io.github.andrianleah.lanternfish.core.ui.fullres.LocalUnderlay
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import io.github.andrianleah.lanternfish.designsystem.LocalDisplayScale

/** Test tags of the background layer. */
internal object BackgroundTags {
    const val VIEW = "background.view"
    const val PHOTO = "background.photo"
    fun photo(uri: String) = "background.photo.$uri"
}

/**
 * The animated background: nothing at all for one that is not animated, otherwise a [BackgroundView]
 * tinted by [tint], its glow at [focus] (shader space), its colours scaled by [gain]. While not
 * [running] (off the home, or the activity not resumed) the view is paused and hidden and the
 * layer is black. A new non-null [focusKey], the focused app, restarts Matrix's ripple and brings the app's shape; a new
 * [focus] with the same key only moves the glow.
 */
@Composable
fun BackgroundLayer(
    kind: Background,
    tint: BackgroundTint,
    focus: ShaderPoint?,
    gain: Float,
    running: Boolean,
    modifier: Modifier = Modifier,
    focusKey: String? = null,
) {
    if (!kind.isAnimated) return
    val underlay = LocalUnderlay.current
    val scale = LocalDisplayScale.current
    val area = modifier
        .fillMaxSize()
        .then(if (running) Modifier else Modifier.background(LauncherTheme.neutral.background))
        .testTag(BackgroundTags.VIEW)
    val update: (BackgroundView) -> Unit = { view ->
        view.renderer.setTint(tint)
        view.renderer.setGain(gain)
        focus?.let(view.renderer::setFocus)
        view.setFocusKey(focusKey)
        view.setRunning(running)
    }
    // Each background is its own view and GL context, and so is each display scale: its buffer size is fixed.
    key(kind, scale) {
        if (underlay != null) {
            // Under a host the view lies under the window, which places it. Inside the interface it would be placed
            // by the 4K layer's drawing, in the layer's doubled coordinates: twice as large and off centre.
            val context = LocalContext.current
            val view = remember { BackgroundView(context, kind, scale) }
            DisposableEffect(view) {
                val remove = underlay.place(view)
                onDispose(remove)
            }
            SideEffect { update(view) }
            // Where the interface is transparent the view shows; not running, this paints over it.
            Box(area)
        } else {
            AndroidView(factory = { BackgroundView(it, kind, scale) }, modifier = area, update = update)
        }
    }
}
