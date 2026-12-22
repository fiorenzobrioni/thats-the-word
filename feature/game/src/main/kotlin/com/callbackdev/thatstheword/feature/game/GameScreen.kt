package com.callbackdev.thatstheword.feature.game

import android.view.HapticFeedbackConstants
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.callbackdev.thatstheword.core.designsystem.components.Announcer
import com.callbackdev.thatstheword.core.designsystem.components.ChoiceSegments
import com.callbackdev.thatstheword.core.designsystem.components.GameTile
import com.callbackdev.thatstheword.core.designsystem.components.rememberVoice
import com.callbackdev.thatstheword.core.designsystem.icons.GameIcons
import com.callbackdev.thatstheword.core.designsystem.sound.GameSound
import com.callbackdev.thatstheword.core.designsystem.theme.ScreenMargin
import com.callbackdev.thatstheword.core.designsystem.theme.ThatsTheWordMotion
import com.callbackdev.thatstheword.core.designsystem.theme.ThatsTheWordTheme
import com.callbackdev.thatstheword.core.designsystem.theme.balanced
import com.callbackdev.thatstheword.core.designsystem.theme.markGround
import com.callbackdev.thatstheword.core.designsystem.theme.markStyle
import com.callbackdev.thatstheword.core.designsystem.theme.padding
import com.callbackdev.thatstheword.core.designsystem.theme.pageGutter
import com.callbackdev.thatstheword.core.designsystem.theme.reducedMotion
import com.callbackdev.thatstheword.core.domain.game.LadderPlay
import com.callbackdev.thatstheword.core.model.GameMode
import com.callbackdev.thatstheword.core.model.GameState
import com.callbackdev.thatstheword.core.model.HintKind
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Letter
import com.callbackdev.thatstheword.core.model.Mark
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * The game page (PLANNING.md §7.3, §7.4), drawn from its state alone: the grid, the line that says
 * why a word was refused, the keyboard; once the game is over, the line the name stands for and
 * the end card.
 *
 * The motion is played for what happens while the page is open (a row revealed, a word refused, a
 * word found); a game taken up is drawn at rest. No animation gates information: a row's marks
 * are in its sentence for TalkBack the moment it is accepted. A new word whose letters may be
 * several opens by saying its length ([Opening]).
 */
