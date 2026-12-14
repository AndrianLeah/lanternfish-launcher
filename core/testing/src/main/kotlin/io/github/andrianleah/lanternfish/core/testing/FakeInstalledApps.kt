package io.github.andrianleah.lanternfish.core.testing

import io.github.andrianleah.lanternfish.core.apps.AppEntry
import io.github.andrianleah.lanternfish.core.data.InstalledApps
import io.github.andrianleah.lanternfish.core.data.PackageEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.util.Locale

/** [InstalledApps] that lists what the test sets in [apps] and sends the package events it is given. */
class FakeInstalledApps(
    apps: List<AppEntry> = emptyList(),
    homeActivityPackages: Set<String> = emptySet(),
) : InstalledApps {
    override val apps = MutableStateFlow(apps)
    override val homeActivityPackages = MutableStateFlow(homeActivityPackages)

    /** The device language the test sets; a new value is a language change. */
    override val locale = MutableStateFlow(Locale.getDefault())

    private val events = MutableSharedFlow<PackageEvent>(extraBufferCapacity = 64)
    override val packageEvents: SharedFlow<PackageEvent> = events.asSharedFlow()

    /** How many times [refresh] was called. */
    var refreshes = 0
        private set

    override fun refresh() {
        refreshes++
    }

    /** Sends [event] to the collectors there are now, as a package broadcast does; none are kept for later. */
    fun send(event: PackageEvent) {
        events.tryEmit(event)
    }
}
