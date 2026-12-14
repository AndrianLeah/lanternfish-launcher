package io.github.andrianleah.lanternfish.core.data

import io.github.andrianleah.lanternfish.core.apps.AppEntry
import io.github.andrianleah.lanternfish.core.icons.Monogram
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.settings.MissingIcon
import io.github.andrianleah.lanternfish.designsystem.components.IconSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

private data class IconSettings(val pack: String, val missing: MissingIcon, val locale: Locale)

/** The icons' dispatcher in the app: off the main thread, one at a time. */
internal fun serialIconDispatcher(): CoroutineDispatcher = Dispatchers.Default.limitedParallelism(1)

/**
 * Icons per app for one set of icon settings, resolved on [dispatcher], which must run one task at a time:
 * [AppIcons.source], the usual [source], decodes a bitmap on every call.
 */
internal class IconCache(
    private val dispatcher: CoroutineDispatcher = serialIconDispatcher(),
    private val source: (AppEntry, LauncherSettings, Locale) -> IconSource,
) {
    private var key: IconSettings? = null
    private val icons = HashMap<AppEntry, IconSource>()

    /** The icons of [apps]; a new [locale] drops them all, as a monogram is capitalised in it. */
    suspend fun forApps(apps: List<AppEntry>, settings: LauncherSettings, locale: Locale): Map<String, IconSource> =
        withContext(dispatcher) {
            val settingsKey = IconSettings(settings.iconPack, settings.missingIcon, locale)
            if (settingsKey != key) {
                icons.clear()
                key = settingsKey
            }
            apps.associate { app -> app.packageName to icons.getOrPut(app) { resolve(app, settings, locale) } }
        }

    /** Drops [pkg]'s icon, or every icon when [pkg] is the icon pack in use. */
    suspend fun forget(pkg: String) {
        withContext(dispatcher) {
            if (pkg == key?.pack) icons.clear() else icons.keys.removeAll { it.packageName == pkg }
        }
    }

    private fun resolve(app: AppEntry, settings: LauncherSettings, locale: Locale): IconSource =
        runCatching { source(app, settings, locale) }.getOrElse { IconSource.Letter(Monogram.of(app.label, locale)) }
}
