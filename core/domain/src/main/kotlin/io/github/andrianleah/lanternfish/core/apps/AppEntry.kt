package io.github.andrianleah.lanternfish.core.apps

data class AppEntry(
    val packageName: String,
    val activityName: String,
    val label: String,
    val isSystem: Boolean,
    val isUpdatedSystem: Boolean,
)
