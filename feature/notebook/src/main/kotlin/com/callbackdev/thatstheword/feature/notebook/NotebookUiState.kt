package com.callbackdev.thatstheword.feature.notebook

import androidx.compose.runtime.Immutable
import com.callbackdev.thatstheword.core.domain.notebook.Notebook
import com.callbackdev.thatstheword.core.domain.notebook.Review
import com.callbackdev.thatstheword.core.domain.words.Alphabet
import com.callbackdev.thatstheword.core.domain.words.Lexicon
import com.callbackdev.thatstheword.core.domain.words.meaning
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.NotebookEntry
import com.callbackdev.thatstheword.core.model.Word
import java.time.LocalDate

/** How a word met stands, drawn as the game draws a letter: found, missed, or kept by hand. */
enum class WordStanding {
    FOUND,
    MISSED,
    FOUND_AND_MISSED,
    KEPT,
}

/**
 * The notebook's second filter (PLANNING.md §11 Phase 14, Open 43 (d)): the words by how they were
 * met. A word is of every kind it has been: missed once and found since, it is still a word missed.
 */
enum class WordKind {
    MISSED,
    WITH_HINTS,
    KEPT_BY_HAND,
}

/** Where a word stands in its review (PLANNING.md §4.11), as its opened row says it. */
sealed interface WordReview {
    /** Due today or before: among the day's reviews, or held back to tomorrow by the day's limit. */
    data object Due : WordReview

    /** Back for review on [on]. */
    data class ComesBack(val on: LocalDate) : WordReview

    /** Learned: out of the review (PLANNING.md §4.11, Open 43 (b)). */
    data object Learned : WordReview
}

/**
 * A word of the notebook as its page shows it: as it is written, what it means in the interface's
 * language (read from the words' files, never copied: PLANNING.md §5), and what happened to it.
 *
 * @property id the word's language and key form: one entry a word and language.
 * @property review where it stands in its review, or null when it is not reviewed: a word of the
 *   interface's own language, or one with nothing to show (PLANNING.md §4.11).
 * @property takenOut taken out of the notebook a moment ago, its row kept in its place to bring it
 *   back (PLANNING.md §11 Phase 14).
 */
@Immutable
data class NotebookWordUi(
    val id: String,
    val language: Language,
    val written: String,
    val lemma: String?,
    val translations: String?,
    val meaning: String?,
    val partOfSpeech: String? = null,
    val standing: WordStanding,
    val withHints: Boolean,
    val timesMet: Int,
    val firstMet: LocalDate,
    val lastMet: LocalDate,
    val missed: Boolean = false,
    val keptByHand: Boolean = false,
    val review: WordReview? = null,
    val takenOut: Boolean = false,
) {
    /** What the search reads: the written forms and the translations. */
    internal val searchable: List<String> = listOfNotNull(written, translations)

    fun isOf(kind: WordKind): Boolean = when (kind) {
        WordKind.MISSED -> missed
        WordKind.WITH_HINTS -> withHints
        WordKind.KEPT_BY_HAND -> keptByHand
    }

    companion object {
        fun of(entry: NotebookEntry, lexicon: Lexicon, interfaceLanguage: Language, today: LocalDate): NotebookWordUi {
            val meaning = lexicon.meaning(entry.word, interfaceLanguage)
            val games = entry.solved + entry.missed
            return NotebookWordUi(
                id = idOf(entry.language, entry.word),
                language = entry.language,
                // A game's solution is its own written form (*città*); a word tried, every form its
                // letters can be (*pero, però*).
                written = if (games > 0) meaning.written.first() else meaning.written.joinToString(", "),
                lemma = meaning.lemma,
                translations = meaning.translations.takeIf { it.isNotEmpty() }?.joinToString(", "),
                meaning = meaning.meaning,
                partOfSpeech = meaning.partOfSpeech,
                standing = when {
                    games == 0 -> WordStanding.KEPT
                    entry.missed == 0 -> WordStanding.FOUND
                    entry.solved == 0 -> WordStanding.MISSED
                    else -> WordStanding.FOUND_AND_MISSED
                },
                withHints = entry.withHints > 0,
                timesMet = entry.timesMet,
                firstMet = entry.firstMet,
                lastMet = entry.lastMet,
                missed = entry.missed > 0,
                keptByHand = entry.savedByHand,
                review = reviewOf(entry, lexicon, interfaceLanguage, today),
            )
        }

        /** The id a word's row is known by: its language and its key form. */
        fun idOf(language: Language, word: Word): String = "${language.tag}:${Alphabet.of(language).keyForm(word)}"

        /** The language and the word of a row's [id], or null when it names none. */
        fun wordOf(id: String): Pair<Language, Word>? {
            val language = Language.ofTag(id.substringBefore(':')) ?: return null
            val word = Alphabet.of(language).parse(id.substringAfter(':')) ?: return null
            return language to word
        }

        // As the review reads them (Review.due): never in the interface's own language, never a word
        // with nothing to show.
        private fun reviewOf(
            entry: NotebookEntry,
            lexicon: Lexicon,
            interfaceLanguage: Language,
            today: LocalDate,
        ): WordReview? = when {
            entry.language == interfaceLanguage -> null
            Review.prompt(lexicon, entry.word, interfaceLanguage).empty -> null
            entry.learned -> WordReview.Learned
            entry.reviewDue.isAfter(today) -> WordReview.ComesBack(entry.reviewDue)
            else -> WordReview.Due
        }
    }
}

