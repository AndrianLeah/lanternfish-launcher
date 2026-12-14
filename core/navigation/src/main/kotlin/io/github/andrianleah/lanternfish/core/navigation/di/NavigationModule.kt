package io.github.andrianleah.lanternfish.core.navigation.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.github.andrianleah.lanternfish.core.navigation.LauncherNavigator
import io.github.andrianleah.lanternfish.core.navigation.LauncherNavigatorImpl

@Module
@InstallIn(SingletonComponent::class)
internal abstract class NavigationModule {
    @Binds abstract fun navigator(impl: LauncherNavigatorImpl): LauncherNavigator
}
