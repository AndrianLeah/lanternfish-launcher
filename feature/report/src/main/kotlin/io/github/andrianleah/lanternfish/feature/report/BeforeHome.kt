package io.github.andrianleah.lanternfish.feature.report

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.andrianleah.lanternfish.core.report.Notice
import io.github.andrianleah.lanternfish.core.report.Reports
import io.github.andrianleah.lanternfish.core.report.ScreenWatch
import io.github.andrianleah.lanternfish.designsystem.AppColorScheme
import io.github.andrianleah.lanternfish.designsystem.AppTheme
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme

/**
 * What [reports] have to show before the home, one page after the other: the code of a crash, then the way out of a home
 * that keeps closing. While they look nothing is drawn. Nothing of the launcher may be made before [onHome], told whether a
 * page came first, or [onSettings]: it may be what crashed. [homePresses] counts the presses of the Home key, which leaves a
 * code as Back does; on the way out both do nothing, since the home is what closes.
 */
@Composable
fun BeforeHome(
    reports: Reports,
    screens: ScreenWatch,
    homePresses: Int,
    onHome: (afterPage: Boolean) -> Unit,
    onSettings: () -> Unit,
    onDeviceSettings: () -> Unit,
) {
    var notice by remember { mutableStateOf<Notice?>(null) }
    var pagesLeft by remember { mutableIntStateOf(0) }
    LaunchedEffect(pagesLeft) {
        notice = reports.toShow()
        if (notice == null) onHome(pagesLeft > 0)
    }
    val shown = notice ?: return

    fun leave() {
        reports.left(shown)
        notice = null
        pagesLeft++
    }
    key(shown) {
        AppTheme(AppColorScheme.About) {
            Box(Modifier.fillMaxSize().background(LauncherTheme.neutral.background)) {
                when (shown) {
                    is Notice.Crash -> {
                        remember { "Report".also(screens::screen) }
                        // Those from before the code was there: Android may bring the home to the front by itself.
                        var pressesBefore by remember { mutableStateOf<Int?>(null) }
                        LaunchedEffect(homePresses) { if (pressesBefore != null && homePresses != pressesBefore) leave() }
                        ReportPage(
                            shown.report, afterCrash = true,
                            onShown = {
                                reports.shown(shown)
                                pressesBefore = homePresses
                            },
                            onLeave = ::leave,
                        )
                    }
                    Notice.KeepsClosing -> {
                        remember { Notice.KeepsClosing.SCREEN.also(screens::screen) }
                        KeepsClosingPage(
                            onShown = { reports.shown(shown) },
                            onAgain = ::leave,
                            onSettings = {
                                reports.left(shown)
                                onSettings()
                            },
                            onDeviceSettings = onDeviceSettings,
                        )
                    }
                }
            }
        }
    }
}
