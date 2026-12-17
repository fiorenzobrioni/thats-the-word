package com.callbackdev.thatstheword.core.domain.share

import com.callbackdev.thatstheword.core.domain.game.Game
import com.callbackdev.thatstheword.core.domain.game.GridSet
import com.callbackdev.thatstheword.core.domain.game.LadderClimb
import com.callbackdev.thatstheword.core.domain.game.LadderPlay
import com.callbackdev.thatstheword.core.model.GameMode
import com.callbackdev.thatstheword.core.model.GameState
import com.callbackdev.thatstheword.core.model.Guess
import com.callbackdev.thatstheword.core.model.Mark

/**
 * A result as text for any messaging app (PLANNING.md §7.6, VISION §11), without the word: a line
 * that says the game ("That's The Word · #123 · Italian · 4/6"), a line for Hard and the hints when
 * there are any, then a row of symbols a guess, which keep the marks' shapes (square for the right
 * place, round for elsewhere), never the genre's coloured squares. A hint's row is said, not drawn.
 *
 * The words are the interface's, from its resources: the domain only puts them in order.
 */
object ShareText {
    /** The interface's words for a result. */
    data class Labels(
        val appName: String,
        val languageName: String,
        /** Free play's or the guided game's name, where a daily has its number. */
        val modeName: String,
        val hard: String,
        /** "1 hint", "2 hints", in the interface's plural. */
        val hints: (Int) -> String,
    )

    const val SEPARATOR = " · "
    const val RIGHT_PLACE = "🟦" // 🟦, a blue square: here, in the right place's ink (the owner, PLANNING §15, Open 21)
    const val ELSEWHERE = "🟠" // 🟠, round: somewhere in the word
    const val ABSENT = "▫️" // ▫️

    /** "X" for a game lost, as every result in the genre says it. */
    const val LOST = "X"

    fun of(game: Game, labels: Labels): String {
        require(game.state.finished) { "a game is shared once it is over" }
        val mode = when (val m = game.setup.mode) {
            is GameMode.Daily -> daily(m.number)
            else -> labels.modeName
        }
        val score = if (game.state == GameState.WON) game.attemptsUsed.toString() else LOST
        val extras = buildList {
            if (game.setup.hard) add(labels.hard)
            if (game.hints.isNotEmpty()) add(labels.hints(game.hints.size))
        }
        return word(labels.appName, mode, labels.languageName, score, game.setup.attempts, extras, game.guesses)
    }

    /** A daily's name in a result: its number ("#123"). */
    fun daily(number: Int): String = "#$number"

    /**
     * A word's result from its parts, as [of] writes a game's: the title line, the extras' line where
     * there are any, a blank line, a row of symbols a guess. The guide's example is written here too,
     * so it shows the text a player really sends.
     */
    fun word(
        appName: String,
        mode: String,
        languageName: String,
        score: String,
        attempts: Int,
        extras: List<String>,
        guesses: List<Guess>,
    ): String {
        val title = listOf(appName, mode, languageName, "$score/$attempts")
        val rows = guesses.map { guess -> guess.marks.joinToString("") { symbol(it) } }
        return buildList {
            add(title.joinToString(SEPARATOR))
            if (extras.isNotEmpty()) add(extras.joinToString(SEPARATOR))
            add("")
            addAll(rows)
        }.joinToString("\n")
    }

    /**
     * A ladder's result (PLANNING.md §4.13), once it is over, without its words: a line that says it
     * ("That's The Word · Ladder · Italian · 4/5 · 16/18": the rungs climbed, then the attempts
     * spent of the pool), a line for the hints when there are any, then the attempts each rung took,
     * an [LOST] for the rung that was not found ("3 · 4 · 2 · 5 · X").
     */
    fun of(ladder: LadderClimb, labels: Labels): String {
        require(ladder.over) { "a ladder is shared once it is over" }
        val first = ladder.rungs.first()
        val title = listOf(
            labels.appName,
            labels.modeName,
            labels.languageName,
            "${ladder.climbed}/${LadderPlay.RUNGS}",
            "${ladder.attemptsUsed}/${first.setup.attempts}",
        )
        val rungs = ladder.rungs.map { rung ->
            if (rung.state == GameState.WON) rung.attemptsUsed.toString() else LOST
        }
        return buildList {
            add(title.joinToString(SEPARATOR))
            if (ladder.hints > 0) add(labels.hints(ladder.hints))
            add("")
            add(rungs.joinToString(SEPARATOR))
        }.joinToString("\n")
    }

    /**
     * A set of Several grids' result (PLANNING.md §4.14), once it is over, without its words: a line
     * that says it ("That's The Word · Four grids · Italian · 8/9": the attempts the set took, an
     * [LOST] for a set not found), then the attempt each grid was found on, an [LOST] for a grid not
     * found ("5 · 8 · 3 · X").
     */
    fun of(set: GridSet, labels: Labels): String {
        require(set.over) { "a set is shared once it is over" }
        val score = if (set.won) set.attemptsUsed.toString() else LOST
        val title = listOf(labels.appName, labels.modeName, labels.languageName, "$score/${set.attempts}")
        val grids = set.foundOn.map { it?.toString() ?: LOST }
        return buildList {
            add(title.joinToString(SEPARATOR))
            add("")
            add(grids.joinToString(SEPARATOR))
        }.joinToString("\n")
    }

    fun symbol(mark: Mark): String = when (mark) {
        Mark.RIGHT_PLACE -> RIGHT_PLACE
        Mark.ELSEWHERE -> ELSEWHERE
        Mark.ABSENT -> ABSENT
    }
}
