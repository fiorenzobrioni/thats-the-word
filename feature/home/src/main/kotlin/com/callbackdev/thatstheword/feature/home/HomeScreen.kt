package com.callbackdev.thatstheword.feature.home

import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.callbackdev.thatstheword.core.designsystem.components.Eyebrow
import com.callbackdev.thatstheword.core.designsystem.components.GameTile
import com.callbackdev.thatstheword.core.designsystem.components.GridShape
import com.callbackdev.thatstheword.core.designsystem.components.LettersChoice
import com.callbackdev.thatstheword.core.designsystem.components.PageGroup
import com.callbackdev.thatstheword.core.designsystem.components.accentButtonColors
import com.callbackdev.thatstheword.core.designsystem.components.arrive
import com.callbackdev.thatstheword.core.designsystem.components.inkButtonColors
import com.callbackdev.thatstheword.core.designsystem.icons.GameIcons
import com.callbackdev.thatstheword.core.designsystem.theme.GroupShape
import com.callbackdev.thatstheword.core.designsystem.theme.ScreenMargin
import com.callbackdev.thatstheword.core.designsystem.theme.ThatsTheWordMotion
import com.callbackdev.thatstheword.core.designsystem.theme.ThatsTheWordTheme
import com.callbackdev.thatstheword.core.designsystem.theme.balanced
import com.callbackdev.thatstheword.core.designsystem.theme.padding
import com.callbackdev.thatstheword.core.designsystem.theme.pageGutter
import com.callbackdev.thatstheword.core.designsystem.theme.reducedMotion
import com.callbackdev.thatstheword.core.domain.daily.DayStatus
import com.callbackdev.thatstheword.core.domain.game.FreePlay
import com.callbackdev.thatstheword.core.domain.game.GridsPlay
import com.callbackdev.thatstheword.core.domain.game.LadderPlay
import com.callbackdev.thatstheword.core.model.GameMode
import com.callbackdev.thatstheword.core.model.GameSetup
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Level
import com.callbackdev.thatstheword.core.model.Mark
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

/**
 * The start page (VISION §7, PLANNING.md §11 Phase 4, §7.11), drawn from its state alone, in the
 * order of what a player comes for: the name; the three game languages, each with how its word of
 * today stands, one touch to play in another; the game language's word of today, to play, take up
 * or see, the page's one card with a game's button always in sight, and at its foot the streak with
 * the way to the progress; the calendar of the dailies, where a past day is played from the
 * archive; then the other ways to play, one group of rows that open in place (free play at a level,
 * the Ladder at it, Several grids, Translate where the game language is not the interface's, Review
 * once the notebook holds its words, Bridge in the languages chosen); and the notebook, once it
 * holds a word. Hard is Settings' (the owner, PLANNING §15, 14 Dec 2026); today's word and free
 * play say when it holds for them.
 *
 * Its sections arrive one after another the first time the page is drawn, on the family's spring;
 * a fade under reduced motion; nothing waits for them.
 */
@Composable
fun HomeScreen(
    state: HomeUiState,
    onLanguage: (Language) -> Unit,
    onPlayToday: () -> Unit,
    onDay: (LocalDate) -> Unit,
    onMonth: (YearMonth) -> Unit,
    onLevel: (Level) -> Unit,
    onPlayFree: () -> Unit,
    modifier: Modifier = Modifier,
    onNewFree: () -> Unit = {},
    onTranslate: () -> Unit = {},
    onReview: () -> Unit = {},
    onBridge: () -> Unit = {},
    onBridgeLanguage: (Language) -> Unit = {},
    onLadder: () -> Unit = {},
    onNewLadder: () -> Unit = {},
    onGrids: () -> Unit = {},
    onNewGrids: (Int) -> Unit = {},
    onNotebook: () -> Unit = {},
    onProgress: () -> Unit = {},
    onSettings: () -> Unit = {},
    onLetters: (Int) -> Unit = {},
) {
    // Saveable, so the sections arrive once in the page's life, not at every return from a game.
    val arrived = rememberSaveable { mutableStateOf(false) }
    Surface(modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .testTag(HomeTags.PAGE)
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical))
                .padding(pageGutter())
                .padding(horizontal = ScreenMargin)
                .padding(top = 8.dp, bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(SECTION_GAP),
        ) {
            Header(onSettings, Modifier.arrive(0, arrived))
            LanguageSwitch(state, onLanguage, Modifier.arrive(1, arrived))
            TodayCard(state, onPlayToday, onProgress, Modifier.arrive(2, arrived))
            PageGroup(Modifier.arrive(3, arrived)) {
                Eyebrow(stringResource(R.string.home_calendar_eyebrow))
                Spacer(Modifier.height(4.dp))
                Calendar(state.month, onMonth, onDay)
            }
            OtherWays(
                state = state,
                onLevel = onLevel,
                onLetters = onLetters,
                onPlayFree = onPlayFree,
                onNewFree = onNewFree,
                onLadder = onLadder,
                onNewLadder = onNewLadder,
                onGrids = onGrids,
                onNewGrids = onNewGrids,
                onTranslate = onTranslate,
                onReview = onReview,
                onBridge = onBridge,
                onBridgeLanguage = onBridgeLanguage,
                // A section's own breath above its name, as a list's header takes.
                modifier = Modifier
                    .padding(top = 8.dp)
                    .arrive(4, arrived),
            )
            if (state.notebookSize > 0) NotebookRow(state.notebookSize, onNotebook, Modifier.arrive(5, arrived))
        }
    }
}

