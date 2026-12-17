package com.callbackdev.thatstheword.core.designsystem.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.callbackdev.thatstheword.core.designsystem.theme.TILE_LIP
import com.callbackdev.thatstheword.core.designsystem.theme.ThatsTheWordMotion
import com.callbackdev.thatstheword.core.designsystem.theme.ThatsTheWordTheme
import com.callbackdev.thatstheword.core.designsystem.theme.reducedMotion
import kotlinx.coroutines.delay

/**
 * One letter on its tile, arriving: the start page's sample word. The grid's tiles, typed and
 * marked, are [GameTile].
 *
 * @param appearDelayMillis when set, the tile arrives that long after it is first drawn, rising
 *   and settling with the game's spring; under reduced motion it fades in, at the same moment.
 */
@Composable
fun LetterTile(letter: Char, modifier: Modifier = Modifier, size: Dp = 56.dp, appearDelayMillis: Long? = null) {
    val reduced = reducedMotion()
    val ground = MaterialTheme.colorScheme.surfaceContainerHigh
    val edge = MaterialTheme.colorScheme.outlineVariant
    val progress = remember { Animatable(if (appearDelayMillis == null) 1f else 0f) }
    if (appearDelayMillis != null) {
        LaunchedEffect(reduced) {
            delay(appearDelayMillis)
            progress.animateTo(1f, ThatsTheWordMotion.playful(reduced))
        }
    }
    Box(
        modifier
            .size(size)
            .graphicsLayer {
                val p = progress.value
                alpha = p.coerceIn(0f, 1f)
                if (!reduced) {
                    val scale = 0.6f + 0.4f * p
                    scaleX = scale
                    scaleY = scale
                    translationY = (1f - p) * size.toPx() * 0.35f
                }
            }
            // A tile set down, as a letter typed in the grid: on its edge (PLANNING.md §7.2).
            .drawBehind { drawRaisedTile(ground, edge, 2.dp.toPx(), this.size.height * TILE_LIP) },
        contentAlignment = Alignment.Center,
    ) {
        // Sized by the tile, not by the text size: the letter already stands larger than any
        // body text at twice its size, and a tile cannot grow without breaking its row.
        val letterSize = with(LocalDensity.current) { (size * LETTER_TO_TILE).toSp() }
        Text(
            text = letter.toString(),
            style = ThatsTheWordTheme.type.tileLetter.copy(fontSize = letterSize, lineHeight = letterSize),
            color = MaterialTheme.colorScheme.onSurface,
            // In the middle of the face, above the edge.
            modifier = Modifier.graphicsLayer { translationY = -size.toPx() * TILE_LIP / 2f },
        )
    }
}

/** The letter's height as a share of its tile's side. */
private const val LETTER_TO_TILE = 0.5f