@Composable
fun GameScreen(
    state: GameUiState,
    onBack: () -> Unit,
    onLetter: (Letter) -> Unit,
    onDelete: () -> Unit,
    onEnter: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
    onNext: () -> Unit = {},
    haptics: Boolean = true,
    onHardwareChar: (Char) -> Boolean = { false },
    onTakeHint: (HintKind) -> Unit = {},
    onToggleNotebook: (Int) -> Unit = {},
    hintsOpenAtStart: Boolean = false,
    onSound: (GameSound) -> Unit = {},
    askToLeave: Boolean = false,
    onLeave: () -> Unit = {},
    onKeep: () -> Unit = {},
    onOpenGrid: (Long) -> Unit = {},
    onGuide: (() -> Unit)? = null,
) {
    val reduced = reducedMotion()
    val view = LocalView.current
    val haptic: (Int) -> Unit = { if (haptics) view.performHapticFeedback(it) }
    // The key's touch: felt and heard together (PLANNING.md §7.5).
    val tap: () -> Unit = {
        haptic(HapticFeedbackConstants.KEYBOARD_TAP)
        onSound(GameSound.KEY)
    }

    // What the page saw when it opened: the rows below this were revealed here, and are played.
    val rowsAtStart = remember { state.rows.size }
    val endedHere = remember { !state.finished }.let { it && state.finished }
    val revealMillis = (state.length - 1) * ThatsTheWordMotion.TILE_STAGGER_MILLIS + REVEAL_SETTLE_MILLIS
    val endMillis = if (endedHere) revealMillis + if (state.state == GameState.WON) WAVE_MILLIS else 0L else 0L

    // A new word whose letters may be several says its length first (PLANNING.md §7.4). Saved: the
    // phone turned, or the page come back to, does not say it again.
    var opened by rememberSaveable { mutableStateOf(false) }
    val opening = remember { Opening(state.length, plays = state.opens && !opened && !reduced) }
    LaunchedEffect(Unit) {
        opened = true
        opening.play()
    }

    // The keyboard leaves when the end card arrives, not before: the last row is revealed above it.
    var ending by remember { mutableStateOf(state.finished) }
    LaunchedEffect(state.finished) {
        if (state.finished && !ending) {
            delay(endMillis)
            ending = true
        }
    }

    // TalkBack is told, by the page's voice (PLANNING.md §7.7): the last row, once it is revealed;
    // every refusal, the same one twice too; a hint taken, what it shows; the lessons; the end.
    val voice = rememberVoice()
    val lastRowSentence = state.rows.lastOrNull()?.let { rowSentence(state.rows.size, it) }
    val hintAnnouncement = state.takenHints.lastOrNull()?.let { hint ->
        hintSentence(state.gridRows - state.takenHints.size + 1, hint)
    } ?: ""
    LaunchedEffect(state.rows.size) {
        if (state.rows.size > rowsAtStart && lastRowSentence != null) {
            // Each tile's note as its colour arrives: a row plays its result as a short phrase.
            val marks = state.rows.last().marks
            repeat(state.length) { i ->
                delay(ThatsTheWordMotion.TILE_STAGGER_MILLIS)
                haptic(HapticFeedbackConstants.SEGMENT_TICK)
                onSound(GameSound.of(marks[i]))
            }
            delay(revealMillis - state.length * ThatsTheWordMotion.TILE_STAGGER_MILLIS)
            voice.tell(lastRowSentence)
            if (state.state == GameState.WON) {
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
    // A lesson after the row that teaches it: on the page at once, told when the row has been.
    TellLessons(voice, state.lessons, afterMillis = if (state.rows.size > rowsAtStart) revealMillis else 0L)
    TellEnd(
        voice = voice,
        told = endedHere && ending,
        lines = buildList {
            add(stringResource(if (state.state == GameState.WON) R.string.game_found else R.string.game_not_found))
            if (state.state != GameState.WON) add(theWordWas(state.solutionWritten))
            if (state.guided) add(stringResource(R.string.lesson_done))
        },
        milestones = state.milestones,
    )

    // The hints stand in the keyboard's place while they are open: two touches to take one.
    var hintsOpen by rememberSaveable { mutableStateOf(hintsOpenAtStart) }
    if (state.finished || !state.hintsAvailable) hintsOpen = false
    val hintsAtStart = remember { state.takenHints.size }
    LaunchedEffect(state.takenHints.size) {
        if (state.takenHints.size > hintsAtStart) voice.tell(hintAnnouncement)
    }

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
                    // A hardware keyboard types too (PLANNING.md §7.3).
                    if (event.type != KeyEventType.KeyDown || currentState.finished) return@onKeyEvent false
                    when (event.key) {
                        Key.Enter, Key.NumPadEnter -> onEnter().let { true }
                        Key.Backspace, Key.Delete -> onDelete().let { true }
                        else -> event.utf16CodePoint.takeIf { it > 0 }?.let { onHardwareChar(it.toChar()) } ?: false
                    }
                },
        ) {
            TopBar(state, onBack, hintsOpen = hintsOpen, onHints = { hintsOpen = !hintsOpen })
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                // The tiles as large as the room allows (56dp; never under 44 for want of height,
                // smaller only where the word is too long for the column): the keyboard's height
                // is counted whether it is there or not, so the grid keeps its size when the
                // keyboard leaves.
                val keyboard = if (ending) KEYBOARD_HEIGHT else 0.dp
                // The guided game keeps a lesson's room under the grid, so the grid does not move
                // when one is said.
                val under = when {
                    state.guided -> COACH
                    state.ladderTip -> LADDER_TIP
                    else -> MARKS_KEY
                }
                // Translate's word shown stands above the grid, its room counted the same way.
                val above = when {
                    state.promptMeaning != null -> PROMPT_WITH_MEANING
                    state.prompt != null -> PROMPT
                    state.bridge != null -> BRIDGE_HEADER + BRIDGE_WORD * state.bridge.words.size
                    state.mode is GameMode.Ladder -> LADDER_HEADER + if (state.given != null) GIVEN_GAP else 0.dp
                    else -> 0.dp
                }
                val tile = with(LocalDensity.current) {
                    // What the page keeps around the grid, each part rounded as it is laid out.
                    val around = listOf(keyboard, REFUSAL_LINE, under, above).sumOf { it.roundToPx() }
                    tileSize(
                        constraints.maxWidth,
                        constraints.maxHeight - around - pageOwnPx(),
                        state.length,
                        state.gridRows + if (state.given != null) 1 else 0,
                    )
                }
                // While the game is played the grid stands in the middle of the room above the
                // keyboard; once it is over, the end card follows it down the page.
                val viewport = maxHeight
                Column(
                    Modifier
                        .fillMaxSize()
                        .testTag(GameTags.PAGE)
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = if (ending) 0.dp else viewport)
                        .padding(pageGutter(sideInsets = false))
                        .padding(horizontal = ScreenMargin, vertical = PAGE_PADDING),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = if (ending) Arrangement.Top else Arrangement.Center,
                ) {
                    if (state.prompted) {
                        Prompt(state.language, state.prompt, state.promptMeaning, state.promptLanguage)
                    }
                    state.bridge?.let { BridgeHeader(it, onOpenGrid) }
                    if (state.mode is GameMode.Ladder) LadderHeader(state.ladder, reduced)
                    state.given?.let { given ->
                        // A rung opened before any move: the word found climbs into its first row.
                        val climbing = remember { state.rows.isEmpty() && state.spentOnHints == 0 && !state.finished }
                        GivenRow(given, tile, climbing, reduced)
                    }
                    Grid(state, tile, rowsAtStart, hintsAtStart, endedHere, revealMillis, reduced, ending, opening)
                    when {
                        state.guided -> Coach(state.lessons, visible = !ending)
                        state.ladderTip -> LadderTip(visible = !ending)
                        else -> MarksKey(visible = !ending)
                    }
                    RefusalLine(state)
                    AnimatedVisibility(
                        visible = ending,
                        enter = if (reduced) {
                            fadeIn(ThatsTheWordMotion.fade())
                        } else {
                            fadeIn(ThatsTheWordMotion.spatial()) +
                                slideInVertically(ThatsTheWordMotion.playful()) { it / 3 }
                        },
                    ) {
                        EndCard(
                            state = state,
                            onShare = onShare,
                            onNext = onNext,
                            onToggleNotebook = onToggleNotebook,
                            onSound = onSound,
                            onGuide = onGuide,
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
                    fadeOut(ThatsTheWordMotion.spatial()) +
                        slideOutVertically(ThatsTheWordMotion.spatial()) { it }
                },
            ) {
                val bottom = Modifier
                    .padding(pageGutter(sideInsets = false))
                    .padding(horizontal = KEYBOARD_MARGIN)
                    .padding(top = 4.dp, bottom = 12.dp)
                AnimatedContent(
                    targetState = hintsOpen,
                    transitionSpec = {
                        fadeIn(ThatsTheWordMotion.effects(reduced)) togetherWith
                            fadeOut(ThatsTheWordMotion.effects(reduced))
                    },
                    label = "keyboard",
                ) { open ->
                    if (open) {
                        HintsPanel(
                            state = state,
                            onTake = {
                                haptic(HapticFeedbackConstants.CONFIRM)
                                onSound(GameSound.RIGHT_PLACE)
                                hintsOpen = false
                                onTakeHint(it)
                            },
                            onClose = { hintsOpen = false },
                            modifier = bottom,
                        )
                    } else {
                        Keyboard(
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
                            modifier = bottom,
                        )
                    }
                }
            }
        }
    }
    // Only a word under way is left: one that ended meanwhile has nothing to ask.
    if (askToLeave && !state.finished) {
        LeaveWordDialog(onLeave = onLeave, onKeep = onKeep, ladder = state.mode is GameMode.Ladder)
    }
}

