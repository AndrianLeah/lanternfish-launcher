package io.github.andrianleah.lanternfish.feature.report.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import io.github.andrianleah.lanternfish.core.navigation.FeatureEntry
import io.github.andrianleah.lanternfish.feature.report.ReportEntry

/** Contributes the report to the shell's entries. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class ReportEntryModule {
    @Binds @IntoSet abstract fun reportEntry(entry: ReportEntry): FeatureEntry
}
