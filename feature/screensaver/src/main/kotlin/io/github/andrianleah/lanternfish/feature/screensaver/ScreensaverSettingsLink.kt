package io.github.andrianleah.lanternfish.feature.screensaver

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import io.github.andrianleah.lanternfish.core.navigation.EXTRA_SETTINGS_SECTION
import io.github.andrianleah.lanternfish.core.navigation.SettingsSection

/**
 * What the system's screensaver settings open for this screensaver (res/xml/dream.xml): the
 * launcher's Screensaver settings, through the launcher's own launch intent. It has no UI and finishes at once.
 */
class ScreensaverSettingsLink : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val launcher = packageManager.getLeanbackLaunchIntentForPackage(packageName)
            ?: packageManager.getLaunchIntentForPackage(packageName)
        launcher?.let {
            startActivity(
                it.putExtra(EXTRA_SETTINGS_SECTION, SettingsSection.SCREENSAVER.name)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            )
        }
        finish()
    }
}
