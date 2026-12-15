package com.callbackdev.thatstheword.core.domain.game

import com.callbackdev.thatstheword.core.model.GameMode
import com.callbackdev.thatstheword.core.model.GameSetup
import com.callbackdev.thatstheword.core.model.GameState
import com.callbackdev.thatstheword.core.model.Guess
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Letter
import com.callbackdev.thatstheword.core.model.Level
import com.callbackdev.thatstheword.core.model.Mark
import com.callbackdev.thatstheword.core.model.Word
import kotlin.random.Random

/**
 * Several grids (VISION §8, PLANNING.md §4.14; the owner, PLANNING §15, Open 32): two or four words
 * of five letters found in parallel with the same attempts, every word typed played in every grid
 * not yet found. Free play only, at free play's level, in every language; no Hard, no hints.
 *
 * The attempts came from a simulation on the five-letter files (PLANNING §15, 15 Dec 2026): two
 * grids on seven and four on nine are found by most players who guess well, by about four in five
 * of the others; they are to be felt on a phone and changed if wrong.
 */
object GridsPlay {
    /** The kinds a set comes in, in the order the start page offers them. */
    val COUNTS: List<Int> = listOf(GameMode.Grids.TWO, GameMode.Grids.FOUR)

    /** A set's attempts, shared by its grids. */
    fun attempts(count: Int): Int = when (count) {
        GameMode.Grids.TWO -> 7
        GameMode.Grids.FOUR -> 9
        else -> throw IllegalArgumentException("no set of $count grids")
    }

    /**
     * A set's words: [count] of [level], each another, drawn one after the other by free play's
     * rules over [history], the language's past grids, oldest first.
     */
    fun draw(level: List<Word>, count: Int, history: List<FreePlay.Played>, random: Random): List<Word> {
        require(level.size >= count) { "a level of ${level.size} words for $count grids" }
        val drawn = ArrayList<Word>(count)
        repeat(count) { drawn += FreePlay.draw(level.filter { it !in drawn }, history, random) }
        return drawn
    }

    /** The setups of a set on [words], in its grids' order: the same attempts, no Hard, no hints. */
    fun setups(language: Language, level: Level, interfaceLanguage: Language, words: List<Word>): List<GameSetup> {
        val mode = GameMode.Grids(words.size, level)
        require(words.toSet().size == words.size) { "a set's words are each another" }
        return words.map { word ->
            GameSetup(
                language = language,
                mode = mode,
                solution = word,
                attempts = attempts(words.size),
                interfaceLanguage = interfaceLanguage,
            )
        }
    }
}

/** The answer to a word typed in a set: the set after it, with each grid's row (null for a grid found before), or why it was refused. */
sealed interface GridsSubmission {
    data class Accepted(val set: GridSet, val guesses: List<Guess?>) : GridsSubmission

    data class Refused(val reason: Refusal) : GridsSubmission
}

/**
 * A set of Several grids as it stands (PLANNING.md §4.14): its grids in order, each a game of its
 * own on the set's attempts, all with the same guesses until each is found; a grid found takes no
 * more and keeps its rows.
 */
data class GridSet(val grids: List<Game>) {
    init {
        require(grids.size in GridsPlay.COUNTS) { "a set of two grids or four" }
        val mode = grids.first().setup.mode
        require(mode is GameMode.Grids && mode.count == grids.size) { "a set's grids are its mode's" }
        require(grids.all { it.setup.mode == mode && it.setup.attempts == grids.first().setup.attempts }) {
            "a set's grids share their mode and their attempts"
        }
        val longest = grids.maxBy { it.moves.size }.moves
        require(grids.all { it.moves == longest.take(it.moves.size) }) { "a set's grids have the same guesses" }
        require(grids.all { it.moves.size == longest.size || it.state == GameState.WON }) {
            "only a grid found stops taking the set's guesses"
        }
    }

    val count: Int get() = grids.size

    val mode: GameMode.Grids get() = grids.first().setup.mode as GameMode.Grids

    /** The set's attempts, each grid's. */
    val attempts: Int get() = grids.first().setup.attempts

    /** The words typed so far: those of the grid that took them all. */
    val guesses: List<Word>
        get() = grids.maxBy { it.moves.size }.moves.map { (it as Move.Guessed).word }

    /** The attempts spent: the words typed. */
    val attemptsUsed: Int get() = grids.maxOf { it.attemptsUsed }

    val attemptsLeft: Int get() = attempts - attemptsUsed

    /** The grids found. */
    val found: Int get() = grids.count { it.state == GameState.WON }

    /** Every grid found. */
    val won: Boolean get() = found == count

    /** Every grid over: found, or out of attempts, or left with the set. */
    val over: Boolean get() = grids.all { it.state.finished }

    /** The attempt each grid was found on, from 1; null for a grid not found. */
    val foundOn: List<Int?> get() = grids.map { if (it.state == GameState.WON) it.attemptsUsed else null }

    /**
     * A word typed (PLANNING.md §4.14): refused once, as a single grid would refuse it (too short,
     * not a word, the set over); accepted otherwise, and played in every grid not yet found.
     */
    fun submit(word: Word, words: WordList): GridsSubmission {
        val open =
            grids.firstOrNull { it.state == GameState.PLAYING } ?: return GridsSubmission.Refused(Refusal.Finished)
        (open.submit(word, words) as? Submission.Refused)?.let { return GridsSubmission.Refused(it.reason) }
        val next = grids.map { grid ->
            if (grid.state.finished) {
                grid to null
            } else {
                val accepted = grid.submit(word, words) as Submission.Accepted
                accepted.game to accepted.guess
            }
        }
        return GridsSubmission.Accepted(GridSet(next.map { it.first }), next.map { it.second })
    }

    /** Whether [concede] may leave this set: under way, a word tried. */
    val concedable: Boolean get() = !over && attemptsUsed > 0

    /** The set left for a new one (PLANNING.md §4.14, as a free word, §4.7): every grid still open lost. */
    fun concede(): GridSet {
        check(concedable) { "only a set under way, a word tried, is left" }
        return GridSet(grids.map { if (it.state == GameState.PLAYING) it.concede() else it })
    }

    /**
     * A key's mark in each grid (PLANNING.md §4.14): its best mark so far in that grid, null where
     * nothing is known of it; a grid found says nothing more of any key.
     */
    fun marks(letter: Letter): List<Mark?> = grids.map { grid ->
        if (grid.state == GameState.WON) null else grid.keyboard[letter]
    }

    /** A key sunk: its letter is in no grid still open, as every one of them has said. */
    fun sunk(letter: Letter): Boolean {
        val open = grids.filter { it.state != GameState.WON }
        return open.isNotEmpty() && open.all { it.keyboard[letter] == Mark.ABSENT }
    }
}
