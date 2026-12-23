package io.github.andrianleah.lanternfish.feature.settings

import io.github.andrianleah.lanternfish.core.testing.pressBackKey
import io.github.andrianleah.lanternfish.core.settings.HomeStyle
import androidx.compose.ui.test.onNodeWithText
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.andrianleah.lanternfish.core.data.PictureFolder
import io.github.andrianleah.lanternfish.core.navigation.SettingsSection
import io.github.andrianleah.lanternfish.core.screensaver.Photo
import io.github.andrianleah.lanternfish.core.settings.Background
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.settings.MINUTES_A_DAY
import io.github.andrianleah.lanternfish.core.settings.ONE_PHOTO
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Background's own rows for Photo: the folder, how long each photo stays, and the one to keep. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class BackgroundPhotoSettingsTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    /** Like a TV: when a focused item leaves, the system focuses the first thing on the screen. */
    @Before fun noTouch() = InstrumentationRegistry.getInstrumentation().setInTouchMode(false)

    private var settings by mutableStateOf(LauncherSettings(homeStyle = HomeStyle.BLOCKS, background = Background.PHOTO, backgroundFolder = "Pictures/Trips/"))
    private var photos by mutableStateOf(
        BackgroundPhotos(
            folders = listOf(PictureFolder("DCIM/Camera/", 3), PictureFolder("Pictures/Trips/", 12)),
            photos = (1..12).map { Photo(it.toLong(), "content://$it", 1920, 1080, null, "%02d.jpg".format(it)) },
        ),
    )
    private var asked = 0
    private val sections = mutableListOf<SettingsSection>()

    private fun show() {
        rule.setContent {
            LauncherTheme {
                SettingsScreen(
                    section = SettingsSection.BACKGROUND,
                    state = SettingsUiState(settings, emptyList(), null, emptyList(), homeCount = 0, photos = photos),
                    homeSignal = 0,
                    onSection = { sections += it },
                    onUpdate = { settings = it(settings) },
                    onDeviceSettings = {},
                    onOpenPack = {},
                    updateActions = UpdateActions({}, {}, {}),
                    onBack = {},
                    photoActions = BackgroundPhotoActions(allow = { asked++ }),
                    screensaver = {},
                )
            }
        }
        rule.waitForIdle()
        press(Key.DirectionRight)
        focused(SettingsTags.background(settings.background))
    }

    private fun press(key: Key) {
        rule.onRoot().performKeyInput { pressKey(key) }
        rule.waitForIdle()
    }

    private fun focused(tag: String) = rule.onNodeWithTag(tag).assertIsFocused()

    /** Photo is in the last row of backgrounds: its own rows are right under it. */
    private fun openTimes() {
        press(Key.DirectionDown)
        focused(SettingsTags.PHOTO_FOLDER)
        press(Key.DirectionDown)
        focused(SettingsTags.PHOTO_TIME)
        press(Key.DirectionCenter)
    }

    @Test
    fun theFolderIsChosenAmongThoseWithPictures() {
        show()
        rule.onNodeWithTag(SettingsTags.TINT).assertDoesNotExist()
        rule.onNodeWithTag(SettingsTags.PHOTO_FOLDER).assertTextContains("Pictures/Trips (12)")
        press(Key.DirectionDown)
        focused(SettingsTags.PHOTO_FOLDER)
        press(Key.DirectionCenter)
        // It opens where the chosen one is; Back goes up, to the folder it came from.
        focused(SettingsTags.option("Trips (12)"))
        rule.pressBackKey()
        focused(SettingsTags.option("Pictures"))
        press(Key.DirectionUp)
        press(Key.DirectionCenter)
        focused(SettingsTags.option("Camera (3)"))
        press(Key.DirectionCenter)
        assertEquals("DCIM/Camera/", settings.backgroundFolder)
        focused(SettingsTags.PHOTO_FOLDER)
    }

    @Test
    fun backClosesTheFoldersFromTheTop() {
        show()
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        rule.pressBackKey()
        focused(SettingsTags.option("Pictures"))
        rule.pressBackKey()
        rule.onNodeWithTag(SettingsTags.option("Pictures")).assertDoesNotExist()
        focused(SettingsTags.PHOTO_FOLDER)
        assertEquals("Pictures/Trips/", settings.backgroundFolder)
    }

    /** A folder with pictures and more folders: opening it offers itself first. */
    @Test
    fun aFolderWithFoldersInItCanBeChosenToo() {
        photos = photos.copy(folders = listOf(PictureFolder("Pictures/", 4), PictureFolder("Pictures/Trips/", 12)))
        settings = settings.copy(backgroundFolder = "")
        show()
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        focused(SettingsTags.option("Pictures"))
        press(Key.DirectionCenter)
        focused(SettingsTags.option("Use this folder (4)"))
        press(Key.DirectionDown)
        focused(SettingsTags.option("Trips (12)"))
        press(Key.DirectionUp)
        press(Key.DirectionCenter)
        assertEquals("Pictures/", settings.backgroundFolder)
        // Again: it opens on the choice itself.
        press(Key.DirectionCenter)
        focused(SettingsTags.option("Use this folder (4)"))
    }

    @Test
    fun aFolderWithoutPicturesStaysTheChosenOne() {
        settings = settings.copy(backgroundFolder = "Pictures/Gone/")
        show()
        rule.onNodeWithTag(SettingsTags.PHOTO_FOLDER).assertTextContains("Pictures/Gone")
    }

    @Test
    fun photoStartsFromTheScreensaversFolder() {
        settings = LauncherSettings(homeStyle = HomeStyle.BLOCKS, background = Background.BLACK, photoFolder = "DCIM/Camera/")
        show()
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        assertEquals("DCIM/Camera/", settings.backgroundFolder)
        // Its own from then on.
        settings = settings.copy(photoFolder = "Pictures/Trips/")
        rule.waitForIdle()
        rule.onNodeWithTag(SettingsTags.PHOTO_FOLDER).assertTextContains("DCIM/Camera (3)")
    }

    @Test
    fun withNoFolderYetTheRowAsksForOne() {
        settings = LauncherSettings(homeStyle = HomeStyle.BLOCKS, background = Background.PHOTO)
        show()
        rule.onNodeWithTag(SettingsTags.PHOTO_FOLDER).assertTextContains("Choose a folder")
    }

    /** Folders are looked for through the whole storage: the sheet says so, and they come into it while it is open. */
    @Test
    fun foldersFoundMeanwhileComeIntoTheOpenSheet() {
        val found = photos
        settings = settings.copy(backgroundFolder = "")
        photos = BackgroundPhotos()
        show()
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        rule.onNodeWithText("Looking for folders with photos…").assertIsDisplayed()
        photos = found
        rule.waitForIdle()
        focused(SettingsTags.option("DCIM"))
        rule.onNodeWithText("Looking for folders with photos…").assertDoesNotExist()
    }

    /** More folders than fit: the last one is reached, going down or around, and the chosen one is in view. */
    @Test
    fun manyFoldersScroll() {
        val many = (1..30).map { PictureFolder("Music/Album %02d/".format(it), it) }
        photos = photos.copy(folders = many)
        settings = settings.copy(backgroundFolder = many[20].path)
        show()
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        fun option(n: Int) = SettingsTags.option("Album %02d (%d)".format(n, n))
        focused(option(21))
        rule.onNodeWithTag(option(21)).assertIsDisplayed()
        repeat(9) { press(Key.DirectionDown) }
        focused(option(30))
        rule.onNodeWithTag(option(30)).assertIsDisplayed()
        press(Key.DirectionDown)
        focused(option(1))
        press(Key.DirectionUp)
        focused(option(30))
        press(Key.DirectionCenter)
        assertEquals(many[29].path, settings.backgroundFolder)
        focused(SettingsTags.PHOTO_FOLDER)
    }

    @Test
    fun aFolderOnAUsbDriveSaysSo() {
        val usb = "//1a2b-3c4d/Pictures/Trips/"
        photos = photos.copy(folders = photos.folders.orEmpty() + PictureFolder(usb, 7))
        settings = settings.copy(backgroundFolder = usb)
        show()
        rule.onNodeWithTag(SettingsTags.PHOTO_FOLDER).assertTextContains("USB · Pictures/Trips (7)")
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        focused(SettingsTags.option("Trips (7)"))
        rule.onNodeWithText("USB drive · Pictures").assertIsDisplayed()
        rule.pressBackKey()
        rule.pressBackKey()
        focused(SettingsTags.option("USB drive"))
    }

    @Test
    fun eachPhotoStaysForTheChosenTime() {
        show()
        rule.onNodeWithTag(SettingsTags.PHOTO_TIME).assertTextContains("1 hour")
        openTimes()
        focused(SettingsTags.option("1 hour"))
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        assertEquals(MINUTES_A_DAY, settings.backgroundPhotoMinutes)
        focused(SettingsTags.PHOTO_TIME)
        rule.onNodeWithTag(SettingsTags.PHOTO_TIME).assertTextContains("1 day")
    }

    @Test
    fun onePhotoIsChosenFromThePictures() {
        show()
        openTimes()
        repeat(2) { press(Key.DirectionDown) }
        focused(SettingsTags.option("Always the same photo"))
        press(Key.DirectionCenter)
        // Nothing is kept until a photo is chosen.
        assertEquals(60, settings.backgroundPhotoMinutes)
        focused(SettingsTags.photo("01.jpg"))
        press(Key.DirectionRight)
        press(Key.DirectionDown)
        focused(SettingsTags.photo("04.jpg"))
        press(Key.DirectionCenter)
        assertEquals(ONE_PHOTO, settings.backgroundPhotoMinutes)
        assertEquals("04.jpg", settings.backgroundPhoto)
        focused(SettingsTags.PHOTO_TIME)
        rule.onNodeWithTag(SettingsTags.PHOTO_TIME).assertTextContains("Always the same photo")
        assertTrue("the focus never left for the sidebar", sections.isEmpty())

        // Another one later: the list opens on the photo kept now.
        press(Key.DirectionCenter)
        focused(SettingsTags.option("Always the same photo"))
        press(Key.DirectionCenter)
        focused(SettingsTags.photo("04.jpg"))
        rule.onNodeWithTag(SettingsTags.photo("04.jpg")).assertIsSelected()
    }

    @Test
    fun aPhotoFarDownTheListOpensInView() {
        settings = settings.copy(backgroundPhotoMinutes = ONE_PHOTO, backgroundPhoto = "12.jpg")
        show()
        openTimes()
        press(Key.DirectionCenter)
        focused(SettingsTags.photo("12.jpg"))
        rule.onNodeWithTag(SettingsTags.photo("12.jpg")).assertIsDisplayed()
    }

    @Test
    fun withoutPhotosThereIsNoneToKeep() {
        photos = BackgroundPhotos(folders = emptyList(), photos = emptyList())
        show()
        openTimes()
        rule.onNodeWithTag(SettingsTags.option("1 day")).assertIsDisplayed()
        rule.onNodeWithTag(SettingsTags.option("Always the same photo")).assertDoesNotExist()
    }

    @Test
    fun choosingPhotoAsksForThePermissionOnce() {
        settings = settings.copy(background = Background.BLACK)
        photos = BackgroundPhotos(allowed = false)
        show()
        press(Key.DirectionDown)
        press(Key.DirectionCenter)
        assertEquals(Background.PHOTO, settings.background)
        assertEquals(1, asked)
        // Refused: the row says what is missing, and OK asks again.
        rule.onNodeWithTag(SettingsTags.PHOTO_FOLDER).assertTextContains("Permission needed")
        press(Key.DirectionDown)
        focused(SettingsTags.PHOTO_FOLDER)
        press(Key.DirectionCenter)
        assertEquals(2, asked)
    }
}
