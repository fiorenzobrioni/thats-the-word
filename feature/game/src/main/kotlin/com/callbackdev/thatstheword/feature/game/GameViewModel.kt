package com.callbackdev.thatstheword.feature.game

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.callbackdev.thatstheword.core.data.GameRepository
import com.callbackdev.thatstheword.core.data.InterfaceLanguage
import com.callbackdev.thatstheword.core.data.Lexicons
import com.callbackdev.thatstheword.core.data.NotebookRepository
import com.callbackdev.thatstheword.core.data.SavedGame
import com.callbackdev.thatstheword.core.data.SettingsRepository
import com.callbackdev.thatstheword.core.domain.game.BridgePlay
import com.callbackdev.thatstheword.core.domain.game.Game
import com.callbackdev.thatstheword.core.domain.game.GuidedLessons
import com.callbackdev.thatstheword.core.domain.game.LadderPlay
import com.callbackdev.thatstheword.core.domain.game.Lesson
import com.callbackdev.thatstheword.core.domain.game.Refusal
import com.callbackdev.thatstheword.core.domain.game.Submission
import com.callbackdev.thatstheword.core.domain.share.ShareText
import com.callbackdev.thatstheword.core.domain.words.Alphabet
import com.callbackdev.thatstheword.core.model.GameMode
import com.callbackdev.thatstheword.core.model.GameState
import com.callbackdev.thatstheword.core.model.HintKind
import com.callbackdev.thatstheword.core.model.Letter
import com.callbackdev.thatstheword.core.model.Milestone
import com.callbackdev.thatstheword.core.model.Word
import com.callbackdev.thatstheword.feature.game.share.ResultFacts
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * One game on screen (PLANNING.md §4.3, §7.3): the letters typed, the guesses submitted to the
 * domain's `Game`, every accepted move saved before the next can be made, a refusal said and
 * costing nothing. The game is the database's: taken up from its moves, wherever it was left.
 *
 * The letters typed and not yet submitted live in [SavedStateHandle], so a page the system took
 * away comes back with them; so do the guided game's lessons already said, so none is said twice.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel(assistedFactory = GameViewModel.Factory::class)
