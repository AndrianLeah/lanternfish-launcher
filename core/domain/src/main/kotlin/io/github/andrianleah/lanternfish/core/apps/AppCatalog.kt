package io.github.andrianleah.lanternfish.core.apps

import java.text.Collator
import java.util.Locale

object AppCatalog {
    /** A to Z in [locale], ignoring case and accents: app names come in the device's language. */
    private fun sortedByLabel(apps: List<AppEntry>, locale: Locale): List<AppEntry> {
        val collator = Collator.getInstance(locale).apply { strength = Collator.PRIMARY }
        return apps.sortedWith { a, b -> collator.compare(a.label, b.label) }
    }

    fun visible(
        all: List<AppEntry>,
        ownPackage: String,
        homeAppPackages: Set<String>,
        showSystem: Boolean,
        hidden: Set<String> = emptySet(),
        locale: Locale = Locale.getDefault(),
    ): List<AppEntry> {
        val filtered = all
            .distinctBy { it.packageName }
            .filter { it.packageName != ownPackage && it.packageName !in homeAppPackages && it.packageName !in hidden }
            .filter { showSystem || !(it.isSystem && !it.isUpdatedSystem) }
        return sortedByLabel(filtered, locale)
    }

    fun byRecent(
        apps: List<AppEntry>,
        lastUsed: Map<String, Long>,
        locale: Locale = Locale.getDefault(),
    ): List<AppEntry> {
        val (used, unused) = apps.partition { (lastUsed[it.packageName] ?: 0L) > 0L }
        return used.sortedByDescending { lastUsed.getValue(it.packageName) } + sortedByLabel(unused, locale)
    }

    fun notOnHome(apps: List<AppEntry>, home: List<String>): List<AppEntry> {
        val onHome = home.toSet()
        return apps.filter { it.packageName !in onHome }
    }
}
