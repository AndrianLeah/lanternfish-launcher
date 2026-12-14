package io.github.andrianleah.lanternfish.core.data.di

import javax.inject.Qualifier

/** Where icons resolve: off the main thread, one at a time; tests pass their own dispatcher. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IconDispatcher
