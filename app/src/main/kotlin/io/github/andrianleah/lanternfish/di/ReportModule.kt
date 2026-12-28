package io.github.andrianleah.lanternfish.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.andrianleah.lanternfish.LauncherApplication
import io.github.andrianleah.lanternfish.core.report.Reports
import io.github.andrianleah.lanternfish.core.report.ScreenWatch
import io.github.andrianleah.lanternfish.core.report.reportsOf
import io.github.andrianleah.lanternfish.versionNameOf
import javax.inject.Singleton

/** The reports of the run that the application watches from its first moment. */
@Module
@InstallIn(SingletonComponent::class)
object ReportModule {
    @Provides
    @Singleton
    fun reports(@ApplicationContext context: Context): Reports =
        reportsOf(context, (context as LauncherApplication).run, versionNameOf(context))

    @Provides
    fun screenWatch(@ApplicationContext context: Context): ScreenWatch = (context as LauncherApplication).run
}
