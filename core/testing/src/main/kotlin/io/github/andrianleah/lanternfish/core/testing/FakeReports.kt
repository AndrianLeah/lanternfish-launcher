package io.github.andrianleah.lanternfish.core.testing

import io.github.andrianleah.lanternfish.core.report.Notice
import io.github.andrianleah.lanternfish.core.report.Report
import io.github.andrianleah.lanternfish.core.report.Reports
import java.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow

/** Reports that stand where a test puts them, and remember what was shown and left. A start finds [notices], once it has [looked]. */
class FakeReports(private val notices: List<Notice> = emptyList(), last: Report? = null, looksAtOnce: Boolean = true) : Reports {
    override val last = MutableStateFlow(last)
    val looked = CompletableDeferred<Unit>().apply { if (looksAtOnce) complete(Unit) }
    val shown = mutableSetOf<Notice>()
    val left = mutableListOf<Notice>()

    override var waiting = notices.isNotEmpty()
        private set

    override suspend fun toShow(): Notice? {
        looked.await()
        return notices.getOrNull(left.size).also { waiting = it != null }
    }

    override fun shown(notice: Notice) {
        shown += notice
    }

    override fun left(notice: Notice) {
        left += notice
        waiting = left.size < notices.size
    }

    override suspend fun now() = NOTHING_CRASHED

    companion object {
        private const val PAGE = "https://andrianleah.github.io/lanternfish-launcher/report/#"

        /** The links of the drawings: a crash, and none. */
        val CRASHED = Report(PAGE + "7".repeat(1_547), Instant.parse("2026-12-27T20:14:00Z"))
        val NOTHING_CRASHED = Report(PAGE + "7".repeat(114), crashedAt = null)
    }
}
