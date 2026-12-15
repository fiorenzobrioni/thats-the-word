package com.callbackdev.thatstheword.feature.game

import androidx.compose.runtime.Immutable
import com.callbackdev.thatstheword.core.domain.game.GridSet
import com.callbackdev.thatstheword.core.domain.words.Alphabet
import com.callbackdev.thatstheword.core.domain.words.Lexicon
import com.callbackdev.thatstheword.core.domain.words.meaning
import com.callbackdev.thatstheword.core.model.GameMode
import com.callbackdev.thatstheword.core.model.GameState
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Letter
import com.callbackdev.thatstheword.core.model.Mark
import com.callbackdev.thatstheword.core.model.Milestone
import com.callbackdev.thatstheword.core.model.NotebookEntry
import com.callbackdev.thatstheword.core.model.Word
import java.util.Locale

/**
 * One grid of a set as the page draws it (PLANNING.md §4.14): its rows, where it stands, and the
 * word it took to find it; its word as written and explained once the set is over.
 */
@Immutable
data class GridUi(
    val rows: List<RowUi>,
    val state: GameState,
    val foundOn: Int?,
    val solution: String,
    val solutionWritten: String,
    val meaning: MeaningUi? = null,
    val kept: Boolean = false,
) {
    val found: Boolean get() = state == GameState.WON
}

/**
 * A set of Several grids on screen (PLANNING.md §4.14), all of it, from the set alone: drawn from
 * this, so a test draws any moment of a set without a database.
 *
 * @property keyMarks each key's mark in each grid, in the grids' order (null where nothing is known,
 *   or the grid is found); a key not in the map is a letter not yet tried.
 * @property sunk the keys whose letter is in no grid still open.
 * @property tip whether the line that says how a set is played is shown: once, on a first set.
 */
@Immutable
data class GridsUiState(
    val language: Language,
    val mode: GameMode.Grids,
    val length: Int,
    val attempts: Int,
    val grids: List<GridUi>,
    val typed: List<Char>,
    val keyboard: List<List<KeyUi>>,
    val keyMarks: Map<Char, List<Mark?>>,
    val sunk: Set<Char>,
    val refusal: RefusalUi?,
    val attemptsUsed: Int,
    val over: Boolean,
    val conceded: Boolean = false,
    val milestones: List<Milestone> = emptyList(),
    val tip: Boolean = false,
    /** Whether the meanings are the word's own language's definitions: no translation to give. */
    val sameLanguage: Boolean = true,
) {
    val count: Int get() = grids.size

    val found: Int get() = grids.count { it.found }

    val won: Boolean get() = found == count

    val attemptsLeft: Int get() = attempts - attemptsUsed

    /** The grids' pairs, as the page lays them out: two side by side, four in two rows of two. */
    val pairs: List<List<Int>> get() = grids.indices.chunked(2)

    companion object {
        /**
         * The page of [set]. [lexicon] gives the written forms and the meanings, read in
         * [interfaceLanguage] once the set is over; [notebook] is the language's words in the
         * notebook, [milestones] those the set reached while the page was open.
         */
        fun of(
            set: GridSet,
            typed: List<Letter>,
            refusal: RefusalUi?,
            lexicon: Lexicon,
            interfaceLanguage: Language,
            notebook: Map<Word, NotebookEntry> = emptyMap(),
            milestones: List<Milestone> = emptyList(),
            tip: Boolean = false,
        ): GridsUiState {
            val first = set.grids.first().setup
            val language = first.language
            val alphabet = Alphabet.of(language)
            val locale = Locale.forLanguageTag(language.tag)
            fun capital(letter: Letter) = alphabet.keyChar(letter).toString().uppercase(locale).single()
            val keys = GameUiState.keyboardOf(language).flatten()
            val marks = keys.associate { key -> key.char to set.marks(key.letter) }
                .filterValues { grid -> grid.any { it != null } }
            return GridsUiState(
                language = language,
                mode = set.mode,
                length = first.length,
                attempts = set.attempts,
                grids = set.grids.mapIndexed { i, game ->
                    val solution = game.setup.solution
                    GridUi(
                        rows = game.guesses.map { RowUi(GameUiState.capitals(it.word, language), it.marks) },
                        state = game.state,
                        foundOn = set.foundOn[i],
                        solution = GameUiState.capitals(solution, language).joinToString(""),
                        solutionWritten = lexicon.forms.solutionDisplay(solution),
                        // The meanings are read once the set is over: the end card is their only page.
                        meaning = if (set.over) MeaningUi.of(lexicon.meaning(solution, interfaceLanguage)) else null,
                        kept = notebook.containsKey(solution),
                    )
                },
                typed = typed.map(::capital),
                keyboard = GameUiState.keyboardOf(language),
                keyMarks = marks,
                sunk = keys.filter { set.sunk(it.letter) }.mapTo(HashSet()) { it.char },
                refusal = refusal,
                attemptsUsed = set.attemptsUsed,
                over = set.over,
                conceded = set.grids.any { it.conceded },
                milestones = milestones,
                tip = tip && !set.over,
                sameLanguage = language == interfaceLanguage,
            )
        }
    }
}
