package io.github.andrianleah.lanternfish.designsystem

import androidx.compose.animation.core.SpringSpec
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.andrianleah.lanternfish.core.color.Hue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The design system's tokens: Material 3 Expressive's structure, its scales doubled for the launcher's 1920 grid. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-xhdpi")
class ThemeTokensTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun cornerScaleIsM3eDoubled() {
        assertEquals(
            listOf(0, 8, 16, 24, 32, 40, 56, 64, 96).map { it.dp },
            with(CornerTokens) {
                listOf(None, ExtraSmall, Small, Medium, Large, LargeIncreased, ExtraLarge, ExtraLargeIncreased, ExtraExtraLarge)
            },
        )
        assertEquals(RoundedCornerShape(32.dp), LauncherShapes.large)
        assertEquals(RoundedCornerShape(96.dp), LauncherShapes.extraExtraLarge)
    }

    @Test
    fun typographyTakesTheM3eSizes() = with(LauncherTypography) {
        assertEquals(90.sp, displayMediumEmphasized.fontSize)
        assertEquals(64.sp, headlineLargeEmphasized.fontSize)
        assertEquals(44.sp, titleLargeEmphasized.fontSize)
        assertEquals(32.sp, titleMedium.fontSize)
        assertEquals(32.sp, bodyLarge.fontSize)
        assertEquals(28.sp, bodyMedium.fontSize)
        assertEquals(28.sp, labelLarge.fontSize)
        assertEquals(28.sp, labelLargeEmphasized.fontSize)
        assertEquals(24.sp, bodySmall.fontSize)
        assertEquals(24.sp, labelMediumEmphasized.fontSize)
        assertEquals(22.sp, labelSmall.fontSize)
    }

    @Test
    fun heroTypeKeepsItsSizes() = with(HeroType) {
        assertEquals(
            listOf(212, 124, 104, 96, 62, 220, 250).map { it.sp },
            listOf(StageName, Clock, BlockName, TileName, TileNameWide, Digits, NightDigits).map { it.fontSize },
        )
    }

    @Test
    fun motionIsExpressive() {
        val spec = LauncherMotionScheme.defaultSpatialSpec<Float>() as SpringSpec<Float>
        assertEquals(0.8f, spec.dampingRatio)
        assertEquals(380f, spec.stiffness)
    }

    @Test
    fun neutralSchemeKeepsTheLauncherColours() = with(NeutralColorScheme) {
        assertEquals(Color(0xFF000000), background)
        assertEquals(Color(0xFF000000), surface)
        assertEquals(Color(0xFF141416), surfaceContainerLow)
        assertEquals(Color(0xFF1A1A1E), surfaceContainer)
        assertEquals(Color(0xFF26262A), surfaceContainerHigh)
        assertEquals(Color(0xFF2E2E34), surfaceContainerHighest)
        assertEquals(Color(0xFFEDEDF0), onSurface)
        assertEquals(Color(0xFFEDEDF0), onBackground)
        assertEquals(Color(0xFF8E8E96), onSurfaceVariant)
        assertEquals(Color(0xFFEDEDF0), inverseSurface)
        assertEquals(Color(0xFF111113), inverseOnSurface)
        assertEquals(Color(0xFFB4B4BC), ComponentColors.TileIcon)
        assertEquals(Color(0xFFA8A8B0), ComponentColors.ToolbarIcon)
        assertEquals(Color(0xFFD2D2D8), ComponentColors.FocusShape)
    }

    /**
     * Every colour role but the error ones and the scrim takes one of the launcher's own greys: none is left at
     * Material's baseline, whose violet would show wherever a Material component reads it.
     */
    @Test
    fun neutralSchemeLeavesNoMaterialBaseline() {
        val baseline = darkColorScheme()
        val roles: Map<String, (ColorScheme) -> Color> = mapOf(
            "primary" to { it.primary },
            "onPrimary" to { it.onPrimary },
            "primaryContainer" to { it.primaryContainer },
            "onPrimaryContainer" to { it.onPrimaryContainer },
            "inversePrimary" to { it.inversePrimary },
            "secondary" to { it.secondary },
            "onSecondary" to { it.onSecondary },
            "secondaryContainer" to { it.secondaryContainer },
            "onSecondaryContainer" to { it.onSecondaryContainer },
            "tertiary" to { it.tertiary },
            "onTertiary" to { it.onTertiary },
            "tertiaryContainer" to { it.tertiaryContainer },
            "onTertiaryContainer" to { it.onTertiaryContainer },
            "background" to { it.background },
            "onBackground" to { it.onBackground },
            "surface" to { it.surface },
            "onSurface" to { it.onSurface },
            "surfaceVariant" to { it.surfaceVariant },
            "onSurfaceVariant" to { it.onSurfaceVariant },
            "surfaceTint" to { it.surfaceTint },
            "inverseSurface" to { it.inverseSurface },
            "inverseOnSurface" to { it.inverseOnSurface },
            "outline" to { it.outline },
            "outlineVariant" to { it.outlineVariant },
            "surfaceBright" to { it.surfaceBright },
            "surfaceDim" to { it.surfaceDim },
            "surfaceContainer" to { it.surfaceContainer },
            "surfaceContainerHigh" to { it.surfaceContainerHigh },
            "surfaceContainerHighest" to { it.surfaceContainerHighest },
            "surfaceContainerLow" to { it.surfaceContainerLow },
            "surfaceContainerLowest" to { it.surfaceContainerLowest },
            "primaryFixed" to { it.primaryFixed },
            "primaryFixedDim" to { it.primaryFixedDim },
            "onPrimaryFixed" to { it.onPrimaryFixed },
            "onPrimaryFixedVariant" to { it.onPrimaryFixedVariant },
            "secondaryFixed" to { it.secondaryFixed },
            "secondaryFixedDim" to { it.secondaryFixedDim },
            "onSecondaryFixed" to { it.onSecondaryFixed },
            "onSecondaryFixedVariant" to { it.onSecondaryFixedVariant },
            "tertiaryFixed" to { it.tertiaryFixed },
            "tertiaryFixedDim" to { it.tertiaryFixedDim },
            "onTertiaryFixed" to { it.onTertiaryFixed },
            "onTertiaryFixedVariant" to { it.onTertiaryFixedVariant },
        )
        val leftAtBaseline = roles.filter { (_, role) -> role(NeutralColorScheme) == role(baseline) }.keys
        assertEquals(emptySet<String>(), leftAtBaseline)
    }

    @Test
    fun appSchemeSetsOnlyItsRoles() {
        val hue = Hue(0.1f, -0.05f)
        val scheme = AppColorScheme(hue)
        with(scheme.colors) {
            assertEquals(hue.color(0.84f), primary)
            assertEquals(hue.color(0.2f, 0.5f), onPrimary)
            assertEquals(hue.color(0.25f, 0.42f), primaryContainer)
            assertEquals(hue.color(0.93f, 0.3f), onPrimaryContainer)
            assertEquals(hue.color(0.88f, 0.7f), primaryFixed)
            assertEquals(hue.color(0.17f, 0.38f), surface)
            assertEquals(hue.color(0.235f, 0.5f), surfaceContainerHigh)
            assertEquals(hue.color(0.95f, 0.2f), onSurface)
            assertEquals(hue.color(0.34f, 0.6f), secondaryContainer)
            assertEquals(hue.color(0.93f, 0.35f), onSecondaryContainer)
        }
        assertEquals(hue.color(0.42f, 0.7f), scheme.shapeAtRest)
        assertEquals(hue.color(0.73f, 1.12f), scheme.shapeInFocus)
        val untouched: List<(ColorScheme) -> Color> = listOf(
            { it.background }, { it.onBackground }, { it.surfaceContainerLowest }, { it.surfaceContainerLow },
            { it.surfaceContainer }, { it.surfaceContainerHighest }, { it.onSurfaceVariant }, { it.inverseSurface },
            { it.inverseOnSurface }, { it.inversePrimary }, { it.secondary }, { it.onSecondary }, { it.tertiary },
            { it.onTertiary }, { it.tertiaryContainer }, { it.onTertiaryContainer }, { it.error }, { it.onError },
            { it.outline }, { it.outlineVariant }, { it.scrim }, { it.surfaceVariant },
        )
        untouched.forEach { role -> assertEquals(role(NeutralColorScheme), role(scheme.colors)) }
    }

    @Test
    fun themeProvidesTheLaunchersTokens() {
        val scheme = AppColorScheme(Hue(0.1f, -0.05f))
        lateinit var shapes: Shapes
        lateinit var typography: Typography
        lateinit var motion: MotionScheme
        lateinit var typographyInApp: Typography
        lateinit var motionInApp: MotionScheme
        var primary = Color.Unspecified
        var neutralOnSurface = Color.Unspecified
        rule.setContent {
            LauncherTheme {
                shapes = MaterialTheme.shapes
                typography = MaterialTheme.typography
                motion = MaterialTheme.motionScheme
                AppTheme(scheme) {
                    primary = MaterialTheme.colorScheme.primary
                    typographyInApp = MaterialTheme.typography
                    motionInApp = MaterialTheme.motionScheme
                    neutralOnSurface = LauncherTheme.neutral.onSurface
                }
            }
        }
        rule.waitForIdle()
        assertSame(LauncherShapes, shapes)
        assertSame(LauncherTypography, typography)
        assertSame(LauncherMotionScheme, motion)
        assertSame(LauncherTypography, typographyInApp)
        assertSame(LauncherMotionScheme, motionInApp)
        assertEquals(scheme.colors.primary, primary)
        assertEquals(NeutralColorScheme.onSurface, neutralOnSurface)
    }
}
