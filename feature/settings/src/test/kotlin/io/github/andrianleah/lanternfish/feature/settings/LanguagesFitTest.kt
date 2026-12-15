package io.github.andrianleah.lanternfish.feature.settings

import io.github.andrianleah.lanternfish.core.settings.HomeStyle
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.text.TextLayoutResult
import io.github.andrianleah.lanternfish.core.data.PictureFolder
import io.github.andrianleah.lanternfish.core.navigation.SettingsSection
import io.github.andrianleah.lanternfish.core.screensaver.Photo
import io.github.andrianleah.lanternfish.core.settings.Background
import io.github.andrianleah.lanternfish.core.settings.ScreensaverStyle
import io.github.andrianleah.lanternfish.core.settings.LauncherSettings
import io.github.andrianleah.lanternfish.core.settings.ONE_PHOTO
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The settings in every language: no text is cut off, and the sections and the sheets end inside the screen; a section's
 * rows may go on below it, as they scroll. Words are longer in some languages than in English, where they were drawn.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class LanguagesFitTest(private val language: String) {
    /** Before the activity starts. */
    @get:Rule(order = 0)
    val inLanguage = object : ExternalResource() {
        override fun before() = RuntimeEnvironment.setQualifiers("+$language")
    }

    @get:Rule(order = 1)
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val some = BackgroundPhotos(
        folders = listOf(PictureFolder("Pictures/Trips/", 1204)),
        photos = (1..12).map { Photo(it.toLong(), "content://$it", 1920, 1080, null, "$it.jpg") },
    )
    private var section by mutableStateOf(SettingsSection.HOME)
    private var settings by mutableStateOf(LauncherSettings(homeStyle = HomeStyle.BLOCKS, photoFolder = "Pictures/Trips/", backgroundFolder = "Pictures/Trips/"))
    private var photos by mutableStateOf(some)
    private var folder by mutableStateOf<PhotoFolder>(PhotoFolder.Ready(1204))
    private var access by mutableStateOf(true)
    private var home by mutableStateOf(0)

    private fun show(section: SettingsSection) {
        this.section = section
        rule.setContent {
            LauncherTheme {
                SettingsScreen(
                    section = this.section,
                    state = SettingsUiState(
                        settings, emptyList(), null, emptyList(), homeCount = 12, photos = photos, usageAccess = access,
                    ),
                    homeSignal = home,
                    onSection = { this.section = it },
                    onUpdate = { settings = it(settings) },
                    onDeviceSettings = {},
                    onOpenPack = {},
                    updateActions = UpdateActions({}, {}, {}),
                    onBack = {},
                    screensaver = {
                        SectionScreensaver(
                            state = ScreensaverSectionState(settings, folder, photos.folders, 300_000L, canWriteSystem = access),
                            onUpdate = { settings = it(settings) },
                            onRequestPermission = {},
                            onSetDelay = {},
                            onSystemScreensaver = {},
                            onStartNow = {},
                        )
                    },
                )
            }
        }
        fits("as it opens")
    }

    /** The sheet a row opens, then back to the row. */
    private fun sheet(row: String, then: () -> Unit = {}) {
        rule.onNodeWithTag(row).requestFocus()
        rule.onRoot().performKeyInput { pressKey(Key.DirectionCenter) }
        rule.waitForIdle()
        // The row is under the sheet now.
        rule.onNodeWithTag(row).assertIsNotFocused()
        fits(row)
        then()
        home++
        rule.waitForIdle()
    }

    private fun fits(scene: String) {
        rule.waitForIdle()
        val texts = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
            .fetchSemanticsNodes()
        val height = rule.onRoot().fetchSemanticsNode().size.height
        val wrong = texts.mapNotNull { node ->
            val layout = node.layout()
            // A section's rows scroll; the list of the sections and the sheets do not.
            val inRows = generateSequence(node) { it.parent }.any { it.positionInRoot.x == ROWS }
            val bottom = if (inRows) 0f else node.positionInRoot.y + node.size.height
            when {
                layout.hasVisualOverflow -> "cut off: ${layout.layoutInput.text}"
                bottom > height - MARGIN -> "too low: ${layout.layoutInput.text} ($bottom of $height)"
                else -> null
            }
        }
        assertEquals("$language, $section, $scene", emptyList<String>(), wrong)
    }

    private fun SemanticsNode.layout(): TextLayoutResult {
        val found = mutableListOf<TextLayoutResult>()
        val _ = config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(found)
        return found.single()
    }

    @Test
    fun homeFits() {
        access = false
        show(SettingsSection.HOME)
        sheet(SettingsTags.LAST_USED)
        // The recent order, which asks for the same permission.
        sheet(SettingsTags.ORDER)
    }

    @Test
    fun backgroundFits() {
        settings = settings.copy(background = Background.PHOTO, backgroundPhotoMinutes = ONE_PHOTO)
        show(SettingsSection.BACKGROUND)
        sheet(SettingsTags.PHOTO_FOLDER) {
            photos = some.copy(folders = some.folders.orEmpty() + PictureFolder("Pictures/Trips/Iceland/", 3))
            fits("a folder with folders")
            photos = BackgroundPhotos(folders = null)
            fits("looking for folders")
            settings = settings.copy(backgroundFolder = "")
            photos = BackgroundPhotos(folders = emptyList(), photos = emptyList())
            fits("no folders")
        }
        photos = some
        sheet(SettingsTags.PHOTO_TIME)
        photos = BackgroundPhotos(allowed = false)
        fits("without permission")
        settings = settings.copy(background = Background.MOSAIC)
        fits("mosaic")
    }

    @Test
    fun iconsAndAboutFit() {
        show(SettingsSection.ICONS)
        section = SettingsSection.ABOUT
        fits("about")
    }

    @Test
    fun screensaverFits() {
        show(SettingsSection.SCREENSAVER)
        sheet(SettingsTags.START_DELAY)
        settings = settings.copy(screensaverStyle = ScreensaverStyle.WINDOW)
        fits("window")
        settings = settings.copy(screensaverStyle = ScreensaverStyle.OPENING)
        access = false
        sheet(SettingsTags.START_DELAY)
        folder = PhotoFolder.NotChosen
        settings = settings.copy(photoFolder = "")
        fits("no folder chosen")
        folder = PhotoFolder.NoPermission
        fits("without permission")
    }

    companion object {
        /** A TV may hide the edge of the picture. */
        private const val MARGIN = 24

        /** The left edge of every row, and of nothing else. */
        private const val ROWS = 610f

        @JvmStatic
        @Parameters(name = "{0}")
        fun languages() = listOf("en", "it", "de", "es", "fr", "pt", "nl", "pl", "ru", "tr", "ja", "ko", "zh-rCN")
    }
}
