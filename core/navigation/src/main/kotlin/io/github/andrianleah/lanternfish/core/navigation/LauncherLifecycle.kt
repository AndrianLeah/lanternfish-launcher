package io.github.andrianleah.lanternfish.core.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The launcher's resumes, whatever screen shows: features refresh what may have changed while another app was in
 * front, such as the last-used times, and read the clock again, as a ticker waits out deep sleep.
 */
@Singleton
class LauncherLifecycle @Inject constructor() {
    private val _resumes = MutableStateFlow(0)

    /** Bumped on every resume of the launcher's activity. */
    val resumes: StateFlow<Int> = _resumes.asStateFlow()

    fun onResume() {
        _resumes.update { it + 1 }
    }
}
