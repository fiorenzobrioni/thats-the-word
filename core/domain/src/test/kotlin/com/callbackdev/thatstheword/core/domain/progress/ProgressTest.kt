package com.callbackdev.thatstheword.core.domain.progress

import com.callbackdev.thatstheword.core.domain.DAY
import com.callbackdev.thatstheword.core.domain.daily
import com.callbackdev.thatstheword.core.domain.free
import com.callbackdev.thatstheword.core.domain.translate
import com.callbackdev.thatstheword.core.model.GameState
import com.callbackdev.thatstheword.core.model.Language
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** A language's progress (PLANNING.md §4.8): the modes counted apart, the streaks, the latest game. */
class ProgressTest {
    private val records = listOf(
        daily(DAY.minusDays(3), attemptsUsed = 4),
        daily(DAY.minusDays(2), attemptsUsed = 3, hints = 1),
        daily(DAY.minusDays(1), state = GameState.LOST),
        daily(DAY, attemptsUsed = 5, hard = true),
        // A replay as practice counts nowhere.
        daily(DAY.minusDays(1), attemptsUsed = 2, practice = true),
        free(attemptsUsed = 2),
        free(GameState.LOST),
        daily(DAY, language = Language.ENGLISH),
    )

    @Test
    fun `the daily and free play are counted apart`() {
        val italian = LanguageProgress.of(records, Language.ITALIAN, DAY)
        val daily = italian.of(ProgressMode.DAILY).statistics
        assertThat(daily.played).isEqualTo(4)
        assertThat(daily.won).isEqualTo(3)
        assertThat(daily.lost).isEqualTo(1)
        assertThat(daily.distribution).containsExactly(3, 1, 4, 1, 5, 1)
        assertThat(daily.withHints).isEqualTo(1)
        assertThat(daily.withHard).isEqualTo(1)
        val free = italian.of(ProgressMode.FREE).statistics
        assertThat(free.played).isEqualTo(2)
        assertThat(free.distribution).containsExactly(2, 1)
        assertThat(italian.played).isEqualTo(6)
    }

    @Test
    fun `Translate is counted apart, on its four attempts, and in no streak`() {
        val with = records + translate(attemptsUsed = 2) + translate(GameState.LOST)
        val italian = LanguageProgress.of(with, Language.ITALIAN, DAY)
        val translated = italian.of(ProgressMode.TRANSLATE)
        assertThat(translated.statistics.played).isEqualTo(2)
        assertThat(translated.statistics.distribution).containsExactly(2, 1)
        assertThat(translated.latestWon).isFalse()
        // The daily and free play are as they were.
        assertThat(italian.of(ProgressMode.DAILY).statistics.played).isEqualTo(4)
        assertThat(italian.of(ProgressMode.FREE).statistics.played).isEqualTo(2)
        assertThat(italian.streak).isEqualTo(LanguageProgress.of(records, Language.ITALIAN, DAY).streak)
        assertThat(italian.played).isEqualTo(8)
    }

    @Test
    fun `the latest counted game lights its bar`() {
        val italian = LanguageProgress.of(records, Language.ITALIAN, DAY)
        val daily = italian.of(ProgressMode.DAILY)
        // The practice replay started after today's game is not the latest: it does not count.
        assertThat(daily.latestWon).isTrue()
        assertThat(daily.latestAttempts).isEqualTo(5)
        val free = italian.of(ProgressMode.FREE)
        assertThat(free.latestWon).isFalse()
    }

