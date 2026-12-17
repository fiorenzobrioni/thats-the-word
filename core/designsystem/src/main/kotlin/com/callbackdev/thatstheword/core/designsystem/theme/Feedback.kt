package com.callbackdev.thatstheword.core.designsystem.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.callbackdev.thatstheword.core.model.Mark

/**
 * The feedback's colours (PLANNING.md §7.2): the game's own, chosen by the owner on the board of
 * 12 Nov 2026 (proposal B, «Ink and amber»). They follow neither the dress nor the wallpaper nor
 * the theme, so a letter in its right place looks the same on every phone. Ink against amber is
 * the pair that stays apart under all three colour blindnesses, tritanopia included; the shapes
 * say the same thing again (VISION §6).
 *
 * Each ink is pinned at 4.5:1 on its ground by `ContrastTest`.
 */
object FeedbackColors {
    /** Right place: a deep ink blue. */
    val RightPlace = Color(0xFF233A7A)
    val OnRightPlace = Color(0xFFFFFFFF)

    /**
     * The right place's rim on a dark page (PLANNING.md §7.2, §15 "Phase 8"): the ink blue is
     * nearly as dark as a dark page and as an absent letter's ground there, and both are square,
     * so on a dark page the ink blue carries a light edge of its own hue, 3:1 from every dark
     * ground (`ContrastTest`). On a light page the ink blue stands out by itself, and takes none.
     * The home-screen card's tiles, which carry no letter, take this tone as their whole fill on a
     * dark ground (PLANNING.md §7.8).
     */
    val RightPlaceRim = Color(0xFF9DB0EA)

    /** Elsewhere: the family's amber. */
    val Elsewhere = Color(0xFFFDB528)
    val OnElsewhere = Color(0xFF2B1B00)

    /**
     * The edge under a marked tile's face (PLANNING.md §7.2, «A tile has a thickness»): the mark's
     * own colour, deeper, so the tile reads as a piece set down and an absent letter's, which has
     * none, as one pressed into the page. Never under a letter: the inks stay on the faces.
     */
    val RightPlaceLip = Color(0xFF16264F)
    val ElsewhereLip = Color(0xFFC98500)
}

/**
 * A mark's drawing: its ground, its letter's ink, its corner, its size, its rim, if any, and the
 * edge under its face ([lip]) when the tile stands raised.
 */
@Immutable
data class MarkStyle(
    val ground: Color,
    val ink: Color,
    val cornerPercent: Float,
    val scale: Float,
    val rim: Color? = null,
    val lip: Color? = null,
)

/** The right place's rim where the page is dark ([FeedbackColors.RightPlaceRim]), else none. */
@Composable
@ReadOnlyComposable
fun rightPlaceRim(): Color? =
    if (MaterialTheme.colorScheme.surface.luminance() < DARK_PAGE) FeedbackColors.RightPlaceRim else null

/**
 * A mark's [ground] in [shape], and its [rim] when it has one: the right place's tile, glyph, bar
 * or badge drawn the same way wherever it stands.
 */
fun Modifier.markGround(ground: Color, shape: Shape, rim: Color? = null, rimWidth: Dp = RIM_WIDTH): Modifier =
    background(ground, shape).then(if (rim != null) Modifier.border(rimWidth, rim, shape) else Modifier)

/** A page darker than this is a dark page: the dark dresses' grounds, and the wallpaper's. */
internal const val DARK_PAGE = 0.2f

/** The rim's width on a tile, a key or a badge; a small glyph takes 1dp. */
val RIM_WIDTH: Dp = 1.5.dp

/** Square for *here*: the tile keeps its corner. */
const val RIGHT_PLACE_CORNER_PERCENT = TILE_CORNER_PERCENT.toFloat()

/** Round for *somewhere in the word*. */
const val ELSEWHERE_CORNER_PERCENT = 50f

/** An absent letter's tile sinks: a little smaller, on the quietest ground, without an outline or an edge. */
const val ABSENT_SCALE = 0.96f

/**
 * A tile's thickness, as a share of its side (PLANNING.md §7.2): the edge under the face of a tile
 * set down, a letter typed or a letter marked. About 4dp on the grid's 56dp tile, and the same
 * drawing on a smaller one.
 */
const val TILE_LIP = 0.07f

/** A key's thickness: the edge it stands on, and how far it travels under a finger. */
val KEY_LIP: Dp = 3.dp

/**
 * The edge under a raised piece on a neutral ground (a key not yet tried): the ground's own
 * colour, deeper. More so on a dark ground, where a little less light is not seen, and no further:
 * there the edge must stay apart from the page under it as well as from the face above it.
 */
fun Color.lip(): Color = lerp(this, Color.Black, if (luminance() < DARK_PAGE) DARK_LIP_SHADE else LIGHT_LIP_SHADE)

private const val LIGHT_LIP_SHADE = 0.16f
private const val DARK_LIP_SHADE = 0.3f

/**
 * How [mark] is drawn on a tile. Absent takes the dress's quietest ground and its quiet ink (the
 * only part of the feedback that follows the dress: it is the absence of a colour).
 */
@Composable
@ReadOnlyComposable
fun markStyle(mark: Mark): MarkStyle = when (mark) {
    Mark.RIGHT_PLACE -> MarkStyle(
        FeedbackColors.RightPlace,
        FeedbackColors.OnRightPlace,
        RIGHT_PLACE_CORNER_PERCENT,
        1f,
        rightPlaceRim(),
        FeedbackColors.RightPlaceLip,
    )

    Mark.ELSEWHERE -> MarkStyle(
        FeedbackColors.Elsewhere,
        FeedbackColors.OnElsewhere,
        ELSEWHERE_CORNER_PERCENT,
        1f,
        lip = FeedbackColors.ElsewhereLip,
    )

    Mark.ABSENT -> MarkStyle(
        MaterialTheme.colorScheme.surfaceContainerHighest,
        MaterialTheme.colorScheme.onSurfaceVariant,
        RIGHT_PLACE_CORNER_PERCENT,
        ABSENT_SCALE,
    )
}

/**
 * The shared picture's colours (PLANNING.md §7.6): one look on every phone and in every chat, so
 * it is drawn on the Paper dress's light ground whatever the player wears, with the feedback's own
 * colours and the app's berry, the launcher mark's ground, as its one accent. Each ink is pinned on
 * its ground by `ContrastTest`.
 */
object PictureColors {
    val Ground = PaperLightScheme.surface
    val Ink = PaperLightScheme.onSurface
    val QuietInk = PaperLightScheme.onSurfaceVariant

    /** A letter absent: the tile sunk on the quietest ground, as on a light phone. */
    val Absent = PaperLightScheme.surfaceContainerHighest

    /** A row not played: the empty tile's frame. */
    val EmptyFrame = PaperLightScheme.outlineVariant

    /** A row spent on a hint: a band on the hint's quiet ground. */
    val HintBand = PaperLightScheme.surfaceContainerHigh

    /** The app's berry (`tools/draw_launcher_icon.py`, `BERRY`'s middle tone). */
    val Berry = Color(0xFFAE3790)
}
