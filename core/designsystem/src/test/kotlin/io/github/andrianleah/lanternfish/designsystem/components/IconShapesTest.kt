package io.github.andrianleah.lanternfish.designsystem.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IconShapesTest {
    private val packages = listOf(
        "com.stremio.one", "com.google.android.youtube.tv", "com.spotify.tv.android", "com.amazon.amazonvideo.livingroom",
        "com.nvidia.geforcenow", "org.smarttube.beta", "com.github.andreyasadchy.xtra", "com.limelight.noir",
        "com.brouken.player", "com.netflix.ninja", "org.videolan.vlc", "com.android.vending",
    )

    @Test
    fun anAppAlwaysGetsTheSameShape() {
        packages.forEach { assertEquals(it, IconShapes.indexFor(it), IconShapes.indexFor(it)) }
    }

    @Test
    fun appsSpreadOverTheShapes() {
        val used = packages.map(IconShapes::indexFor).toSet()
        assertTrue("only ${used.size} shapes for ${packages.size} apps", used.size >= 6)
        assertTrue(used.all { it in IconShapes.focus.indices })
    }
}
