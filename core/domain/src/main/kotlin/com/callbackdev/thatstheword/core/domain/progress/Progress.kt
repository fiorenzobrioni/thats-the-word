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
 * One length of free play's words (PLANNING.md §4.8; the owner, §15, Open 39): its [statistics],
 * and the [attempts] its distribution has a row for. They are the most a game of the length was
 * played on, read from the games: a length whose attempts were tuned keeps a row for every game.
 */
data class LettersProgress(val length: Int, val statistics: Statistics, val attempts: Int)

/**
 * Free play by the letters of its words: free play is one mode, counted over every length, and its
 * distribution is a length's, for the attempts a word has and how soon it is found go with its
 * letters. Each length with a counted game, the shortest first, and the length of the [latest]
 * counted game, the one whose row the page lights.
 */
data class ByLetters(val lengths: List<LettersProgress>, val latest: Int?) {
    /** Whether there are lengths to set beside each other: words of two or more. */
    val several: Boolean get() = lengths.size > 1

    fun of(length: Int): LettersProgress? = lengths.firstOrNull { it.length == length }

    companion object {
        val NONE = ByLetters(emptyList(), null)

        /** [records] are one language's free games. */
        fun of(records: List<GameRecord>): ByLetters {
            val counted = records.filter { it.counted }
            return ByLetters(
                lengths = counted.groupBy { it.solution.length }.toSortedMap().map { (length, those) ->
                    LettersProgress(length, Statistics.of(those), those.maxOf { it.attempts })
                },
                latest = counted.lastOrNull()?.solution?.length,
            )
        }
    }
}

/**
 * A language's progress (PLANNING.md §4.8), all computed from the games, nothing kept: the
 * statistics of each mode, free play's by its words' letters, the streak running [today] and the
 * longest one.
 */
data class LanguageProgress(
    val language: Language,
    val modes: Map<ProgressMode, ModeProgress>,
    val streak: Int,
    val longestStreak: Int,
    val freeByLetters: ByLetters = ByLetters.NONE,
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
                freeByLetters = ByLetters.of(own.filter { ProgressMode.FREE.holds(it.mode) }),
            )
        }

        /** The languages with a counted game, in the languages' order: those the page has a story for. */
        fun played(records: List<GameRecord>): List<Language> =
            Language.entries.filter { language -> records.any { it.language == language && it.counted } }
    }
}
