package com.callbackdev.thatstheword.feature.guide

import androidx.compose.runtime.Immutable
import com.callbackdev.thatstheword.core.domain.game.Feedback
import com.callbackdev.thatstheword.core.domain.share.ShareText
import com.callbackdev.thatstheword.core.domain.words.Alphabet
import com.callbackdev.thatstheword.core.model.GameSetup
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Mark
import com.callbackdev.thatstheword.core.model.Word
import java.util.Locale

/** A letter of an example as the game draws it: its capital, and its mark (null: not tried yet). */
@Immutable
data class SampleLetter(val letter: Char, val mark: Mark?)

/**
 * The guide's examples (PLANNING.md §7.10), in the interface's language: a word to find, a try,
 * a try with a letter twice, a Ladder's next word, and a short word with two tries one letter from
 * it, every one a word of the game (`GuideSamplesTest` reads them against the words' files). Their
 * marks are the engine's ([Feedback]), never written by hand, so the guide shows exactly what the
 * game would.
 */
@Immutable
class GuideSamples private constructor(
    private val alphabet: Alphabet,
    private val solution: Word,
    private val attempt: Word,
    private val twice: Word,
    private val next: Word,
    private val short: Word,
    private val neighbours: List<Word>,
    private val locale: Locale,
) {
    val solutionShown: String get() = shown(solution)
    val tryShown: String get() = shown(attempt)
    val twiceShown: String get() = shown(twice)

    val tryRow: List<SampleLetter> get() = row(attempt, solution)
    val twiceRow: List<SampleLetter> get() = row(twice, solution)

    /** A Ladder's rung found, and the next rung's row given: the same word, marked against the next. */
    val foundRow: List<SampleLetter> get() = row(solution, solution)
    val givenRow: List<SampleLetter> get() = row(solution, next)

    /** The short word to find, and the words one letter from it that were tried, in their order. */
    val shortShown: String get() = shown(short)
    val neighboursShown: List<String> get() = neighbours.map(::shown)

    /**
     * A short word's tries, each one letter from it: three letters in their place and one sunk, row
     * after row, the word no nearer. Why a word of four letters has a row more (PLANNING.md §4.7).
     */
    val neighbourRows: List<List<SampleLetter>> get() = neighbours.map { row(it, short) }

    /**
     * The keys the two tries touched, in the order they were first typed, each in its letter's best
     * mark so far: the keyboard's own rule ([Feedback.keyboard], PLANNING.md §4.2).
     */
    val keys: List<SampleLetter>
        get() {
            val tries = listOf(attempt, twice)
            val best = Feedback.keyboard(tries.map { Feedback.guess(solution, it) })
            return tries
                .flatMap { word -> shown(word).mapIndexed { i, c -> word[i] to c } }
                .distinctBy { (letter, _) -> letter }
                .map { (letter, c) -> SampleLetter(c, best[letter]) }
        }

    /**
     * The text the example would share, found on the third try (the two tries, then the word),
     * written by the domain ([ShareText.word]) as a player's result is: the symbols, never the word.
     */
    fun shareText(app: String, languageName: String): String {
        val guesses = listOf(attempt, twice, solution).map { Feedback.guess(solution, it) }
        return ShareText.word(
            appName = app,
            mode = ShareText.daily(SAMPLE_DAILY),
            languageName = languageName,
            score = guesses.size.toString(),
            attempts = GameSetup.ATTEMPTS,
            extras = emptyList(),
            guesses = guesses,
        )
    }

    private fun row(guess: Word, against: Word): List<SampleLetter> {
        val marks = Feedback.marks(against, guess)
        return shown(guess).mapIndexed { i, c -> SampleLetter(c, marks[i]) }
    }

    private fun shown(word: Word): String = alphabet.keyForm(word).uppercase(locale)

    companion object {
        /** A daily's number for the shared example: any day's, and none in particular. */
        const val SAMPLE_DAILY = 46

        /** The examples of [tag]'s language from their key forms; a form that is not one throws. */
        fun of(
            tag: String,
            solution: String,
            attempt: String,
            twice: String,
            next: String,
            short: String,
            shortTry: String,
            shortNext: String,
            locale: Locale,
        ): GuideSamples {
            val language = Language.ofTag(tag) ?: Language.ENGLISH
            val alphabet = Alphabet.of(language)
            fun word(form: String) = requireNotNull(alphabet.parse(form)) { "«$form» is not a word of $language" }
            return GuideSamples(
                alphabet = alphabet,
                solution = word(solution),
                attempt = word(attempt),
                twice = word(twice),
                next = word(next),
                short = word(short),
                neighbours = listOf(word(shortTry), word(shortNext)),
                locale = locale,
            )
        }
    }
}
