package com.callbackdev.thatstheword.core.domain.notebook

import com.callbackdev.thatstheword.core.domain.progress.GameRecord
import com.callbackdev.thatstheword.core.domain.words.Alphabet
import com.callbackdev.thatstheword.core.domain.words.Lexicon
import com.callbackdev.thatstheword.core.domain.words.meaning
import com.callbackdev.thatstheword.core.model.GameMode
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.NotebookEntry
import com.callbackdev.thatstheword.core.model.Word
import java.time.LocalDate

/**
 * What a review shows (PLANNING.md §4.11): the word's translations into the interface language,
 * none of which is the word itself, and its meaning there. A word with neither cannot be reviewed.
 */
data class ReviewPrompt(val translations: List<String>, val meaning: String?) {
    val empty: Boolean get() = translations.isEmpty() && meaning == null
}

/**
 * Review (VISION §8, PLANNING.md §4.11; the owner, PLANNING §15, 14 Dec 2026, Open 27): the
 * notebook's words in a language that is not the interface's come back at growing intervals, each
 * found again as Translate's words are, from what it means.
 *
 * A word enters at the first interval, due the day after it was met. A review won moves it one
 * interval on, a review missed sends it back to the first; a word met again in a counted game
 * moves the same way, by that game's result, and stays where it was when a hint found it. At most [DAILY_LIMIT] reviews a language a day, the
 * longest overdue first. A review is counted in no statistics and no streak, and writes nothing in
 * the notebook but its interval.
 *
 * A word found again at the last interval is **learned** (the owner, PLANNING §15, 20 Dec 2026,
 * Open 43 (b)): out of the review, kept in the notebook, until it is missed in a counted game, which
 * sends it back to the first interval. The player can say a word is known ([known]) and take it back
 * ([again]). Without it, every word would come back every 120 days for ever, and past about 2,400
 * words of a language the day's limit would never clear them.
 */
object Review {
    /** The intervals, in days (the owner's): after the last, the word stays at it. */
    val INTERVALS: List<Int> = listOf(1, 3, 7, 14, 30, 60, 120)

    const val DAILY_LIMIT = 20

    /**
     * [entry] after a review, or a counted game, that [won] or not, on [date]. Counted from the day
     * it was last met when that is later: a phone carried west can read a date behind it, and a
     * word must not come due before it was met.
     */
    fun after(entry: NotebookEntry, won: Boolean, date: LocalDate): NotebookEntry {
        val step = if (won) minOf(entry.reviewStep + 1, INTERVALS.lastIndex) else 0
        val from = maxOf(date, entry.lastMet)
        // Found at the last interval, or found while learned: learned. Missed: reviewed again.
        val learned = won && (entry.learned || entry.reviewStep == INTERVALS.lastIndex)
        return entry.copy(reviewStep = step, reviewDue = from.plusDays(INTERVALS[step].toLong()), learned = learned)
    }

    /** [entry] known by the player's word: out of the review, its interval kept as it was. */
    fun known(entry: NotebookEntry): NotebookEntry = entry.copy(learned = true)

    /** [entry] reviewed again, by the player's word: from the first interval, due on [today]. */
    fun again(entry: NotebookEntry, today: LocalDate): NotebookEntry =
        entry.copy(learned = false, reviewStep = 0, reviewDue = maxOf(today, entry.firstMet))

    /** What a review of [word] shows a player of [interfaceLanguage], from [lexicon], the word's language. */
    fun prompt(lexicon: Lexicon, word: Word, interfaceLanguage: Language): ReviewPrompt {
        val meaning = lexicon.meaning(word, interfaceLanguage)
        val alphabet = Alphabet.of(lexicon.language)
        return ReviewPrompt(
            // A translation that is the word itself (*radio*) would give it away.
            translations = meaning.translations.filter { alphabet.fold(it) != word },
            meaning = meaning.meaning,
        )
    }

    /**
     * [language]'s words due for review on [today], in the order they are offered: the longest
     * overdue first, then the earliest met. None when [language] is [interfaceLanguage]. [records]
     * are every game, so the reviews finished today count against the day's limit; [reviewable]
     * says whether a word has a prompt to show (see [prompt]) and the game's length.
     */
    fun due(
        entries: List<NotebookEntry>,
        records: List<GameRecord>,
        language: Language,
        interfaceLanguage: Language,
        today: LocalDate,
        reviewable: (Word) -> Boolean,
    ): List<Word> {
        val finishedToday = records.count {
            it.language == language && it.mode == GameMode.Review && it.state.finished && it.startedOn == today
        }
        val room = (DAILY_LIMIT - finishedToday).coerceAtLeast(0)
        return dueBeyondLimit(entries, language, interfaceLanguage, today, reviewable).take(room)
    }

    /**
     * How many of [language]'s words are due on [today] and held back by the day's limit ([due]
     * offers the rest): the words that come back tomorrow, once the day's reviews are done.
     */
    fun heldBack(
        entries: List<NotebookEntry>,
        records: List<GameRecord>,
        language: Language,
        interfaceLanguage: Language,
        today: LocalDate,
        reviewable: (Word) -> Boolean,
    ): Int = dueBeyondLimit(entries, language, interfaceLanguage, today, reviewable).size -
        due(entries, records, language, interfaceLanguage, today, reviewable).size

    /** Every word of [language] due on [today], in the order [due] offers them, before the day's limit. */
    private fun dueBeyondLimit(
        entries: List<NotebookEntry>,
        language: Language,
        interfaceLanguage: Language,
        today: LocalDate,
        reviewable: (Word) -> Boolean,
    ): List<Word> {
        if (language == interfaceLanguage) return emptyList()
        return entries.asSequence()
            .filter { it.language == language && !it.learned && !it.reviewDue.isAfter(today) }
            // The word last: two words met the same day come in the order of their letters, the same
            // order at every reading.
            .sortedWith(compareBy<NotebookEntry>({ it.reviewDue }, { it.firstMet }, { it.word.toString() }))
            .map { it.word }
            .filter(reviewable)
            .toList()
    }

    /**
     * The next date a word of [language] comes back after [due], today's words, were offered: tomorrow
     * when the day's limit holds some back, else the first date after [today]; null when none does.
     * A word with nothing to show ([reviewable] false) never comes back, so it is never waited for.
     */
    fun next(
        entries: List<NotebookEntry>,
        language: Language,
        today: LocalDate,
        reviewable: (Word) -> Boolean,
    ): LocalDate? {
        val its = entries.filter { it.language == language && !it.learned && reviewable(it.word) }
        if (its.any { !it.reviewDue.isAfter(today) }) return today.plusDays(1)
        return its.filter { it.reviewDue.isAfter(today) }.minOfOrNull { it.reviewDue }
    }
}
