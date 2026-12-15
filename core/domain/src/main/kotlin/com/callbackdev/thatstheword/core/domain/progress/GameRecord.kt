package com.callbackdev.thatstheword.core.domain.progress

import com.callbackdev.thatstheword.core.domain.game.Game
import com.callbackdev.thatstheword.core.model.GameMode
import com.callbackdev.thatstheword.core.model.GameState
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Word
import java.time.LocalDate

/**
 * A game as the progress sees it (PLANNING.md §4.8): one row of the games table, whatever stores
 * it. Statistics, streaks and milestones are computed from these, never kept as counters.
 *
 * [startedOn] is the local date it was started on: a daily started on its own date is the day's,
 * one started later is from the archive. [practice] is a replay of a day already finished (the
 * owner, PLANNING §15, Open 9): not counted, not in the calendar. The guided first game is a lesson,
 * not a result (PLANNING.md §11 Phase 7): never counted either, so no milestone and no notebook
 * entry comes of it; nor is a review, study (PLANNING.md §4.11), which moves only its word's
 * interval.
 */
data class GameRecord(
    val language: Language,
    val interfaceLanguage: Language,
    val mode: GameMode,
    val solution: Word,
    val state: GameState,
    val attemptsUsed: Int,
    val attempts: Int,
    val hints: Int,
    val hard: Boolean,
    val startedOn: LocalDate,
    val practice: Boolean = false,
    /** The Bridge this grid belongs to (PLANNING.md §4.12): its first grid's id; null for any other game. */
    val bridge: Long? = null,
    /** The Ladder this rung belongs to (PLANNING.md §4.13): its first rung's id; null for any other game. */
    val ladder: Long? = null,
    /** The set of Several grids this grid belongs to (PLANNING.md §4.14): its first grid's id; null for any other game. */
    val grids: Long? = null,
) {
    val daily: GameMode.Daily? get() = mode as? GameMode.Daily

    /** A daily played on its own date, not from the archive: what a streak is made of. */
    val onItsDate: Boolean get() = daily?.date == startedOn

    val counted: Boolean get() = !practice && state.finished && mode != GameMode.Guided && mode != GameMode.Review

    companion object {
        fun of(game: Game, startedOn: LocalDate, practice: Boolean = false): GameRecord = GameRecord(
            language = game.setup.language,
            interfaceLanguage = game.setup.interfaceLanguage,
            mode = game.setup.mode,
            solution = game.setup.solution,
            state = game.state,
            attemptsUsed = game.attemptsUsed,
            attempts = game.setup.attempts,
            hints = game.hints.size,
            hard = game.setup.hard,
            startedOn = startedOn,
            practice = practice,
        )
    }
}