    @Test
    fun `free play is one mode over every length, and its words are counted by their letters too`() {
        val games = listOf(
            free(solution = "naso", attempts = 7, attemptsUsed = 7),
            free(GameState.LOST, solution = "vaso", attempts = 7, attemptsUsed = 7),
            free(attemptsUsed = 4),
            free(solution = "mattina", attemptsUsed = 2),
            free(solution = "mattone", attemptsUsed = 2),
            // Another language's words, and another mode's, are not this one's.
            free(language = Language.ENGLISH, solution = "strada"),
            translate(),
        )
        val italian = LanguageProgress.of(games, Language.ITALIAN, DAY)
        // The mode's numbers are over every length, as they were.
        assertThat(italian.of(ProgressMode.FREE).statistics.played).isEqualTo(5)
        assertThat(italian.of(ProgressMode.FREE).statistics.won).isEqualTo(4)
        // By letters: each length played, the shortest first, with its own distribution.
        val byLetters = italian.freeByLetters
        assertThat(byLetters.several).isTrue()
        assertThat(byLetters.lengths.map { it.length }).containsExactly(4, 5, 7).inOrder()
        val four = byLetters.of(4)!!
        assertThat(four.statistics.played).isEqualTo(2)
        assertThat(four.statistics.won).isEqualTo(1)
        assertThat(four.statistics.winShare).isEqualTo(0.5)
        // A four-letter word found on its seventh attempt has its row.
        assertThat(four.attempts).isEqualTo(7)
        assertThat(four.statistics.distribution).containsExactly(7, 1)
        assertThat(byLetters.of(5)!!.attempts).isEqualTo(6)
        assertThat(byLetters.of(7)!!.statistics.distribution).containsExactly(2, 2)
        assertThat(byLetters.of(6)).isNull()
        // The latest game's length: where the page lights a row.
        assertThat(byLetters.latest).isEqualTo(7)
    }

    @Test
    fun `five letters alone leave nothing to set beside each other`() {
        val italian = LanguageProgress.of(records, Language.ITALIAN, DAY)
        assertThat(italian.freeByLetters.several).isFalse()
        assertThat(italian.freeByLetters.lengths.map { it.length }).containsExactly(5)
        assertThat(italian.freeByLetters.latest).isEqualTo(5)
        // A language with no free word has none; a word under way is not counted.
        assertThat(LanguageProgress.of(records, Language.ENGLISH, DAY).freeByLetters).isEqualTo(ByLetters.NONE)
        val underWay = listOf(free(GameState.PLAYING, solution = "naso", attempts = 7))
        assertThat(LanguageProgress.of(underWay, Language.ITALIAN, DAY).freeByLetters).isEqualTo(ByLetters.NONE)
    }

    @Test
    fun `a length keeps a row for every game it has, whatever its attempts were when it was played`() {
        // Seven letters on six attempts, then tuned to seven: the distribution has the seventh row.
        val games = listOf(
            free(solution = "mattina", attempts = 6, attemptsUsed = 6),
            free(solution = "mattone", attempts = 7, attemptsUsed = 7),
        )
        val seven = LanguageProgress.of(games, Language.ITALIAN, DAY).freeByLetters.of(7)!!
        assertThat(seven.attempts).isEqualTo(7)
        assertThat(seven.statistics.distribution).containsExactly(6, 1, 7, 1)
    }

    @Test
    fun `the streak runs today and the longest is kept`() {
        val italian = LanguageProgress.of(records, Language.ITALIAN, DAY)
        assertThat(italian.streak).isEqualTo(1)
        assertThat(italian.longestStreak).isEqualTo(2)
    }

    @Test
    fun `a language never played has nothing to say`() {
        val spanish = LanguageProgress.of(records, Language.SPANISH, DAY)
        assertThat(spanish.played).isEqualTo(0)
        assertThat(spanish.of(ProgressMode.DAILY).latestWon).isNull()
        assertThat(spanish.streak).isEqualTo(0)
        assertThat(LanguageProgress.played(records)).containsExactly(Language.ITALIAN, Language.ENGLISH).inOrder()
    }

    @Test
    fun `the guided game is a lesson, not a result`() {
        assertThat(
            ProgressMode.entries.none {
                it.holds(com.callbackdev.thatstheword.core.model.GameMode.Guided)
            },
        ).isTrue()
    }
}
