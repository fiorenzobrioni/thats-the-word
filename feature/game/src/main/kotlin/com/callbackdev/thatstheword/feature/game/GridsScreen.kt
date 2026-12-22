package com.callbackdev.thatstheword.feature.game

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.callbackdev.thatstheword.core.designsystem.components.Announcer
import com.callbackdev.thatstheword.core.designsystem.components.DENSE_TARGETS_TAG
import com.callbackdev.thatstheword.core.designsystem.components.GameActionKey
import com.callbackdev.thatstheword.core.designsystem.components.GameTile
import com.callbackdev.thatstheword.core.designsystem.components.GridsKey
import com.callbackdev.thatstheword.core.designsystem.components.KeyGap
import com.callbackdev.thatstheword.core.designsystem.components.rememberVoice
import com.callbackdev.thatstheword.core.designsystem.icons.GameIcons
import com.callbackdev.thatstheword.core.designsystem.sound.GameSound
import com.callbackdev.thatstheword.core.designsystem.theme.GroupShape
import com.callbackdev.thatstheword.core.designsystem.theme.ScreenMargin
import com.callbackdev.thatstheword.core.designsystem.theme.ThatsTheWordMotion
import com.callbackdev.thatstheword.core.designsystem.theme.ThatsTheWordTheme
import com.callbackdev.thatstheword.core.designsystem.theme.balanced
import com.callbackdev.thatstheword.core.designsystem.theme.padding
import com.callbackdev.thatstheword.core.designsystem.theme.pageGutter
import com.callbackdev.thatstheword.core.designsystem.theme.reducedMotion
import com.callbackdev.thatstheword.core.model.GameMode
import com.callbackdev.thatstheword.core.model.GameState
import com.callbackdev.thatstheword.core.model.Letter
import com.callbackdev.thatstheword.core.model.Mark
import kotlinx.coroutines.delay

/**
 * A set of Several grids (PLANNING.md §4.14), drawn from its state alone: the attempts left, the
 * grids, two side by side or four in two pairs, the row being typed the same in every grid still
 * open; the line that says why a word was refused; the keyboard, each key marking each grid in its
 * own corner. Once the set is over, the line the name stands for and the end card with every word.
 *
 * A word accepted is revealed in each open grid one after the other, its tiles staggered as in a
 * single grid; a grid found does its wave, then settles a shade quieter and takes no more rows. A
 * set taken up is drawn at rest. No animation gates information: each grid's row is in its sentence
 * for TalkBack the moment it is accepted.
 */
