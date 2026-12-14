package io.github.andrianleah.lanternfish.core.apps

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class AppCatalogTest {
    private fun app(
        pkg: String,
        label: String = pkg,
        system: Boolean = false,
        updated: Boolean = false,
    ) = AppEntry(pkg, "$pkg.Main", label, system, updated)

    private fun pkgs(list: List<AppEntry>) = list.map { it.packageName }

    @Test
    fun hidesSelfAndOtherLaunchers() {
        val all = listOf(app("me"), app("other.home"), app("a"))
        assertEquals(listOf("a"), pkgs(AppCatalog.visible(all, "me", setOf("other.home"), true)))
    }

    @Test
    fun hiddenPackagesAreLeftOut() {
        val all = listOf(app("a"), app("hidden.pack"), app("b"))
        assertEquals(
            listOf("a", "b"),
            pkgs(AppCatalog.visible(all, "me", emptySet(), true, hidden = setOf("hidden.pack"))),
        )
        assertEquals(listOf("a", "b", "hidden.pack"), pkgs(AppCatalog.visible(all, "me", emptySet(), true)))
    }

    @Test
    fun hidesUnupdatedSystemApps() {
        val all = listOf(app("sys", system = true), app("upd", system = true, updated = true), app("user"))
        assertEquals(listOf("upd", "user"), pkgs(AppCatalog.visible(all, "me", emptySet(), false)))
    }

    @Test
    fun showSystemKeepsAll() {
        val all = listOf(app("sys", system = true), app("user"))
        assertEquals(listOf("sys", "user"), pkgs(AppCatalog.visible(all, "me", emptySet(), true)))
    }

    @Test
    fun sortsIgnoringCase() {
        val all = listOf(app("1", "zeta"), app("2", "Àlfa"), app("3", "beta"))
        assertEquals(
            listOf("Àlfa", "beta", "zeta"),
            AppCatalog.visible(all, "me", emptySet(), true).map { it.label },
        )
    }

    @Test
    fun sortsWithTheGivenLocale() {
        val all = listOf(app("1", "Öppna"), app("2", "Zebra"), app("3", "Orso"))
        fun labels(locale: Locale) = AppCatalog.visible(all, "me", emptySet(), true, locale = locale).map { it.label }
        assertEquals(listOf("Orso", "Zebra", "Öppna"), labels(Locale.forLanguageTag("sv")))
        assertEquals(listOf("Öppna", "Orso", "Zebra"), labels(Locale.GERMAN))
    }

    @Test
    fun oneEntryPerPackage() {
        val all = listOf(app("a", "Second"), app("a", "First"), app("b", "Other"))
        val result = AppCatalog.visible(all, "me", emptySet(), true)
        assertEquals(listOf("Other", "Second"), result.map { it.label })
    }

    @Test
    fun byRecentPutsUnusedLast() {
        val apps = listOf(app("a", "Alfa"), app("b", "Beta"), app("c", "Gamma"), app("d", "Delta"), app("e", "Epsilon"))
        val lastUsed = mapOf("c" to 100L, "b" to 200L, "e" to 0L)
        assertEquals(listOf("b", "c", "a", "d", "e"), pkgs(AppCatalog.byRecent(apps, lastUsed)))
    }

    @Test
    fun notOnHomeDropsHomeApps() {
        val apps = listOf(app("a"), app("b"), app("c"))
        assertEquals(listOf("b"), pkgs(AppCatalog.notOnHome(apps, listOf("a", "c"))))
    }
}
