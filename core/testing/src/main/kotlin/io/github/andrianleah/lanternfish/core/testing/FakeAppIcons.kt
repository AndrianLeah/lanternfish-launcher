package io.github.andrianleah.lanternfish.core.testing

import io.github.andrianleah.lanternfish.core.apps.AppEntry
import io.github.andrianleah.lanternfish.core.color.Argb
import io.github.andrianleah.lanternfish.core.data.AppIcons
import io.github.andrianleah.lanternfish.core.data.IconPack
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.designsystem.components.IconSource
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.Locale
import java.util.concurrent.CopyOnWriteArrayList

/**
 * [AppIcons] from the test's maps. An app's icon is its entry in [icons], or else the first letter of its label;
 * its brand is its entry in [brands], and [brand] throws for the packages in [brokenBrands], as a broken drawable
 * does. Calls are recorded: they may come from any thread.
 */
class FakeAppIcons : AppIcons {
    val icons = MutableStateFlow<Map<String, IconSource>>(emptyMap())
    val brands = MutableStateFlow<Map<String, Argb?>>(emptyMap())
    val brokenBrands = MutableStateFlow<Set<String>>(emptySet())
    val packs = MutableStateFlow<List<IconPack>>(emptyList())

    /** The package of every app [source] resolved, in order. */
    val resolved: MutableList<String> = CopyOnWriteArrayList()

    /** The package of every app [brand] was asked for, in order. */
    val brandRequests: MutableList<String> = CopyOnWriteArrayList()

    /** Every package [forget] was given, in order. */
    val forgotten: MutableList<String> = CopyOnWriteArrayList()

    override fun source(app: AppEntry, settings: LauncherSettings, locale: Locale): IconSource {
        resolved += app.packageName
        return icons.value[app.packageName] ?: IconSource.Letter(app.label.take(1))
    }

    override suspend fun brand(app: AppEntry): Argb? {
        brandRequests += app.packageName
        check(app.packageName !in brokenBrands.value) { "Broken drawable in ${app.packageName}" }
        return brands.value[app.packageName]
    }

    override fun installedPacks(): List<IconPack> = packs.value

    override suspend fun forget(pkg: String) {
        forgotten += pkg
    }
}