class GameViewModel @AssistedInject constructor(
    @Assisted private val gameId: Long,
    private val savedState: SavedStateHandle,
    private val games: GameRepository,
    private val lexicons: Lexicons,
    private val settings: SettingsRepository,
    private val interfaceLanguage: InterfaceLanguage,
    private val notebook: NotebookRepository,
) : ViewModel() {
    @AssistedFactory
    interface Factory {
        fun create(gameId: Long): GameViewModel
    }

    private val saved = MutableStateFlow<SavedGame?>(null)
    private val typed = MutableStateFlow(savedState.get<IntArray>(TYPED)?.map(::Letter) ?: emptyList())
    private val refusal = MutableStateFlow<RefusalUi?>(null)
    private var refusals = 0
    private val saving = Mutex()

    /** The milestones the game reached while the page was open: said once, on its end card. */
    private val reached = MutableStateFlow<List<Milestone>>(emptyList())

    /** The guided game's lessons said, and those said now (PLANNING.md §11 Phase 7). */
    private val said = savedState.get<IntArray>(SAID)?.mapTo(LinkedHashSet()) { Lesson.entries[it] } ?: LinkedHashSet()
    private val lessons = MutableStateFlow<List<Lesson>>(emptyList())

    /** The game language's words in the notebook, for the end card's marks. */
    private val kept = combine(saved.map { it?.game?.setup?.language }.distinctUntilChanged(), notebook.entries()) {
            language,
            entries,
        ->
        entries.filter { it.language == language }.associateBy { it.word }
    }

    /** The Bridge this grid is one of, its grids as they change (PLANNING.md §4.12); none for any other game. */
    private val bridge = saved.map { it?.bridge }.distinctUntilChanged().flatMapLatest { id ->
        if (id == null) {
            flowOf(null)
        } else {
            // Only a Bridge reads the words' files for it, off the main thread; any other game's page
            // keeps its state's order as it was.
            games.bridgeGrids(id).map { grids ->
                BridgeUi.of(gameId, grids.map { it.id to it.game }) { game ->
                    lexicons.of(game.setup.language, game.setup.length).forms.solutionDisplay(game.setup.solution)
                }
            }.flowOn(Dispatchers.Default)
        }
    }

    /** The Ladder this rung is one of, its rungs as saved (PLANNING.md §4.13); none for any other game. */
    private val ladderRungs: StateFlow<List<SavedGame>?> =
        saved.map { it?.ladder }.distinctUntilChanged().flatMapLatest { id ->
            if (id == null) flowOf(null) else games.ladderRungs(id)
        }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Whether this rung says what its row given is: the first rung given a row, once on this phone. */
    private val ladderTip = MutableStateFlow(savedState.get<Boolean>(LADDER_TIP) ?: false)

    private val ladder = combine(ladderRungs, ladderTip, ::LadderExtras)

    /**
     * The letters chosen in the game's language (PLANNING.md §4.7), for a game played at them; null
     * for any other. Read once, and written before the game is the page's, so that the page's first
     * state already knows whether its word opens by saying its length (§7.4): a flow of its own
     * could reach the state a moment after the game, and the first row would have been drawn.
     * Nothing on this page changes them.
     */
    @Volatile
    private var letters: Set<Int>? = null

    /** The interface's language, read once a page: the end card's meanings speak it. */
    private val speaks = interfaceLanguage.current()

    /**
     * A review's words still due today in its language (PLANNING.md §4.11), for the end card's
     * next one; none for any other game.
     */
    private val reviewsLeft = saved.map { it?.game?.setup }.distinctUntilChanged().flatMapLatest { setup ->
        // Only a review reads the notebook and the games for it; the words' files are read off the
        // main thread.
        if (setup?.mode != GameMode.Review) {
            flowOf(0)
        } else {
            combine(notebook.entries(), games.records()) { entries, records ->
                games.dueReviews(entries, records, setup.language, speaks).size
            }.flowOn(Dispatchers.Default)
        }
    }

    val state: StateFlow<GameUiState?> =
        combine(saved, typed, refusal, kept, combine(reached, lessons, reviewsLeft, bridge, ladder, ::Extras)) {
                saved,
                typed,
                refusal,
                kept,
                extras,
            ->
            val (reached, lessons, reviewsLeft, bridge, ladder) = extras
            saved?.let {
                GameUiState.of(
                    game = it.game,
                    typed = typed,
                    refusal = refusal,
                    lexicon = lexicons.of(it.game.setup.language, it.game.setup.length),
                    practice = it.practice,
                    interfaceLanguage = speaks,
                    notebook = kept,
                    milestones = reached,
                    lessons = lessons,
                    reviewsLeft = reviewsLeft,
                    bridge = bridge,
                    ladder = ladder.rungs?.let { rungs ->
                        LadderUi.of(it.id, rungs.map { r -> r.id to r.game }, it.game)
                    },
                    ladderTip = ladder.tip,
                    letters = letters,
                )
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Haptics on or off (the owner, PLANNING §15, Open 13: on, the phone's own setting followed). */
    val haptics: StateFlow<Boolean> = settings.settings.map { it.haptics }
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    /** Sound on or off (the same answer: on, silent whenever the phone is). */
    val sound: StateFlow<Boolean> = settings.settings.map { it.sound }
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    init {
        viewModelScope.launch {
            val loaded = games.load(gameId)
            loaded?.game?.takeIf { it.setup.mode == GameMode.Guided }?.let { game ->
                // A guided game taken up has taught what its rows showed already.
                say(GuidedLessons.taught(game).toList(), show = false)
                say(GuidedLessons.atStart(game, said))
            }
            if (loaded?.game?.given != null && savedState.get<Boolean>(LADDER_TIP) == null) {
                // The row given explained once, the first time one is given (the owner, PLANNING
                // §15, Open 31): kept for this page, never said on another.
                val tip = !settings.current().ladderTipSeen
                savedState[LADDER_TIP] = tip
                ladderTip.value = tip
                if (tip) settings.setLadderTipSeen()
            }
            letters = loaded?.game?.setup?.takeIf { it.mode.playedAtLetters }?.let { setup ->
                settings.current().lettersOf(setup.language)
            }
            saved.value = loaded
        }
    }

    /** Lessons said now (shown, unless [show] is false) and remembered as said. */
    private fun say(new: List<Lesson>, show: Boolean = true) {
        if (show) lessons.value = new
        said += new
        savedState[SAID] = said.map { it.ordinal }.toIntArray()
    }

    fun type(letter: Letter) {
        val game = saved.value?.game ?: return
        if (game.state.finished || typed.value.size >= game.setup.length) return
        setTyped(typed.value + letter)
    }

    /** A character from a hardware keyboard; false when it is not one of the game language's keys. */
    fun typeChar(char: Char): Boolean {
        val game = saved.value?.game ?: return false
        val letter = Alphabet.of(game.setup.language).letterOf(char) ?: return false
        type(letter)
        return true
    }

    fun delete() {
        if (typed.value.isEmpty()) return
        setTyped(typed.value.dropLast(1))
    }

    /** Enter: the letters typed submitted as a guess; refused with its reason, or accepted and saved. */
    fun submit() {
        val current = saved.value ?: return
        val game = current.game
        if (game.state.finished) return
        val word = Word.of(typed.value)
        val submission = if (word.length < game.setup.length) {
            Submission.Refused(Refusal.TooShort)
        } else {
            game.submit(word, lexicons.of(game.setup.language, game.setup.length).accepted)
        }
        val guided = game.setup.mode == GameMode.Guided
        when (submission) {
            is Submission.Refused -> {
                refusal.value = refusalOf(submission.reason, current)
                if (guided) GuidedLessons.afterRefusal(submission.reason, said).takeIf { it.isNotEmpty() }?.let(::say)
            }

            is Submission.Accepted -> {
                refusal.value = null
                setTyped(emptyList())
                if (guided) say(GuidedLessons.afterGuess(submission.game, said))
                play(current, submission.game)
            }
        }
    }

    /**
     * A hint taken (PLANNING.md §4.5): an attempt spent, the grid's last free row drawn as the
     * hint, saved like a guess. A hint not offered now (taken, or one attempt left) does nothing.
     */
    fun takeHint(kind: HintKind) {
        val current = saved.value ?: return
        if (kind !in current.game.hintsOffered) return
        refusal.value = null
        play(current, current.game.takeHint(kind))
    }

    /**
     * The free word left for a new one (PLANNING.md §4.7; the owner, §15, 13 Nov 2026), or the
     * Ladder's rung (§4.13): lost now, saved as any move that ends a game, so its end card says it,
     * with the milestones it reached. Only a game the domain lets go (a free word with a move made,
     * a ladder past its start); anything else is left as it is.
     */
    fun leave() {
        val current = saved.value ?: return
        val game = current.game
        if (game.state != GameState.PLAYING || !game.concedable) return
        typed.value = emptyList()
        savedState[TYPED] = IntArray(0)
        refusal.value = null
        play(current, game.concede())
    }

    /** The move made: on screen at once, saved before the next, its milestones kept for the end card. */
    private fun play(current: SavedGame, next: Game) {
        saved.value = current.copy(game = next)
        viewModelScope.launch {
            val milestones = saving.withLock { games.save(current.id, next) }
            if (milestones.isNotEmpty()) reached.value = reached.value + milestones
        }
    }

    /**
     * The end card's mark beside a word tried (the owner, PLANNING §15, Open 8): the word added to
     * the notebook, or, added by hand a moment ago, taken back. A word a game hid stays.
     */
    fun toggleNotebook(index: Int) {
        val game = saved.value?.game?.takeIf { it.state.finished } ?: return
        val word =
            game.guesses.map { it.word }.distinct().filter { it != game.setup.solution }.getOrNull(index) ?: return
        val language = game.setup.language
        val shown = state.value?.tried?.getOrNull(index) ?: return
        viewModelScope.launch {
            if (!shown.inNotebook) {
                val milestones = notebook.save(language, word)
                if (milestones.isNotEmpty()) reached.value = reached.value + milestones
            } else if (shown.removable) {
                notebook.unsave(language, word)
            }
        }
    }

    private var opening: Job? = null

    /**
     * What the end card offers next, started or taken up, its id handed to [onOpened]: the day
     * again as practice (PLANNING.md §4.6), or another free word at the game language's level
     * (PLANNING.md §4.7), or another word to translate (§4.10). Hard and the interface are read
     * now, for the new game.
     */
    fun next(onGuidedDone: () -> Unit = {}, onOpened: (Long) -> Unit) {
        val game = saved.value?.game?.takeIf { it.state.finished } ?: return
        if (game.setup.mode == GameMode.Guided) return onGuidedDone()
        if (opening?.isActive == true) return
        opening = viewModelScope.launch {
            val current = settings.current()
            val language = game.setup.language
            val id = when (val mode = game.setup.mode) {
                is GameMode.Daily -> games.practiceGame(language, mode.date, interfaceLanguage.current(), current.hard)

                is GameMode.Free -> games.freeGame(
                    language,
                    current.levelOf(language),
                    interfaceLanguage.current(),
                    current.hard,
                    letters = current.lettersOf(language),
                )

                is GameMode.Translate -> games.translateGame(
                    language,
                    current.levelOf(language),
                    interfaceLanguage.current(),
                    letters = current.lettersOf(language),
                ) ?: return@launch

                GameMode.Review -> games.reviewGame(language, interfaceLanguage.current()) ?: return@launch

                GameMode.Bridge -> state.value?.bridge?.nextGrid ?: games.bridgeGame(
                    BridgePlay.languagesOf(current.bridgeLanguages, current.gameLanguage, interfaceLanguage.current()),
                    interfaceLanguage.current(),
                    start = current.gameLanguage,
                ) ?: return@launch

                is GameMode.Ladder -> nextRung(game) ?: games.ladderGame(
                    language,
                    current.levelOf(language),
                    interfaceLanguage.current(),
                )

                GameMode.Guided, is GameMode.Grids -> return@launch
            }
            onOpened(id)
        }
    }

    /**
     * The rung after this one, once the move that found its word is saved (the next rung is
     * written in that move's transaction); null when the ladder does not climb on from here.
     */
    private suspend fun nextRung(game: Game): Long? {
        val ladder = saved.value?.ladder ?: return null
        saving.withLock {}
        val rungs = games.ladderRungs(ladder).first()
        val at = rungs.indexOfFirst { it.id == gameId }
        if (!LadderPlay.climbsOn(game, at + 1)) return null
        return rungs.getOrNull(at + 1)?.id
    }

    /** What the shared picture is drawn from (PLANNING.md §7.6), once the game is over; never a replay's. */
    fun resultFacts(): ResultFacts? {
        val current = saved.value?.takeIf { it.game.state.finished && !it.practice } ?: return null
        if (current.game.setup.mode !is GameMode.Ladder) return ResultFacts.of(current.game, current.startedOn)
        val climb = ladderClimb(current)?.takeIf { it.over } ?: return null
        // A ladder's date is the day it was started on, as a free word's.
        return ResultFacts.of(climb, ladderRungs.value?.firstOrNull()?.startedOn ?: current.startedOn)
    }

    /** The result as text, without the word (PLANNING.md §7.6), once the game is over; a Ladder's once it is. */
    fun shareText(labels: ShareText.Labels): String? {
        val current = saved.value?.takeIf { it.game.state.finished && !it.practice } ?: return null
        if (current.game.setup.mode !is GameMode.Ladder) return ShareText.of(current.game, labels)
        return ladderClimb(current)?.takeIf { it.over }?.let { ShareText.of(it, labels) }
    }

    private fun ladderClimb(current: SavedGame) =
        ladderRungs.value?.let { rungs -> LadderUi.climbOf(current.id, rungs.map { it.id to it.game }, current.game) }

    private fun refusalOf(reason: Refusal, current: SavedGame): RefusalUi {
        val letter = when (reason) {
            is Refusal.MustBeAt -> reason.letter
            is Refusal.MustContain -> reason.letter
            else -> null
        }
        val char = letter?.let { GameUiState.capitals(Word.of(listOf(it)), current.game.setup.language).single() }
        return RefusalUi(reason, char, ++refusals)
    }

    private fun setTyped(letters: List<Letter>) {
        typed.value = letters
        savedState[TYPED] = letters.map { it.index }.toIntArray()
    }

    /** What the page's state is drawn from besides the game: said once, a review's count, the Bridge, the Ladder. */
    private data class Extras(
        val reached: List<Milestone>,
        val lessons: List<Lesson>,
        val reviewsLeft: Int,
        val bridge: BridgeUi?,
        val ladder: LadderExtras,
    )

    private data class LadderExtras(val rungs: List<SavedGame>?, val tip: Boolean)

    /**
     * Whether a game of this mode is a word of the letters its language's player chose
     * (PLANNING.md §4.7): free play's, and Translate's, which follows them (§4.10). Any other mode
     * has a length of its own.
     */
    private val GameMode.playedAtLetters: Boolean get() = this is GameMode.Free || this is GameMode.Translate

    private companion object {
        const val TYPED = "typed"
        const val SAID = "lessons_said"
        const val LADDER_TIP = "ladder_tip"
    }
}