@Composable
fun GridsScreen(
    state: GridsUiState,
    onBack: () -> Unit,
    onLetter: (Letter) -> Unit,
    onDelete: () -> Unit,
    onEnter: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
    onNext: () -> Unit = {},
    haptics: Boolean = true,
    onHardwareChar: (Char) -> Boolean = { false },
    onSound: (GameSound) -> Unit = {},
    askToLeave: Boolean = false,
    onLeave: () -> Unit = {},
    onKeep: () -> Unit = {},
) {
    val reduced = reducedMotion()
    val view = LocalView.current
    val haptic: (Int) -> Unit = { if (haptics) view.performHapticFeedback(it) }
    val tap: () -> Unit = {
        haptic(HapticFeedbackConstants.KEYBOARD_TAP)
        onSound(GameSound.KEY)
    }

    // What the page saw when it opened: the words typed after this were played here, and are revealed.
    val wordsAtStart = remember { state.attemptsUsed }
    val endedHere = remember { !state.over }.let { it && state.over }
    val revealMillis = revealMillis(state.length, state.count)
    val endMillis = if (endedHere) revealMillis + if (state.won) WAVE_MILLIS else 0L else 0L

    // The keyboard leaves when the end card arrives, not before: the last rows are revealed above it.
    var ending by remember { mutableStateOf(state.over) }
    LaunchedEffect(state.over) {
        if (state.over && !ending) {
            delay(endMillis)
            ending = true
        }
    }

    // TalkBack is told, by the page's voice (PLANNING.md §7.7): each grid's new row, once revealed,
    // in one sentence; every refusal, the same one twice too; the end.
    val voice = rememberVoice()
    val resources = LocalResources.current
    val played = state.grids.withIndex().filter { (_, grid) ->
        grid.rows.size == state.attemptsUsed && grid.rows.isNotEmpty()
    }
    val lastRowsSentence = played.joinToString(". ") { (i, grid) ->
        resources.getString(R.string.grid_row_revealed, i + 1, grid.rows.size, marksText(resources, grid.rows.last()))
    }
    LaunchedEffect(state.attemptsUsed) {
        if (state.attemptsUsed > wordsAtStart && played.isNotEmpty()) {
            // The first grid's notes as its colours arrive: one phrase, not four at once.
            val marks = played.first().value.rows.last().marks
            repeat(state.length) { i ->
                delay(ThatsTheWordMotion.TILE_STAGGER_MILLIS)
                haptic(HapticFeedbackConstants.SEGMENT_TICK)
                onSound(GameSound.of(marks[i]))
            }
            delay(revealMillis - state.length * ThatsTheWordMotion.TILE_STAGGER_MILLIS)
            voice.tell(lastRowsSentence)
            if (played.any { it.value.found }) {
                haptic(HapticFeedbackConstants.CONFIRM)
                onSound(GameSound.WIN)
            }
        }
    }
    val refused = state.refusal?.let { refusalText(it) }
    LaunchedEffect(state.refusal?.id) {
        if (state.refusal != null) {
            voice.tell(refused)
            haptic(HapticFeedbackConstants.REJECT)
            onSound(GameSound.REFUSAL)
        }
    }
    TellEnd(
        voice = voice,
        told = endedHere && ending,
        lines = buildList {
            add(stringResource(if (state.won) R.string.game_found else R.string.game_not_found))
            if (!state.won) add(pluralStringResource(R.plurals.end_grids_found, state.found, state.found, state.count))
        },
        milestones = state.milestones,
    )

    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    val currentState by rememberUpdatedState(state)

    Surface(modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .focusRequester(focus)
                .focusable()
                .onKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown || currentState.over) return@onKeyEvent false
                    when (event.key) {
                        Key.Enter, Key.NumPadEnter -> onEnter().let { true }
                        Key.Backspace, Key.Delete -> onDelete().let { true }
                        else -> event.utf16CodePoint.takeIf { it > 0 }?.let { onHardwareChar(it.toChar()) } ?: false
                    }
                },
        ) {
            GridsTopBar(state, onBack)
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                // The keyboard's height is counted whether it is there or not, so the grids keep
                // their size when it leaves.
                val keyboard = if (ending) KEYBOARD_HEIGHT else 0.dp
                val under = if (state.tip) GRIDS_TIP else MARKS_KEY
                val gutter = pageGutterWidth()
                val tile = with(LocalDensity.current) {
                    // What the page keeps around the grids, each part rounded as it is laid out.
                    val around = listOf(keyboard, REFUSAL_LINE, under, ATTEMPTS_LINE).sumOf { it.roundToPx() }
                    gridsTile(
                        constraints.maxWidth - gutter.roundToPx(),
                        constraints.maxHeight - around - pageOwnPx(),
                        state.length,
                        state.attempts,
                        state.pairs.size,
                    )
                }
                val viewport = maxHeight
                Column(
                    Modifier
                        .fillMaxSize()
                        .testTag(GridsTags.PAGE)
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = if (ending) 0.dp else viewport)
                        .padding(pageGutter(sideInsets = false))
                        .padding(horizontal = ScreenMargin, vertical = PAGE_PADDING),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = if (ending) Arrangement.Top else Arrangement.Center,
                ) {
                    // Once over, the end card says the attempts: no count of none left above the grids.
                    if (!ending) AttemptsLine(state, reduced)
                    Column(verticalArrangement = Arrangement.spacedBy(PAIR_GAP)) {
                        state.pairs.forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(PAIR_GAP)) {
                                pair.forEach { i ->
                                    GridOfSet(state, i, tile, wordsAtStart, revealMillis, reduced)
                                }
                            }
                        }
                    }
                    if (state.tip) GridsTip(visible = !ending) else MarksKey(visible = !ending)
                    GridsRefusalLine(state)
                    AnimatedVisibility(
                        visible = ending,
                        enter = if (reduced) {
                            fadeIn(ThatsTheWordMotion.fade())
                        } else {
                            fadeIn(ThatsTheWordMotion.spatial()) +
                                slideInVertically(ThatsTheWordMotion.playful()) { it / 3 }
                        },
                    ) {
                        GridsEndCard(
                            state = state,
                            onShare = onShare,
                            onNext = onNext,
                            onSound = onSound,
                            modifier = Modifier.padding(top = 8.dp, bottom = 24.dp),
                        )
                    }
                }
                // Over the page, not in it: scrolled away, the phone would not hear it.
                Announcer(voice)
            }
            AnimatedVisibility(
                visible = !ending,
                enter = fadeIn(ThatsTheWordMotion.effects(reduced)),
                exit = if (reduced) {
                    fadeOut(ThatsTheWordMotion.fade())
                } else {
                    fadeOut(ThatsTheWordMotion.spatial()) + slideOutVertically(ThatsTheWordMotion.spatial()) { it }
                },
            ) {
                GridsKeyboard(
                    state = state,
                    onLetter = {
                        tap()
                        onLetter(it)
                    },
                    onDelete = {
                        tap()
                        onDelete()
                    },
                    onEnter = {
                        tap()
                        onEnter()
                    },
                    modifier = Modifier
                        .padding(pageGutter(sideInsets = false))
                        .padding(horizontal = KEYBOARD_MARGIN)
                        .padding(top = 4.dp, bottom = 12.dp),
                )
            }
        }
    }
    // Only a set under way is left: one that ended meanwhile has nothing to ask.
    if (askToLeave && !state.over) {
        LeaveWordDialog(onLeave = onLeave, onKeep = onKeep, grids = true)
    }
}