/** The page's top: back, and what this game is (its language and number, its date). */
@Composable
private fun TopBar(state: GameUiState, onBack: () -> Unit, hintsOpen: Boolean, onHints: () -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val language = stringResource(languageName(state.language))
    val (eyebrowOfMode, title) = when (val mode = state.mode) {
        is GameMode.Daily -> stringResource(
            if (state.practice) R.string.game_practice_eyebrow else R.string.game_daily_eyebrow,
            language,
            mode.number,
        ) to
            DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale).format(mode.date)

        else -> language to stringResource(modeName(mode))
    }
    // A game in Hard says so above its title: the rule it keeps is the player's to remember.
    val eyebrow = if (state.hard) stringResource(R.string.game_eyebrow_hard, eyebrowOfMode) else eyebrowOfMode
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
            // TalkBack hears the grid's shape with the title when the word's length is something to
            // tell (PLANNING.md §7.4): the eye has the first row arriving, and the grid itself.
            val said = if (state.shapeSaid) titleWithShape(title, state.length, state.attempts) else null
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = if (said != null) Modifier.semantics { contentDescription = said } else Modifier,
            )
        }
        if (state.hintsAvailable && !state.finished) {
            // The hints, in a game whose language is not the interface's (VISION §5).
            val label = stringResource(R.string.hints_open)
            val shown = stringResource(if (hintsOpen) R.string.hints_shown else R.string.hints_hidden)
            IconButton(
                onClick = onHints,
                modifier = Modifier
                    .testTag(GameTags.HINTS)
                    .semantics { stateDescription = shown },
            ) {
                Icon(
                    GameIcons.Hint,
                    contentDescription = label,
                    tint = if (hintsOpen) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        } else {
            // The back button's width again, so the title stands in the middle of the page.
            Spacer(Modifier.width(48.dp))
        }
    }
}

