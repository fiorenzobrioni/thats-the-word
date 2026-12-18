package com.callbackdev.thatstheword.core.designsystem.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.callbackdev.thatstheword.core.designsystem.theme.MarkStyle
import com.callbackdev.thatstheword.core.designsystem.theme.RIGHT_PLACE_CORNER_PERCENT
import com.callbackdev.thatstheword.core.designsystem.theme.RIM_WIDTH
import com.callbackdev.thatstheword.core.designsystem.theme.TILE_CORNER_PERCENT
import com.callbackdev.thatstheword.core.designsystem.theme.TILE_LIP
import com.callbackdev.thatstheword.core.designsystem.theme.ThatsTheWordMotion
import com.callbackdev.thatstheword.core.designsystem.theme.ThatsTheWordTheme
import com.callbackdev.thatstheword.core.designsystem.theme.markStyle
import com.callbackdev.thatstheword.core.designsystem.theme.reducedMotion
import com.callbackdev.thatstheword.core.model.Mark
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.hypot

/**
 * A tile of the grid (PLANNING.md §7.2 to §7.4): empty, a letter typed, or a letter with its mark,
 * by colour and shape together (square for the right place, round for elsewhere, sunk for absent).
 *
 * A tile has a thickness (PLANNING.md §7.2): a letter typed stands on an edge, a tile set down; a
 * mark keeps it, in its own colour, deeper; an absent letter loses it and sinks, and an empty tile
 * is a place still to fill, flat. The letter stands in the middle of the face, above the edge.
 *
 * The motion is the game's: a letter typed pops (1.08 and back) on the game's spring, and turns a
 * little as it does, a tile set down by a hand, never twice quite the same way; a mark is
 * revealed by its colour filling the tile from its centre while the corner moves to its shape,
 * never a flip; [celebrateDelayMillis] lifts the tile and lets it settle, for a word found. Under
 * reduced motion every one of these is a fade at the same moment. Everything happens on the tile's
 * layer: no measure, no layout, no allocation a frame.
 *
 * The tile draws only: its row says it to TalkBack, as one sentence.
 *
 * @param active the row's next empty tile, where the next letter goes: its frame is the typed
 *   tile's, so the eye finds its place without a cursor that blinks.
 * @param revealDelayMillis when set, the mark is revealed that long after the tile is first drawn
 *   with it; when null, a mark is drawn at rest (a game taken up).
 */
