package io.github.andrianleah.lanternfish.core.testing

import io.github.andrianleah.lanternfish.core.data.UsageStatsSource
import kotlinx.coroutines.flow.MutableStateFlow

/** [UsageStatsSource] that answers what the test sets in [lastUsed], and counts the [reads]. */
class FakeUsageStatsSource(lastUsed: Map<String, Long> = emptyMap()) : UsageStatsSource {
    val lastUsed = MutableStateFlow(lastUsed)

    val access = MutableStateFlow(true)

    var reads = 0
        private set

    override fun hasAccess(): Boolean = access.value

    override suspend fun lastUsed(): Map<String, Long> {
        reads++
        return lastUsed.value
    }
}
