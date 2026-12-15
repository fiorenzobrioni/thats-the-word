package com.callbackdev.thatstheword.core.domain.progress

import com.callbackdev.thatstheword.core.domain.DAY
import com.callbackdev.thatstheword.core.domain.free
import com.callbackdev.thatstheword.core.domain.grids
import com.callbackdev.thatstheword.core.model.Language
import com.google.common.truth.Truth.assertThat
import org.junit.Test

/** The sets of grids counted whole (PLANNING.md §4.14): played once over, two grids and four apart. */
class GridSetsTest {
    private val records =
        // Two grids found, on the fifth word.
        grids(1, 3, 5) +
            // Four grids, three found: not a set found.
            grids(3, 5, 8, 3, null) +
            // Four grids found on the ninth word.
            grids(7, 9, 4, 6, 2) +
            // Two grids under way, one found.
            grids(11, 2, null, typed = 3) +
            // Another language's.
            grids(13, 2, 4, language = Language.ENGLISH) +
            free()

    @Test
    fun `a set counts once it is over, by the attempts it took, two grids and four apart`() {
        val italian = LanguageProgress.of(records, Language.ITALIAN, DAY)
        val two = italian.of(ProgressMode.TWO_GRIDS)
        assertThat(two.statistics.played).isEqualTo(1)
        assertThat(two.statistics.won).isEqualTo(1)
        assertThat(two.statistics.distribution).containsExactly(5, 1)
        assertThat(two.latestWon).isTrue()
        val four = italian.of(ProgressMode.FOUR_GRIDS)
        assertThat(four.statistics.played).isEqualTo(2)
        assertThat(four.statistics.won).isEqualTo(1)
        assertThat(four.statistics.lost).isEqualTo(1)
        assertThat(four.statistics.distribution).containsExactly(9, 1)
        assertThat(four.latestWon).isTrue()
        assertThat(four.latestAttempts).isEqualTo(9)
    }

    @Test
    fun `a set's grids are no free words`() {
        val italian = LanguageProgress.of(records, Language.ITALIAN, DAY)
        assertThat(italian.of(ProgressMode.FREE).statistics.played).isEqualTo(1)
        assertThat(italian.played).isEqualTo(4)
    }

    @Test
    fun `a set is won only when every grid was found`() {
        assertThat(GridSets.won(records)).containsExactly(1L, 7L, 13L)
        val underWay = GridSets.of(grids(1, 2, null, typed = 3)).single()
        assertThat(underWay.over).isFalse()
        assertThat(underWay.found).isEqualTo(1)
    }
}
