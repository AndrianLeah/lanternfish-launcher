package io.github.andrianleah.lanternfish.core.data

import android.content.ComponentName
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.res.Resources
import android.content.res.XmlResourceParser
import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.test.core.app.ApplicationProvider
import io.github.andrianleah.lanternfish.core.icons.IconResolver
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.settings.MissingIcon
import io.github.andrianleah.lanternfish.core.testing.testApp
import io.github.andrianleah.lanternfish.designsystem.R
import io.github.andrianleah.lanternfish.designsystem.components.IconSource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowPackageManager
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread
import io.github.andrianleah.lanternfish.core.testing.R as TestingR

private const val PACK = LauncherSettings.DEFAULT_ICON_PACK
private const val GLYPHS_MARKER = "io.github.andrianleah.lanternfish.ICON_GLYPHS"

@RunWith(RobolectricTestRunner::class)
class IconRepositoryTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    /** The Android TV settings app, the one app of the launcher's table of system apps. */
    private val settingsApp = testApp("com.android.tv.settings", "Settings", isSystem = true)

    @Test
    fun missingPackReturnsNullTwice() {
        val repo = IconRepository(context, emptyMap(), IconResolver(emptyMap()))
        assertNull(repo.pack("not.installed.pack"))
        assertNull(repo.pack("not.installed.pack"))
        assertNull(repo.pack(null))
    }

    @Test
    fun forgetLoadsPackAgain() {
        val repo = IconRepository(context, emptyMap(), IconResolver(emptyMap()))
        assertNull(repo.pack("late.pack"))

        // The pack is installed later; until the launcher forgets it, the missing pack stays cached.
        installPack("late.pack", FakePackResources(context.resources))
        assertNull(repo.pack("late.pack"))

        runBlocking { repo.forget("late.pack") }
        assertNotNull(repo.pack("late.pack"))
    }

    @Test
    fun theAppFilterIsClosedOnceRead() {
        val pack = ClosingPackResources(context.resources)
        installPack("read.pack", pack)
        assertNotNull(IconRepository(context, emptyMap(), IconResolver(emptyMap())).pack("read.pack"))
        assertTrue("appfilter.xml was left open", pack.closed)
    }

    @Test
    fun forgetDoesNotWaitForParse() {
        val pack = SlowPackResources(context.resources)
        installPack("slow.pack", pack)
        val repo = IconRepository(context, emptyMap(), IconResolver(emptyMap()))
        val reading = thread { repo.pack("slow.pack") }
        assertTrue(pack.reading.await(5, TimeUnit.SECONDS))

        // A big pack takes a while to read: forget, called when a package changes, must not wait for it.
        val forgot = CountDownLatch(1)
        thread {
            runBlocking { repo.forget("slow.pack") }
            forgot.countDown()
        }
        val returned = forgot.await(2, TimeUnit.SECONDS)
        pack.release.countDown()
        reading.join(5_000)
        assertTrue("forget waited for the pack being read", returned)

        // What was read while forget ran may be out of date: it is not kept, and the pack is read again.
        assertNotNull(repo.pack("slow.pack"))
        assertEquals(2, pack.reads.get())
    }

    @Test
    fun glyphPackGivesTintedGlyphs() {
        installPack(PACK, FakePackResources(context.resources), glyphs = true)
        val repo = IconRepository(context, ScreenScale { 1f })

        // The pack's own vector, read from its resources, for the card to tint.
        assertEquals(glyph(R.drawable.ic_set_ui_star), repo.source(testApp("app.glyph"), LauncherSettings()))
    }

    @Test
    fun unmarkedPackGivesPictures() {
        installPack(PACK, FakePackResources(context.resources), glyphs = false)
        val repo = IconRepository(context, ScreenScale { 1f })

        assertTrue(repo.source(testApp("app.glyph"), LauncherSettings()) is IconSource.Picture)
        // A colour pack takes no system table: the settings app is like any other app the pack lacks.
        assertEquals(IconSource.Letter("S"), repo.source(settingsApp, LauncherSettings()))
    }

    @Test
    fun brokenGlyphFallsBackToPicture() {
        installPack(PACK, FakePackResources(context.resources), glyphs = true)
        // Installed, so that its own icon is there: the fallback setting, not the app's icon, decides.
        shadowOf(context.packageManager).addActivityIfNotPresent(ComponentName("app.lost", "app.lost.Main"))
        val repo = IconRepository(context, ScreenScale { 1f })

        // A drawable that is not a vector is drawn as the pack's picture...
        assertTrue(repo.source(testApp("app.broken"), LauncherSettings()) is IconSource.Picture)
        // ...one the pack does not have takes the fallback setting...
        assertEquals(
            IconSource.Letter("L"),
            repo.source(testApp("app.lost", "Lost"), LauncherSettings(missingIcon = MissingIcon.MONOGRAM)),
        )
        assertTrue(
            repo.source(testApp("app.lost", "Lost"), LauncherSettings(missingIcon = MissingIcon.APP_ICON))
                is IconSource.Picture,
        )
        // ...and the other icons are unaffected.
        assertEquals(glyph(R.drawable.ic_set_ui_star), repo.source(testApp("app.glyph"), LauncherSettings()))
    }

    @Test
    fun missingPackFallsBack() {
        // A fresh device: the default pack is not installed.
        shadowOf(context.packageManager).addActivityIfNotPresent(ComponentName("app.own", "app.own.Main"))
        val repo = IconRepository(context, ScreenScale { 1f })

        assertNull(repo.pack(PACK))
        assertEquals(
            IconSource.Letter("O"),
            repo.source(testApp("app.own", "Own"), LauncherSettings(missingIcon = MissingIcon.MONOGRAM)),
        )
        assertTrue(
            repo.source(testApp("app.own", "Own"), LauncherSettings(missingIcon = MissingIcon.APP_ICON))
                is IconSource.Picture,
        )
        // No glyph pack, so no system table either.
        assertEquals(IconSource.Letter("S"), repo.source(settingsApp, LauncherSettings()))
    }

    @Test
    fun settingsAppUsesSystemIconWithGlyphPack() {
        installPack(PACK, FakePackResources(context.resources), glyphs = true)
        val repo = IconRepository(context, ScreenScale { 1f })

        // The pack does not map it: the launcher's own settings glyph completes the set.
        assertEquals(glyph(R.drawable.ic_set_ui_settings), repo.source(settingsApp, LauncherSettings()))
    }

    @Test
    fun forgetReadsTheMarkerAgain() {
        installPack(PACK, FakePackResources(context.resources), glyphs = false)
        val repo = IconRepository(context, ScreenScale { 1f })
        val app = testApp("app.glyph")
        assertTrue(repo.source(app, LauncherSettings()) is IconSource.Picture)

        // Reinstalled with the marker: what was read is kept, as the index is, until the launcher forgets it.
        installPack(PACK, FakePackResources(context.resources), glyphs = true)
        assertTrue(repo.source(app, LauncherSettings()) is IconSource.Picture)

        runBlocking { repo.forget(PACK) }
        assertEquals(glyph(R.drawable.ic_set_ui_star), repo.source(app, LauncherSettings()))
    }

    @Test
    fun pictureIconsAreTwiceAsLargeAtTheShieldsScale() {
        // An app's own icon, with no pack installed...
        shadowOf(context.packageManager).addActivityIfNotPresent(ComponentName("app.own", "app.own.Main"))
        val own = IconRepository(context, emptyMap(), IconResolver(emptyMap()), ScreenScale { 2f })
            .source(testApp("app.own", "Own"), LauncherSettings(missingIcon = MissingIcon.APP_ICON))
        assertEquals(256, (own as IconSource.Picture).bitmap.width)

        // ...and a colour pack's picture.
        installPack(PACK, FakePackResources(context.resources), glyphs = false)
        val packed = IconRepository(context, emptyMap(), IconResolver(emptyMap()), ScreenScale { 2f })
            .source(testApp("app.glyph"), LauncherSettings())
        assertEquals(256, (packed as IconSource.Picture).bitmap.width)
    }

    @Test
    fun pictureIconsOfferALargeCopy() {
        shadowOf(context.packageManager).addActivityIfNotPresent(ComponentName("app.own", "app.own.Main"))
        val own = IconRepository(context, emptyMap(), IconResolver(emptyMap()), ScreenScale { 2f })
            .source(testApp("app.own", "Own"), LauncherSettings(missingIcon = MissingIcon.APP_ICON))
        val large = runBlocking { (own as IconSource.Picture).large!!.at(780) }
        assertEquals(780, large!!.width)
    }

    private fun glyph(id: Int) =
        IconSource.Glyph(ImageVector.vectorResource(theme = null, res = context.resources, resId = id))

    /** Installs [pkg] with [resources], carrying the glyph marker when [glyphs], as Lanternfish Icon Pack does. */
    private fun installPack(pkg: String, resources: Resources, glyphs: Boolean = false) {
        shadowOf(context.packageManager).installPackage(
            PackageInfo().apply {
                packageName = pkg
                applicationInfo = ApplicationInfo().apply {
                    packageName = pkg
                    name = pkg
                    if (glyphs) metaData = Bundle().apply { putBoolean(GLYPHS_MARKER, true) }
                }
            },
        )
        ShadowPackageManager.resources[pkg] = resources
    }
}