@Composable
private fun Grid(
    state: GameUiState,
    tile: Dp,
    rowsAtStart: Int,
    hintsAtStart: Int,
    endedHere: Boolean,
    revealMillis: Long,
    reduced: Boolean,
    ending: Boolean,
    opening: Opening,
) {
    // Each row keeps its own gap above it, so the rows that close leave no gap behind.
    Column(Modifier.padding(vertical = GRID_PADDING)) {
        val rows = state.gridRows
        var openDrawn = false
        for (row in 0 until rows) {
            val gap = Modifier.padding(top = if (row > 0) TILE_GAP else 0.dp)
            val revealed = state.rows.getOrNull(row)
            val spent = row >= rows - state.spentOnHints
            when {
                revealed != null -> {
                    val sentence = rowSentence(row + 1, revealed)
                    val animate = row >= rowsAtStart
                    val winning = endedHere && state.state == GameState.WON && row == state.rows.lastIndex
                    val stagger = ThatsTheWordMotion.TILE_STAGGER_MILLIS
                    androidx.compose.runtime.key(row, "revealed") {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(TILE_GAP),
                            modifier = gap.clearAndSetSemantics { contentDescription = sentence },
                        ) {
                            revealed.letters.forEachIndexed { i, letter ->
                                GameTile(
                                    letter = letter,
                                    mark = revealed.marks[i],
                                    size = tile,
                                    revealDelayMillis = if (animate) i * stagger else null,
                                    celebrateDelayMillis = if (winning) revealMillis + i * stagger else null,
                                )
                            }
                        }
                    }
                }

                // A new word's first row is the one that arrives: the row typed in before any other.
                row == state.rows.size && !state.finished && !spent ->
                    TypingRow(state, row, tile, reduced, gap, opening.tiles.takeIf { opening.plays && row == 0 })

                // A row spent on a hint: the first hint the last row, the next the row above, so
                // a hint stays where it was drawn (PLANNING.md §7.3).
                spent && state.takenHints.getOrNull(rows - 1 - row) != null -> {
                    val index = rows - 1 - row
                    androidx.compose.runtime.key(row, "hint") {
                        // A hint taken here is read where it is drawn: the page goes to its row,
                        // which a short window may have left under its edge.
                        val inSight = remember { BringIntoViewRequester() }
                        if (index >= hintsAtStart) {
                            LaunchedEffect(Unit) { runCatching { inSight.bringIntoView() } }
                        }
                        Box(gap.bringIntoViewRequester(inSight)) {
                            HintRow(
                                hint = state.takenHints[index],
                                number = row + 1,
                                length = state.length,
                                tile = tile,
                                animate = index >= hintsAtStart,
                                reduced = reduced,
                            )
                        }
                    }
                }

                spent -> {
                    val description = stringResource(R.string.row_spent, row + 1)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(TILE_GAP),
                        modifier = gap
                            .graphicsLayer { alpha = SPENT_ALPHA }
                            .clearAndSetSemantics { contentDescription = description },
                    ) {
                        repeat(state.length) { GameTile(letter = null, mark = null, size = tile) }
                    }
                }

                // The rows not played, all of them as one: they close when the game is over, so
                // the grid is the game as it went and the end's card comes up to it
                // (PLANNING.md §7.4). A game opened when it was over never shows them.
                !openDrawn -> {
                    openDrawn = true
                    val open = rows - state.spentOnHints - row
                    AnimatedVisibility(
                        visible = !ending,
                        enter = EnterTransition.None,
                        exit = ThatsTheWordMotion.exit(reduced),
                    ) {
                        // A new word's opening: they come down into place together, after its first row.
                        val together = if (opening.plays) {
                            Modifier.graphicsLayer {
                                val arrived = opening.rest.value
                                alpha = arrived.coerceIn(0f, 1f)
                                translationY = (arrived - 1f) * OPENING_DROP.toPx()
                            }
                        } else {
                            Modifier
                        }
                        Column(Modifier.clearAndSetSemantics {}.then(together)) {
                            repeat(open) { i ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(TILE_GAP),
                                    modifier = Modifier.padding(top = if (row + i > 0) TILE_GAP else 0.dp),
                                ) {
                                    repeat(state.length) { GameTile(letter = null, mark = null, size = tile) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * The row being typed: it shakes sideways when its word is refused (PLANNING.md §7.4). A new word's
 * first row has its tiles [arriving], each as far as its own value says; a letter typed is on its
 * tile at once, wherever the opening is.
 */
@Composable
private fun TypingRow(
    state: GameUiState,
    row: Int,
    tile: Dp,
    reduced: Boolean,
    modifier: Modifier = Modifier,
    arriving: List<Animatable<Float, AnimationVector1D>>? = null,
) {
    val shake = remember { Animatable(0f) }
    val velocity = with(LocalDensity.current) { SHAKE_VELOCITY.toPx() }
    LaunchedEffect(state.refusal?.id) {
        if (state.refusal != null && !reduced) {
            shake.snapTo(0f)
            shake.animateTo(0f, spring(dampingRatio = 0.22f, stiffness = 1400f), initialVelocity = velocity)
        }
    }
    // A grid may outgrow the page (a Ladder's rows, PLANNING.md §4.13; a short word's seventh on a
    // short window, §4.7): the row being typed stays in sight, and comes back with a letter typed
    // when the page was moved away from it. Nothing moves where the row is whole already.
    val inSight = remember { BringIntoViewRequester() }
    LaunchedEffect(row, state.typed.size) { runCatching { inSight.bringIntoView() } }
    // TalkBack: where the player stands ("Row 3 of 6"), and each letter typed or deleted heard as
    // the row reads back, as a text field reads back what is typed in it (a polite live region).
    val sentence = if (state.typed.isEmpty()) {
        stringResource(R.string.row_waiting, row + 1, state.attempts)
    } else {
        stringResource(R.string.row_typing, row + 1, state.attempts, state.typed.joinToString(" "))
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(TILE_GAP),
        modifier = modifier
            .bringIntoViewRequester(inSight)
            .graphicsLayer { translationX = shake.value }
            .clearAndSetSemantics {
                contentDescription = sentence
                liveRegion = LiveRegionMode.Polite
            },
    ) {
        repeat(state.length) { i ->
            val letter = state.typed.getOrNull(i)
            val arrival = arriving?.getOrNull(i)?.let { arrived ->
                Modifier.graphicsLayer {
                    val p = if (letter != null) 1f else arrived.value
                    alpha = p.coerceIn(0f, 1f)
                    val scale = OPENING_SCALE + (1f - OPENING_SCALE) * p
                    scaleX = scale
                    scaleY = scale
                }
            }
            GameTile(
                letter = letter,
                mark = null,
                modifier = arrival ?: Modifier,
                size = tile,
                active = i == state.typed.size,
            )
        }
    }
}

/**
 * A new word's opening (PLANNING.md §7.4), when its letters are several: its length is the first
 * thing the word says. Once the page itself has come in, the first row's tiles arrive one by one,
 * left to right, a tile's beat apart, each growing from its centre on the game's spring, so the eye
 * counts them as they land; then the rows under it come down into place together, and say the
 * attempts. Nothing waits for it: a key typed lands at once, on a tile that is there for it.
 *
 * At rest from the start when it does not play ([plays]): a word taken up, one length alone, less
 * motion asked for.
 */
@Stable
private class Opening(length: Int, val plays: Boolean) {
    /** Each tile of the first row, from nothing (0) to its place (1). */
    val tiles = List(length) { Animatable(if (plays) 0f else 1f) }

    /** The rows under the first one, as one. */
    val rest = Animatable(if (plays) 0f else 1f)

    suspend fun play() {
        if (!plays) return
        // The page slides in first: tiles landing while it moves would not be counted.
        delay(OPENING_WAIT_MILLIS)
        coroutineScope {
            tiles.forEachIndexed { i, tile ->
                launch {
                    delay(i * ThatsTheWordMotion.TILE_STAGGER_MILLIS)
                    tile.animateTo(1f, ThatsTheWordMotion.playful())
                }
            }
            delay(tiles.size * ThatsTheWordMotion.TILE_STAGGER_MILLIS)
            rest.animateTo(1f, ThatsTheWordMotion.spatial())
        }
    }
}

/**
 * A Ladder above its rung (PLANNING.md §4.13): a step for each rung, found, missed, this one, or
 * still above; which rung this is; and the attempts the pool still holds, the count turning as it
 * goes down. Read by TalkBack as one sentence.
 */
@Composable
private fun LadderHeader(ladder: LadderUi?, reduced: Boolean) {
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = LADDER_HEADER - 8.dp)
            .padding(bottom = 8.dp)
            .testTag(GameTags.LADDER)
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (ladder == null) return@Column
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.clearAndSetSemantics {}) {
            ladder.steps.forEachIndexed { i, step -> LadderStep(step, current = i == ladder.number - 1) }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.ladder_rung, ladder.number, LadderPlay.RUNGS),
            style = MaterialTheme.typography.titleMedium.balanced(),
            textAlign = TextAlign.Center,
        )
        AnimatedContent(
            targetState = ladder.poolLeft,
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
            label = "pool",
        ) { left ->
            Text(
                text = pluralStringResource(R.plurals.ladder_pool, left, left),
                style = MaterialTheme.typography.bodyMedium.balanced(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * A rung's step above the grid: the right place's tile for a word found, the absent one for a word
 * missed, an outline for a rung still to play, this one's in ink. By shape as well as colour.
 */
@Composable
private fun LadderStep(state: GameState?, current: Boolean) {
    when (state) {
        GameState.WON -> MarkSample(Mark.RIGHT_PLACE, LADDER_STEP)

        GameState.LOST -> MarkSample(Mark.ABSENT, LADDER_STEP)

        else -> Box(
            Modifier
                .size(LADDER_STEP)
                .border(
                    width = if (current) 2.dp else 1.dp,
                    color = if (current) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outline,
                    shape = RoundedCornerShape(CornerSize(LADDER_STEP_CORNER)),
                ),
        )
    }
}

/**
 * A Ladder's row given (PLANNING.md §4.13): the word the rung before found, marked against this
 * rung's word, above the grid and apart from it, for it costs no attempt. Opened before any move,
 * it climbs in from below, a fade under reduced motion.
 */
@Composable
private fun GivenRow(row: RowUi, tile: Dp, climbing: Boolean, reduced: Boolean) {
    val sentence = stringResource(R.string.row_given, marksSentence(row))
    val rise = remember { Animatable(if (climbing) 1f else 0f) }
    val distance = with(LocalDensity.current) { (tile * 2).toPx() }
    LaunchedEffect(Unit) {
        if (climbing) rise.animateTo(0f, ThatsTheWordMotion.playful(reduced))
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(TILE_GAP),
        modifier = Modifier
            .padding(top = 8.dp, bottom = GIVEN_GAP - 8.dp)
            .graphicsLayer {
                val left = rise.value.coerceIn(0f, 1f)
                if (!reduced) translationY = rise.value * distance
                alpha = 1f - left
            }
            .testTag(GameTags.GIVEN)
            .clearAndSetSemantics { contentDescription = sentence },
    ) {
        row.letters.forEachIndexed { i, letter -> GameTile(letter = letter, mark = row.marks[i], size = tile) }
    }
}

/** The line under a rung's grid the first time a row is given: what the row is, said once. */
@Composable
private fun LadderTip(visible: Boolean) {
    val reduced = reducedMotion()
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(ThatsTheWordMotion.effects(reduced)),
        exit = fadeOut(ThatsTheWordMotion.effects(reduced)),
    ) {
        Text(
            text = stringResource(R.string.ladder_tip),
            style = MaterialTheme.typography.bodyMedium.balanced(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = LADDER_TIP)
                .padding(top = 4.dp)
                .testTag(GameTags.LADDER_TIP),
        )
    }
}

/**
 * What to find, above the grid: Translate's word shown (PLANNING.md §4.10), a review's translations
 * and meaning (§4.11). The line that says in which language to find it, the translations in the
 * interface language, large, and a review's meaning under them; read by TalkBack as one sentence,
 * in the language it is written in. Kept above the grid once the game is over, so the end card
 * answers what was asked.
 */
@Composable
private fun Prompt(language: Language, prompt: String?, meaning: String?, promptLanguage: Language?) {
    val find = stringResource(findIn(language))
    val locale = promptLanguage?.let { LocaleList(it.tag) }
    val style = MaterialTheme.typography.headlineSmall.balanced().let { base ->
        locale?.let { base.copy(localeList = it) } ?: base
    }
    val meaningStyle = MaterialTheme.typography.bodyLarge.balanced().let { base ->
        locale?.let { base.copy(localeList = it) } ?: base
    }
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = PROMPT - 8.dp)
            .padding(bottom = 8.dp)
            .testTag(GameTags.PROMPT)
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = find,
            style = MaterialTheme.typography.bodyMedium.balanced(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        prompt?.let { Text(text = it, style = style, textAlign = TextAlign.Center) }
        meaning?.let {
            Text(
                text = it,
                style = meaningStyle,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = if (prompt != null) 4.dp else 2.dp),
            )
        }
    }
}

/**
 * A Bridge above its grid (PLANNING.md §4.12): its grids, one a language, a touch away in any
 * order; how many words are found; and the words of the grids already over, each in its language,
 * so one found helps with the others.
 */
@Composable
private fun BridgeHeader(bridge: BridgeUi, onOpenGrid: (Long) -> Unit) {
    val shown = bridge.grids.first { it.id == bridge.shown }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .testTag(GameTags.BRIDGE),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ChoiceSegments(
            options = bridge.grids,
            selected = shown,
            label = { stringResource(languageName(it.language)) },
            onSelect = { if (it.id != bridge.shown) onOpenGrid(it.id) },
            tag = { GameTags.bridgeGrid(it.language) },
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = pluralStringResource(R.plurals.bridge_found, bridge.found, bridge.found, bridge.grids.size),
            style = MaterialTheme.typography.bodyMedium.balanced(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        bridge.words.forEach { word ->
            val language = stringResource(languageName(word.language))
            Text(
                text = stringResource(
                    if (word.found) R.string.bridge_word_found else R.string.bridge_word_missed,
                    language,
                    word.written,
                ),
                style = MaterialTheme.typography.titleMedium.balanced(),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

@StringRes
private fun findIn(language: Language): Int = when (language) {
    Language.ITALIAN -> R.string.translate_find_in_it
    Language.ENGLISH -> R.string.translate_find_in_en
    Language.SPANISH -> R.string.translate_find_in_es
}

/**
 * The three marks in a line under the grid, while the game is played: the tile of each, in small,
 * with its words, so a player who has not met the game yet, or comes back to it, reads the grid
 * without a page of rules (VISION §12). Quiet: the dress's quiet ink, the size of a note. TalkBack
 * reads each row's marks in words already, so the key is a line of text to it.
 */
@Composable
internal fun MarksKey(visible: Boolean) {
    val reduced = reducedMotion()
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(ThatsTheWordMotion.effects(reduced)),
        exit = fadeOut(ThatsTheWordMotion.effects(reduced)),
    ) {
        // A line on a phone; at a larger text size it wraps rather than cutting a word.
        FlowRow(
            Modifier
                .fillMaxWidth()
                .heightIn(min = MARKS_KEY)
                .padding(top = 4.dp)
                .testTag(GameTags.MARKS_KEY),
            horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(Mark.RIGHT_PLACE, Mark.ELSEWHERE, Mark.ABSENT).forEach { mark ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MarkSample(mark)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(keyName(mark)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** A mark's tile in small: its ground and its shape, nothing to read. */
@Composable
internal fun MarkSample(mark: Mark, size: Dp = MARK_SAMPLE) {
    val style = markStyle(mark)
    Box(
        Modifier
            .size(size)
            .graphicsLayer {
                scaleX = style.scale
                scaleY = style.scale
            }
            .markGround(style.ground, RoundedCornerShape(CornerSize(style.cornerPercent.toInt())), style.rim, 1.dp)
            .clearAndSetSemantics {},
    )
}

/** Why the last word was refused, in one line above the keyboard, never a toast (PLANNING.md §7.3). */
@Composable
private fun RefusalLine(state: GameUiState) {
    val text = state.refusal?.let { refusalText(it) } ?: ""
    Box(Modifier.fillMaxWidth().heightIn(min = REFUSAL_LINE), contentAlignment = Alignment.Center) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall.balanced(),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag(GameTags.REFUSAL),
        )
    }
}

/**
 * The tiles' side (PLANNING.md §7.3) in a column [width] pixels wide with [height] pixels of room:
 * as large as the room allows, 56dp at most. Down it is never under 44dp: where the rows have too
 * little room (a large text, a short window) the page scrolls. Across it is what the column gives,
 * whatever that is, since nothing scrolls sideways: a long word's row (a Bridge's eight letters, a
 * review's seven) takes smaller tiles and stays whole.
 *
 * Counted in whole pixels, the margins and the gaps rounded as the layout rounds them: a tile half
 * a pixel too large, a row long, would take its width from the row's last one, and seven rows of
 * them would leave the page a few pixels to scroll.
 */
internal fun Density.tileSize(width: Int, height: Int, length: Int, attempts: Int): Dp {
    val gap = TILE_GAP.roundToPx()
    val across = (width - ScreenMargin.roundToPx() * 2 - gap * (length - 1)) / length
    val down = (height - gap * (attempts - 1) - GRID_PADDING.roundToPx() * 2) / attempts
    return minOf(across, MAX_TILE.roundToPx(), maxOf(down, MIN_TILE.roundToPx())).coerceAtLeast(0).toDp()
}

/** What the tests find the page's parts by. */
object GameTags {
    const val PAGE = "game_page"
    const val REFUSAL = "game_refusal"
    const val END_CARD = "game_end_card"
    const val NEXT = "game_next"
    const val GUIDE = "game_guide"
    const val MARKS_KEY = "game_marks_key"
    const val PROMPT = "game_translate_prompt"
    const val BRIDGE = "game_bridge"
    const val LADDER = "game_ladder"
    const val GIVEN = "game_given"
    const val LADDER_TIP = "game_ladder_tip"
    const val MEANING = "game_meaning"
    const val MILESTONE = "game_milestone"
    const val HINTS = "game_hints"
    const val HINTS_PANEL = "game_hints_panel"
    const val COACH = "game_coach"
    const val LESSON_DONE = "game_lesson_done"
    const val LEAVE_DIALOG = "game_leave_dialog"
    const val LEAVE_YES = "game_leave_yes"
    const val LEAVE_NO = "game_leave_no"

    fun hint(kind: HintKind) = "game_hint_${kind.name.lowercase()}"

    fun bridgeGrid(language: Language) = "game_bridge_${language.tag}"

    fun hintRow(kind: HintKind) = "game_hint_row_${kind.name.lowercase()}"

    fun notebook(index: Int) = "game_notebook_$index"
}

private val MAX_TILE = 56.dp
private val MIN_TILE = 44.dp
internal val TILE_GAP = 6.dp

/**
 * The page's own padding above and below its column: counted with the grid's room, so a grid as
 * tall as its room leaves the page still.
 */
internal val PAGE_PADDING = 8.dp

/** What a page's column takes for itself, in pixels: its padding above and below. */
internal fun Density.pageOwnPx(): Int = PAGE_PADDING.roundToPx() * 2

/** The grid's own padding above its first row and under its last. */
private val GRID_PADDING = 8.dp
internal val REFUSAL_LINE = 40.dp
internal val MARKS_KEY = 32.dp
private val PROMPT = 72.dp
private val PROMPT_WITH_MEANING = 128.dp
private val BRIDGE_HEADER = 96.dp
private val BRIDGE_WORD = 28.dp
private val COACH = 104.dp
private val LADDER_HEADER = 88.dp
private val LADDER_STEP = 16.dp
private const val LADDER_STEP_CORNER = 22
private val LADDER_TIP = 48.dp
private val GIVEN_GAP = 20.dp
private val MARK_SAMPLE = 12.dp
internal val SHAKE_VELOCITY = 900.dp
internal const val SPENT_ALPHA = 0.4f

/** A new word's opening: the time the page takes to come in, before its first tile. */
internal const val OPENING_WAIT_MILLIS = 200L

/** A new word's opening: a tile of its first row grows from this share of its size. */
private const val OPENING_SCALE = 0.6f

/** A new word's opening: how far above their place the rows under the first one start. */
private val OPENING_DROP = 12.dp

/** After the last tile of a row starts, the time its spring takes to settle. */
internal const val REVEAL_SETTLE_MILLIS = 420L

/** A word found: the wave across its row, before the end card rises. */
internal const val WAVE_MILLIS = 650L
