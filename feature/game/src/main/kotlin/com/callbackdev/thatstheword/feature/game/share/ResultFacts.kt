package com.callbackdev.thatstheword.feature.game.share

import com.callbackdev.thatstheword.core.domain.game.Game
import com.callbackdev.thatstheword.core.domain.game.LadderClimb
import com.callbackdev.thatstheword.core.domain.game.LadderPlay
import com.callbackdev.thatstheword.core.model.GameMode
import com.callbackdev.thatstheword.core.model.GameState
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Mark
import java.time.LocalDate

/**
 * A finished game as a shared result tells it (PLANNING.md §7.6): its language, mode and date,
 * each guess's marks, the hints and Hard, the score. Never the word, never a letter.
 *
 * A Ladder's is its climb (PLANNING.md §4.13): a row a rung, the first at the bottom, found or
 * not, the rungs not reached empty; its score the rungs climbed, its [pool] spent beside it.
 *
 * @property date a daily's own date; a free game's, the date it was started on.
 * @property rows each row's marks, top to bottom; null for a row not played.
 */
data class ResultFacts(
    val language: Language,
    val mode: GameMode,
    val date: LocalDate,
    val rows: List<List<Mark>?>,
    val hints: Int,
    val hard: Boolean,
    val length: Int,
    val attempts: Int,
    val attemptsUsed: Int,
    val won: Boolean,
    /** A Ladder's pool, and the attempts spent from it; null for any other game. */
    val pool: Int? = null,
    val poolUsed: Int? = null,
) {
    companion object {
        fun of(game: Game, startedOn: LocalDate): ResultFacts {
            require(game.state.finished) { "a game is shared once it is over" }
            return ResultFacts(
                language = game.setup.language,
                mode = game.setup.mode,
                date = (game.setup.mode as? GameMode.Daily)?.date ?: startedOn,
                rows = game.guesses.map { it.marks },
                hints = game.hints.size,
                hard = game.setup.hard,
                length = game.setup.length,
                attempts = game.setup.attempts,
                attemptsUsed = game.attemptsUsed,
                won = game.state == GameState.WON,
            )
        }

        fun of(climb: LadderClimb, startedOn: LocalDate): ResultFacts {
            require(climb.over) { "a ladder is shared once it is over" }
            val first = climb.rungs.first()
            val length = first.setup.length
            return ResultFacts(
                language = first.setup.language,
                mode = first.setup.mode,
                date = startedOn,
                // Climbed from the bottom: the top rung is the picture's first row.
                rows = (LadderPlay.RUNGS - 1 downTo 0).map { i ->
                    climb.rungs.getOrNull(i)?.let { rung ->
                        List(length) { if (rung.state == GameState.WON) Mark.RIGHT_PLACE else Mark.ABSENT }
                    }
                },
                hints = climb.hints,
                hard = false,
                length = length,
                attempts = LadderPlay.RUNGS,
                attemptsUsed = climb.climbed,
                won = true,
                pool = first.setup.attempts,
                poolUsed = climb.attemptsUsed,
            )
        }
    }
}
