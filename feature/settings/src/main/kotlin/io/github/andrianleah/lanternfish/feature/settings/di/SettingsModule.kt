package io.github.andrianleah.lanternfish.feature.settings.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import io.github.andrianleah.lanternfish.core.navigation.FeatureEntry
import io.github.andrianleah.lanternfish.feature.settings.SettingsEntry

/** Contributes the settings to the shell's entries. */
@Module
@InstallIn(SingletonComponent::class)
internal abstract class SettingsModule {
    @Binds @IntoSet abstract fun settingsEntry(entry: SettingsEntry): FeatureEntry
}
