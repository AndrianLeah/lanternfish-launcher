package io.github.andrianleah.lanternfish.core.data.di

import javax.inject.Qualifier

/** The process-wide scope: on the main thread, and one failed job does not cancel the others. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope
