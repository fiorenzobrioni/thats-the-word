package com.callbackdev.thatstheword.core.domain.progress

import com.callbackdev.thatstheword.core.model.GameMode
import com.callbackdev.thatstheword.core.model.GameState
import com.callbackdev.thatstheword.core.model.Language
import java.time.LocalDate

/**
 * The modes the progress counts apart (PLANNING.md §4.8, VISION §11): the daily, the same word for
 * everyone; free play, a word at the player's level; Translate, a word shown in the interface
 * language (§4.10), four attempts where the others have six; a Bridge's grids in the language,
 * each a word found or not (§4.12); the ladders, each climbed to some rung (§4.13); and the sets of
 * two grids and of four, each counted whole, apart (§4.14). The guided first game is a lesson, not a
 * result, and a review is study: they are counted in none.
 */
enum class ProgressMode {
    DAILY,
    FREE,
    TRANSLATE,
    BRIDGE,
    LADDER,
    TWO_GRIDS,
    FOUR_GRIDS,
    ;

    fun holds(mode: GameMode): Boolean = when (this) {
        DAILY -> mode is GameMode.Daily
        FREE -> mode is GameMode.Free
        TRANSLATE -> mode is GameMode.Translate
        BRIDGE -> mode == GameMode.Bridge
        LADDER -> mode is GameMode.Ladder
        TWO_GRIDS -> mode is GameMode.Grids && mode.count == GameMode.Grids.TWO
        FOUR_GRIDS -> mode is GameMode.Grids && mode.count == GameMode.Grids.FOUR
    }
}

/**
 * One mode of one language: its [statistics], and how its latest counted game ended, so the bar
 * it added to can be lit ([latestWon] and [latestAttempts]; null when nothing was played).
 */
data class ModeProgress(val statistics: Statistics, val latestWon: Boolean?, val latestAttempts: Int?) {
    companion object {
        fun of(records: List<GameRecord>): ModeProgress {
            val latest = records.lastOrNull { it.counted }
            return ModeProgress(
                statistics = Statistics.of(records),
                latestWon = latest?.let { it.state == GameState.WON },
                latestAttempts = latest?.attemptsUsed,
            )
        }
    }
}

/**
 * A language's progress (PLANNING.md §4.8), all computed from the games, nothing kept: the
 * statistics of each mode, the streak running [today] and the longest one.
 */
data class LanguageProgress(
    val language: Language,
    val modes: Map<ProgressMode, ModeProgress>,
    val streak: Int,
    val longestStreak: Int,
) {
    fun of(mode: ProgressMode): ModeProgress = modes.getValue(mode)

    /** Every counted game of the language, in every mode. */
    val played: Int get() = modes.values.sumOf { it.statistics.played }

    companion object {
        fun of(records: List<GameRecord>, language: Language, today: LocalDate): LanguageProgress {
            val own = records.filter { it.language == language }
            return LanguageProgress(
                language = language,
                modes = ProgressMode.entries.associateWith { mode ->
                    val those = own.filter { mode.holds(it.mode) }
                    // A ladder is counted whole, not by its rungs (PLANNING.md §4.13), a set not by its grids (§4.14).
                    when (mode) {
                        ProgressMode.LADDER -> Ladders.progress(those)
                        ProgressMode.TWO_GRIDS, ProgressMode.FOUR_GRIDS -> GridSets.progress(those)
                        else -> ModeProgress.of(those)
                    }
                },
                streak = Streaks.current(records, language, today),
                longestStreak = Streaks.longest(records, language),
            )
        }

        /** The languages with a counted game, in the languages' order: those the page has a story for. */
        fun played(records: List<GameRecord>): List<Language> =
            Language.entries.filter { language -> records.any { it.language == language && it.counted } }
    }
}
