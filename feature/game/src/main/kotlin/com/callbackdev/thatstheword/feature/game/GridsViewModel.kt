package com.callbackdev.thatstheword.feature.game

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.callbackdev.thatstheword.core.data.GameRepository
import com.callbackdev.thatstheword.core.data.InterfaceLanguage
import com.callbackdev.thatstheword.core.data.Lexicons
import com.callbackdev.thatstheword.core.data.NotebookRepository
import com.callbackdev.thatstheword.core.data.SettingsRepository
import com.callbackdev.thatstheword.core.domain.game.GridSet
import com.callbackdev.thatstheword.core.domain.game.GridsSubmission
import com.callbackdev.thatstheword.core.domain.game.Refusal
import com.callbackdev.thatstheword.core.domain.share.ShareText
import com.callbackdev.thatstheword.core.domain.words.Alphabet
import com.callbackdev.thatstheword.core.model.Letter
import com.callbackdev.thatstheword.core.model.Milestone
import com.callbackdev.thatstheword.core.model.Word
import com.callbackdev.thatstheword.feature.game.share.ResultFacts
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate

/**
 * A set of Several grids on screen (PLANNING.md §4.14): the letters typed, each word submitted to the
 * domain's `GridSet` and played in every grid still open, every word accepted saved in one
 * transaction before the next, a refusal said once and costing nothing. The set is the database's:
 * taken up from its grids' moves, wherever it was left.
 *
 * The letters typed and not yet submitted live in [SavedStateHandle], so a page the system took
 * away comes back with them.
 */
