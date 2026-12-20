package com.callbackdev.thatstheword.feature.notebook

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.callbackdev.thatstheword.core.data.Dictionaries
import com.callbackdev.thatstheword.core.data.GameRepository
import com.callbackdev.thatstheword.core.data.InterfaceLanguage
import com.callbackdev.thatstheword.core.data.Lexicons
import com.callbackdev.thatstheword.core.data.NotebookRepository
import com.callbackdev.thatstheword.core.domain.notebook.Dictionary
import com.callbackdev.thatstheword.core.domain.notebook.Notebook
import com.callbackdev.thatstheword.core.model.GameMode
import com.callbackdev.thatstheword.core.model.GameState
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.NotebookEntry
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Provider

/**
 * The notebook (VISION §9, PLANNING.md §11 Phases 5 and 14): the words met, each explained in the
 * interface's language, searched and filtered by language and by how they were met; a word taken out
 * and brought back; the words to review today. The meanings are read each time the notebook changes,
 * off the main thread; the search and the filters only filter them.
 *
 * The search and the filters live in [SavedStateHandle], so a page the system took away comes back
 * as it was. The words taken out are kept here only, while the page lives: «Undo» is the page's, not
 * a promise kept for ever. Collected while the page is seen (`WhileSubscribed`), nothing runs after.
 */
