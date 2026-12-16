package io.github.andrianleah.lanternfish.feature.home

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import io.github.andrianleah.lanternfish.core.navigation.HomeFocus
import io.github.andrianleah.lanternfish.core.settings.HomeStyle
import io.github.andrianleah.lanternfish.core.text.LastUsed
import io.github.andrianleah.lanternfish.designsystem.AppColorScheme
import io.github.andrianleah.lanternfish.designsystem.LauncherTheme
import io.github.andrianleah.lanternfish.designsystem.components.IconSource
import java.time.LocalTime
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

/** The home in every style and every language: no text is cut off, nor goes past an edge of the screen. */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class HomeLanguagesFitTest(private val language: String) {
    /** Before the activity starts. */
    @get:Rule(order = 0)
    val inLanguage = object : ExternalResource() {
        override fun before() = RuntimeEnvironment.setQualifiers("+$language")
    }

    @get:Rule(order = 1)
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val apps = listOf("Plex", "Prime Video", "Crunchyroll", "Android TV Remote Service").mapIndexed { i, name ->
        HomeCard("app.$i", name, IconSource.Letter(name.take(1)), AppColorScheme.Grey, null, LastUsed.Yesterday(LocalTime.of(21, 40)))
    }
    private val idle = HomeActions({}, {}, {}, {}, { _, _ -> }, {}, {}, { _, _ -> })
    private var scene by mutableStateOf(Scene(HomeStyle.STAGE, HomeFocus.First, apps))

    private data class Scene(val style: HomeStyle, val focus: HomeFocus, val apps: List<HomeCard>)

    @Test
    fun theHomeFits() {
        rule.setContent {
            LauncherTheme {
                key(scene) { HomeScreen(scene.apps, "21:47", "Wednesday, September 30", true, scene.focus, 0, idle, { _, _ -> }, HomeLook(scene.style)) }
            }
        }
        for (style in HomeStyle.entries) {
            for (focus in listOf(HomeFocus.Card("app.1"), HomeFocus.AddCard, HomeFocus.AllAppsButton, HomeFocus.SettingsButton)) {
                scene = Scene(style, focus, apps)
                fits("$focus")
            }
            scene = Scene(style, HomeFocus.AddCard, emptyList())
            fits("empty")
            scene = Scene(style, HomeFocus.Card("app.1"), apps)
            rule.waitForIdle()
            rule.onNodeWithTag(HomeTags.card("app.1")).performSemanticsAction(SemanticsActions.OnLongClick)
            fits("menu")
        }
    }

    private fun fits(what: String) {
        rule.waitForIdle()
        val screen = rule.onRoot().fetchSemanticsNode().size
        val wrong = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .mapNotNull { node ->
                val found = mutableListOf<TextLayoutResult>()
                val _ = node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(found)
                val layout = found.single()
                val at = node.positionInRoot
                when {
                    layout.isCut() -> "cut off: ${layout.layoutInput.text}"
                    at.x < 0 || at.x + node.size.width > screen.width -> "past the side: ${layout.layoutInput.text}"
                    at.y + node.size.height > screen.height -> "too low: ${layout.layoutInput.text}"
                    else -> null
                }
            }
        assertEquals("$language, ${scene.style}, $what", emptyList<String>(), wrong)
    }

    /** Not by its own word: a text that is narrower than the room it had says that it overflows. */
    private fun TextLayoutResult.isCut() =
        didOverflowHeight || isLineEllipsized(lineCount - 1) || (0 until lineCount).any { getLineRight(it) - getLineLeft(it) > size.width + 1 }

    companion object {
        @JvmStatic
        @Parameters(name = "{0}")
        fun languages() = listOf("en", "it", "de", "es", "fr", "pt", "nl", "pl", "ru", "tr", "ja", "ko", "zh-rCN")
    }
}
