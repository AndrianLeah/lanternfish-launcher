package io.github.andrianleah.lanternfish.feature.background

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import io.github.andrianleah.lanternfish.core.color.BackgroundTint
import io.github.andrianleah.lanternfish.core.settings.Background
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme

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
    focus: Pair<Float, Float>?,
    gain: Float,
    running: Boolean,
    modifier: Modifier = Modifier,
    focusKey: Any? = null,
) {
    if (!kind.isAnimated) return
    // Each background is its own view and GL context.
    key(kind) {
        AndroidView(
            factory = { BackgroundView(it, kind) },
            modifier = modifier
                .fillMaxSize()
                .then(if (running) Modifier else Modifier.background(LauncherTheme.neutral.background))
                .testTag(BackgroundTags.VIEW),
            update = { view ->
                view.renderer.setTint(tint)
                view.renderer.setGain(gain)
                focus?.let { (x, y) -> view.renderer.setFocus(x, y) }
                view.setFocusKey(focusKey)
                view.setRunning(running)
            },
        )
    }
}
