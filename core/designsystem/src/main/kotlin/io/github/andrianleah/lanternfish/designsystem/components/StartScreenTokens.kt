package io.github.andrianleah.lanternfish.designsystem.components

import androidx.compose.ui.graphics.Color
import io.github.andrianleah.lanternfish.core.screen.ScreenGrid

/**
 * The start screen, Confluenza: the picture's colours, curves and placements, as `design/marea/confluenza.js` draws
 * them. Its space is a 1920 × 1080 screen, scaled to cover the real one; the fish's own drawing is 100 units square.
 * `design/tools/test_build_drawables.py` checks the curves against the reference.
 */
internal object StartScreenTokens {
    /** The picture's space: a TV screen, on the design's grid. */
    const val SCREEN_WIDTH = ScreenGrid.WIDTH.toFloat()
    const val SCREEN_HEIGHT = ScreenGrid.HEIGHT.toFloat()

    /**
     * The most pixels the beams are drawn at, then scaled to the screen: at 4K the soft-edged beams look the same, and
     * cost a quarter. The name is drawn over them at the screen's own resolution.
     */
    const val FISH_MAX_WIDTH = 1920
    const val FISH_MAX_HEIGHT = 1080

    /** The amber beam, head to tail; the last tone is the tail's once the fish has formed. */
    val Amber = listOf(Color(0xFFFFDF8A), Color(0xFFFFAB36), Color(0xFFFF6229), Color(0xFF96123C))

    /** The coral beam, head to tail; the last tone is the tail's once the fish has formed. */
    val Coral = listOf(Color(0xFFFF5E7D), Color(0xFFEF305F), Color(0xFFAB135D), Color(0xFF470F41))

    /** The belly's light, where the two beams overlap. */
    val Light = listOf(Color(0xFFFFFDE4), Color(0xFFFFCB63))

    /** The glow behind the fish and in its belly: its centre, a third of the way out (at 34 %), and its clear edge. */
    val Glow = listOf(Color(0xFFFFAD44), Color(0x57FF5810), Color(0x00FF4115))

    /** The flash where the beams meet. */
    val Flash = Color(0xFFFFFFFF)

    /** The rim of the shape that opens the home, top to bottom. */
    val Rim = listOf(Color(0xFFFFF0C8), Color(0xFFFFD27A), Color(0xFFFFAD45))

    /**
     * The fish's four edges, in its 100 units, each running from far off screen on the left to its head: the amber
     * beam's top and bottom, then the coral's. Each segment is quadratic (control, end) or cubic (two controls, end).
     */
    val Large = listOf(
        Chain(-220f, 92f, floatArrayOf(-99f, 122f, -52f, 91f, 1f, 86f), floatArrayOf(23f, 84f, 20f, 57f, 42f, 39f), floatArrayOf(40f, 36f, 36.5f, 35f), floatArrayOf(43f, 24.7f, 56f, 26f), floatArrayOf(75f, 15f, 92f, 26f)),
        Chain(-220f, 151f, floatArrayOf(-49f, 146f, 0f, 133f, 18f, 91f), floatArrayOf(23f, 79f, 25f, 70.75f, 34f, 64f), floatArrayOf(42f, 58f, 69f, 55f, 81f, 49f), floatArrayOf(94f, 37f, 92f, 26f)),
        Chain(-220f, -40f, floatArrayOf(-130f, 32f, -56f, -36f, 2f, 28f), floatArrayOf(22f, 50f, 33f, 60f, 81f, 49f)),
        Chain(-220f, 9f, floatArrayOf(-125f, 65f, -58f, 7f, 2f, 49f), floatArrayOf(14f, 57f, 19f, 67.5f, 29f, 68f), floatArrayOf(49f, 69f, 69f, 60f, 81f, 49f)),
    )

    /** The same four edges where the beams come in, crossing the screen, in its units. */
    val Cross = listOf(
        Chain(-150f, 724f, floatArrayOf(635f, 1090f, 1207f, -210f, 2100f, 140f)),
        Chain(-150f, 985f, floatArrayOf(682f, 1225f, 1330f, 18f, 2100f, 250f)),
        Chain(-150f, 60f, floatArrayOf(550f, -63f, 1550f, 1164f, 2100f, 760f)),
        Chain(-150f, 290f, floatArrayOf(450f, 110f, 1470f, 1390f, 2100f, 983f)),
    )

    /** Where the fish swims, on screen, and how large: its centre, the swing around it, its scale and how far it rolls. */
    const val FISH_X = 1150f
    const val FISH_Y = 510f
    const val SWING_X = 35f
    const val SWING_Y = 25f
    const val FISH_SCALE = 8.18f
    const val FISH_SCALE_SWING = 0.24f
    const val FISH_TILT = 0.03f

    /** The point the beams cross at, and where the belly's light sits in the fish's units: the reveal opens from it. */
    const val CROSSING_X = 910f
    const val CROSSING_Y = 535f
    const val BELLY_X = 43f
    const val BELLY_Y = 58f

    /**
     * Where the launcher's name sits on the still, its words' box on the picture: as `design/marea/start-name.svg` has
     * it, and the starting window with it (`design/tools/test_build_drawables.py` checks both).
     */
    const val NAME_LEFT = 1342f
    const val NAME_TOP = 872f
    const val NAME_RIGHT = 1770f
    const val NAME_BOTTOM = 983f

    /** The eye, in the fish's units. */
    const val EYE_X = 74f
    const val EYE_Y = 32f
    const val EYE_RADIUS = 5.75f

    /** Where each beam's gradient runs, before (on screen) and after (in the fish's units) the fish forms. */
    val AmberFrom = Anchor(1690f, 24f, 76f, 15f)
    val AmberTo = Anchor(140f, 979f, -128f, 148f)
    val CoralFrom = Anchor(1710f, 900f, 74f, 63f)
    val CoralTo = Anchor(170f, 150f, -130f, 5f)

    /** The belly's light, from its bright end to its warm one, from the light's centre. */
    const val LIGHT_FROM_X = 120f
    const val LIGHT_FROM_Y = -55f
    const val LIGHT_TO_X = -140f
    const val LIGHT_TO_Y = 65f

    /** How far the beams roll as they come in and as they swim, and how far the coral tail curls up as it folds. */
    const val ROLL_IN = 68f
    const val ROLL_SWIM = 65f
    const val CURL_X = 79f
    const val CURL_Y = 207f

    /** The glow: its radius as the beams cross and once formed, and the belly's own. */
    const val GLOW_CROSSING = 530f
    const val GLOW_FORMED = 750f
    const val GLOW_BELLY = 260f

    /**
     * The shape that opens the home: its radius at the end, at least (more where a corner is farther from the belly
     * than the shape's innermost edge reaches), the rim's width as it appears and at its widest, and how far its
     * gradient reaches past it.
     */
    const val HOLE_RADIUS = 1660f
    const val RIM_START = 33f
    const val RIM_WIDEST = 65f
    const val RIM_FADE = 55f
}

/** A curve from ([x], [y]) through [segments]: quadratic (control, end) or cubic (two controls, end). */
internal class Chain(val x: Float, val y: Float, vararg val segments: FloatArray)

/** A gradient's end: on screen ([x], [y]) while the beams cross, in the fish's units ([u], [v]) once it has formed. */
internal class Anchor(val x: Float, val y: Float, val u: Float, val v: Float)
