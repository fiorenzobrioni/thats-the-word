package com.callbackdev.thatstheword.core.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.callbackdev.thatstheword.core.designsystem.theme.FeedbackColors
import com.callbackdev.thatstheword.core.designsystem.theme.KEY_LIP
import com.callbackdev.thatstheword.core.designsystem.theme.RIM_WIDTH
import com.callbackdev.thatstheword.core.designsystem.theme.ThatsTheWordMotion
import com.callbackdev.thatstheword.core.designsystem.theme.ThatsTheWordTheme
import com.callbackdev.thatstheword.core.designsystem.theme.lip
import com.callbackdev.thatstheword.core.designsystem.theme.markGround
import com.callbackdev.thatstheword.core.designsystem.theme.reducedMotion
import com.callbackdev.thatstheword.core.designsystem.theme.rightPlaceRim
import com.callbackdev.thatstheword.core.model.Mark

/**
 * A key of the game's keyboard (PLANNING.md §7.3), in its letter's best mark so far: the mark's
 * colour, and a small drawing of its shape in the key's corner (a square for the right place, a
 * dot for elsewhere), so the keys too say it by shape as well as colour. An absent letter's key
 * sinks into the page, flat; every other key stands on its edge, as a tile does, and goes down
 * under the finger (PLANNING.md §7.2, §7.3).
 *
 * At least [KeyHeight] tall and a row's share wide: narrower than a finger's 48dp on a phone, as
 * every phone keyboard's keys are, so the keyboard is marked [DENSE_TARGETS_TAG].
 *
 * @param label what TalkBack reads: the letter and its mark ("C, elsewhere").
 */
@Composable
fun GameKey(letter: Char, mark: Mark?, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val reduced = reducedMotion()
    val colors = MaterialTheme.colorScheme
    val (ground, ink) = when (mark) {
        null -> colors.surfaceContainerHighest to colors.onSurface
        Mark.RIGHT_PLACE -> FeedbackColors.RightPlace to FeedbackColors.OnRightPlace
        Mark.ELSEWHERE -> FeedbackColors.Elsewhere to FeedbackColors.OnElsewhere
        Mark.ABSENT -> colors.surfaceContainerLow to colors.onSurfaceVariant
    }
    val animatedGround by animateColorAsState(ground, ThatsTheWordMotion.effects(reduced), label = "key")
    val animatedInk by animateColorAsState(ink, ThatsTheWordMotion.effects(reduced), label = "keyInk")
    // On a dark page, the right place's key carries the tile's rim (PLANNING.md §7.2).
    val rim = if (mark == Mark.RIGHT_PLACE) rightPlaceRim() else null
    val lip = when (mark) {
        null -> colors.surfaceContainerHighest.lip()
        Mark.RIGHT_PLACE -> FeedbackColors.RightPlaceLip
        Mark.ELSEWHERE -> FeedbackColors.ElsewhereLip
        Mark.ABSENT -> null
    }
    KeySurface(label = label, onClick = onClick, ground = animatedGround, rim = rim, lip = lip, modifier = modifier) {
        val textSize = with(LocalDensity.current) { KEY_LETTER.toSp() }
        Text(
            text = letter.toString(),
            style = ThatsTheWordTheme.type.tileLetter.copy(
                fontSize = textSize,
                lineHeight = textSize,
                fontWeight = FontWeight.SemiBold,
            ),
            color = animatedInk,
        )
        val markShape = when (mark) {
            Mark.RIGHT_PLACE -> RectangleShape
            Mark.ELSEWHERE -> CircleShape
            else -> null
        }
        if (markShape != null) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 6.dp, end = 5.dp)
                    .size(MARK_SIZE)
                    .background(animatedInk, markShape),
            )
        }
    }
}

/**
 * A key of Several grids' keyboard (PLANNING.md §4.14): its letter's mark in each grid still open,
 * each in the grid's own corner ([marks] in the grids' order: the first top left, the second top
 * right, the third bottom left, the fourth bottom right), the right place a small square in its ink,
 * elsewhere a small disc in amber with a dark ring, so each reads by shape on the key's ground. A
 * corner says nothing where the letter is absent, or not yet tried, or the grid is found. The key
 * sinks, as an absent letter's, only when [sunk]: its letter is in no grid still open.
 *
 * @param label what TalkBack reads: the letter and its mark in each grid.
 */
