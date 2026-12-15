package io.github.andrianleah.lanternfish.core.testing

import io.github.andrianleah.lanternfish.core.update.LauncherUpdates
import io.github.andrianleah.lanternfish.core.update.UpdateState
import io.github.andrianleah.lanternfish.core.update.Version
import kotlinx.coroutines.flow.MutableStateFlow

/** [LauncherUpdates] that shows what a test sets and records what it is asked, in [calls]; nothing goes out. */
class FakeLauncherUpdates(state: UpdateState = UpdateState.NotChecked) : LauncherUpdates {
    override val state = MutableStateFlow(state)
    override val packUpdate = MutableStateFlow<Version?>(null)

    /** The names of the calls, in order. */
    val calls = mutableListOf<String>()

    override fun onResume() { calls += "resume" }

    override fun onPause() { calls += "pause" }

    override fun check() { calls += "check" }

    override fun install() { calls += "install" }

    /** What [justUpdated] answers. */
    var justUpdated = false

    override suspend fun justUpdated(): Boolean = justUpdated

    override fun allowInstalls() { calls += "allow" }
}
