package com.callbackdev.thatstheword.feature.progress

import androidx.compose.runtime.Immutable
import com.callbackdev.thatstheword.core.domain.game.GridsPlay
import com.callbackdev.thatstheword.core.domain.game.LadderPlay
import com.callbackdev.thatstheword.core.domain.progress.ByLetters
import com.callbackdev.thatstheword.core.domain.progress.GameRecord
import com.callbackdev.thatstheword.core.domain.progress.LanguageProgress
import com.callbackdev.thatstheword.core.domain.progress.LettersProgress
import com.callbackdev.thatstheword.core.domain.progress.Milestones
import com.callbackdev.thatstheword.core.domain.progress.ModeProgress
import com.callbackdev.thatstheword.core.domain.progress.ProgressMode
import com.callbackdev.thatstheword.core.domain.progress.Statistics
import com.callbackdev.thatstheword.core.model.GameMode
import com.callbackdev.thatstheword.core.model.GameSetup
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Milestone
import java.time.LocalDate

/**
 * A milestone as the page shows it (VISION §11): the date it was reached, or how near it is.
 * Recognition, never a key: nothing waits on it.
 */
@Immutable
data class MilestoneUi(val milestone: Milestone, val reachedOn: LocalDate?, val reached: Int, val target: Int)

/**
 * The progress page, all of it, from the games, the notebook, the milestones and what the player
 * looks at (PLANNING.md §11 Phase 6): drawn from this alone, so a test draws any progress without a
 * database.
 *
 * @property languages the languages with a game counted, in the languages' order: the page offers
 *   them as a choice when there are two or more.
 * @property language the language shown.
 * @property modes the shown language's modes with a game counted: a choice when there are two.
 * @property mode the mode shown, one of [modes] (or the daily, when the language has none).
 * @property progress the shown language's statistics, streaks and latest games.
 * @property letters free play's length whose distribution is shown (PLANNING.md §7.15): the one the
 *   player chose among those played, or else the latest game's; null in any other mode, and while
 *   the language has no free word.
 */
@Immutable
data class ProgressUiState(
    val today: LocalDate,
    val languages: List<Language>,
    val language: Language,
    val modes: List<ProgressMode>,
    val mode: ProgressMode,
    val progress: LanguageProgress,
    val milestones: List<MilestoneUi>,
    val letters: Int? = null,
) {
    val shown: ModeProgress get() = progress.of(mode)

    /** Free play's lengths played, each with the share found, when the mode shown is free play. */
    val byLetters: ByLetters get() = if (mode == ProgressMode.FREE) progress.freeByLetters else ByLetters.NONE

    /** Free play's length shown, with its own statistics. */
    private val length: LettersProgress? get() = letters?.let(byLetters::of)

    /**
     * What the distribution is drawn from: the mode's games, and for free play those of the length
     * shown, since a word's attempts and how soon it is found go with its letters (PLANNING.md §4.8).
     */
    val distribution: Statistics get() = length?.statistics ?: shown.statistics

    /**
     * Whether the latest game's row is lit, and which: for free play only while the length shown is
     * the latest game's, so the row lit is where the last game went and never an older one.
     */
    val latestWon: Boolean? get() = shown.latestWon.takeIf { latestShown }
    val latestAttempts: Int? get() = shown.latestAttempts.takeIf { latestShown }
    private val latestShown: Boolean get() = length == null || byLetters.latest == letters

    /**
     * Whether the distribution says whose it is, «5 letters · Found in»: whenever free play's words
     * are not five letters alone. With five alone the page is 1.0's.
     */
    val lettersSaid: Boolean get() = length != null && (byLetters.several || letters != GameSetup.LENGTH)

    /** The attempts a game of the mode shown has, so the distribution has a row for each. */
    val attempts: Int
        get() = when (mode) {
            // A length's own, read from its games: seven for a four-letter word (PLANNING.md §4.7).
            ProgressMode.FREE -> length?.attempts ?: GameSetup.ATTEMPTS

            ProgressMode.TRANSLATE -> GameSetup.TRANSLATE_ATTEMPTS

            // A ladder's rows are the rungs it climbed (PLANNING.md §4.13).
            ProgressMode.LADDER -> LadderPlay.RUNGS

            // A set's rows are the words it took to find every grid (PLANNING.md §4.14).
            ProgressMode.TWO_GRIDS -> GridsPlay.attempts(GameMode.Grids.TWO)

            ProgressMode.FOUR_GRIDS -> GridsPlay.attempts(GameMode.Grids.FOUR)

            else -> GameSetup.ATTEMPTS
        }

    /** Nothing counted in any language yet: the page says so, and shows only the milestones and your data. */
    val nothingPlayed: Boolean get() = languages.isEmpty()

    val milestonesReached: Int get() = milestones.count { it.reachedOn != null }

    companion object {
        /**
         * The page for [records] and the notebook's [notebookSize] on [today], the milestones
         * [unlocked] on their dates; [wanted], [wantedMode] and [wantedLetters] are what the
         * player chose to look at, if anything, else the [gameLanguage], its daily, and the length
         * of free play's latest word.
         */
        fun of(
            records: List<GameRecord>,
            notebookSize: Int,
            unlocked: Map<Milestone, LocalDate>,
            today: LocalDate,
            gameLanguage: Language,
            wanted: Language?,
            wantedMode: ProgressMode?,
            wantedLetters: Int? = null,
        ): ProgressUiState {
            val languages = LanguageProgress.played(records)
            val language = listOfNotNull(wanted, gameLanguage).firstOrNull { it in languages }
                ?: languages.firstOrNull()
                ?: gameLanguage
            val progress = LanguageProgress.of(records, language, today)
            val modes = ProgressMode.entries.filter { progress.of(it).statistics.played > 0 }
            val mode = wantedMode?.takeIf { it in modes } ?: modes.firstOrNull() ?: ProgressMode.DAILY
            val near = Milestones.progress(Milestones.Facts(records, notebookSize))
            val byLetters = progress.freeByLetters
            return ProgressUiState(
                today = today,
                languages = languages,
                language = language,
                modes = modes,
                mode = mode,
                progress = progress,
                milestones = Milestone.entries.map { milestone ->
                    val p = near.getValue(milestone)
                    MilestoneUi(milestone, unlocked[milestone], p.reached, p.target)
                },
                letters = (wantedLetters?.takeIf { byLetters.of(it) != null } ?: byLetters.latest)
                    .takeIf { mode == ProgressMode.FREE },
            )
        }
    }
}
