package io.github.andrianleah.lanternfish.feature.background

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import io.github.andrianleah.lanternfish.core.color.BackgroundTint
import io.github.andrianleah.lanternfish.core.data.PhotoDecoder
import io.github.andrianleah.lanternfish.core.data.Photos
import io.github.andrianleah.lanternfish.core.navigation.FocusedApp
import io.github.andrianleah.lanternfish.core.settings.Background
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings

/** How the background reaches the focused app: it is part of the shell's frame, not a screen with a view model. */
@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface BackgroundEntryPoint {
    fun focusedApp(): FocusedApp
    fun photos(): Photos
    fun photoDecoder(): PhotoDecoder
}

/**
 * The background under the launcher's screens, as [settings] choose it. An animated one follows the card the home
 * writes to [FocusedApp] and draws only while [running]: on the home, with the launcher resumed. A photo stays for as
 * long as the home is [visible].
 */
@Composable
fun LauncherBackground(settings: LauncherSettings, visible: Boolean, running: Boolean) {
    val app = LocalContext.current.applicationContext
    val parts = remember(app) { EntryPointAccessors.fromApplication(app, BackgroundEntryPoint::class.java) }
    if (settings.background == Background.PHOTO) {
        PhotoLayer(settings, visible, running, remember(parts) { parts.photos() }, remember(parts) { parts.photoDecoder() })
    } else {
        LauncherBackground(settings, running, remember(parts) { parts.focusedApp() })
    }
}

/** The background, following [focusedApp] through [focus]; tinted by the focused card's brand when the settings say so. */
@Composable
internal fun LauncherBackground(
    settings: LauncherSettings,
    running: Boolean,
    focusedApp: FocusedApp,
    focus: BackgroundFocus = remember { BackgroundFocus() },
) {
    LaunchedEffect(focusedApp, focus) { focusedApp.state.collect(focus::onHomeFocus) }
    val brand = focus.card?.brand?.takeIf { settings.tintFromApp }
    val tint = remember(brand) { brand?.let(BackgroundTint::from) ?: BackgroundTint.Default }
    // It fills the root, so its size is the root's, in which the home reports the card's centre.
    Box(Modifier.fillMaxSize().onSizeChanged { focus.rootSize = it }) {
        BackgroundLayer(
            kind = settings.background,
            tint = tint,
            focus = focus.point,
            gain = settings.intensity.gain,
            running = running,
            focusKey = focus.focusKey,
        )
    }
}
