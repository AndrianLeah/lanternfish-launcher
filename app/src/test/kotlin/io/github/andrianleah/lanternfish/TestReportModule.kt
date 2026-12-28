package io.github.andrianleah.lanternfish

import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import io.github.andrianleah.lanternfish.core.report.Reports
import io.github.andrianleah.lanternfish.core.report.ScreenWatch
import io.github.andrianleah.lanternfish.core.testing.FakeReports
import io.github.andrianleah.lanternfish.core.testing.FakeScreenWatch
import io.github.andrianleah.lanternfish.di.ReportModule

/** Hilt's test application watches no run: the reports are those a test puts here, with nothing to show otherwise. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [ReportModule::class])
object TestReportModule {
    var reports = FakeReports()
    var screens = FakeScreenWatch()

    @Provides
    fun reports(): Reports = reports

    @Provides
    fun screenWatch(): ScreenWatch = screens
}
