package com.callbackdev.thatstheword.feature.home

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.callbackdev.thatstheword.core.data.DayTicker
import com.callbackdev.thatstheword.core.data.GameRepository
import com.callbackdev.thatstheword.core.data.InterfaceLanguage
import com.callbackdev.thatstheword.core.data.NewFree
import com.callbackdev.thatstheword.core.data.NotebookRepository
import com.callbackdev.thatstheword.core.data.SettingsRepository
import com.callbackdev.thatstheword.core.domain.daily.DailyCalendar
import com.callbackdev.thatstheword.core.domain.game.BridgePlay
import com.callbackdev.thatstheword.core.domain.game.GridsPlay
import com.callbackdev.thatstheword.core.model.GameMode
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Level
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Provider

/**
 * The start page (PLANNING.md §11 Phase 4): today's word in each language, the game language
 * changed in one touch, the streak, the calendar of the dailies, free play and Hard; and the games
 * they open, started or taken up; and the notebook, once it holds a word.
 *
 * The change of day is seen live by [DayTicker], collected only while the page is on screen
 * (`WhileSubscribed`): nothing runs while it is not (PLANNING.md §9). The calendar's month is kept
 * in [SavedStateHandle], so a page the system took away comes back on it.
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val games: GameRepository,
    private val interfaceLanguage: InterfaceLanguage,
    private val clock: Provider<Clock>,
    private val savedState: SavedStateHandle,
    ticker: DayTicker,
    notebook: NotebookRepository,
) : ViewModel() {
    private val month = savedState.getStateFlow<String?>(MONTH, null)

    val state: StateFlow<HomeUiState?> =
        combine(
            settings.settings,
            games.records(),
            ticker.dates,
            month,
            notebook.entries(),
        ) { settings, records, _, month, entries ->
            val speaks = interfaceLanguage.current()
            val language = settings.gameLanguage
            HomeUiState.of(
                settings = settings,
                records = records,
                calendar = DailyCalendar(clock.get()),
                month = month?.let(YearMonth::parse),
                scheduleLength = games.scheduleLength(language),
                notebookSize = entries.size,
                interfaceLanguage = speaks,
                review = ReviewStanding.of(
                    language = language,
                    interfaceLanguage = speaks,
                    entries = entries,
                    records = records,
                    due = games.dueReviews(entries, records, language, speaks),
                    today = LocalDate.now(clock.get()),
                    reviewable = games.reviewable(language, speaks),
                ),
                freeWords = games.freeWords(language, settings.levelOf(language), settings.lettersOf(language)),
            )
        }
            // The reviews and the words counted read the words' files: off the main thread.
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_AFTER_MILLIS), null)

    private var opening: Job? = null

    fun selectLanguage(language: Language) {
        viewModelScope.launch { settings.setGameLanguage(language) }
    }

    fun setLevel(level: Level) {
        viewModelScope.launch { settings.setLevel(settings.current().gameLanguage, level) }
    }

    /** A length of the game language's free words turned on or off (PLANNING.md §4.7): the last one on stays. */
    fun toggleLetters(length: Int) {
        viewModelScope.launch { settings.toggleLetters(settings.current().gameLanguage, length) }
    }

    fun showMonth(month: YearMonth) {
        savedState[MONTH] = month.toString()
    }

    /** The game language's daily of [date], started or taken up: today's, or one from the archive. */
    fun openDaily(date: LocalDate, onOpened: (Long) -> Unit) = open(onOpened) {
        val current = settings.current()
        games.dailyGame(current.gameLanguage, date, interfaceLanguage.current(), current.hard)
    }

    /** The game language's free game under way, or a new word at its level. */
    fun openFree(onOpened: (Long) -> Unit) = open(onOpened) { freeGame() }

    /**
     * A new free word at the chosen level (PLANNING.md §4.7; the owner, §15, 13 Nov 2026): drawn,
     * the word under way giving way if it was never tried; or, if it was, that word opened with the
     * question whether to leave it ([onAsk]), asked over its rows.
     */
    fun newFree(onOpened: (Long) -> Unit, onAsk: (Long) -> Unit) {
        if (opening?.isActive == true) return
        opening = viewModelScope.launch {
            val current = settings.current()
            when (
                val next = games.newFreeGame(
                    current.gameLanguage,
                    current.levelOf(current.gameLanguage),
                    interfaceLanguage.current(),
                    current.hard,
                    letters = current.lettersOf(current.gameLanguage),
                )
            ) {
                is NewFree.Drawn -> onOpened(next.id)
                is NewFree.Tried -> onAsk(next.id)
            }
        }
    }

    /**
     * The game language's ladder under way, at its rung, or a new one at free play's level
     * (PLANNING.md §4.13).
     */
    fun openLadder(onOpened: (Long) -> Unit) = open(onOpened) {
        val current = settings.current()
        games.ladderGame(current.gameLanguage, current.levelOf(current.gameLanguage), interfaceLanguage.current())
    }

    /**
     * A new ladder (PLANNING.md §4.13, as a new free word): started, the ladder under way giving way
     * if it was never tried; or, if it was, its rung opened with the question whether to leave it
     * ([onAsk]).
     */
    fun newLadder(onOpened: (Long) -> Unit, onAsk: (Long) -> Unit) {
        if (opening?.isActive == true) return
        opening = viewModelScope.launch {
            val current = settings.current()
            when (
                val next = games.newLadder(
                    current.gameLanguage,
                    current.levelOf(current.gameLanguage),
                    interfaceLanguage.current(),
                )
            ) {
                is NewFree.Drawn -> onOpened(next.id)
                is NewFree.Tried -> onAsk(next.id)
            }
        }
    }

    /** The game language's set of grids under way (PLANNING.md §4.14), taken up as it stands. */
    fun openGrids(onOpened: (Long) -> Unit) = open(onOpened) {
        val current = settings.current()
        games.gridSetGame(
            current.gameLanguage,
            // The count is the set's under way; were it gone, a set of two in its place.
            state.value?.grids?.count?.takeIf { it in GridsPlay.COUNTS } ?: GameMode.Grids.TWO,
            current.levelOf(current.gameLanguage),
            interfaceLanguage.current(),
        )
    }

    /**
     * A set of [count] grids asked for (PLANNING.md §4.14, as a new free word): a set never tried of
     * the same count is taken up; otherwise a new one is drawn, the set under way giving way if it
     * was never tried, or, if it was, opened with the question whether to leave it ([onAsk]).
     */
    fun newGrids(count: Int, onOpened: (Long) -> Unit, onAsk: (Long) -> Unit) {
        if (opening?.isActive == true) return
        val standing = state.value?.grids
        if (standing != null && standing.underWay && !standing.begun && standing.count == count) {
            openGrids(onOpened)
            return
        }
        opening = viewModelScope.launch {
            val current = settings.current()
            when (
                val next = games.newGridSet(
                    current.gameLanguage,
                    count,
                    current.levelOf(current.gameLanguage),
                    interfaceLanguage.current(),
                )
            ) {
                is NewFree.Drawn -> onOpened(next.id)
                is NewFree.Tried -> onAsk(next.id)
            }
        }
    }

    /**
     * The game language's Translate word under way, or a new one at free play's level and among free
     * play's letters (PLANNING.md §4.10); nothing when there is none to draw.
     */
    fun openTranslate(onOpened: (Long) -> Unit) {
        if (opening?.isActive == true) return
        opening = viewModelScope.launch {
            val current = settings.current()
            games.translateGame(
                current.gameLanguage,
                current.levelOf(current.gameLanguage),
                interfaceLanguage.current(),
                letters = current.lettersOf(current.gameLanguage),
            )
                ?.let(onOpened)
        }
    }

    /**
     * A Bridge's language turned on or off (PLANNING.md §4.12): two at least stay; a third is added or
     * taken away. Read and written in one edit, so two touches in a row both count.
     */
    fun toggleBridgeLanguage(language: Language) {
        viewModelScope.launch { settings.toggleBridgeLanguage(language) }
    }

    /** A Bridge under way, at its grid not finished, or a new one in the languages chosen (PLANNING.md §4.12). */
    fun openBridge(onOpened: (Long) -> Unit) {
        if (opening?.isActive == true) return
        opening = viewModelScope.launch {
            val current = settings.current()
            val speaks = interfaceLanguage.current()
            val languages = BridgePlay.languagesOf(current.bridgeLanguages, current.gameLanguage, speaks)
            games.bridgeGame(languages, speaks, start = current.gameLanguage)?.let(onOpened)
        }
    }

    /** The game language's review under way, or the first word due today (PLANNING.md §4.11). */
    fun openReview(onOpened: (Long) -> Unit) {
        if (opening?.isActive == true) return
        opening = viewModelScope.launch {
            games.reviewGame(settings.current().gameLanguage, interfaceLanguage.current())?.let(onOpened)
        }
    }

    private suspend fun freeGame(): Long {
        val current = settings.current()
        return games.freeGame(
            current.gameLanguage,
            current.levelOf(current.gameLanguage),
            interfaceLanguage.current(),
            current.hard,
            letters = current.lettersOf(current.gameLanguage),
        )
    }

    /** One game opened at a time: a second touch while the first is opening opens nothing more. */
    private fun open(onOpened: (Long) -> Unit, game: suspend () -> Long) {
        if (opening?.isActive == true) return
        opening = viewModelScope.launch { onOpened(game()) }
    }

    private companion object {
        const val MONTH = "month"

        /** A rotation keeps the state; a page left for longer lets its flows go. */
        const val STOP_AFTER_MILLIS = 5_000L
    }
}
