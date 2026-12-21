package com.callbackdev.thatstheword.core.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.callbackdev.thatstheword.core.designsystem.theme.ThatsTheWordMotion
import com.callbackdev.thatstheword.core.designsystem.theme.balanced
import com.callbackdev.thatstheword.core.designsystem.theme.reducedMotion

/**
 * A choice among two to four (the languages, the modes, a setting's options): a track with the
 * chosen one's ink sliding under it on the family's spring; in place under reduced motion. Each
 * option is a tab for TalkBack, at least 48dp high, its words wrapping at twice the text size.
 * Where a word would not stand whole in its share of the row, the options go one under the other:
 * a word is never broken in two.
 */
@Composable
fun <T> ChoiceSegments(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    tag: (T) -> String,
    modifier: Modifier = Modifier,
) {
    val reduced = reducedMotion()
    val colors = MaterialTheme.colorScheme
    val labels = options.map { label(it) }
    val style = MaterialTheme.typography.titleSmall.balanced()
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val widestWord = remember(labels, style, measurer, density) {
        labels.maxOfOrNull { measurer.measure(it, style).multiParagraph.intrinsics.minIntrinsicWidth } ?: 0f
    }
    val position by animateFloatAsState(
        targetValue = options.indexOf(selected).coerceAtLeast(0).toFloat(),
        animationSpec = if (reduced) snap() else ThatsTheWordMotion.spatial(),
        label = "segment",
    )
    val chosenInk = colors.inverseSurface

    BoxWithConstraints(modifier.fillMaxWidth()) {
        val room = with(density) { (maxWidth / options.size.coerceAtLeast(1) - WORDS_SIDE * 2).toPx() }
        val stacked = widestWord > room
        val track = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(if (stacked) StackedShape else CircleShape)
            .background(colors.surfaceContainerHighest)
            .drawBehind { drawChosen(position, options.size, stacked, chosenInk) }
            .selectableGroup()
        val option: @Composable (Int, Modifier) -> Unit = { index, place ->
            val value = options[index]
            Segment(
                words = labels[index],
                chosen = value == selected,
                onClick = { onSelect(value) },
                modifier = place.testTag(tag(value)),
            )
        }
        if (stacked) {
            Column(track) {
                options.indices.forEach { option(it, Modifier.weight(1f).fillMaxWidth()) }
            }
        } else {
            Row(track) {
                // As tall as the tallest: one line stays centred beside a choice of two.
                options.indices.forEach { option(it, Modifier.weight(1f).fillMaxHeight()) }
            }
        }
    }
}

@Composable
private fun Segment(words: String, chosen: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val ink by animateColorAsState(
        if (chosen) colors.inverseOnSurface else colors.onSurface,
        ThatsTheWordMotion.effects(reducedMotion()),
        label = "ink",
    )
    Box(
        modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .selectable(selected = chosen, onClick = onClick, role = Role.Tab)
            .padding(horizontal = WORDS_SIDE, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = words,
            style = MaterialTheme.typography.titleSmall.balanced(),
            color = ink,
            textAlign = TextAlign.Center,
        )
    }
}

/** The chosen one's ink, at [position] among [count] equal parts of the track, along the way they are laid. */
private fun DrawScope.drawChosen(position: Float, count: Int, stacked: Boolean, ink: Color) {
    val part = if (stacked) Size(size.width, size.height / count) else Size(size.width / count, size.height)
    val corner = when {
        stacked -> Offset(0f, part.height * position)
        layoutDirection == LayoutDirection.Rtl -> Offset(size.width - part.width * (position + 1f), 0f)
        else -> Offset(part.width * position, 0f)
    }
    val inset = INK_INSET.toPx()
    val pill = Size(part.width - inset * 2, part.height - inset * 2)
    drawRoundRect(
        color = ink,
        topLeft = corner + Offset(inset, inset),
        size = pill,
        cornerRadius = CornerRadius(pill.minDimension / 2f),
    )
}

/** The air at each side of an option's words. */
private val WORDS_SIDE = 12.dp

/** The track's own ground round the chosen one's ink. */
private val INK_INSET = 4.dp

/** One option's height at the least, rounded whole: a taller track is not a circle's any more. */
private val StackedShape = RoundedCornerShape(24.dp)
