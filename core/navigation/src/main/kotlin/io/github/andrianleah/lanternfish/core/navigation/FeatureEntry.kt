package io.github.andrianleah.lanternfish.core.navigation

import androidx.compose.runtime.Composable

/** A feature's screens, contributed to the launcher's shell, which shows the first entry that [handles] a screen. */
interface FeatureEntry {
    fun handles(screen: Screen): Boolean

    @Composable
    fun Content(screen: Screen)
}