@Composable
fun GameTile(
    letter: Char?,
    mark: Mark?,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    revealDelayMillis: Long? = null,
    celebrateDelayMillis: Long? = null,
    active: Boolean = false,
) {
    val reduced = reducedMotion()
    val colors = MaterialTheme.colorScheme
    val style = mark?.let { markStyle(it) }
    val reveal = remember(mark) { Animatable(if (mark == null || revealDelayMillis == null) 1f else 0f) }
    if (mark != null && revealDelayMillis != null) {
        LaunchedEffect(mark, reduced) {
            delay(revealDelayMillis)
            reveal.animateTo(1f, ThatsTheWordMotion.playful(reduced))
        }
    }
    // A letter typed pops, and turns a little as it is set down; deleted, the tile is empty and
    // straight again at once.
    val pop = remember { Animatable(1f) }
    val turn = remember { Animatable(0f) }
    LaunchedEffect(letter) {
        if (letter != null && mark == null && !reduced) {
            pop.snapTo(1f)
            turn.snapTo(0f)
            // The letter decides the side, so a row is not five tiles leaning the same way.
            val side = if (letter.code % 2 == 0) SET_DOWN_TURN else -SET_DOWN_TURN
            launch {
                turn.animateTo(side, spring(dampingRatio = 1f, stiffness = 2400f))
                turn.animateTo(0f, ThatsTheWordMotion.playful())
            }
            pop.animateTo(POP_SCALE, spring(dampingRatio = 1f, stiffness = 2400f))
            pop.animateTo(1f, ThatsTheWordMotion.playful())
        } else {
            pop.snapTo(1f)
            turn.snapTo(0f)
        }
    }
    val lift = remember { Animatable(0f) }
    if (celebrateDelayMillis != null) {
        LaunchedEffect(Unit) {
            delay(celebrateDelayMillis)
            if (!reduced) {
                lift.animateTo(1f, spring(dampingRatio = 1f, stiffness = 900f))
                lift.animateTo(0f, ThatsTheWordMotion.playful())
            }
        }
    }

    // A lettered tile keeps the typed look until its mark has filled it: the row waits for its
    // reveal as it was typed, raised.
    val lettered = letter != null
    val ground = if (lettered) colors.surfaceContainerHigh else colors.surfaceContainerLow
    val outline = if (lettered || active) colors.outline else colors.outlineVariant
    val beforeInk = colors.onSurface
    val currentStyle by rememberUpdatedState(style)
    val face = remember { Path() }
    Box(
        modifier
            .size(size)
            .graphicsLayer {
                val p = reveal.value
                val s = currentStyle
                shape = RoundedCornerShape(TileCorner(cornerPercent(s, p, reduced)))
                clip = true
                val markScale = if (s == null) 1f else 1f + (s.scale - 1f) * p.coerceIn(0f, 1f)
                val scale = markScale * pop.value
                scaleX = scale
                scaleY = scale
                rotationZ = turn.value
                translationY = -lift.value * LIFT.toPx()
            }
            .drawBehind {
                val p = reveal.value
                val s = currentStyle
                val lip = this.size.height * TILE_LIP
                val outlineShape = RoundedCornerShape(TileCorner(RIGHT_PLACE_CORNER_PERCENT))
                    .createOutline(this.size, layoutDirection, this)
                if (s == null || p < 1f) {
                    if (lettered) {
                        drawRaisedTile(ground, outline, BORDER.toPx(), lip, clipped = true)
                    } else {
                        drawRect(ground)
                        drawBorder(outlineShape, outline, BORDER.toPx())
                    }
                }
                if (s != null) {
                    val shown = p.coerceIn(0f, 1f)
                    if (reduced) {
                        drawRect(s.ground, alpha = shown)
                    } else {
                        val radius = hypot(this.size.width, this.size.height) / 2f * p.coerceAtLeast(0f)
                        drawCircle(s.ground, radius, Offset(this.size.width / 2f, this.size.height / 2f))
                    }
                    // The edge under the face: what the tile's own shape, moved up by its
                    // thickness, leaves uncovered at its foot. It grows with the colour.
                    s.lip?.let { edge ->
                        val rise = if (reduced) lip else lip * shown
                        val corner = this.size.minDimension * cornerPercent(s, p, reduced) / 100f
                        face.rewind()
                        face.addRoundRect(
                            RoundRect(0f, -rise, this.size.width, this.size.height - rise, CornerRadius(corner)),
                        )
                        clipPath(face, ClipOp.Difference) { drawRect(edge, alpha = shown) }
                    }
                    // On a dark page the right place's edge arrives with its colour.
                    s.rim?.let { rim ->
                        drawBorder(outlineShape, rim.copy(alpha = shown), RIM_WIDTH.toPx())
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (letter != null) {
            // Sized by the tile, not by the text size: a tile cannot grow without breaking its row,
            // and its letter already stands larger than any body text at twice its size.
            val letterSize = with(LocalDensity.current) { (size * LETTER_TO_TILE).toSp() }
            val ink = if (style == null) beforeInk else lerp(beforeInk, style.ink, reveal.value.coerceIn(0f, 1f))
            Text(
                text = letter.toString(),
                style = ThatsTheWordTheme.type.tileLetter.copy(fontSize = letterSize, lineHeight = letterSize),
                color = ink,
                // In the middle of the face: half the edge up, and back down as an absent
                // letter's tile loses its edge.
                modifier = Modifier.graphicsLayer {
                    val s = currentStyle
                    val raised = if (s == null || s.lip != null) 1f else 1f - reveal.value.coerceIn(0f, 1f)
                    translationY = -size.toPx() * TILE_LIP / 2f * raised
                },
            )
        }
    }
}

/**
 * A tile's corner as a share of its side (PLANNING.md §7.2), which a mark's arrival moves from one
 * shape to another. A share, never a length: a tile is the same square, and the same circle, at
 * every size and on every screen. (The shapes' own percent is a whole number, and a number that is
 * not one is read as pixels: a round tile was a circle on no phone.)
 */
private data class TileCorner(private val percent: Float) : CornerSize {
    override fun toPx(shapeSize: Size, density: Density): Float = shapeSize.minDimension * percent / 100f
}

/** The tile's corner as its mark arrives: from the tile's own to the mark's. */
private fun cornerPercent(style: MarkStyle?, reveal: Float, reduced: Boolean): Float = when {
    style == null -> RIGHT_PLACE_CORNER_PERCENT
    reduced -> style.cornerPercent
    else -> RIGHT_PLACE_CORNER_PERCENT + (style.cornerPercent - RIGHT_PLACE_CORNER_PERCENT) * reveal.coerceIn(0f, 1f)
}.coerceIn(0f, 50f)

/**
 * A tile set down, not yet marked: its [ground] as a face inside a [border] of [edge], thicker by
 * [lip] at its foot. [clipped] where the layer already cuts the tile's shape.
 */
internal fun DrawScope.drawRaisedTile(ground: Color, edge: Color, border: Float, lip: Float, clipped: Boolean = false) {
    val corner = size.minDimension * TILE_CORNER_PERCENT / 100f
    if (clipped) drawRect(edge) else drawRoundRect(edge, cornerRadius = CornerRadius(corner))
    drawRoundRect(
        color = ground,
        topLeft = Offset(border, border),
        size = Size(size.width - 2f * border, size.height - 2f * border - lip),
        cornerRadius = CornerRadius((corner - border).coerceAtLeast(0f)),
    )
}

private fun DrawScope.drawBorder(outline: Outline, color: Color, width: Float) {
    // The stroke is centred on the edge and the tile clips it: twice the width, half of it seen.
    drawOutline(outline, color, style = Stroke(width * 2f))
}

/** The letter's height as a share of its tile's side. */
private const val LETTER_TO_TILE = 0.5f

/** A letter typed: the tile pops this much and comes back. */
private const val POP_SCALE = 1.08f

/** A letter typed: how far its tile turns, in degrees, before it settles straight. */
private const val SET_DOWN_TURN = 5f

/** A word found: how high each tile of its row lifts. */
private val LIFT = 10.dp

private val BORDER = 2.dp
