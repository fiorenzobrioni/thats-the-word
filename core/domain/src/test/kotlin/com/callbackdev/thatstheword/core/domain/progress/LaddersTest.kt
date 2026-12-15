package com.callbackdev.thatstheword.core.domain.progress

import com.callbackdev.thatstheword.core.domain.DAY
import com.callbackdev.thatstheword.core.domain.free
import com.callbackdev.thatstheword.core.domain.ladder
import com.callbackdev.thatstheword.core.model.Language
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** The ladders counted whole (PLANNING.md §4.13): played once over, by the rungs they climbed. */
class LaddersTest {
    private val records =
        // The top, on fifteen attempts.
        ladder(1, 3, 4, 2, 3, 3) +
            // Two rungs, then lost on the third.
            ladder(6, 4, 5, null, hints = 1) +
            // Under way: not counted yet.
            ladder(9, 3, 2, playing = true) +
            // Another language's.
            ladder(11, 3, null, language = Language.ENGLISH) +
            free()

    @Test
    fun `a ladder counts once it is over, by the rungs it climbed`() {
        val ladders = LanguageProgress.of(records, Language.ITALIAN, DAY).of(ProgressMode.LADDER)
        val statistics = ladders.statistics
        assertThat(statistics.played).isEqualTo(2)
        assertThat(statistics.won).isEqualTo(1)
        assertThat(statistics.distribution).containsExactly(2, 1, 5, 1).inOrder()
        assertThat(statistics.withHints).isEqualTo(1)
        assertThat(statistics.withHard).isEqualTo(0)
        assertThat(ladders.latestWon).isFalse()
        assertThat(ladders.latestAttempts).isEqualTo(2)
    }

    @Test
    fun `a ladder's rungs are no free words`() {
        val italian = LanguageProgress.of(records, Language.ITALIAN, DAY)
        assertThat(italian.of(ProgressMode.FREE).statistics.played).isEqualTo(1)
        assertThat(italian.played).isEqualTo(3)
    }

    @Test
    fun `a pool emptied on a word found ends the ladder there`() {
        val emptied = Ladders.of(ladder(1, 10, 8)).single()
        assertThat(emptied.over).isTrue()
        assertThat(emptied.climbed).isEqualTo(2)
        assertThat(Ladders.of(ladder(1, 10, 7)).single().over).isFalse()
    }
}
