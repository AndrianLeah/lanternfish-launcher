package io.github.andrianleah.lanternfish.core.data.di

import javax.inject.Qualifier

/** Where blocking reads and writes run, such as files and the system's settings; tests pass their own dispatcher. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher
