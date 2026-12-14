package io.github.andrianleah.lanternfish.core.navigation

import androidx.compose.ui.geometry.Offset
import io.github.andrianleah.lanternfish.core.color.Argb
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The home's focused card: [packageName] null means the Add card; [brand] is the app's colour, null for none;
 * [centre] is the card's centre in the root, null until it is laid out.
 */
data class FocusedAppState(val packageName: String?, val brand: Argb?, val centre: Offset?)

/** The home's focused card, which the home writes and the background reads; null before the home has focus. */
@Singleton
class FocusedApp @Inject constructor() {
    private val _state = MutableStateFlow<FocusedAppState?>(null)
    val state: StateFlow<FocusedAppState?> = _state.asStateFlow()

    fun set(focused: FocusedAppState?) {
        _state.value = focused
    }
}
