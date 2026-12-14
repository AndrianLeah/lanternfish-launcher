package io.github.andrianleah.lanternfish.core.data

/** When each app was last used. */
interface UsageStatsSource {
    /** Package to last-used epoch millis over the last 30 days; empty without usage access. */
    suspend fun lastUsed(): Map<String, Long>
}
