package io.github.andrianleah.lanternfish.core.testing

import io.github.andrianleah.lanternfish.core.data.AppActions

/** [AppActions] that records every call; [launch] answers [launchSucceeds]. */
class FakeAppActions : AppActions {
    val launched = mutableListOf<String>()
    val launchedPackages = mutableListOf<String>()
    val appInfoOpened = mutableListOf<String>()
    val uninstalled = mutableListOf<String>()
    var systemSettingsOpened = 0
        private set
    var usageAccessOpened = 0
        private set
    var screensaverSettingsOpened = 0
        private set
    var screensaverStarts = 0
        private set

    /** False stands for an app with no launch activity, or a start the system refuses. */
    var launchSucceeds = true

    override fun launch(pkg: String): Boolean {
        launched += pkg
        return launchSucceeds
    }

    override fun launchPackage(pkg: String): Boolean {
        launchedPackages += pkg
        return launchSucceeds
    }

    override fun openAppInfo(pkg: String) {
        appInfoOpened += pkg
    }

    override fun uninstall(pkg: String) {
        uninstalled += pkg
    }

    override fun openSystemSettings() {
        systemSettingsOpened++
    }

    override fun openUsageAccess() {
        usageAccessOpened++
    }

    override fun openScreensaverSettings() {
        screensaverSettingsOpened++
    }

    override fun startScreensaver() {
        screensaverStarts++
    }
}