/**
 * A fake icon pack's resources, after Lanternfish Icon Pack: [TestingR.xml.fake_pack_appfilter] is its appfilter.xml,
 * `glyph` a white vector, `not_a_vector` a WebP picture, and `missing` is not there.
 */
@Suppress("DEPRECATION")
private class FakePackResources(private val base: Resources) :
    Resources(base.assets, base.displayMetrics, base.configuration) {
    private val ids = mapOf(
        ("appfilter" to "xml") to TestingR.xml.fake_pack_appfilter,
        ("glyph" to "drawable") to R.drawable.ic_set_ui_star,
        ("not_a_vector" to "drawable") to R.drawable.thumb_black,
    )

    override fun getIdentifier(name: String, defType: String?, defPackage: String?): Int = ids[name to defType] ?: 0

    override fun getXml(id: Int): XmlResourceParser = base.getXml(id)

    override fun getDrawable(id: Int, theme: Theme?): Drawable = base.getDrawable(id, theme)
}

/** [FakePackResources]' appfilter.xml, which knows whether it was [closed]. */
@Suppress("DEPRECATION")
private class ClosingPackResources(private val base: Resources) :
    Resources(base.assets, base.displayMetrics, base.configuration) {
    var closed = false
        private set

    override fun getIdentifier(name: String, defType: String?, defPackage: String?): Int =
        if (name == "appfilter" && defType == "xml") TestingR.xml.fake_pack_appfilter else 0

    override fun getXml(id: Int): XmlResourceParser {
        val parser = base.getXml(id)
        return object : XmlResourceParser by parser {
            override fun close() {
                closed = true
                parser.close()
            }
        }
    }
}

/** [FakePackResources] whose appfilter.xml takes until [release] to open, and counts its [reads]. */
@Suppress("DEPRECATION")
private class SlowPackResources(private val base: Resources) :
    Resources(base.assets, base.displayMetrics, base.configuration) {
    val reading = CountDownLatch(1)
    val release = CountDownLatch(1)
    val reads = AtomicInteger()

    override fun getIdentifier(name: String, defType: String?, defPackage: String?): Int =
        if (name == "appfilter" && defType == "xml") TestingR.xml.fake_pack_appfilter else 0

    override fun getXml(id: Int): XmlResourceParser {
        reads.incrementAndGet()
        reading.countDown()
        release.await(10, TimeUnit.SECONDS)
        return base.getXml(id)
    }
}