@HiltViewModel
class NotebookViewModel @Inject constructor(
    private val notebook: NotebookRepository,
    private val games: GameRepository,
    private val lexicons: Lexicons,
    private val dictionaries: Dictionaries,
    private val interfaceLanguage: InterfaceLanguage,
    private val clock: Provider<Clock>,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    private val query = savedState.getStateFlow(QUERY, "")
    private val filter = savedState.getStateFlow<String?>(FILTER, null)
    private val kind = savedState.getStateFlow<String?>(KIND, null)

    /** The words taken out from this page, by their ids, as they were: brought back by «Undo». */
    private val takenOut = MutableStateFlow<Map<String, NotebookEntry>>(emptyMap())

    private val entries = notebook.entries()

    private val words = combine(entries, takenOut) { entries, out ->
        val speaks = interfaceLanguage.current()
        val today = LocalDate.now(clock.get())
        fun ui(entry: NotebookEntry) =
            NotebookWordUi.of(entry, lexicons.of(entry.language, entry.word.length), speaks, today)
        val kept = entries.map(::ui)
        val ids = kept.mapTo(HashSet()) { it.id }
        val gone = out.filterKeys { it !in ids }.values
        if (gone.isEmpty()) {
            kept
        } else {
            // In the notebook's own order (the latest met first), so a word taken out keeps its place.
            (entries.map { it to ui(it) } + gone.map { it to ui(it).copy(takenOut = true) })
                .sortedWith(compareBy(ORDER) { it.first })
                .map { it.second }
        }
    }.flowOn(Dispatchers.Default)

    /** The words due today in each language reviewed, counted as the start page counts them. */
    private val reviews = combine(entries, games.records()) { entries, records ->
        val speaks = interfaceLanguage.current()
        Language.entries.filter { it != speaks }.map { language ->
            val due = games.dueReviews(entries, records, language, speaks).size
            val underWay = records.any {
                it.language == language && it.mode == GameMode.Review && it.state == GameState.PLAYING
            }
            ReviewDue(language, if (underWay) maxOf(due, 1) else due)
        }
    }.flowOn(Dispatchers.Default)

    private val choices = combine(query, filter, kind) { query, filter, kind ->
        Choices(
            query,
            filter?.let(Language::ofTag),
            kind?.let { name ->
                WordKind.entries.firstOrNull { it.name == name }
            },
        )
    }

    /**
     * The solutions the notebook does not hold that match the search (Open 43 (f)), read a moment
     * after the typing stops: the first search reads every solution once, and a key pressed
     * meanwhile starts it again.
     */
    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    private val dictionary = combine(choices.debounce(SEARCH_PAUSE_MILLIS), entries) { choices, entries ->
        choices to entries.mapTo(HashSet()) { NotebookWordUi.idOf(it.language, it.word) }
    }.mapLatest { (choices, held) ->
        if (choices.kind != null || Notebook.fold(choices.query).length < Dictionary.MIN_QUERY) {
            return@mapLatest emptyList()
        }
        val speaks = interfaceLanguage.current()
        dictionaries.of(speaks)
            .search(choices.query, choices.language) { language, word -> NotebookWordUi.idOf(language, word) in held }
            .map { (language, word) -> DictionaryWordUi.of(language, word, lexicons.of(language, word.length), speaks) }
    }.onStart { emit(emptyList()) }.flowOn(Dispatchers.Default)

    val state: StateFlow<NotebookUiState?> = combine(words, reviews, choices, dictionary) {
            words,
            reviews,
            choices,
            found,
        ->
        NotebookUiState.of(
            all = words,
            query = choices.query,
            filter = choices.language,
            kind = choices.kind,
            reviews = reviews,
            dictionary = found,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_AFTER_MILLIS), null)

    fun search(text: String) {
        savedState[QUERY] = text
    }

    fun showLanguage(language: Language?) {
        savedState[FILTER] = language?.tag
    }

    fun showKind(kind: WordKind?) {
        savedState[KIND] = kind?.name
    }

    /** The word of row [id] taken out of the notebook (PLANNING.md §11 Phase 14, Open 43 (a)). */
    fun takeOut(id: String) {
        val (language, word) = NotebookWordUi.wordOf(id) ?: return
        viewModelScope.launch {
            val entry = notebook.takeOut(language, word) ?: return@launch
            takenOut.update { it + (id to entry) }
        }
    }

    /** The word of row [id], taken out a moment ago, brought back as it was. */
    fun putBack(id: String) {
        val entry = takenOut.value[id] ?: return
        viewModelScope.launch {
            notebook.putBack(entry)
            takenOut.update { it - id }
        }
    }

    /** A solution found beyond the notebook added to it, by hand (Open 43 (f)). */
    fun add(id: String) {
        val (language, word) = NotebookWordUi.wordOf(id) ?: return
        viewModelScope.launch { notebook.save(language, word) }
    }

    /** The word of row [id] known, out of the review, or reviewed again (PLANNING.md §4.11, Open 43 (b)). */
    fun setKnown(id: String, known: Boolean) {
        val (language, word) = NotebookWordUi.wordOf(id) ?: return
        viewModelScope.launch { notebook.setKnown(language, word, known) }
    }

    private var opening: Job? = null

    /** [language]'s review under way, or its first word due today (PLANNING.md §4.11). */
    fun review(language: Language, onOpened: (Long) -> Unit) {
        if (opening?.isActive == true) return
        opening = viewModelScope.launch {
            games.reviewGame(language, interfaceLanguage.current())?.let(onOpened)
        }
    }

    /**
     * The page opened on [word] of [language] (the notebook card's door), once: a page the system
     * took away comes back with the player's own search, not the card's again.
     */
    fun openOn(language: Language, word: String?) {
        if (savedState.get<Boolean>(OPENED_ON) == true) return
        savedState[OPENED_ON] = true
        savedState[FILTER] = language.tag
        savedState[QUERY] = word.orEmpty()
    }

    private data class Choices(val query: String, val language: Language?, val kind: WordKind?)

    private companion object {
        const val SEARCH_PAUSE_MILLIS = 250L
        const val QUERY = "query"
        const val FILTER = "language"
        const val KIND = "kind"
        const val OPENED_ON = "opened_on"

        /** A rotation keeps the state; a page left for longer lets its flows go. */
        const val STOP_AFTER_MILLIS = 5_000L

        /** The notebook's order, as its query gives it: the latest met first. */
        val ORDER: Comparator<NotebookEntry> = compareByDescending<NotebookEntry> { it.lastMet }
            .thenByDescending { it.firstMet }
            .thenBy { NotebookWordUi.idOf(it.language, it.word).substringAfter(':') }
    }
}
