package io.github.andrianleah.lanternfish

import android.app.Application
import android.content.Context
import dagger.Lazy
import dagger.hilt.android.HiltAndroidApp
import io.github.andrianleah.lanternfish.core.data.CurrentSettings
import io.github.andrianleah.lanternfish.core.data.SettingsStoreHolder
import io.github.andrianleah.lanternfish.core.report.Reports
import io.github.andrianleah.lanternfish.core.report.RunWatch
import io.github.andrianleah.lanternfish.core.report.watchRun
import io.github.andrianleah.lanternfish.core.settings.SettingsStore
import javax.inject.Inject

@HiltAndroidApp
class LauncherApplication : Application(), SettingsStoreHolder {
    /** How this run goes, written down for the next. */
    lateinit var run: RunWatch
        private set

    @Inject lateinit var reports: Lazy<Reports>
    @Inject lateinit var store: Lazy<SettingsStore>
    @Inject lateinit var currentSettings: Lazy<CurrentSettings>

    /** Hilt's one store for the process, there before any receiver runs. */
    override val settingsStore: SettingsStore get() = store.get()

    /** The first thing of the launcher that runs: an error in anything after it is written down. */
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        run = watchRun(this, versionNameOf(base))
    }

    override fun onCreate() {
        super.onCreate()
        if (run.lastMayHaveCrashed) {
            // Whatever begins first, the screensaver too: how the last run ended is asked before this one writes over it.
            // The settings wait: reading them may be what crashed.
            reports.get()
        } else {
            // They start loading with the process, long before any screen draws.
            currentSettings.get()
        }
    }
}

/** The version that runs, as its release is called. */
internal fun versionNameOf(context: Context) = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
