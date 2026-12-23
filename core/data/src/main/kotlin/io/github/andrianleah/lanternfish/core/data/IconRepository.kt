package io.github.andrianleah.lanternfish.core.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.util.Xml
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.vectorResource
import androidx.core.graphics.drawable.toBitmap
import androidx.palette.graphics.Palette
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.andrianleah.lanternfish.core.apps.AppEntry
import io.github.andrianleah.lanternfish.core.color.Argb
import io.github.andrianleah.lanternfish.core.icons.IconChoice
import io.github.andrianleah.lanternfish.core.icons.IconPackIndex
import io.github.andrianleah.lanternfish.core.icons.IconResolver
import io.github.andrianleah.lanternfish.core.icons.Monogram
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.settings.MissingIcon
import io.github.andrianleah.lanternfish.designsystem.components.IconSource
import io.github.andrianleah.lanternfish.designsystem.components.LargeIcon
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import javax.inject.Inject
import javax.inject.Singleton

/**
 * [AppIcons] from the chosen icon pack, the launcher's table of system apps and the apps' own icons; packs and colours
 * kept once read.
 */
@Singleton
class IconRepository(
    private val context: Context,
    /** The launcher's interface icons by name, which the table of system apps names. */
    private val setDrawables: Map<String, Int>,
    private val resolver: IconResolver,
    /** The display scale picture icons are made for: as large and as detailed as the TV shows them. */
    private val screenScale: ScreenScale = ScreenScale { 1f },
) : AppIcons {
    /** The interface icons and the table of system apps, read from the design system's resources and assets. */
    @Inject constructor(@ApplicationContext context: Context, screenScale: ScreenScale) : this(
        context,
        IconSet.drawables(context.resources),
        IconResolver(IconSet.systemIcons(context.assets)),
        screenScale,
    )

    /**
     * What is read once from an icon pack: its index, null when the pack is missing, and whether its drawables are
     * single-colour glyphs for the launcher to tint (its application carries [GLYPHS_MARKER] set to true).
     */
    private class PackInfo(val index: IconPackIndex?, val glyphs: Boolean)

    /** Each pack as read, also when the pack is missing; guarded by itself. */
    private val packs = HashMap<String, PackInfo>()

    /** Bumped by [forget], under the lock of [packs]: a pack read meanwhile may be out of date. */
    private var forgets = 0

    private val brandCache = HashMap<String, Argb?>()
    private val brandLock = Mutex()

    /** (package, label) of the installed icon packs, found through the two theme actions. */
    override fun installedPacks(): List<Pair<String, String>> {
        val pm = context.packageManager
        return THEME_ACTIONS
            .flatMap { pm.queryIntentActivities(Intent(it), 0) }
            .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
            .distinctBy { it.first }
    }

    /** The pack's index, read once and kept, also when the pack is missing, until [forget]. */
    fun pack(pkg: String?): IconPackIndex? = pkg?.let { packInfo(it).index }

    private fun packInfo(pkg: String): PackInfo {
        val forgetsBefore = synchronized(packs) {
            packs[pkg]?.let { return it }
            forgets
        }
        // Read outside the lock: a big pack takes a while, and forget must not wait for it. Kept only if nothing
        // was forgotten meanwhile, since the pack may have changed while it was read.
        val info = PackInfo(loadPack(pkg), hasGlyphMarker(pkg))
        synchronized(packs) { if (forgets == forgetsBefore) packs[pkg] = info }
        return info
    }

    /** Drops [pkg]'s index and marker, off the main thread; it never waits for a pack being read. */
    override suspend fun forget(pkg: String) {
        withContext(Dispatchers.Default) {
            synchronized(packs) {
                forgets++
                packs.remove(pkg)
            }
        }
    }

    override fun source(app: AppEntry, settings: LauncherSettings, locale: Locale): IconSource {
        val chosenPack = settings.chosenIconPack
        // Read once, so that the index and the marker come from the same read of the pack.
        val pack = chosenPack?.let { packInfo(it) }
        val glyphs = pack?.glyphs == true
        return when (val choice = resolver.resolve(app, settings.missingIcon, pack?.index, glyphs, locale)) {
            is IconChoice.SystemIcon -> setDrawables[choice.name]?.let { id ->
                IconSource.Glyph(
                    ImageVector.vectorResource(theme = null, res = context.resources, resId = id),
                )
            } ?: letter(app, locale)
            // A drawable the pack names but does not have: use the missing-icon setting directly. Unlike a real
            // "no entry", this skips the system table (the real pack never maps an app that table covers).
            is IconChoice.PackIcon -> chosenPack?.let { packIcon(it, choice.drawableName, glyphs) }
                ?: fallback(app, settings.missingIcon, locale)
            IconChoice.AppIcon -> appIcon(app, locale)
            is IconChoice.Monogram -> IconSource.Letter(choice.letter)
        }
    }

    override suspend fun brand(app: AppEntry): Argb? {
        val pm = context.packageManager
        val updated = try {
            pm.getPackageInfo(app.packageName, 0).lastUpdateTime
        } catch (_: Exception) {
            0L
        }
        val key = "${app.packageName}:$updated"
        brandLock.withLock { if (brandCache.containsKey(key)) return brandCache[key] }
        val color = withContext(Dispatchers.Default) { computeBrand(app) }
        brandLock.withLock { brandCache[key] = color }
        return color
    }

    private fun computeBrand(app: AppEntry): Argb? {
        val pm = context.packageManager
        val drawable: Drawable = runCatching {
            pm.getActivityBanner(android.content.ComponentName(app.packageName, app.activityName))
        }.getOrNull() ?: runCatching { pm.getApplicationBanner(app.packageName) }.getOrNull()
            ?: runCatching {
                pm.getActivityIcon(android.content.ComponentName(app.packageName, app.activityName))
            }.getOrNull()
            ?: return null
        val bitmap = drawable.scaledBitmap(MAX_PALETTE_PX)
        val swatch = Palette.from(bitmap).generate().let { it.vibrantSwatch ?: it.dominantSwatch }
        return swatch?.let { Argb(it.rgb) }
    }

    // Icon packs name their drawables and their appfilter.xml: they can only be looked up by name.
    @Suppress("DiscouragedApi")
    private fun loadPack(pkg: String): IconPackIndex? = try {
        val res = context.packageManager.getResourcesForApplication(pkg)
        val id = res.getIdentifier("appfilter", "xml", pkg)
        if (id != 0) {
            res.getXml(id).use(::packIndex)
        } else {
            res.assets.open("appfilter.xml").use { file -> packIndex(Xml.newPullParser().apply { setInput(file, null) }) }
        }
    } catch (_: Exception) {
        null
    }

    /** Read to its end first: a file that breaks off half way gives no index, not half of one. */
    private fun packIndex(parser: XmlPullParser) = IconPackIndex.fromItems(AppFilterParser.items(parser).toList().asSequence())

    /** Whether [pkg]'s application carries [GLYPHS_MARKER] set to true; false when it is missing. */
    private fun hasGlyphMarker(pkg: String): Boolean = try {
        // The flags overload needs API 33.
        @Suppress("DEPRECATION")
        val info = context.packageManager.getApplicationInfo(pkg, PackageManager.GET_META_DATA)
        info.metaData?.getBoolean(GLYPHS_MARKER) == true
    } catch (_: Exception) {
        false
    }

    /**
     * The pack's drawable [name]: from a glyph pack ([glyphs]) its vector, to tint, or its picture when it is not a
     * vector; from any other pack its picture. Null when the pack does not have it or cannot be read.
     */
    @Suppress("DiscouragedApi") // Looked up by the name the pack gives it, as in loadPack.
    private fun packIcon(pkg: String, name: String, glyphs: Boolean): IconSource? = try {
        val res = context.packageManager.getResourcesForApplication(pkg)
        val id = res.getIdentifier(name, "drawable", pkg)
        when {
            id == 0 -> null
            glyphs -> packGlyph(res, id) ?: packPicture(res, id)
            else -> packPicture(res, id)
        }
    } catch (_: Exception) {
        null
    }

    /** The pack's drawable [id] as a vector; null when it is not a vector drawable. */
    private fun packGlyph(res: Resources, id: Int): IconSource? = try {
        IconSource.Glyph(ImageVector.vectorResource(theme = null, res = res, resId = id))
    } catch (_: Exception) {
        null
    }

    private fun packPicture(res: Resources, id: Int): IconSource {
        val scale = screenScale.current()
        val picture = Picture.Pack(res, id)
        return IconSource.Picture(loadPicture(picture, scale).toImage(scale), largeOf(picture))
    }

    /** The icon for an app the pack has none for, by the fallback setting [missing]. */
    private fun fallback(app: AppEntry, missing: MissingIcon, locale: Locale): IconSource = when (missing) {
        MissingIcon.APP_ICON -> appIcon(app, locale)
        MissingIcon.MONOGRAM -> letter(app, locale)
    }

    private fun appIcon(app: AppEntry, locale: Locale): IconSource = appPicture(app) ?: letter(app, locale)

    private fun letter(app: AppEntry, locale: Locale): IconSource = IconSource.Letter(Monogram.of(app.label, locale))

    private fun appPicture(app: AppEntry): IconSource? = try {
        val scale = screenScale.current()
        val picture = Picture.App(android.content.ComponentName(app.packageName, app.activityName))
        IconSource.Picture(loadPicture(picture, scale).toImage(scale), largeOf(picture))
    } catch (_: Exception) {
        null
    }

    /**
     * Makes [picture]'s copy at a large size, loaded again rather than kept: only the icon drawn large holds one, while
     * it shows. Null when it cannot be made, also when there is no memory for it.
     */
    private fun largeOf(picture: Picture) = LargeIcon { px ->
        withContext(Dispatchers.IO) {
            try {
                loadPicture(picture, screenScale.current()).toBitmap(px, px).asImageBitmap()
            } catch (_: Exception) {
                null
            } catch (_: OutOfMemoryError) {
                null
            }
        }
    }

    /** Where a picture icon's drawable comes from: a pack's drawable [id], or an app activity's own icon. */
    private sealed interface Picture {
        class Pack(val res: Resources, val id: Int) : Picture

        class App(val component: android.content.ComponentName) : Picture
    }

    /**
     * The [picture]'s drawable, loaded at the device's density times the display [scale] so that its bitmap
     * is as detailed as the TV shows it. An app's icon falls back to the system's when its own resource cannot be read.
     */
    private fun loadPicture(picture: Picture, scale: Float): Drawable {
        val density = IconSizes.density(context.resources.displayMetrics.densityDpi, scale)
        return when (picture) {
            is Picture.Pack -> picture.res.getDrawableForDensity(picture.id, density, null)
                ?: picture.res.getDrawable(picture.id, null)
            is Picture.App -> appDrawable(picture.component, density)
        }
    }

    private fun appDrawable(component: android.content.ComponentName, density: Int): Drawable {
        val pm = context.packageManager
        val own = try {
            val info = pm.getActivityInfo(component, 0)
            val resource = info.iconResource
            if (resource == 0) {
                null
            } else {
                pm.getResourcesForApplication(info.applicationInfo).getDrawableForDensity(resource, density, null)
            }
        } catch (_: Exception) {
            null
        }
        return own ?: pm.getActivityIcon(component)
    }

    private fun Drawable.toImage(scale: Float): ImageBitmap {
        val px = IconSizes.small(scale)
        return toBitmap(px, px).asImageBitmap()
    }

    private fun Drawable.scaledBitmap(max: Int): Bitmap {
        val w = intrinsicWidth.takeIf { it > 0 } ?: max
        val h = intrinsicHeight.takeIf { it > 0 } ?: max
        val scale = minOf(1f, max.toFloat() / maxOf(w, h))
        return toBitmap(maxOf(1, (w * scale).toInt()), maxOf(1, (h * scale).toInt()))
    }

    private companion object {
        const val MAX_PALETTE_PX = 96
        val THEME_ACTIONS = listOf("org.adw.launcher.THEMES", "com.novalauncher.THEME")

        /** The meta-data on a pack's application that says its drawables are glyphs: Lanternfish Icon Pack's. */
        const val GLYPHS_MARKER = "io.github.andrianleah.lanternfish.ICON_GLYPHS"
    }
}
