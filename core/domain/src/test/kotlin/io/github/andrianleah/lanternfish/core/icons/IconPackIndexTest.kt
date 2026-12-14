package io.github.andrianleah.lanternfish.core.icons

import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull

class IconPackIndexTest {
    private fun index(vararg items: Pair<String, String>) = IconPackIndex.fromItems(items.asSequence())

    @Test
    fun parsesComponentInfo() {
        val i = index(" ComponentInfo{com.a/com.a.Main} " to "a_icon")
        assertEquals("a_icon", i.drawableFor("com.a", "com.a.Main"))
    }

    @Test
    fun expandsRelativeClass() {
        val i = index("ComponentInfo{com.a/.Main}" to "a_icon")
        assertEquals("a_icon", i.drawableFor("com.a", "com.a.Main"))
    }

    @Test
    fun fallsBackToPackage() {
        val i = index("ComponentInfo{com.a/com.a.Main}" to "first", "ComponentInfo{com.a/com.a.Other}" to "second")
        assertEquals("first", i.drawableFor("com.a", "com.a.Unknown"))
        assertEquals("second", i.drawableFor("com.a", "com.a.Other"))
        assertNull(i.drawableFor("com.b", "com.b.Main"))
    }

    @Test
    fun emptyActivityMatchesThePackage() {
        val i = index("ComponentInfo{a/}" to "x")
        assertEquals("x", i.drawableFor("a", "a.Any"))
    }

    @Test
    fun exactComponentBeatsPackageEntry() {
        val i = index("ComponentInfo{a/}" to "package_icon", "ComponentInfo{a/a.Main}" to "main_icon")
        assertEquals("main_icon", i.drawableFor("a", "a.Main"))
        assertEquals("package_icon", i.drawableFor("a", "a.Other"))
    }

    /** Another activity's icon is only a guess for the package; the package's own entry says it outright. */
    @Test
    fun packageEntryBeatsAnotherActivitysIcon() {
        val i = index("ComponentInfo{a/a.Settings}" to "settings_icon", "ComponentInfo{a/}" to "package_icon")
        assertEquals("package_icon", i.drawableFor("a", "a.Main"))
        assertEquals("settings_icon", i.drawableFor("a", "a.Settings"))
    }

    @Test
    fun skipsMalformed() {
        val i = index(
            "com.a/com.a.Main" to "x",
            "ComponentInfo{com.a}" to "x",
            "ComponentInfo{/com.a.Main}" to "x",
            "ComponentInfo{com.a/com.a.Main" to "x",
            "ComponentInfo{com.a/com.a.Main}" to "  ",
        )
        assertNull(i.drawableFor("com.a", "com.a.Main"))
    }
}
