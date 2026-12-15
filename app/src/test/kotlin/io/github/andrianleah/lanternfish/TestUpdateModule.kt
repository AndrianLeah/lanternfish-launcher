package io.github.andrianleah.lanternfish

import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import io.github.andrianleah.lanternfish.core.testing.FakeLauncherUpdates
import io.github.andrianleah.lanternfish.core.update.LauncherUpdates
import io.github.andrianleah.lanternfish.core.update.di.UpdateModule
import javax.inject.Singleton

/** No test of the app reaches GitHub: the activity's resume would check for updates. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [UpdateModule::class])
object TestUpdateModule {
    @Provides
    @Singleton
    fun launcherUpdates(): LauncherUpdates = FakeLauncherUpdates()
}
