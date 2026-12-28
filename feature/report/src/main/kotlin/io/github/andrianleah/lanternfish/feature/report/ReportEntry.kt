package io.github.andrianleah.lanternfish.feature.report

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.andrianleah.lanternfish.core.navigation.FeatureEntry
import io.github.andrianleah.lanternfish.core.navigation.LauncherNavigator
import io.github.andrianleah.lanternfish.core.navigation.Screen
import io.github.andrianleah.lanternfish.core.navigation.SettingsSection
import io.github.andrianleah.lanternfish.core.report.Notice
import io.github.andrianleah.lanternfish.core.report.Report
import io.github.andrianleah.lanternfish.core.report.Reports
import io.github.andrianleah.lanternfish.designsystem.AppColorScheme
import io.github.andrianleah.lanternfish.designsystem.AppTheme
import javax.inject.Inject

/**
 * "Report a problem", as the shell shows it for [Screen.Report]: the last crash, or, without one, what can be said for any
 * other problem. It goes back to the settings' row that opened it. After a crash the same page comes by itself ([BeforeHome]).
 */
internal class ReportEntry @Inject constructor(
    private val reports: Reports,
    private val navigator: LauncherNavigator,
) : FeatureEntry {
    override fun handles(screen: Screen): Boolean = screen == Screen.Report

    @Composable
    override fun Content(screen: Screen) {
        val homeFocus by navigator.homeFocus.collectAsStateWithLifecycle()
        val crash by reports.last.collectAsStateWithLifecycle()
        val none by produceState<Report?>(null) { value = reports.now() }
        // Android and the disk are asked before there is anything to say: [none] is there once they have answered.
        val report = none?.let { crash ?: it } ?: return
        AppTheme(AppColorScheme.About) {
            key(report) {
                ReportPage(
                    report, afterCrash = false,
                    onShown = { if (report.crashedAt != null) reports.shown(Notice.Crash(report)) },
                    onLeave = { navigator.navigate(Screen.Settings(SettingsSection.ABOUT, onReport = true), homeFocus) },
                )
            }
        }
    }
}