@HiltViewModel(assistedFactory = GridsViewModel.Factory::class)
class GridsViewModel @AssistedInject constructor(
    @Assisted private val setId: Long,
    private val savedState: SavedStateHandle,
    private val games: GameRepository,
    private val lexicons: Lexicons,
    private val settings: SettingsRepository,
    private val interfaceLanguage: InterfaceLanguage,
    private val notebook: NotebookRepository,
) : ViewModel() {
    @AssistedFactory
    interface Factory {
        fun create(setId: Long): GridsViewModel
    }

    /** The set as it stands on screen, a word ahead of the saved one, with its grids' ids and the day it began. */
    private data class Shown(val ids: List<Long>, val set: GridSet, val startedOn: LocalDate)

    private val shown = MutableStateFlow<Shown?>(null)
    private val typed = MutableStateFlow(savedState.get<IntArray>(TYPED)?.map(::Letter) ?: emptyList())
    private val refusal = MutableStateFlow<RefusalUi?>(null)
    private var refusals = 0
    private val saving = Mutex()

    /** The milestones the set reached while the page was open: said once, on its end card. */
    private val reached = MutableStateFlow<List<Milestone>>(emptyList())

    /** Whether the line under the grids is said: a first set, once on this phone (PLANNING §15, Open 32). */
    private val tip = MutableStateFlow(savedState.get<Boolean>(TIP) ?: false)

    /** The game language's words in the notebook, for the end card's marks. */
    private val kept = combine(
        shown.map { it?.set?.grids?.first()?.setup?.language }.distinctUntilChanged(),
        notebook.entries(),
    ) { language, entries -> entries.filter { it.language == language }.associateBy { it.word } }

    /** The interface's language, read once a page: the end card's meanings speak it. */
    private val speaks = interfaceLanguage.current()

    val state: StateFlow<GridsUiState?> =
        combine(shown, typed, refusal, kept, combine(reached, tip, ::Pair)) { shown, typed, refusal, kept, said ->
            shown?.let {
                val first = it.set.grids.first().setup
                GridsUiState.of(
                    set = it.set,
                    typed = typed,
                    refusal = refusal,
                    lexicon = lexicons.of(first.language, first.length),
                    interfaceLanguage = speaks,
                    notebook = kept,
                    milestones = said.first,
                    tip = said.second,
                )
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Haptics on or off, as every game's page. */
    val haptics: StateFlow<Boolean> = settings.settings.map { it.haptics }
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val sound: StateFlow<Boolean> = settings.settings.map { it.sound }
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    init {
        viewModelScope.launch {
            val grids = games.gridSet(setId).first()
            if (grids.isEmpty()) return@launch
            val set = GridSet(grids.map { it.game })
            if (!set.over && savedState.get<Boolean>(TIP) == null) {
                // How a set is played, said under the first one (the owner, PLANNING §15, Open 32):
                // kept for this page, never said on another.
                val said = !settings.current().gridsTipSeen
                savedState[TIP] = said
                tip.value = said
                if (said) settings.setGridsTipSeen()
            }
            shown.value = Shown(grids.map { it.id }, set, grids.first().startedOn)
        }
    }

    fun type(letter: Letter) {
        val set = shown.value?.set ?: return
        if (set.over || typed.value.size >= set.grids.first().setup.length) return
        setTyped(typed.value + letter)
    }

    /** A character from a hardware keyboard; false when it is not one of the game language's keys. */
    fun typeChar(char: Char): Boolean {
        val set = shown.value?.set ?: return false
        val letter = Alphabet.of(set.grids.first().setup.language).letterOf(char) ?: return false
        type(letter)
        return true
    }

    fun delete() {
        if (typed.value.isEmpty()) return
        setTyped(typed.value.dropLast(1))
    }

    /** Enter: the letters typed played in every grid still open; refused once with its reason, or accepted and saved. */
    fun submit() {
        val current = shown.value ?: return
        val set = current.set
        if (set.over) return
        val setup = set.grids.first().setup
        val word = Word.of(typed.value)
        val submission = if (word.length < setup.length) {
            GridsSubmission.Refused(Refusal.TooShort)
        } else {
            set.submit(word, lexicons.of(setup.language, setup.length).accepted)
        }
        when (submission) {
            is GridsSubmission.Refused -> refusal.value = RefusalUi(submission.reason, null, ++refusals)

            is GridsSubmission.Accepted -> {
                refusal.value = null
                setTyped(emptyList())
                play(current, submission.set)
            }
        }
    }

    /**
     * The set left for a new one (PLANNING.md §4.14, as a free word, §4.7): every grid still open
     * lost now, saved as any word that ends the set, so its end card says it. Only a set under way
     * with a word tried; anything else is left as it is.
     */
    fun leave() {
        val current = shown.value ?: return
        if (!current.set.concedable) return
        setTyped(emptyList())
        refusal.value = null
        play(current, current.set.concede())
    }

    /** The word played: on screen at once, saved before the next, its milestones kept for the end card. */
    private fun play(current: Shown, next: GridSet) {
        shown.value = current.copy(set = next)
        viewModelScope.launch {
            val milestones = saving.withLock { games.saveSet(current.ids, next) }
            if (milestones.isNotEmpty()) reached.value = reached.value + milestones
        }
    }

    private var opening: Job? = null

    /** The end card's next set: as many grids again, at the game language's level now; its id handed to [onOpened]. */
    fun next(onOpened: (Long) -> Unit) {
        val set = shown.value?.set?.takeIf { it.over } ?: return
        if (opening?.isActive == true) return
        opening = viewModelScope.launch {
            // The set's last word saved first: a set under way is taken up, never drawn beside.
            saving.withLock {}
            val language = set.grids.first().setup.language
            val id = games.gridSetGame(
                language,
                set.count,
                settings.current().levelOf(language),
                interfaceLanguage.current(),
            )
            onOpened(id)
        }
    }

    /** What the shared picture is drawn from (PLANNING.md §7.6), once the set is over. */
    fun resultFacts(): ResultFacts? {
        val current = shown.value?.takeIf { it.set.over } ?: return null
        return ResultFacts.of(current.set, current.startedOn)
    }

    /** The result as text, without the words (PLANNING.md §7.6), once the set is over. */
    fun shareText(labels: ShareText.Labels): String? =
        shown.value?.set?.takeIf { it.over }?.let { ShareText.of(it, labels) }

    private fun setTyped(letters: List<Letter>) {
        typed.value = letters
        savedState[TYPED] = letters.map { it.index }.toIntArray()
    }

    private companion object {
        const val TYPED = "typed"
        const val TIP = "grids_tip"
    }
}
