package com.callbackdev.thatstheword.core.domain.game

import com.callbackdev.thatstheword.core.model.GameMode
import com.callbackdev.thatstheword.core.model.GameSetup
import com.callbackdev.thatstheword.core.model.GameState
import com.callbackdev.thatstheword.core.model.HintKind
import com.callbackdev.thatstheword.core.model.Mark
import com.callbackdev.thatstheword.core.model.Word
import kotlin.random.Random

/**
 * The Ladder (VISION §8, PLANNING.md §4.13; the owner, PLANNING §15, Open 31): [RUNGS] words of five
 * letters on one pool of [POOL] attempts, each word found the next one's first row, given and
 * costing nothing. Free play only, at free play's level, in every language.
 *
 * The numbers came from a simulation on the five-letter files (PLANNING §15, 15 Dec 2026): five
 * rungs on eighteen attempts are climbed by most players who guess well, by about three in four of
 * the others; they are to be felt on a phone and changed if wrong.
 */
object LadderPlay {
    const val RUNGS = 5
    const val POOL = 18

    /** The most letters of the next word the row given may hold in their right place: more leave little to find. */
    const val MAX_IN_PLACE = 2

    /**
     * Whether [next] may follow [previous]: another word, of which the row given holds at least one
     * letter (in its place or elsewhere: a row that tells nothing is no step) and at most
     * [MAX_IN_PLACE] in their place.
     */
    fun fits(previous: Word, next: Word): Boolean {
        if (previous == next || previous.length != next.length) return false
        val marks = Feedback.marks(next, previous)
        return marks.any { it.found } && marks.count { it == Mark.RIGHT_PLACE } <= MAX_IN_PLACE
    }

    /**
     * A rung's word: one of [level] that fits [previous] (any, for the first rung), drawn by free
     * play's rules over [history], the language's past rungs, oldest first. Should no word of the
     * level fit, any other than [previous] is drawn: a ladder is never left without its next rung.
     */
    fun draw(level: List<Word>, previous: Word?, history: List<FreePlay.Played>, random: Random): Word {
        val fitting = if (previous == null) level else level.filter { fits(previous, it) }
        val words = fitting.ifEmpty { level.filter { it != previous } }
        return FreePlay.draw(words, history, random)
    }

    /** The first rung's setup: the whole pool, no row given. */
    fun first(setup: GameSetup): GameSetup {
        require(setup.mode is GameMode.Ladder) { "a Ladder's rung" }
        return setup.copy(attempts = POOL, given = null, hard = false)
    }

    /**
     * Whether the ladder climbs on from [rung], its [number]th (from 1): found, below the top, with
     * an attempt left in the pool.
     */
    fun climbsOn(rung: Game, number: Int): Boolean =
        rung.state == GameState.WON && number < RUNGS && rung.attemptsLeft >= 1

    /**
     * The next rung after [rung], on [solution]: the pool [rung] left, its solution the row given.
     * [hintKinds] are the new word's own (PLANNING.md §4.5).
     */
    fun next(rung: Game, solution: Word, hintKinds: Set<HintKind>): GameSetup {
        check(rung.state == GameState.WON && rung.attemptsLeft >= 1) { "a ladder climbs on from a word found" }
        return rung.setup.copy(
            solution = solution,
            attempts = rung.attemptsLeft,
            given = rung.setup.solution,
            hintKinds = hintKinds,
        )
    }
}

/**
 * A ladder as it stands (PLANNING.md §4.13): its rungs in order, the first on the whole pool, each
 * after it on what the one before left.
 */
data class LadderClimb(val rungs: List<Game>) {
    init {
        require(rungs.isNotEmpty() && rungs.size <= LadderPlay.RUNGS) { "a ladder of 1 to ${LadderPlay.RUNGS} rungs" }
    }

    /** The words found. */
    val climbed: Int get() = rungs.count { it.state == GameState.WON }

    /** The attempts the pool still holds: what the last rung has left. */
    val poolLeft: Int get() = rungs.last().attemptsLeft

    /** The attempts spent, guesses and hints, over every rung. */
    val attemptsUsed: Int get() = rungs.sumOf { it.attemptsUsed }

    val hints: Int get() = rungs.sumOf { it.hints.size }

    /** Every word found: the top reached. */
    val top: Boolean get() = climbed == LadderPlay.RUNGS

    /** Over: the top reached, a rung lost or left, or the pool emptied on a word found. */
    val over: Boolean
        get() {
            val last = rungs.last()
            return last.state.finished && !LadderPlay.climbsOn(last, rungs.size)
        }
}
