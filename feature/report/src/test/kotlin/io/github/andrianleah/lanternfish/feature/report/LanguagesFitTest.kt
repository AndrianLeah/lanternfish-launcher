package io.github.andrianleah.lanternfish.feature.report

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextLayoutResult
import io.github.andrianleah.lanternfish.core.testing.FakeReports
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

/** The pages in every language: no text is cut off, and all of them end inside the TV's safe area, since nothing there scrolls. */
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

    private fun fits(page: @Composable () -> Unit) {
        rule.setContent { LauncherTheme { page() } }
        rule.waitForIdle()
        val height = rule.onRoot().fetchSemanticsNode().size.height
        val wrong = rule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .mapNotNull { node ->
                val layout = node.layout()
                val top = node.positionInRoot.y
                when {
                    layout.hasVisualOverflow -> "cut off: ${layout.layoutInput.text}"
                    top < SAFE || top + node.size.height > height - SAFE -> "outside: ${layout.layoutInput.text} (from $top, ${node.size.height} high)"
                    else -> null
                }
            }
        assertEquals(language, emptyList<String>(), wrong)
    }

    private fun SemanticsNode.layout(): TextLayoutResult {
        val found = mutableListOf<TextLayoutResult>()
        val _ = config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(found)
        return found.single()
    }

    @Test
    fun afterACrash() = fits { ReportPage(FakeReports.CRASHED, afterCrash = true, onShown = {}, onLeave = {}) }

    @Test
    fun theLastCrashFromTheSettings() = fits { ReportPage(FakeReports.CRASHED, afterCrash = false, onShown = {}, onLeave = {}) }

    @Test
    fun anotherProblem() = fits { ReportPage(FakeReports.NOTHING_CRASHED, afterCrash = false, onShown = {}, onLeave = {}) }

    @Test
    fun aHomeThatKeepsClosing() = fits { KeepsClosingPage(onShown = {}, onAgain = {}, onSettings = {}, onDeviceSettings = {}) }

    private companion object {
        /** What a TV may cut off, at the top and at the bottom. */
        const val SAFE = 54f

        @JvmStatic
        @Parameters(name = "{0}")
        fun languages() = listOf("en", "it", "de", "es", "fr", "pt", "nl", "pl", "ru", "tr", "ja", "ko", "zh-rCN")
    }
}