/**
 * The name, and the line under it: capitals drawn, the words kept for TalkBack. Settings is the
 * quiet button in the page's upper corner, above the name, so the name keeps the page's middle.
 */
@Composable
private fun Header(onSettings: () -> Unit, modifier: Modifier = Modifier) {
    val locale = LocalConfiguration.current.locales[0]
    val name = stringResource(R.string.home_name)
    val tagline = stringResource(R.string.home_tagline)
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            IconButton(onClick = onSettings, modifier = Modifier.testTag(HomeTags.SETTINGS)) {
                Icon(
                    GameIcons.Settings,
                    contentDescription = stringResource(R.string.home_settings),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            text = name.uppercase(locale),
            style = ThatsTheWordTheme.type.wordmark,
            textAlign = TextAlign.Center,
            modifier = Modifier.clearAndSetSemantics {
                contentDescription = name
                heading()
            },
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = tagline.uppercase(locale),
            style = ThatsTheWordTheme.type.eyebrow,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.clearAndSetSemantics { contentDescription = tagline },
        )
    }
}

/**
 * The quick switch of the game language (VISION §7): the three languages, each with how its word
 * of today stands, the chosen one marked by its frame. One touch plays in another language.
 */
@Composable
private fun LanguageSwitch(state: HomeUiState, onLanguage: (Language) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            // The three as tall as the tallest, whatever their words.
            .height(IntrinsicSize.Min)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        state.languages.forEach { today ->
            LanguageChoice(
                today = today,
                selected = today.language == state.gameLanguage,
                onClick = { onLanguage(today.language) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun LanguageChoice(today: LanguageToday, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val reduced = reducedMotion()
    val name = stringResource(languageName(today.language))
    val description = stringResource(R.string.home_language_description, name, statusSentence(today))
    val ground by animateColorAsState(
        if (selected) colors.surfaceContainerHighest else colors.surfaceContainerLow,
        ThatsTheWordMotion.effects(reduced),
        label = "ground",
    )
    val frame by animateColorAsState(
        if (selected) colors.onSurface else Color.Transparent,
        ThatsTheWordMotion.effects(reduced),
        label = "frame",
    )
    Column(
        modifier
            .heightIn(min = 48.dp)
            .clip(ChoiceShape)
            .background(ground)
            .border(2.dp, frame, ChoiceShape)
            .selectable(selected = selected, onClick = onClick, role = Role.Tab)
            .semantics { contentDescription = description }
            .testTag(HomeTags.language(today.language))
            .padding(horizontal = 8.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        StatusGlyph(today.status)
        Text(
            text = name,
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.clearAndSetSemantics {},
        )
        Text(
            text = statusShort(today),
            style = MaterialTheme.typography.bodySmall.balanced(),
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

@StringRes
private fun languageName(language: Language): Int = when (language) {
    Language.ITALIAN -> R.string.home_language_it
    Language.ENGLISH -> R.string.home_language_en
    Language.SPANISH -> R.string.home_language_es
}

/** "Found in 4", "Waiting": a language's word of today, in its choice's few words. */
@Composable
private fun statusShort(today: LanguageToday): String = when (today.status) {
    DayStatus.NOT_PLAYED -> stringResource(R.string.home_status_waiting)
    DayStatus.IN_PROGRESS -> stringResource(R.string.home_status_under_way)
    DayStatus.SOLVED -> stringResource(R.string.home_status_found, today.attemptsUsed)
    DayStatus.MISSED -> stringResource(R.string.home_status_missed)
}

/** The same, as TalkBack says it: "found in 4 attempts". */
@Composable
private fun statusSentence(today: LanguageToday): String = when (today.status) {
    DayStatus.SOLVED -> pluralStringResource(
        R.plurals.home_status_found_description,
        today.attemptsUsed,
        today.attemptsUsed,
    )

    else -> statusShort(today).lowercase(LocalConfiguration.current.locales[0])
}

/**
 * The game language's word of today (VISION §7, "in evidence"): its number and date, a row of
 * tiles that says how it stands without a letter (ink squares for a word found, sunk tiles for one
 * missed, empty ones for a word to find), a sentence, and the button that plays it; under a
 * hairline, the streak that word keeps going ([StreakRow]).
 */
@Composable
private fun TodayCard(state: HomeUiState, onPlay: () -> Unit, onProgress: () -> Unit, modifier: Modifier = Modifier) {
    val reduced = reducedMotion()
    PageGroup(modifier.testTag(HomeTags.TODAY)) {
        AnimatedContent(
            targetState = state.gameLanguage,
            transitionSpec = {
                fadeIn(ThatsTheWordMotion.effects(reduced)) togetherWith
                    fadeOut(ThatsTheWordMotion.effects(reduced))
            },
            label = "today",
        ) { language ->
            val today = state.languages.first { it.language == language }
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Eyebrow(
                    stringResource(
                        if (state.hardStanding.today) R.string.home_today_eyebrow_hard else R.string.home_today_eyebrow,
                        state.number,
                    ),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = longDate(state.today),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(20.dp))
                TodayTiles(today.status)
                Spacer(Modifier.height(20.dp))
                Text(
                    text = todaySentence(today),
                    style = MaterialTheme.typography.bodyLarge.balanced(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(20.dp))
                // The page's one button in the app's colour, while today's word is still to find:
                // once it is over nothing presses, and the button is a page's like any other.
                val toFind = today.status == DayStatus.NOT_PLAYED || today.status == DayStatus.IN_PROGRESS
                Button(
                    onClick = onPlay,
                    colors = if (toFind) accentButtonColors() else inkButtonColors(),
                    modifier = Modifier
                        .heightIn(min = 56.dp)
                        .testTag(HomeTags.PLAY_TODAY),
                ) {
                    Text(
                        text = stringResource(
                            when (today.status) {
                                DayStatus.NOT_PLAYED -> R.string.home_play
                                DayStatus.IN_PROGRESS -> R.string.home_take_up
                                DayStatus.SOLVED, DayStatus.MISSED -> R.string.home_see
                            },
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Spacer(Modifier.height(8.dp))
        StreakRow(state, onProgress)
    }
}

/**
 * Five tiles without letters: the word found fills them with the right place's ink, one by one
 * as a row is revealed; a word missed sinks them; a word to find leaves them empty. Drawing only:
 * the sentence under them says it. On a window too narrow for five tiles at their size they are
 * smaller, all five alike: a row never squeezes its last tile.
 */
@Composable
private fun TodayTiles(status: DayStatus) {
    val mark = when (status) {
        DayStatus.SOLVED -> Mark.RIGHT_PLACE
        DayStatus.MISSED -> Mark.ABSENT
        DayStatus.NOT_PLAYED, DayStatus.IN_PROGRESS -> null
    }
    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth().clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        val tile = min(TODAY_TILE, (maxWidth - TODAY_TILE_GAP * (GameSetup.LENGTH - 1)) / GameSetup.LENGTH)
        Row(horizontalArrangement = Arrangement.spacedBy(TODAY_TILE_GAP)) {
            repeat(GameSetup.LENGTH) { i ->
                GameTile(
                    letter = null,
                    mark = mark,
                    size = tile,
                    revealDelayMillis = TILES_DELAY_MILLIS + i * ThatsTheWordMotion.TILE_STAGGER_MILLIS,
                )
            }
        }
    }
}

@Composable
private fun todaySentence(today: LanguageToday): String = when (today.status) {
    DayStatus.NOT_PLAYED -> stringResource(R.string.home_today_waiting)

    DayStatus.IN_PROGRESS -> if (today.attemptsUsed == 0) {
        stringResource(R.string.home_today_opened)
    } else {
        pluralStringResource(R.plurals.home_today_under_way, today.attemptsUsed, today.attemptsUsed, today.attempts)
    }

    DayStatus.SOLVED -> pluralStringResource(
        R.plurals.home_today_found,
        today.attemptsUsed,
        today.attemptsUsed,
        today.attempts,
    )

    DayStatus.MISSED -> stringResource(R.string.home_today_missed)
}

/** "Friday 20 November", "Venerdì 20 novembre": the locale's own order, its first letter a capital. */
@Composable
private fun longDate(date: LocalDate): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(date, locale) {
        val pattern = DateFormat.getBestDateTimePattern(locale, "EEEEdMMMM")
        DateTimeFormatter.ofPattern(pattern, locale).format(date).replaceFirstChar { it.titlecase(locale) }
    }
}

/**
 * The streak (PLANNING.md §4.8), at the foot of today's card: its number beside the line that says
 * what it counts, and the way to the progress page, the whole row one touch. With none running,
 * the line that says so, and the same way in.
 */
@Composable
private fun StreakRow(state: HomeUiState, onProgress: () -> Unit) {
    val streak = state.streak
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(
                onClickLabel = stringResource(R.string.home_progress_open),
                role = Role.Button,
                onClick = onProgress,
            )
            .testTag(HomeTags.OPEN_PROGRESS)
            // The touch's own ground reaches past its words, on each side.
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (streak > 0) {
            val description = pluralStringResource(R.plurals.home_streak_description, streak, streak)
            Text(
                text = streak.toString(),
                style = ThatsTheWordTheme.type.heroNumber.copy(fontSize = 44.sp, lineHeight = 48.sp),
                modifier = Modifier.clearAndSetSemantics { contentDescription = description },
            )
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                text = if (streak > 0) {
                    pluralStringResource(R.plurals.home_streak_line, streak)
                } else {
                    stringResource(R.string.home_streak_none)
                },
                style = MaterialTheme.typography.titleSmall.balanced(),
            )
            val today = state.gameLanguageToday.status
            if (streak > 0 && (today == DayStatus.NOT_PLAYED || today == DayStatus.IN_PROGRESS)) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.home_streak_keep),
                    style = MaterialTheme.typography.bodySmall.balanced(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Icon(
            GameIcons.Next,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** The other ways to play, in the page's order. */
private enum class Way { FREE, LADDER, GRIDS, TRANSLATE, REVIEW, BRIDGE }

/** The way that opens with the page: the first with a game under way, to take up; else free play. */
private fun HomeUiState.wayToOpen(): Way = when {
    freeUnderWay != null -> Way.FREE
    ladder.underWay -> Way.LADDER
    grids.underWay -> Way.GRIDS
    translate?.underWay == true -> Way.TRANSLATE
    review?.underWay == true -> Way.REVIEW
    bridge.underWay -> Way.BRIDGE
    else -> Way.FREE
}

/**
 * The other ways to play, one group under today's word and its calendar (PLANNING.md §7.11): a row
 * each, its name and the line that says what it is, or how its game under way stands; a touch
 * opens it in place, on its choices and its buttons, and closes the one that was open, so the page
 * stays short and today's word stays its one thing to do. Free play at a level, the Ladder at it,
 * Several grids; Translate, where the game language is not the interface's, and Review, once the
 * notebook holds its words; Bridge, in the languages chosen.
 */
@Composable
private fun OtherWays(
    state: HomeUiState,
    onLevel: (Level) -> Unit,
    onLetters: (Int) -> Unit,
    onPlayFree: () -> Unit,
    onNewFree: () -> Unit,
    onLadder: () -> Unit,
    onNewLadder: () -> Unit,
    onGrids: () -> Unit,
    onNewGrids: (Int) -> Unit,
    onTranslate: () -> Unit,
    onReview: () -> Unit,
    onBridge: () -> Unit,
    onBridgeLanguage: (Language) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Saveable, so a way opened is still open on the way back from its game.
    var open by rememberSaveable { mutableStateOf<Way?>(state.wayToOpen()) }
    val toggle = { way: Way -> open = if (open == way) null else way }
    Column(modifier.fillMaxWidth()) {
        Eyebrow(
            stringResource(R.string.home_ways_eyebrow),
            textAlign = TextAlign.Start,
            modifier = Modifier
                .padding(start = 20.dp, bottom = 8.dp)
                .semantics { heading() },
        )
        Column(
            Modifier
                .fillMaxWidth()
                .clip(GroupShape)
                .background(MaterialTheme.colorScheme.surfaceContainer),
        ) {
            FreeWay(state, open == Way.FREE, { toggle(Way.FREE) }, onLevel, onLetters, onPlayFree, onNewFree)
            WayDivider()
            LadderWay(state.ladder, open == Way.LADDER, { toggle(Way.LADDER) }, onLadder, onNewLadder)
            WayDivider()
            GridsWay(state.grids, open == Way.GRIDS, { toggle(Way.GRIDS) }, onGrids, onNewGrids)
            state.translate?.let {
                WayDivider()
                TranslateWay(state.gameLanguage, it, open == Way.TRANSLATE, { toggle(Way.TRANSLATE) }, onTranslate)
            }
            state.review?.let {
                WayDivider()
                ReviewWay(it, open == Way.REVIEW, { toggle(Way.REVIEW) }, onReview)
            }
            WayDivider()
            BridgeWay(state.bridge, open == Way.BRIDGE, { toggle(Way.BRIDGE) }, onBridge, onBridgeLanguage)
        }
    }
}

/** The hairline between two ways, inset to their words. */
@Composable
private fun WayDivider() {
    HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = MaterialTheme.colorScheme.outlineVariant)
}

/**
 * A way to play, as a row of the group: its [title], its [line], and a chevron that turns as it
 * opens on [content], its choices and its buttons. The whole row is the touch, and tells TalkBack
 * whether it is open. A way with nothing to press ([onToggle] null) is its words alone.
 */
@Composable
private fun WayRow(
    tag: String,
    title: String,
    line: String,
    open: Boolean,
    onToggle: (() -> Unit)?,
    lineTag: String? = null,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    val reduced = reducedMotion()
    val turn by animateFloatAsState(if (open) -90f else 90f, ThatsTheWordMotion.spatialFast(reduced), label = "turn")
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .then(
                    if (onToggle != null) {
                        Modifier
                            .clickable(role = Role.Button, onClick = onToggle)
                            .semantics {
                                if (open) {
                                    collapse {
                                        onToggle()
                                        true
                                    }
                                } else {
                                    expand {
                                        onToggle()
                                        true
                                    }
                                }
                            }
                    } else {
                        Modifier.semantics(mergeDescendants = true) {}
                    },
                )
                .testTag(tag)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodyMedium.balanced(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = if (lineTag != null) Modifier.testTag(lineTag) else Modifier,
                )
            }
            if (onToggle != null) {
                Spacer(Modifier.width(16.dp))
                Icon(
                    GameIcons.Next,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer { rotationZ = turn },
                )
            }
        }
        AnimatedVisibility(
            visible = open && onToggle != null,
            enter = ThatsTheWordMotion.enter(reduced),
            exit = ThatsTheWordMotion.exit(reduced),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content,
            )
        }
    }
}

/** A way's first button: the game it plays or takes up. */
@Composable
private fun WayButton(text: String, tag: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = inkButtonColors(),
        modifier = Modifier
            .heightIn(min = 56.dp)
            .testTag(tag),
    ) {
        Text(text = text, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
    }
}

/** A way's second button, outlined: the game under way is the first offer; leaving it is the second. */
@Composable
private fun WaySecondButton(text: String, tag: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(tag),
    ) {
        Text(text = text, textAlign = TextAlign.Center)
    }
}

/**
 * Free play (VISION §8, §9): the level of the game language, chosen among four, the letters of its
 * words, any of four lengths (PLANNING.md §4.7, §7.14), and a word to play. A word under way is
 * taken up; or left for a new one at the level chosen (PLANNING.md §4.7; the owner, §15,
 * 13 Nov 2026): a word tried opens with the question, over its rows, since it then counts as
 * missed.
 */
@Composable
private fun FreeWay(
    state: HomeUiState,
    open: Boolean,
    onToggle: () -> Unit,
    onLevel: (Level) -> Unit,
    onLetters: (Int) -> Unit,
    onPlay: () -> Unit,
    onNew: () -> Unit,
) {
    val underWay = state.freeUnderWay
    val line = when {
        underWay == null -> stringResource(R.string.home_free_line)

        underWay.attemptsUsed == 0 ->
            stringResource(R.string.home_free_under_way, stringResource(levelName(underWay.level)))

        else -> pluralStringResource(
            R.plurals.home_free_under_way_tried,
            underWay.attemptsUsed,
            stringResource(levelName(underWay.level)),
            underWay.attemptsUsed,
            underWay.attempts,
        )
    }
    WayRow(
        tag = HomeTags.FREE,
        title = stringResource(
            if (state.hardStanding.free) R.string.home_free_eyebrow_hard else R.string.home_free_eyebrow,
        ),
        line = line,
        open = open,
        onToggle = onToggle,
        lineTag = if (underWay != null) HomeTags.FREE_UNDER_WAY else null,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .selectableGroup(),
        ) {
            Level.entries.forEach { level ->
                LevelRow(level, selected = level == state.level, onClick = { onLevel(level) })
            }
        }
        Spacer(Modifier.height(16.dp))
        LettersChoice(
            grids = remember { FreePlay.LENGTHS.map { GridShape(it, FreePlay.attempts(it)) } },
            chosen = state.letters,
            label = { lettersGrid(it) },
            onToggle = onLetters,
            tag = HomeTags::letters,
        )
        Spacer(Modifier.height(12.dp))
        // What the two choices above come to, said before the button that plays it.
        Text(
            text = lettersLine(state.letters, state.freeWords),
            style = MaterialTheme.typography.bodyMedium.balanced(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag(HomeTags.LETTERS_LINE),
        )
        Spacer(Modifier.height(16.dp))
        WayButton(
            stringResource(if (underWay != null) R.string.home_free_take_up else R.string.home_free_play),
            HomeTags.PLAY_FREE,
            onPlay,
        )
        if (underWay != null) {
            Spacer(Modifier.height(8.dp))
            WaySecondButton(
                stringResource(R.string.home_free_new, stringResource(levelName(state.level))),
                HomeTags.NEW_FREE,
                onNew,
            )
        }
    }
}

/**
 * The Ladder (VISION §8, PLANNING.md §4.13): five words at free play's level on one pool of
 * attempts, each found the next one's first row. A ladder under way says its rung and its pool,
 * and is taken up; or left for a new one, asked first once it is tried, as a free word.
 */
@Composable
private fun LadderWay(
    standing: LadderStanding,
    open: Boolean,
    onToggle: () -> Unit,
    onPlay: () -> Unit,
    onNew: () -> Unit,
) {
    val begun = standing.underWay && standing.begun
    WayRow(
        tag = HomeTags.LADDER,
        title = stringResource(R.string.home_ladder_eyebrow),
        line = if (begun) {
            pluralStringResource(
                R.plurals.home_ladder_under_way,
                standing.poolLeft,
                standing.rung,
                LadderPlay.RUNGS,
                standing.poolLeft,
            )
        } else {
            pluralStringResource(R.plurals.home_ladder_line, LadderPlay.POOL, LadderPlay.RUNGS, LadderPlay.POOL)
        },
        open = open,
        onToggle = onToggle,
        lineTag = if (begun) HomeTags.LADDER_UNDER_WAY else null,
    ) {
        WayButton(
            stringResource(if (standing.underWay) R.string.home_ladder_take_up else R.string.home_ladder_play),
            HomeTags.PLAY_LADDER,
            onPlay,
        )
        if (begun) {
            Spacer(Modifier.height(8.dp))
            WaySecondButton(stringResource(R.string.home_ladder_new), HomeTags.NEW_LADDER, onNew)
        }
    }
}

/**
 * Several grids (VISION §8, PLANNING.md §4.14): one word typed, played in two grids or in four, the
 * count chosen here. A set under way says its grids found and the attempts left, and is taken up;
 * or left for a new one of either count, asked first once it is tried, as a free word.
 */
@Composable
private fun GridsWay(
    standing: GridsStanding,
    open: Boolean,
    onToggle: () -> Unit,
    onTakeUp: () -> Unit,
    onNew: (Int) -> Unit,
) {
    val begun = standing.underWay && standing.begun
    WayRow(
        tag = HomeTags.GRIDS,
        title = stringResource(R.string.home_grids_eyebrow),
        line = if (begun) {
            pluralStringResource(
                R.plurals.home_grids_under_way,
                standing.attemptsLeft,
                standing.found,
                standing.count,
                standing.attemptsLeft,
            )
        } else {
            stringResource(R.string.home_grids_line)
        },
        open = open,
        onToggle = onToggle,
        lineTag = if (begun) HomeTags.GRIDS_UNDER_WAY else null,
    ) {
        if (begun) {
            WayButton(stringResource(R.string.home_grids_take_up), HomeTags.TAKE_UP_GRIDS, onTakeUp)
            Spacer(Modifier.height(8.dp))
        }
        // The two counts side by side, one under the other when the text is large.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            GridsPlay.COUNTS.forEach { count ->
                val label = stringResource(gridsLabel(count, new = begun))
                if (begun) {
                    WaySecondButton(label, HomeTags.playGrids(count)) { onNew(count) }
                } else {
                    WayButton(label, HomeTags.playGrids(count)) { onNew(count) }
                }
            }
        }
    }
}

private fun gridsLabel(count: Int, new: Boolean): Int = when (count) {
    GameMode.Grids.TWO -> if (new) R.string.home_grids_new_two else R.string.home_grids_two
    else -> if (new) R.string.home_grids_new_four else R.string.home_grids_four
}

/**
 * Translate (VISION §8, PLANNING.md §4.10), only where the game language is not the interface's: a
 * word in the interface's language, to find in the game language, at free play's level, in four
 * attempts. A word under way is taken up; it is never left for another.
 */
@Composable
private fun TranslateWay(
    language: Language,
    standing: TranslateStanding,
    open: Boolean,
    onToggle: () -> Unit,
    onPlay: () -> Unit,
) {
    WayRow(
        tag = HomeTags.TRANSLATE,
        title = stringResource(R.string.home_translate_eyebrow),
        line = if (standing.underWay && standing.attemptsUsed > 0) {
            pluralStringResource(
                R.plurals.home_translate_under_way,
                standing.attemptsUsed,
                standing.attemptsUsed,
                standing.attempts,
            )
        } else {
            stringResource(translateLine(language))
        },
        open = open,
        onToggle = onToggle,
    ) {
        WayButton(
            stringResource(if (standing.underWay) R.string.home_free_take_up else R.string.home_translate_play),
            HomeTags.PLAY_TRANSLATE,
            onPlay,
        )
    }
}

/**
 * Review (VISION §8, PLANNING.md §4.11): how many of the game language's words come back today,
 * and the way in; when none does, the day the next comes back, and nothing to open (nothing to
 * press).
 */
@Composable
private fun ReviewWay(standing: ReviewStanding, open: Boolean, onToggle: () -> Unit, onReview: () -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val line = when {
        standing.due > 0 -> pluralStringResource(R.plurals.home_review_due, standing.due, standing.due)

        standing.next != null -> stringResource(
            R.string.home_review_none_until,
            DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEEdMMMM"), locale)
                .format(standing.next),
        )

        else -> stringResource(R.string.home_review_none)
    }
    val playable = standing.due > 0 || standing.underWay
    WayRow(
        tag = HomeTags.REVIEW,
        title = stringResource(R.string.home_review_eyebrow),
        line = line,
        open = open,
        onToggle = if (playable) onToggle else null,
    ) {
        WayButton(
            stringResource(if (standing.underWay) R.string.home_free_take_up else R.string.home_review_play),
            HomeTags.PLAY_REVIEW,
            onReview,
        )
    }
}

/**
 * Bridge (VISION §8, PLANNING.md §4.12): one meaning, a word in each of the languages chosen here,
 * two or three (a language is turned off only while three are on); a Bridge under way says how many
 * of its words are found, and is taken up.
 */
@Composable
private fun BridgeWay(
    standing: BridgeStanding,
    open: Boolean,
    onToggle: () -> Unit,
    onPlay: () -> Unit,
    onLanguage: (Language) -> Unit,
) {
    WayRow(
        tag = HomeTags.BRIDGE,
        title = stringResource(R.string.home_bridge_eyebrow),
        line = if (standing.underWay) {
            pluralStringResource(R.plurals.home_bridge_under_way, standing.found, standing.found, standing.grids)
        } else {
            stringResource(R.string.home_bridge_line)
        },
        open = open,
        onToggle = onToggle,
    ) {
        // Wrapped, not cut, at a large text size.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Language.entries.forEach { language ->
                val on = language in standing.languages
                FilterChip(
                    selected = on,
                    // The last two stay: a Bridge needs two languages.
                    enabled = !on || standing.languages.size > 2,
                    onClick = { onLanguage(language) },
                    label = { Text(stringResource(languageName(language))) },
                    // Chosen says so by a shape too, not by its colour alone.
                    leadingIcon = if (on) {
                        { Icon(GameIcons.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    } else {
                        null
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag(HomeTags.bridgeLanguage(language)),
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        WayButton(
            stringResource(if (standing.underWay) R.string.home_bridge_take_up else R.string.home_bridge_play),
            HomeTags.PLAY_BRIDGE,
            onPlay,
        )
    }
}

@StringRes
private fun translateLine(language: Language): Int = when (language) {
    Language.ITALIAN -> R.string.home_translate_line_it
    Language.ENGLISH -> R.string.home_translate_line_en
    Language.SPANISH -> R.string.home_translate_line_es
}

@Composable
private fun LevelRow(level: Level, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(16.dp))
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.size(16.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(levelName(level)), style = MaterialTheme.typography.titleSmall)
            Text(
                text = stringResource(levelLine(level)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** A small grid for TalkBack: «Four letters, seven attempts», the numbers in words, the capital drawn. */
@Composable
private fun lettersGrid(grid: GridShape): String {
    val locale = LocalConfiguration.current.locales[0]
    return stringResource(R.string.home_letters_grid, numberWord(grid.across), numberWord(grid.down))
        .replaceFirstChar { it.titlecase(locale) }
}

/**
 * The line under the grids: the letters chosen, as a stretch when three or more stand in a row and
 * one by one otherwise ([FreePlay.stretch]), then how many [words] the level holds of them.
 */
@Composable
private fun lettersLine(letters: Set<Int>, words: Int): String {
    val stretch = FreePlay.stretch(letters)
    val names = FreePlay.letters(letters).map { numberWord(it) }
    val said = when {
        stretch != null ->
            stringResource(R.string.home_letters_words_stretch, numberWord(stretch.first), numberWord(stretch.last))

        names.size == 1 -> stringResource(R.string.home_letters_words, names[0])

        names.size == 2 -> stringResource(R.string.home_letters_words_two, names[0], names[1])

        else -> stringResource(R.string.home_letters_words_three, names[0], names[1], names[2])
    }
    if (words <= 0) return said
    val locale = LocalConfiguration.current.locales[0]
    val count = remember(words, locale) { NumberFormat.getIntegerInstance(locale).format(words) }
    return said + " " + stringResource(R.string.home_letters_count, count)
}

/** A length or its attempts in words, as a sentence says them; a number the game has no word for, in figures. */
@Composable
private fun numberWord(number: Int): String = when (number) {
    4 -> stringResource(R.string.home_letters_four)
    5 -> stringResource(R.string.home_letters_five)
    6 -> stringResource(R.string.home_letters_six)
    7 -> stringResource(R.string.home_letters_seven)
    else -> number.toString()
}

@StringRes
private fun levelName(level: Level): Int = when (level) {
    Level.BASE -> R.string.home_level_base
    Level.INTERMEDIATE -> R.string.home_level_intermediate
    Level.ADVANCED -> R.string.home_level_advanced
    Level.COMPLETE -> R.string.home_level_complete
}

@StringRes
private fun levelLine(level: Level): Int = when (level) {
    Level.BASE -> R.string.home_level_base_line
    Level.INTERMEDIATE -> R.string.home_level_intermediate_line
    Level.ADVANCED -> R.string.home_level_advanced_line
    Level.COMPLETE -> R.string.home_level_complete_line
}

/**
 * The notebook (VISION §9): how many words it holds, and the way in, the whole row one touch.
 * Drawn once it holds one: a notebook with nothing in it has nothing to say yet.
 */
@Composable
private fun NotebookRow(size: Int, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(GroupShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(
                onClickLabel = stringResource(R.string.home_notebook_open),
                role = Role.Button,
                onClick = onOpen,
            )
            .testTag(HomeTags.NOTEBOOK)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(text = stringResource(R.string.home_notebook_eyebrow), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(2.dp))
            Text(
                text = pluralStringResource(R.plurals.home_notebook_line, size, size),
                style = MaterialTheme.typography.bodyMedium.balanced(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(16.dp))
        Icon(
            GameIcons.Next,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
    }
}

/** What the tests find the page's parts by. */
object HomeTags {
    const val PAGE = "home_page"
    const val SETTINGS = "home_settings"
    const val TODAY = "home_today"
    const val PLAY_TODAY = "home_play_today"
    const val FREE = "home_free"
    const val PLAY_FREE = "home_play_free"
    const val FREE_UNDER_WAY = "home_free_under_way"
    const val NEW_FREE = "home_new_free"
    const val LETTERS_LINE = "home_letters_line"

    /** The small grid of free play's words of [length] letters. */
    fun letters(length: Int): String = "home_letters_$length"
    const val TRANSLATE = "home_translate"
    const val PLAY_TRANSLATE = "home_play_translate"
    const val REVIEW = "home_review"
    const val PLAY_REVIEW = "home_play_review"
    const val BRIDGE = "home_bridge"
    const val PLAY_BRIDGE = "home_play_bridge"
    const val LADDER = "home_ladder"
    const val LADDER_UNDER_WAY = "home_ladder_under_way"
    const val PLAY_LADDER = "home_play_ladder"
    const val NEW_LADDER = "home_new_ladder"
    const val GRIDS = "home_grids"
    const val GRIDS_UNDER_WAY = "home_grids_under_way"
    const val TAKE_UP_GRIDS = "home_take_up_grids"

    /** The button that starts a set of [count] grids, new or first. */
    fun playGrids(count: Int): String = "home_play_grids_$count"

    fun bridgeLanguage(language: Language) = "home_bridge_${language.tag}"
    const val MONTH = "home_month"
    const val NOTEBOOK = "home_notebook"
    const val OPEN_PROGRESS = "home_open_progress"

    fun language(language: Language) = "home_language_${language.tag}"

    fun day(date: LocalDate) = "home_day_$date"
}

private val SECTION_GAP = 16.dp
private val ChoiceShape = RoundedCornerShape(20.dp)
private val TODAY_TILE = 48.dp
private val TODAY_TILE_GAP = 6.dp

/** The tiles fill once the card has arrived. */
private const val TILES_DELAY_MILLIS = 350L
