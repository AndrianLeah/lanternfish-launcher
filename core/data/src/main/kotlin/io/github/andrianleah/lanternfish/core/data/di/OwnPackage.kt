package io.github.andrianleah.lanternfish.core.data.di

import javax.inject.Qualifier

/** The launcher's own package name, which the app grids leave out. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class OwnPackage
