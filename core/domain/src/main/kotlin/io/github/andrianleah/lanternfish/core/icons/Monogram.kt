package io.github.andrianleah.lanternfish.core.icons

import java.util.Locale

object Monogram {
    /** The first letter or digit of [label], capitalised in [locale]: app names come in the device's language. */
    fun of(label: String, locale: Locale = Locale.getDefault()): String =
        label.firstOrNull { it.isLetterOrDigit() }?.toString()?.uppercase(locale) ?: "?"
}
