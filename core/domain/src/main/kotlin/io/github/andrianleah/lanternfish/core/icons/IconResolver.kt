package io.github.andrianleah.lanternfish.core.icons

import io.github.andrianleah.lanternfish.core.apps.AppEntry
import io.github.andrianleah.lanternfish.core.settings.MissingIcon
import java.util.Locale

/** Picks an app's icon: the chosen pack, then [systemIcons] (package → interface icon name), then the fallback. */
class IconResolver(private val systemIcons: Map<String, String>) {
    /**
     * [glyphPack] says the pack in use draws single-colour glyphs; only then do [systemIcons] apply, since they
     * complete a glyph set and would look out of place among a colour pack's pictures or the apps' own icons.
     */
    fun resolve(
        app: AppEntry,
        missing: MissingIcon,
        pack: IconPackIndex?,
        glyphPack: Boolean,
        locale: Locale = Locale.getDefault(),
    ): IconChoice {
        pack?.drawableFor(app.packageName, app.activityName)?.let { return IconChoice.PackIcon(it) }
        if (glyphPack) systemIcons[app.packageName]?.let { return IconChoice.SystemIcon(it) }
        return when (missing) {
            MissingIcon.APP_ICON -> IconChoice.AppIcon
            MissingIcon.MONOGRAM -> IconChoice.Monogram(Monogram.of(app.label, locale))
        }
    }
}
