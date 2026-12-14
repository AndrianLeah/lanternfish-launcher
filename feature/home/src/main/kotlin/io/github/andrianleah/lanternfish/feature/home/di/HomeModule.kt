package io.github.andrianleah.lanternfish.feature.home.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import io.github.andrianleah.lanternfish.core.navigation.FeatureEntry
import io.github.andrianleah.lanternfish.feature.home.HomeEntry

/** Contributes the home to the shell's entries. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class HomeModule {
    @Binds @IntoSet abstract fun homeEntry(entry: HomeEntry): FeatureEntry
}
