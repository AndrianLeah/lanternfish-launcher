package io.github.andrianleah.lanternfish.core.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException
import java.lang.reflect.Modifier

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsStoreTest {
    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun defaultsWhenEmpty() = runTest {
        val ds = PreferenceDataStoreFactory.create(scope = backgroundScope) { tmp.newFile("s.preferences_pb") }
        assertEquals(LauncherSettings(), SettingsStore(ds).settings.first())
    }

    @Test
    fun roundTripsEveryField() = runTest {
        val ds = PreferenceDataStoreFactory.create(scope = backgroundScope) { tmp.newFile("s.preferences_pb") }
        val store = SettingsStore(ds)
        val all = LauncherSettings(
            homeApps = listOf("b.app", "a.app"),
            showLastUsed = false,
            homeStyle = HomeStyle.BOARD,
            tileSizes = mapOf("a.app" to TileSize.WIDE, "b.app" to TileSize.SMALL),
            clock = ClockFormat.H12,
            allAppsOrder = AllAppsOrder.RECENT,
            showSystemApps = true,
            background = Background.MATRIX,
            intensity = Intensity.HIGH,
            tintFromApp = false,
            backgroundFolder = "DCIM/Camera/",
            backgroundPhotoMinutes = ONE_PHOTO,
            backgroundPhoto = "lago.jpg",
            iconPack = "pack.x",
            missingIcon = MissingIcon.APP_ICON,
            photoFolder = "Pictures/Trips/",
            screensaverStyle = ScreensaverStyle.ALBUM,
            photoSeconds = 60,
            photoOrder = PhotoOrder.OLDEST,
            portraits = PortraitMode.SINGLE,
            captions = false,
            nightClockOnly = false,
            checkUpdates = false,
            renderResolution = RenderResolution.FHD,
        )
        // A setting left at its default would pass without being stored: a new one belongs in the list above.
        val fields = LauncherSettings::class.java.declaredFields.filterNot { Modifier.isStatic(it.modifiers) }.onEach { it.isAccessible = true }
        assertEquals(emptyList<String>(), fields.filter { it.get(all) == it.get(LauncherSettings()) }.map { it.name })
        store.update { all }
        assertEquals(all, store.settings.first())
    }

    @Test
    fun readingOnceGivesTheStoredSettingsOrNothing() = runTest {
        val ds = PreferenceDataStoreFactory.create(scope = backgroundScope) { tmp.newFile("s.preferences_pb") }
        SettingsStore(ds).update { it.copy(checkUpdates = false) }
        assertEquals(false, SettingsStore(ds).read()?.checkUpdates)
        val broken = object : DataStore<Preferences> {
            override val data: Flow<Preferences> = flow { throw IOException("broken") }
            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences = throw IOException("broken")
        }
        assertNull(SettingsStore(broken).read())
    }

    /** A size this version does not know, or a line that is no size at all, is an app the user has not chosen one for. */
    @Test
    fun unknownTileSizesAreLeftOut() = runTest {
        val ds = PreferenceDataStoreFactory.create(scope = backgroundScope) { tmp.newFile("s.preferences_pb") }
        ds.edit { it[stringPreferencesKey("tile_sizes")] = "a.app=LARGE\nb.app=HUGE\nnothing" }
        assertEquals(mapOf("a.app" to TileSize.LARGE), SettingsStore(ds).settings.first().tileSizes)
    }

    /** The row and the grid of 0.2.0 are gone: a home that had either has the stage, as a new one. What they stored goes with the next write. */
    @Test
    fun theOldLayoutBecomesTheStage() = runTest {
        val ds = PreferenceDataStoreFactory.create(scope = backgroundScope) { tmp.newFile("s.preferences_pb") }
        val old = stringPreferencesKey("home_layout")
        ds.edit { it[old] = "GRID" }
        val store = SettingsStore(ds)
        assertEquals(HomeStyle.STAGE, store.settings.first().homeStyle)
        store.update { it.copy(showLastUsed = false) }
        assertEquals(null, ds.data.first()[old])
    }

    /** A background is only for the blocks: the other styles fill the screen, and the choice waits for them to go. */
    @Test
    fun onlyTheBlocksHaveABackground() {
        val blocks = LauncherSettings(homeStyle = HomeStyle.BLOCKS, background = Background.AURORA)
        assertEquals(Background.AURORA, blocks.homeBackground)
        assertEquals(Background.BLACK, blocks.copy(homeStyle = HomeStyle.STAGE).homeBackground)
        assertEquals(Background.BLACK, blocks.copy(homeStyle = HomeStyle.BOARD).homeBackground)
    }

    @Test
    fun missingClockMeansAutomatic() = runTest {
        val ds = PreferenceDataStoreFactory.create(scope = backgroundScope) { tmp.newFile("s.preferences_pb") }
        ds.edit { it[booleanPreferencesKey("show_last_used")] = false }
        assertEquals(ClockFormat.AUTO, SettingsStore(ds).settings.first().clock)
    }

    @Test
    fun storedH24StaysH24() = runTest {
        val ds = PreferenceDataStoreFactory.create(scope = backgroundScope) { tmp.newFile("s.preferences_pb") }
        ds.edit { it[stringPreferencesKey("clock")] = "H24" }
        assertEquals(ClockFormat.H24, SettingsStore(ds).settings.first().clock)
    }

    @Test
    fun renderResolutionIsStoredAndReadBack() = runTest {
        val ds = PreferenceDataStoreFactory.create(scope = backgroundScope) { tmp.newFile("s.preferences_pb") }
        SettingsStore(ds).update { it.copy(renderResolution = RenderResolution.QHD) }
        assertEquals(RenderResolution.QHD, SettingsStore(ds).settings.first().renderResolution)
    }

    /** No choice yet, or one a later version wrote: the display's own 4K. */
    @Test
    fun missingOrUnknownRenderResolutionReadsAs4K() = runTest {
        val ds = PreferenceDataStoreFactory.create(scope = backgroundScope) { tmp.newFile("s.preferences_pb") }
        ds.edit { it[booleanPreferencesKey("show_last_used")] = false }
        assertEquals(RenderResolution.UHD, SettingsStore(ds).settings.first().renderResolution)
        ds.edit { it[stringPreferencesKey("render_resolution")] = "EIGHT_K" }
        assertEquals(RenderResolution.UHD, SettingsStore(ds).settings.first().renderResolution)
    }

    @Test
    fun absentPackKeyMeansDefaultPack() = runTest {
        val ds = PreferenceDataStoreFactory.create(scope = backgroundScope) { tmp.newFile("s.preferences_pb") }
        ds.edit { it[stringPreferencesKey("missing_icon")] = "APP_ICON" }
        val read = SettingsStore(ds).settings.first()
        assertEquals(LauncherSettings.DEFAULT_ICON_PACK, read.iconPack)
        assertEquals(LauncherSettings.DEFAULT_ICON_PACK, read.chosenIconPack)
    }

    @Test
    fun noneIsStoredAsEmpty() = runTest {
        val ds = PreferenceDataStoreFactory.create(scope = backgroundScope) { tmp.newFile("s.preferences_pb") }
        val store = SettingsStore(ds)
        store.update { it.copy(iconPack = LauncherSettings.NO_ICON_PACK) }
        assertEquals("", ds.data.first()[stringPreferencesKey("icon_pack")])
        val read = store.settings.first()
        assertEquals(LauncherSettings.NO_ICON_PACK, read.iconPack)
        assertNull(read.chosenIconPack)
    }

    @Test
    fun legacyAppIconsStyleReadsAsNoPack() = runTest {
        val ds = PreferenceDataStoreFactory.create(scope = backgroundScope) { tmp.newFile("s.preferences_pb") }
        ds.edit {
            it[stringPreferencesKey("icon_style")] = "APP_ICONS"
            it[stringPreferencesKey("icon_pack")] = "pack.x"
            it[stringPreferencesKey("missing_icon")] = "MONOGRAM"
        }
        val read = SettingsStore(ds).settings.first()
        assertEquals(LauncherSettings.NO_ICON_PACK, read.iconPack)
        assertEquals(MissingIcon.APP_ICON, read.missingIcon)
    }

    @Test
    fun writeDropsLegacyStyleKey() = runTest {
        val ds = PreferenceDataStoreFactory.create(scope = backgroundScope) { tmp.newFile("s.preferences_pb") }
        ds.edit { it[stringPreferencesKey("icon_style")] = "APP_ICONS" }
        val store = SettingsStore(ds)
        store.update { it.copy(showLastUsed = false) }
        val stored = ds.data.first()
        assertNull(stored[stringPreferencesKey("icon_style")])
        // What the legacy style meant is now stored as the pack and the fallback, so it outlives the key.
        assertEquals("", stored[stringPreferencesKey("icon_pack")])
        assertEquals("APP_ICON", stored[stringPreferencesKey("missing_icon")])
        assertEquals(
            LauncherSettings(
                showLastUsed = false,
                iconPack = LauncherSettings.NO_ICON_PACK,
                missingIcon = MissingIcon.APP_ICON,
            ),
            store.settings.first(),
        )
    }

    @Test
    fun unknownEnumFallsBack() = runTest {
        val ds = PreferenceDataStoreFactory.create(scope = backgroundScope) { tmp.newFile("s.preferences_pb") }
        ds.edit { it[stringPreferencesKey("background")] = "PLASMA" }
        assertEquals(Background.MOSAIC, SettingsStore(ds).settings.first().background)
    }

    /** The first time the launcher opens it has Mosaic; a background chosen before that was the default stays. */
    @Test
    fun theFirstBackgroundIsMosaicAndAChosenBlackStays() = runTest {
        val ds = PreferenceDataStoreFactory.create(scope = backgroundScope) { tmp.newFile("s.preferences_pb") }
        assertEquals(Background.MOSAIC, SettingsStore(ds).settings.first().background)
        ds.edit { it[stringPreferencesKey("background")] = "BLACK" }
        SettingsStore(ds).update { it.copy(homeApps = listOf("a.app")) }
        assertEquals(Background.BLACK, SettingsStore(ds).settings.first().background)
    }

    @Test
    fun badPhotoSecondsFallsBack() = runTest {
        val ds = PreferenceDataStoreFactory.create(scope = backgroundScope) { tmp.newFile("s.preferences_pb") }
        ds.edit { it[intPreferencesKey("photo_seconds")] = 7 }
        assertEquals(20, SettingsStore(ds).settings.first().photoSeconds)
    }

    @Test
    fun homeAppsKeepOrder() = runTest {
        val ds = PreferenceDataStoreFactory.create(scope = backgroundScope) { tmp.newFile("s.preferences_pb") }
        val store = SettingsStore(ds)
        store.update { it.copy(homeApps = listOf("c", "a", "b")) }
        assertEquals(listOf("c", "a", "b"), store.settings.first().homeApps)
    }

    @Test
    fun readErrorGivesDefaults() = runTest {
        assertEquals(LauncherSettings(), SettingsStore(BrokenDisk()).settings.first())
    }

    @Test
    fun writeErrorIsNotThrown() = runTest {
        SettingsStore(BrokenDisk()).update { it.copy(showLastUsed = false) }
    }

    @Test
    fun ioErrorsAreReported() = runTest {
        val errors = mutableListOf<String?>()
        val store = SettingsStore(BrokenDisk()) { errors += it.message }
        store.settings.first()
        store.update { it.copy(showLastUsed = false) }
        assertEquals(listOf("read failed", "write failed"), errors)
    }

    @Test
    fun recoversAfterTransientReadError() = runTest {
        val errors = mutableListOf<String?>()
        val disk = FlakyDisk(failures = 2, stored = preferencesOf(booleanPreferencesKey("show_last_used") to false))
        val store = SettingsStore(disk) { errors += it.message }
        // The defaults at once, so the launcher never waits; the stored settings once a read works, 1 + 2 s later.
        val seen = store.settings.take(2).map { it to currentTime }.toList()
        assertEquals(listOf(LauncherSettings() to 0L, LauncherSettings(showLastUsed = false) to 3_000L), seen)
        assertEquals(listOf("read failed", "read failed"), errors)
    }

    @Test
    fun readRetriesBackOffUpToThirtySeconds() = runTest {
        SettingsStore(FlakyDisk(failures = 7)).settings.take(2).toList()
        assertEquals((1L + 2 + 4 + 8 + 16 + 30 + 30) * 1_000, currentTime)
    }

    /** Each failure waits for itself: one long after the last is over starts from one second again. */
    @Test
    fun aReadThatWorksStartsTheBackOffAgain() = runTest {
        var reads = 0
        val disk = object : DataStore<Preferences> {
            override val data: Flow<Preferences> = flow {
                when (++reads) {
                    1, 2, 3 -> throw IOException("read failed")
                    4 -> {
                        emit(preferencesOf(booleanPreferencesKey("captions") to false))
                        throw IOException("read failed")
                    }
                    else -> emit(preferencesOf(booleanPreferencesKey("show_last_used") to false))
                }
            }

            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
                throw UnsupportedOperationException()
        }
        // The defaults, then what is stored after 1 + 2 + 4 s, then one second for the failure that follows.
        val seen = SettingsStore(disk).settings.take(3).map { currentTime }.toList()
        assertEquals(listOf(0L, 7_000L, 8_000L), seen)
    }

    /** Only storage errors are caught: a bug still shows. */
    @Test(expected = IllegalStateException::class)
    fun otherErrorsStillThrow() = runTest {
        SettingsStore(BrokenDisk { IllegalStateException(it) }).settings.first()
    }
}

/** A store whose file can be neither read nor written: every access throws [error]. */
private class BrokenDisk(private val error: (String) -> Exception = ::IOException) : DataStore<Preferences> {
    override val data: Flow<Preferences> = flow { throw error("read failed") }

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
        throw error("write failed")
}

/** A store whose first [failures] reads throw an [IOException]; the reads after that give [stored]. */
private class FlakyDisk(private val failures: Int, private val stored: Preferences = preferencesOf()) :
    DataStore<Preferences> {
    private var reads = 0

    override val data: Flow<Preferences> = flow {
        if (reads++ < failures) throw IOException("read failed")
        emit(stored)
    }

    override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
        throw UnsupportedOperationException()
}