@Composable
fun GridsKey(
    letter: Char,
    marks: List<Mark?>,
    sunk: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduced = reducedMotion()
    val colors = MaterialTheme.colorScheme
    val ground = if (sunk) colors.surfaceContainerLow else colors.surfaceContainerHighest
    val ink = if (sunk) colors.onSurfaceVariant else colors.onSurface
    val animatedGround by animateColorAsState(ground, ThatsTheWordMotion.effects(reduced), label = "key")
    val animatedInk by animateColorAsState(ink, ThatsTheWordMotion.effects(reduced), label = "keyInk")
    val rim = rightPlaceRim()
    val lip = if (sunk) null else colors.surfaceContainerHighest.lip()
    KeySurface(label = label, onClick = onClick, ground = animatedGround, lip = lip, modifier = modifier) {
        val textSize = with(LocalDensity.current) { KEY_LETTER.toSp() }
        Text(
            text = letter.toString(),
            style = ThatsTheWordTheme.type.tileLetter.copy(
                fontSize = textSize,
                lineHeight = textSize,
                fontWeight = FontWeight.SemiBold,
            ),
            color = animatedInk,
        )
        marks.forEachIndexed { grid, mark ->
            val corner = CORNERS.getOrNull(grid) ?: return@forEachIndexed
            when (mark) {
                Mark.RIGHT_PLACE -> Box(
                    Modifier
                        .align(corner)
                        .padding(CORNER_INSET)
                        .size(CORNER_MARK)
                        .markGround(FeedbackColors.RightPlace, RectangleShape, rim, 1.dp),
                )

                Mark.ELSEWHERE -> Box(
                    Modifier
                        .align(corner)
                        .padding(CORNER_INSET)
                        .size(CORNER_MARK)
                        .markGround(FeedbackColors.Elsewhere, CircleShape, FeedbackColors.OnElsewhere, 1.dp),
                )

                else -> Unit
            }
        }
    }
}

/** Enter or Delete: an icon, read by its [label]. */
@Composable
fun GameActionKey(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    // On the letters' untried ground, never the dress's primary: the Vivid dress's blue would sit
    // beside the right place's ink and read as a mark.
    val colors = MaterialTheme.colorScheme
    KeySurface(
        label = label,
        onClick = onClick,
        ground = colors.surfaceContainerHighest,
        lip = colors.surfaceContainerHighest.lip(),
        modifier = modifier,
    ) {
        Icon(icon, contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(24.dp))
    }
}

/**
 * A key's ground and its touch. With a [lip] the key stands on an edge of that colour, its face
 * and what is on it going down by the edge's height while it is pressed: the key is felt before
 * the letter lands. Without one it lies flat in the page, an absent letter's. Under reduced motion
 * the face stays where it is, and the ripple alone answers.
 */
@Composable
private fun KeySurface(
    label: String,
    onClick: () -> Unit,
    ground: Color,
    modifier: Modifier,
    rim: Color? = null,
    lip: Color? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val reduced = reducedMotion()
    val shape = RoundedCornerShape(KEY_CORNER)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    // The edge's height as a share of its own: gone when the key sinks for good, as its colour goes.
    val raised by animateFloatAsState(
        if (lip !=
            null
        ) {
            1f
        } else {
            0f
        },
        ThatsTheWordMotion.effects(reduced),
        label = "keyEdge",
    )
    val down by animateFloatAsState(
        if (pressed && !reduced) 1f else 0f,
        ThatsTheWordMotion.spatialFast(reduced),
        label = "keyDown",
    )
    val edge by animateColorAsState(lip ?: ground, ThatsTheWordMotion.effects(reduced), label = "keyLip")
    Box(
        modifier
            .height(KeyHeight)
            .clip(shape)
            .drawBehind {
                val height = KEY_LIP.toPx() * raised
                drawRect(edge)
                drawRoundRect(
                    color = ground,
                    topLeft = Offset(0f, height * down),
                    size = Size(size.width, size.height - height),
                    cornerRadius = CornerRadius(KEY_CORNER.toPx()),
                )
            }
            .then(if (rim != null) Modifier.border(RIM_WIDTH, rim, shape) else Modifier)
            .clickable(interactionSource = interaction, indication = ripple(), onClick = onClick)
            .clearAndSetSemantics {
                contentDescription = label
                role = Role.Button
                onClick {
                    onClick()
                    true
                }
            },
        // The key's own size is its face's, whether a row's share or its letter's width.
        propagateMinConstraints = true,
    ) {
        // What the key carries stands on its face: half the edge up at rest, down with it when pressed.
        Box(
            Modifier.graphicsLayer { translationY = KEY_LIP.toPx() * raised * (down - 0.5f) },
            contentAlignment = Alignment.Center,
            content = content,
        )
    }
}

/** A key's height: more than a finger's 48dp, so a row is easy to hit even where its keys are narrow. */
val KeyHeight: Dp = 54.dp

/** The gap between two keys, across and down. */
val KeyGap: Dp = 6.dp

private val KEY_CORNER = 8.dp
private val KEY_LETTER = 20.dp
private val MARK_SIZE = 6.dp
private val CORNER_MARK = 7.dp
private val CORNER_INSET = 4.dp

/** Each grid's corner of a key, in the grids' order: left to right, then the second pair. */
private val CORNERS = listOf(Alignment.TopStart, Alignment.TopEnd, Alignment.BottomStart, Alignment.BottomEnd)
