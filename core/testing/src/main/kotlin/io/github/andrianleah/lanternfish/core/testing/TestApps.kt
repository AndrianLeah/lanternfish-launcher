package io.github.andrianleah.lanternfish.core.testing

import io.github.andrianleah.lanternfish.core.apps.AppEntry

/** An installed app as the package manager lists it: activity `<pkg>.Main`, labelled [label]. */
fun testApp(
    pkg: String,
    label: String = pkg,
    isSystem: Boolean = false,
    isUpdatedSystem: Boolean = false,
): AppEntry = AppEntry(pkg, "$pkg.Main", label, isSystem, isUpdatedSystem)
