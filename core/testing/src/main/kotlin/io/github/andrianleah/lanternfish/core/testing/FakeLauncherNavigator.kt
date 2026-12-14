package io.github.andrianleah.lanternfish.core.testing

import io.github.andrianleah.lanternfish.core.navigation.HomeFocus
import io.github.andrianleah.lanternfish.core.navigation.LauncherNavigator
import io.github.andrianleah.lanternfish.core.navigation.Screen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** [LauncherNavigator] that moves like the launcher's own; a test may also set its state directly. */
class FakeLauncherNavigator : LauncherNavigator {
    override val screen = MutableStateFlow<Screen>(Screen.Home)
    override val homeFocus = MutableStateFlow<HomeFocus>(HomeFocus.First)
    override val homeSignal = MutableStateFlow(0)

    override fun navigate(to: Screen, focus: HomeFocus) {
        homeFocus.value = focus
        screen.value = to
    }

    override fun back() {
        if (screen.value != Screen.Home) navigate(Screen.Home, homeFocus.value)
    }

    override fun onHomePressed() {
        navigate(Screen.Home, HomeFocus.First)
        homeSignal.update { it + 1 }
    }
}