/**
 * A solution of the words' files that the notebook does not hold, found by the search beyond it
 * (PLANNING.md §11 Phase 14, Open 43 (f)): as it is written, and what it means in the interface's
 * language.
 */
@Immutable
data class DictionaryWordUi(
    val id: String,
    val language: Language,
    val written: String,
    val translations: String?,
    val meaning: String?,
) {
    companion object {
        fun of(language: Language, word: Word, lexicon: Lexicon, interfaceLanguage: Language): DictionaryWordUi {
            val meaning = lexicon.meaning(word, interfaceLanguage)
            return DictionaryWordUi(
                id = NotebookWordUi.idOf(language, word),
                language = language,
                written = meaning.written.first(),
                translations = meaning.translations.takeIf { it.isNotEmpty() }?.joinToString(", "),
                meaning = meaning.meaning,
            )
        }
    }
}

/**
 * A language's words to review today, as the notebook's top says them (PLANNING.md §11 Phase 14,
 * Open 43 (c)): [count] is at least one while a review is under way, as on the start page.
 */
@Immutable
data class ReviewDue(val language: Language, val count: Int)

/**
 * The notebook's page (VISION §9), all of it, from the words met, the search and the filters:
 * drawn from this alone, so a test draws any notebook without a database.
 *
 * @property total how many words the notebook holds, in every language.
 * @property languages the languages it holds words of, in the languages' order: the filter offers
 *   them when there are two or more.
 * @property filter the language shown, or null for every one.
 * @property kinds the kinds of word the second filter offers: those that hold some of the words
 *   shown and not all (a filter that changes nothing is not drawn), and the one chosen.
 * @property kind the kind shown, or null for every word.
 * @property reviews the languages shown with words to review today.
 * @property words the words that match, the latest met first.
 * @property dictionary the solutions the notebook does not hold that match the search, the closest
 *   first: only for a search of a few letters, with no kind chosen (a kind is the notebook's own).
 */
@Immutable
data class NotebookUiState(
    val total: Int,
    val languages: List<Language>,
    val filter: Language?,
    val query: String,
    val words: List<NotebookWordUi>,
    val kinds: List<WordKind> = emptyList(),
    val kind: WordKind? = null,
    val reviews: List<ReviewDue> = emptyList(),
    val dictionary: List<DictionaryWordUi> = emptyList(),
) {
    companion object {
        fun of(
            all: List<NotebookWordUi>,
            query: String,
            filter: Language?,
            kind: WordKind? = null,
            reviews: List<ReviewDue> = emptyList(),
            dictionary: List<DictionaryWordUi> = emptyList(),
        ): NotebookUiState {
            val languages = Language.entries.filter { language -> all.any { it.language == language } }
            val shown = filter?.takeIf { it in languages }
            val inLanguage = all.filter { shown == null || it.language == shown }
            val kept = inLanguage.filterNot { it.takenOut }
            val kinds = WordKind.entries.filter { each ->
                each == kind || kept.count { it.isOf(each) } in 1 until kept.size
            }
            return NotebookUiState(
                total = all.count { !it.takenOut },
                languages = languages,
                filter = shown,
                query = query,
                words = inLanguage.filter { (kind == null || it.isOf(kind)) && Notebook.matches(query, it.searchable) },
                kinds = kinds,
                kind = kind,
                reviews = reviews.filter { (shown == null || it.language == shown) && it.count > 0 },
                dictionary = if (kind ==
                    null
                ) {
                    dictionary.filter { shown == null || it.language == shown }
                } else {
                    emptyList()
                },
            )
        }
    }
}
