package io.github.andrianleah.lanternfish.core.icons

import io.github.andrianleah.lanternfish.core.apps.AppEntry
import io.github.andrianleah.lanternfish.core.settings.MissingIcon
import org.junit.Test
import org.junit.Assert.assertEquals

class IconResolverTest {
    private val app = AppEntry("com.a", "com.a.Main", "Alpha", isSystem = false, isUpdatedSystem = false)
    private val other = AppEntry("com.b", "com.b.Main", "Beta", isSystem = false, isUpdatedSystem = false)
    private val settingsApp = AppEntry(
        "com.android.tv.settings",
        "com.android.tv.settings.MainSettings",
        "Settings",
        isSystem = true,
        isUpdatedSystem = false,
    )
    private val pack = IconPackIndex.fromItems(sequenceOf("ComponentInfo{com.a/com.a.Main}" to "pack_a"))
    private val resolver = IconResolver(mapOf("com.android.tv.settings" to "ui_settings", "com.a" to "system_a"))

    @Test
    fun packIconFirst() =
        assertEquals(IconChoice.PackIcon("pack_a"), resolver.resolve(app, MissingIcon.MONOGRAM, pack, glyphPack = true))

    @Test
    fun systemTableOnlyWithGlyphPack() {
        assertEquals(
            IconChoice.SystemIcon("ui_settings"),
            resolver.resolve(settingsApp, MissingIcon.MONOGRAM, pack, glyphPack = true),
        )
        assertEquals(
            IconChoice.Monogram("S"),
            resolver.resolve(settingsApp, MissingIcon.MONOGRAM, pack, glyphPack = false),
        )
    }

    @Test
    fun fallbackMonogram() =
        assertEquals(IconChoice.Monogram("B"), resolver.resolve(other, MissingIcon.MONOGRAM, pack, glyphPack = true))

    @Test
    fun fallbackAppIcon() =
        assertEquals(IconChoice.AppIcon, resolver.resolve(other, MissingIcon.APP_ICON, pack, glyphPack = true))

    @Test
    fun noPackGivesFallback() {
        assertEquals(IconChoice.Monogram("A"), resolver.resolve(app, MissingIcon.MONOGRAM, null, glyphPack = false))
        assertEquals(IconChoice.AppIcon, resolver.resolve(app, MissingIcon.APP_ICON, null, glyphPack = false))
    }
}
