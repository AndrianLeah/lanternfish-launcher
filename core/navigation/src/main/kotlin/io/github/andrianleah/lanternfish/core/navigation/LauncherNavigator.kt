package io.github.andrianleah.lanternfish.core.navigation

import kotlinx.coroutines.flow.StateFlow

/** The current screen and where focus lands on the home; one for the whole launcher. */
interface LauncherNavigator {
    val screen: StateFlow<Screen>

    /** Where focus lands when the home appears next. */
    val homeFocus: StateFlow<HomeFocus>

    /** Bumped on every press of the Home key, so that the home resets even when it is already shown. */
    val homeSignal: StateFlow<Int>

    /** Shows [to]; [focus] is where focus lands when the home appears. */
    fun navigate(to: Screen, focus: HomeFocus = HomeFocus.First)

    /**
     * Back that no screen handled: returns to the home with the focus stored when the home was left, and does
     * nothing on the home itself. Screens that know where focus belongs on the way back call [navigate] with that
     * target instead.
     */
    fun back()

    /** The Home key: the home with focus on its first card, and [homeSignal] bumped. */
    fun onHomePressed()
}
