package com.callbackdev.thatstheword.core.domain.backup

import com.callbackdev.thatstheword.core.domain.game.Game
import com.callbackdev.thatstheword.core.domain.game.Move
import com.callbackdev.thatstheword.core.model.GameMode
import com.callbackdev.thatstheword.core.model.GameSetup
import com.callbackdev.thatstheword.core.model.GameState
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Milestone
import com.callbackdev.thatstheword.core.model.NotebookEntry
import com.callbackdev.thatstheword.core.model.UserSettings
import com.callbackdev.thatstheword.core.model.Word
import java.time.Instant
import java.time.LocalDate

/**
 * A game as a backup keeps it (PLANNING.md §5): its setup, its moves in the order they were made,
 * and when it was started and finished. The marks are not kept, as in the database: they follow
 * from the solution and the moves.
 *
 * @property practice 0 for a game that counts, 1, 2… for a day's replays as practice (PLANNING.md §4.6).
 * @property conceded a free word left for another (PLANNING.md §4.7): lost with attempts still
 *   left, the one fact its moves cannot say. The file says it as a `lost` that replays under way.
 * @property bridge a Bridge's grid (PLANNING.md §4.12): the place, in the backup's games, of its
 *   Bridge's first grid; null for any other game.
 * @property ladder a Ladder's rung (PLANNING.md §4.13): the place, in the backup's games, of its
 *   ladder's first rung; null for any other game.
 * @property grids a grid of Several grids (PLANNING.md §4.14): the place, in the backup's games, of
 *   its set's first grid; null for any other game.
 * @property given a rung's row given, the rung before it's solution: not in the file, which says it
 *   by the rungs' order, but read from it before the rung is replayed.
 */
data class BackupGame(
    val language: Language,
    val interfaceLanguage: Language,
    val mode: GameMode,
    val solution: Word,
    val attempts: Int,
    val hard: Boolean,
    val moves: List<Move>,
    val startedAt: Instant,
    val startedOn: LocalDate,
    val finishedAt: Instant?,
    val practice: Int,
    val conceded: Boolean = false,
    val bridge: Int? = null,
    val ladder: Int? = null,
    val grids: Int? = null,
    val given: Word? = null,
) {
    /** Where the game stands, by replaying its moves: never read from the file as it says it. */
    val state: GameState get() = replay(moves).state

    val counted: Boolean
        get() = practice == 0 && state.finished && mode != GameMode.Guided && mode != GameMode.Review

    internal fun replay(moves: List<Move>): Game = Game.restore(
        GameSetup(
            language = language,
            mode = mode,
            solution = solution,
            attempts = attempts,
            hard = hard,
            interfaceLanguage = interfaceLanguage,
            given = given,
        ),
        moves,
        conceded,
    )
}

/**
 * Everything a new phone could not rebuild (PLANNING.md §5, VISION §11): the games with their
 * moves, the notebook, the milestones with the instant each was unlocked, and the player's
 * choices. The words are not in it: they ship with the app.
 *
 * [settings]' first run reads as done, and its tips as not seen: those are the phone's, not the
 * player's, and a restore keeps the phone's own.
 */
data class Backup(
    val exportedAt: Instant,
    val zone: String,
    val appVersion: String,
    val settings: UserSettings,
    val games: List<BackupGame>,
    val notebook: List<NotebookEntry>,
    val milestones: Map<Milestone, Instant>,
) {
    /** The games that count, finished and not practice: what a restore's question says it brings. */
    val countedGames: Int get() = games.count { it.counted }
}
