package com.callbackdev.thatstheword.core.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.callbackdev.thatstheword.core.designsystem.theme.ThatsTheWordMotion
import com.callbackdev.thatstheword.core.designsystem.theme.reducedMotion
import kotlin.math.roundToInt

/** A grid as its shape alone: [across] squares a row, the word's letters, and [down] rows, its attempts. */
@Immutable
data class GridShape(val across: Int, val down: Int)

/**
 * Free play's letters (PLANNING.md §4.7, §7.14): each length drawn as what it chooses, the grid the
 * word is played on, in small. The same square in every grid, so the row says what numbers would:
 * a grid is as wide as its word, and the shortest word's is a row taller. Any of them together, one
 * at least: the only one [chosen] cannot be turned off, and says so to TalkBack.
 *
 * A grid chosen has its squares full and an ink rim round it, one that is not has them hollow and
 * a pale rim: a shape, never a colour alone, and the rim a dress chosen in Settings has (the owner,
 * from a board of three, PLANNING.md §15, 18 Dec 2026). No ink ground: in free play's row the one
 * dark thing is the button that plays. Flat, and never in the marks' colours: nothing here is played
 * with, and nothing is marked (PLANNING.md §7.2). Each is a box ticked or not for TalkBack, read by
 * [label].
 */
@Composable
fun LettersChoice(
    grids: List<GridShape>,
    chosen: Set<Int>,
    label: @Composable (GridShape) -> String,
    onToggle: (Int) -> Unit,
    tag: (Int) -> String,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val density = LocalDensity.current
        val widest = grids.maxOf { it.across }
        val tallest = grids.maxOf { it.down }
        // One square for the four grids, counted from the narrowest cell's room for the widest word.
        val cell = (maxWidth - CELL_GAP * (grids.size - 1)) / grids.size
        val small = with(density) { smallGrid((cell - CELL_PADDING * 2).roundToPx(), widest) }
        Row(horizontalArrangement = Arrangement.spacedBy(CELL_GAP), verticalAlignment = Alignment.Bottom) {
            grids.forEach { grid ->
                val on = grid.across in chosen
                LettersCell(
                    grid = grid,
                    on = on,
                    // The last one on stays: a word has to have a length.
                    enabled = !on || chosen.size > 1,
                    small = small,
                    // Every number on one line: the room of the tallest grid above it.
                    room = with(density) { small.side(tallest).toDp() },
                    label = label(grid),
                    onToggle = { onToggle(grid.across) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag(tag(grid.across)),
                )
            }
        }
    }
}

@Composable
private fun LettersCell(
    grid: GridShape,
    on: Boolean,
    enabled: Boolean,
    small: SmallGrid,
    room: Dp,
    label: String,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduced = reducedMotion()
    val colors = MaterialTheme.colorScheme
    val ink by animateColorAsState(
        if (on) colors.onSurface else colors.onSurfaceVariant,
        ThatsTheWordMotion.effects(reduced),
        label = "ink",
    )
    val rim by animateColorAsState(
        if (on) colors.onSurface else colors.outlineVariant,
        ThatsTheWordMotion.effects(reduced),
        label = "rim",
    )
    val full by animateFloatAsState(if (on) 1f else 0f, ThatsTheWordMotion.effects(reduced), label = "full")
    Column(
        modifier
            .heightIn(min = 48.dp)
            .clip(CellShape)
            .border(RIM, rim, CellShape)
            .toggleable(value = on, enabled = enabled, role = Role.Checkbox, onValueChange = { onToggle() })
            .semantics { contentDescription = label }
            .padding(horizontal = CELL_PADDING, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.height(room), contentAlignment = Alignment.BottomCenter) {
            val density = LocalDensity.current
            Canvas(with(density) { Modifier.size(small.side(grid.across).toDp(), small.side(grid.down).toDp()) }) {
                drawSmallGrid(grid, small, ink, full)
            }
        }
        Spacer(Modifier.height(6.dp))
        // The number is the grid's caption: TalkBack reads the cell's own sentence instead.
        Text(
            text = grid.across.toString(),
            style = MaterialTheme.typography.titleSmall,
            color = ink,
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

/** A small grid's measures, in whole pixels so every square is the same: a square's side and the gap between two. */
@Immutable
internal data class SmallGrid(val square: Int, val gap: Int) {
    /** How long a row of [count] squares is. */
    fun side(count: Int): Int = count * square + (count - 1) * gap
}

/**
 * The square for a row of [widest] in [room] pixels: as large as the room allows, between
 * [MIN_SQUARE] and [MAX_SQUARE], the gap a third of it and a pixel at the least.
 */
internal fun Density.smallGrid(room: Int, widest: Int): SmallGrid {
    val largest = MAX_SQUARE.roundToPx()
    val smallest = MIN_SQUARE.roundToPx()
    val square = (largest downTo smallest).firstOrNull { side ->
        SmallGrid(side, gapOf(side)).side(widest) <= room
    } ?: smallest
    return SmallGrid(square, gapOf(square))
}

private fun gapOf(square: Int): Int = (square * GAP_TO_SQUARE).roundToInt().coerceAtLeast(1)

/** The squares, each an outline always and filled as far as [full] says: hollow at zero, full at one. */
private fun DrawScope.drawSmallGrid(grid: GridShape, small: SmallGrid, ink: Color, full: Float) {
    val side = small.square.toFloat()
    val line = (side * LINE_TO_SQUARE).coerceAtLeast(1f)
    val corner = CornerRadius(side * CORNER_TO_SQUARE)
    val step = (small.square + small.gap).toFloat()
    for (row in 0 until grid.down) {
        for (column in 0 until grid.across) {
            val corner0 = Offset(column * step, row * step)
            if (full > 0f) drawRoundRect(ink.copy(alpha = ink.alpha * full), corner0, Size(side, side), corner)
            drawRoundRect(
                color = ink,
                topLeft = corner0 + Offset(line / 2f, line / 2f),
                size = Size(side - line, side - line),
                cornerRadius = corner,
                style = Stroke(line),
            )
        }
    }
}

private val CellShape = RoundedCornerShape(16.dp)
private val CELL_GAP = 8.dp
private val CELL_PADDING = 6.dp
private val RIM = 2.dp
private val MAX_SQUARE = 6.dp
private val MIN_SQUARE = 3.dp
private const val GAP_TO_SQUARE = 0.34f
private const val LINE_TO_SQUARE = 0.2f
private const val CORNER_TO_SQUARE = 0.22f
