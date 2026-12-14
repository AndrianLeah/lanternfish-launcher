package io.github.andrianleah.lanternfish.feature.apps.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import io.github.andrianleah.lanternfish.core.navigation.FeatureEntry
import io.github.andrianleah.lanternfish.feature.apps.AppsEntry

/** Contributes the app grids to the shell's entries. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class AppsModule {
    @Binds @IntoSet abstract fun appsEntry(entry: AppsEntry): FeatureEntry
}
