package io.github.andrianleah.lanternfish.feature.report

import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.tv.material3.Text
import io.github.andrianleah.lanternfish.core.report.Report
import io.github.andrianleah.lanternfish.core.ui.rememberLocalizedText
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import io.github.andrianleah.lanternfish.designsystem.R as DsR
import io.github.andrianleah.lanternfish.designsystem.components.QrCode
import io.github.andrianleah.lanternfish.designsystem.components.ReportStep
import io.github.andrianleah.lanternfish.designsystem.components.SheetButton
import java.time.ZoneId

/**
 * The code that takes a [report] to a phone, right [afterCrash] or from the settings; [onShown] when it is on the screen,
 * [onLeave] when it isn't wanted any more.
 */
@Composable
internal fun ReportPage(report: Report, afterCrash: Boolean, onShown: () -> Unit, onLeave: () -> Unit) {
    val leave = remember { FocusRequester() }
    LaunchedEffect(Unit) { leave.requestFocus() }
    BackHandler(onBack = onLeave)
    PageColumns {
        Words(stringResource(if (afterCrash) R.string.report_crashed else R.string.report_name)) {
            Column(verticalArrangement = Arrangement.spacedBy(ReportPageTokens.StepsGap)) {
                ReportStep(1, stringResource(R.string.report_scan))
                ReportStep(2, stringResource(if (report.crashedAt == null) R.string.report_write else R.string.report_send))
            }
            Note(note(report, afterCrash))
            SheetButton(
                stringResource(if (afterCrash) R.string.report_continue else R.string.report_done), onLeave,
                Modifier.width(ReportPageTokens.ButtonWidth).focusRequester(leave),
            )
        }
        QrCode(report.link, Modifier.testTag("code"), onShown)
    }
}

/** What the report has, and what it never has. */
@Composable
private fun note(report: Report, afterCrash: Boolean): String {
    val at = report.crashedAt?.atZone(ZoneId.systemDefault())
    val text = rememberLocalizedText()
    return when {
        afterCrash -> stringResource(R.string.report_note_crashed)
        at == null -> stringResource(R.string.report_note_none)
        else -> {
            val time = text.timeWithDayPeriod(at.toLocalTime(), DateFormat.is24HourFormat(LocalContext.current))
            stringResource(R.string.report_note_last, text.day(at.toLocalDate()), time)
        }
    }
}

/** A page's two halves, side by side in the safe area. */
@Composable
internal fun PageColumns(halves: @Composable RowScope.() -> Unit) = Row(
    Modifier.fillMaxSize().padding(horizontal = ReportPageTokens.MarginHorizontal),
    Arrangement.SpaceBetween,
    Alignment.CenterVertically,
    halves,
)

/** The left half: whose page it is, its [title], and the [rest]. */
@Composable
internal fun Words(title: String, rest: @Composable () -> Unit) {
    Column(Modifier.width(ReportPageTokens.WordsWidth), Arrangement.spacedBy(ReportPageTokens.WordsGap)) {
        Image(
            painterResource(DsR.drawable.marea),
            contentDescription = null,
            Modifier.size(ReportPageTokens.MarkSize).clip(RoundedCornerShape(ReportPageTokens.MarkCorner)),
        )
        Text(title, style = MaterialTheme.typography.displayMediumEmphasized, color = LauncherTheme.neutral.onSurface)
        rest()
    }
}

@Composable
internal fun Note(text: String) = Text(text, style = MaterialTheme.typography.bodyMedium, color = LauncherTheme.neutral.onSurfaceVariant)