/** The page's top: back, and what this set is (its language, its kind). */
@Composable
private fun GridsTopBar(state: GridsUiState, onBack: () -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val eyebrow = stringResource(languageName(state.language))
    Row(
        Modifier
            .fillMaxWidth()
            .padding(pageGutter(sideInsets = false))
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(GameIcons.Back, contentDescription = stringResource(R.string.game_back))
        }
        Column(
            Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) { heading() },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = eyebrow.uppercase(locale),
                style = ThatsTheWordTheme.type.eyebrow,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.clearAndSetSemantics { contentDescription = eyebrow },
            )
            Text(
                text = stringResource(modeName(state.mode)),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
        }
        // The back button's width again, so the title stands in the middle of the page.
        Spacer(Modifier.width(48.dp))
    }
}

/** The attempts the set still has, above its grids, the count turning as it goes down. */
@Composable
private fun AttemptsLine(state: GridsUiState, reduced: Boolean) {
    Box(
        Modifier
            .fillMaxWidth()
            .heightIn(min = ATTEMPTS_LINE)
            .testTag(GridsTags.ATTEMPTS),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(
            targetState = state.attemptsLeft,
            transitionSpec = {
                if (reduced) {
                    fadeIn(ThatsTheWordMotion.fade()) togetherWith fadeOut(ThatsTheWordMotion.fade())
                } else {
                    (
                        fadeIn(ThatsTheWordMotion.effects()) + slideInVertically(ThatsTheWordMotion.playful()) {
                            it / 2
                        }
                        ) togetherWith
                        (
                            fadeOut(ThatsTheWordMotion.effects()) +
                                slideOutVertically(ThatsTheWordMotion.spatial()) { -it / 2 }
                            )
                }
            },
            label = "attempts",
        ) { left ->
            Text(
                text = pluralStringResource(R.plurals.grids_attempts_left, left, left),
                style = MaterialTheme.typography.bodyMedium.balanced(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * One grid of the set: its rows revealed, the row being typed while it is open, its empty rows; a
 * grid found ends at its row found, the rest of its room left bare, and settles a shade quieter
 * once its wave is played.
 */
@Composable
private fun GridOfSet(
    state: GridsUiState,
    index: Int,
    tile: Dp,
    wordsAtStart: Int,
    revealMillis: Long,
    reduced: Boolean,
) {
    val grid = state.grids[index]
    val stagger = ThatsTheWordMotion.TILE_STAGGER_MILLIS
    // Grid after grid: each starts two tiles after the one before, among those the word was played in.
    val order = state.grids.take(index).count { it.rows.size == grid.rows.size }
    val offset = order * stagger * GRID_STAGGER_TILES
    val foundHere = grid.found && (grid.foundOn ?: 0) > wordsAtStart
    // Quieter only while the others are played: once the set ends, every grid is read again.
    val target = if (grid.found && !state.over) QUIET_ALPHA else 1f
    val quiet = remember { Animatable(if (foundHere) 1f else target) }
    LaunchedEffect(target) {
        if (target == QUIET_ALPHA && !reduced) delay(offset + revealMillis + WAVE_MILLIS)
        quiet.animateTo(target, ThatsTheWordMotion.effects(reduced))
    }
    // The first grid still open speaks for the row being typed; the others would only repeat it.
    val speaks = index == state.grids.indexOfFirst { it.state == GameState.PLAYING }
    Column(
        verticalArrangement = Arrangement.spacedBy(TILE_GAP),
        modifier = Modifier
            .padding(vertical = SET_GRID_PADDING)
            .graphicsLayer { alpha = quiet.value }
            .testTag(GridsTags.grid(index)),
    ) {
        // A set over keeps only the rows it played: the end card follows the last word typed.
        for (row in 0 until if (state.over) state.attemptsUsed else state.attempts) {
            val revealed = grid.rows.getOrNull(row)
            when {
                revealed != null -> {
                    val sentence = stringResource(
                        R.string.grid_row_revealed,
                        index + 1,
                        row + 1,
                        marksSentence(revealed),
                    )
                    val animate = row >= wordsAtStart
                    val winning = foundHere && row == grid.rows.lastIndex
                    key(row, "revealed") {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(TILE_GAP),
                            modifier = Modifier.clearAndSetSemantics { contentDescription = sentence },
                        ) {
                            revealed.letters.forEachIndexed { i, letter ->
                                GameTile(
                                    letter = letter,
                                    mark = revealed.marks[i],
                                    size = tile,
                                    revealDelayMillis = if (animate) offset + i * stagger else null,
                                    celebrateDelayMillis = if (winning) offset + revealMillis + i * stagger else null,
                                )
                            }
                        }
                    }
                }

                row == grid.rows.size && grid.state == GameState.PLAYING -> GridsTypingRow(
                    state,
                    row,
                    tile,
                    speaks,
                    reduced,
                )

                // A grid found takes no more rows: its room is kept, so the pairs stay in line.
                grid.found -> {
                    val description = if (row ==
                        grid.rows.size
                    ) {
                        stringResource(R.string.grid_found_rest, index + 1)
                    } else {
                        ""
                    }
                    Box(
                        Modifier
                            .size(width = tile * state.length + TILE_GAP * (state.length - 1), height = tile)
                            .clearAndSetSemantics { if (description.isNotEmpty()) contentDescription = description },
                    )
                }

                else -> Row(
                    horizontalArrangement = Arrangement.spacedBy(TILE_GAP),
                    modifier = Modifier.clearAndSetSemantics {},
                ) {
                    repeat(state.length) { GameTile(letter = null, mark = null, size = tile) }
                }
            }
        }
    }
}

/** The row being typed, the same in every grid still open: it shakes sideways when its word is refused. */
@Composable
private fun GridsTypingRow(state: GridsUiState, row: Int, tile: Dp, speaks: Boolean, reduced: Boolean) {
    val shake = remember { Animatable(0f) }
    val velocity = with(LocalDensity.current) { SHAKE_VELOCITY.toPx() }
    LaunchedEffect(state.refusal?.id) {
        if (state.refusal != null && !reduced) {
            shake.snapTo(0f)
            shake.animateTo(0f, spring(dampingRatio = 0.22f, stiffness = 1400f), initialVelocity = velocity)
        }
    }
    val sentence = if (state.typed.isEmpty()) {
        stringResource(R.string.row_waiting, row + 1, state.attempts)
    } else {
        stringResource(R.string.row_typing, row + 1, state.attempts, state.typed.joinToString(" "))
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(TILE_GAP),
        modifier = Modifier
            .graphicsLayer { translationX = shake.value }
            .clearAndSetSemantics {
                if (speaks) {
                    contentDescription = sentence
                    liveRegion = LiveRegionMode.Polite
                }
            },
    ) {
        repeat(state.length) { i ->
            GameTile(letter = state.typed.getOrNull(i), mark = null, size = tile, active = i == state.typed.size)
        }
    }
}

/** The line under a first set: how it is played, said once (the owner, PLANNING §15, Open 32). */
@Composable
private fun GridsTip(visible: Boolean) {
    val reduced = reducedMotion()
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(ThatsTheWordMotion.effects(reduced)),
        exit = fadeOut(ThatsTheWordMotion.effects(reduced)),
    ) {
        Text(
            text = stringResource(R.string.grids_tip),
            style = MaterialTheme.typography.bodyMedium.balanced(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = GRIDS_TIP)
                .padding(top = 4.dp)
                .testTag(GridsTags.TIP),
        )
    }
}

/** Why the last word was refused, in one line above the keyboard: said once for every grid. */
@Composable
private fun GridsRefusalLine(state: GridsUiState) {
    val text = state.refusal?.let { refusalText(it) } ?: ""
    Box(Modifier.fillMaxWidth().heightIn(min = REFUSAL_LINE), contentAlignment = Alignment.Center) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall.balanced(),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag(GridsTags.REFUSAL),
        )
    }
}

/**
 * The set's keyboard (PLANNING.md §4.14): the game's keyboard, each key marking each open grid in
 * its own corner, sunk only when its letter is in no grid still open.
 */
@Composable
private fun GridsKeyboard(
    state: GridsUiState,
    onLetter: (Letter) -> Unit,
    onDelete: () -> Unit,
    onEnter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val widest = state.keyboard.maxOf { it.size }
    Column(
        modifier
            .fillMaxWidth()
            .height(KEYBOARD_KEYS_HEIGHT)
            .testTag(DENSE_TARGETS_TAG),
        verticalArrangement = Arrangement.spacedBy(KeyGap),
    ) {
        state.keyboard.forEachIndexed { index, row ->
            val last = index == state.keyboard.lastIndex
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(KeyGap)) {
                val keysAndActions = row.size + if (last) 3 else 0
                val spare = (widest - keysAndActions).coerceAtLeast(0) / 2f
                if (spare > 0f) Spacer(Modifier.weight(spare))
                if (last) {
                    GameActionKey(GameIcons.Enter, stringResource(R.string.key_enter), onEnter, Modifier.weight(1.5f))
                }
                row.forEach { key ->
                    val marks = state.keyMarks[key.char] ?: emptyList()
                    val sunk = key.char in state.sunk
                    GridsKey(
                        letter = key.char,
                        marks = marks,
                        sunk = sunk,
                        label = keyLabel(key.char, marks, sunk),
                        onClick = { onLetter(key.letter) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag(GridsTags.key(key.char)),
                    )
                }
                if (last) {
                    GameActionKey(
                        GameIcons.Delete,
                        stringResource(R.string.key_delete),
                        onDelete,
                        Modifier.weight(1.5f),
                    )
                }
                if (spare > 0f) Spacer(Modifier.weight(spare))
            }
        }
    }
}

/** A key as TalkBack reads it: "E: right place in grid 1, elsewhere in grid 3"; "L, absent" once sunk. */
@Composable
private fun keyLabel(char: Char, marks: List<Mark?>, sunk: Boolean): String {
    val resources = LocalResources.current
    if (sunk) return stringResource(R.string.letter_mark, char.toString(), stringResource(R.string.mark_absent))
    val parts = marks.mapIndexedNotNull { grid, mark ->
        mark?.takeIf { it != Mark.ABSENT }?.let {
            resources.getString(
                R.string.mark_in_grid,
                resources.getString(markName(it)),
                grid + 1,
            )
        }
    }
    return if (parts.isEmpty()) {
        char.toString()
    } else {
        stringResource(
            R.string.key_in_grids,
            char.toString(),
            parts.joinToString(", "),
        )
    }
}

/**
 * The end of a set (PLANNING.md §4.14): the line the name stands for, or the line for words not
 * all found; then the card: how the set went, every grid's word as it is written, found on which
 * word or not, explained in the interface's language; the milestones it reached; what comes next,
 * as many grids again; the result to share.
 */
@Composable
private fun GridsEndCard(
    state: GridsUiState,
    onShare: () -> Unit,
    onNext: () -> Unit,
    onSound: (GameSound) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Headline(stringResource(if (state.won) R.string.game_found else R.string.game_not_found), found = state.won)
        Spacer(Modifier.height(20.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .testTag(GridsTags.END_CARD)
                .background(MaterialTheme.colorScheme.surfaceContainer, GroupShape)
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = if (state.won) {
                    pluralStringResource(
                        R.plurals.end_grids_won,
                        state.attemptsUsed,
                        state.attemptsUsed,
                        state.attempts,
                    )
                } else {
                    pluralStringResource(R.plurals.end_grids_found, state.found, state.found, state.count)
                },
                style = MaterialTheme.typography.titleMedium.balanced(),
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            if (!state.won) {
                Text(
                    text = if (state.conceded) {
                        pluralStringResource(R.plurals.end_left, state.attemptsUsed, state.attemptsUsed, state.attempts)
                    } else {
                        pluralStringResource(R.plurals.end_not_found, state.attempts, state.attempts)
                    },
                    style = MaterialTheme.typography.bodyLarge.balanced(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            state.milestones.forEach { MilestoneNote(it, onSound) }
            HorizontalDivider(Modifier.padding(vertical = 14.dp), color = MaterialTheme.colorScheme.outlineVariant)
            val words = stringResource(R.string.end_the_words)
            Text(
                text = words.uppercase(locale),
                style = ThatsTheWordTheme.type.eyebrow,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clearAndSetSemantics { contentDescription = words },
            )
            state.grids.forEachIndexed { i, grid -> GridWord(grid, first = i == 0) }
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = onNext,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                ),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag(GridsTags.NEXT),
            ) {
                Text(
                    text = stringResource(
                        if (state.count ==
                            GameMode.Grids.TWO
                        ) {
                            R.string.end_two_more_grids
                        } else {
                            R.string.end_four_more_grids
                        },
                    ),
                    textAlign = TextAlign.Center,
                )
            }
            OutlinedButton(onClick = onShare) {
                Icon(GameIcons.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text(stringResource(R.string.end_share))
            }
        }
    }
}

/** A grid's word on the end card: as it is written, found on which word or not, and what it means. */
@Composable
private fun GridWord(grid: GridUi, first: Boolean) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = if (first) 6.dp else 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = grid.solutionWritten,
                style = ThatsTheWordTheme.type.entryTitle,
                textAlign = TextAlign.Center,
            )
            Text(
                text = grid.foundOn?.let { stringResource(R.string.grid_word_found, it) }
                    ?: stringResource(R.string.grid_word_missed),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        grid.meaning?.let { SolutionMeaning(it) }
    }
}

/** From the first tile of a word's first grid to the last tile of its last grid settling. */
internal fun revealMillis(length: Int, grids: Int): Long =
    ((grids - 1) * GRID_STAGGER_TILES + length - 1) * ThatsTheWordMotion.TILE_STAGGER_MILLIS + REVEAL_SETTLE_MILLIS

/**
 * The tiles' side for a set (PLANNING.md §4.14) in a column [width] pixels wide with [height]
 * pixels of room: as large as the page allows, two grids across and [pairs] of them down, never
 * above a single grid's largest nor below a size a letter still reads at; the page scrolls past
 * that, at a large text size. Counted in whole pixels, as the single grid's is: a tile half a pixel
 * too large would take its width from the second grid's last, and leave the page a few to scroll.
 */
internal fun Density.gridsTile(width: Int, height: Int, length: Int, attempts: Int, pairs: Int): Dp {
    val gap = TILE_GAP.roundToPx()
    val between = PAIR_GAP.roundToPx()
    val across = (width - ScreenMargin.roundToPx() * 2 - between - gap * (length - 1) * 2) / (length * 2)
    val rows = gap * (attempts - 1) + SET_GRID_PADDING.roundToPx() * 2
    val down = (height - between * (pairs - 1) - rows * pairs) / (attempts * pairs)
    return minOf(across, down, MAX_GRIDS_TILE.roundToPx()).coerceAtLeast(MIN_GRIDS_TILE.roundToPx()).toDp()
}

/** The page's gutters on an open foldable, as the column leaves them. */
@Composable
private fun pageGutterWidth(): Dp = pageGutter(sideInsets = false).let { it.start + it.end }

/** A row's marks as TalkBack reads them, outside a composition: the announcement after a word. */
private fun marksText(resources: android.content.res.Resources, row: RowUi): String =
    row.letters.indices.joinToString("; ") { i ->
        resources.getString(
            R.string.letter_mark,
            row.letters[i].toString(),
            resources.getString(markName(row.marks[i])),
        )
    }

/** What the tests find the page's parts by. */
object GridsTags {
    const val PAGE = "grids_page"
    const val ATTEMPTS = "grids_attempts"
    const val TIP = "grids_tip"
    const val REFUSAL = "grids_refusal"
    const val END_CARD = "grids_end_card"
    const val NEXT = "grids_next"

    fun grid(index: Int) = "grids_grid_$index"

    fun key(char: Char) = "grids_key_$char"
}

private val MAX_GRIDS_TILE = 44.dp
private val MIN_GRIDS_TILE = 20.dp
internal val PAIR_GAP = 16.dp

/** A grid's own padding above its first row and under its last. */
private val SET_GRID_PADDING = 4.dp
private val ATTEMPTS_LINE = 32.dp
private val GRIDS_TIP = 48.dp

/** A grid's row starts this many tiles after the grid before it's. */
private const val GRID_STAGGER_TILES = 2

/** A grid found, at rest: a shade quieter than those still played. */
private const val QUIET_ALPHA = 0.7f
