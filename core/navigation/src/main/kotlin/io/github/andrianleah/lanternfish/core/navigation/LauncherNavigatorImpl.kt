package io.github.andrianleah.lanternfish.core.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

/** The launcher's [LauncherNavigator]: starts on the home, with focus on its first card. */
@Singleton
internal class LauncherNavigatorImpl @Inject constructor() : LauncherNavigator {
    private val _screen = MutableStateFlow<Screen>(Screen.Home)
    override val screen: StateFlow<Screen> = _screen.asStateFlow()

    private val _homeFocus = MutableStateFlow<HomeFocus>(HomeFocus.First)
    override val homeFocus: StateFlow<HomeFocus> = _homeFocus.asStateFlow()

    private val _homeSignal = MutableStateFlow(0)
    override val homeSignal: StateFlow<Int> = _homeSignal.asStateFlow()

    override fun navigate(to: Screen, focus: HomeFocus) {
        _homeFocus.value = focus
        _screen.value = to
    }

    override fun back() {
        if (_screen.value != Screen.Home) navigate(Screen.Home, _homeFocus.value)
    }

    override fun onHomePressed() {
        navigate(Screen.Home, HomeFocus.First)
        _homeSignal.update { it + 1 }
    }
}
