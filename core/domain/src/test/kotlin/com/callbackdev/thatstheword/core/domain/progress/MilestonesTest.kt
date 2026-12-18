package com.callbackdev.thatstheword.core.domain.progress

import com.callbackdev.thatstheword.core.domain.DAY
import com.callbackdev.thatstheword.core.domain.daily
import com.callbackdev.thatstheword.core.domain.free
import com.callbackdev.thatstheword.core.domain.grids
import com.callbackdev.thatstheword.core.domain.ladder
import com.callbackdev.thatstheword.core.domain.translate
import com.callbackdev.thatstheword.core.domain.word
import com.callbackdev.thatstheword.core.model.GameMode
import com.callbackdev.thatstheword.core.model.GameState
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Milestone
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class MilestonesTest {
    private fun reached(games: List<GameRecord>, notebook: Int = 0) =
        Milestones.reached(Milestones.Facts(games, notebook))

    @Test
    fun `nothing yet`() {
        assertThat(reached(emptyList())).isEmpty()
    }

    @Test
    fun `seven dailies in a row`() {
        val six = (1L..6L).map { daily(DAY.minusDays(it)) }
        assertThat(reached(six)).doesNotContain(Milestone.SEVEN_DAILIES_IN_A_ROW)
        assertThat(reached(six + daily(DAY))).contains(Milestone.SEVEN_DAILIES_IN_A_ROW)
    }

    @Test
    fun `a first win in a foreign language`() {
        assertThat(reached(listOf(free()))).doesNotContain(Milestone.FIRST_FOREIGN_WIN)
        assertThat(reached(listOf(free(GameState.LOST, interfaceLanguage = Language.ENGLISH))))
            .doesNotContain(Milestone.FIRST_FOREIGN_WIN)
        assertThat(
            reached(listOf(free(interfaceLanguage = Language.ENGLISH))),
        ).containsExactly(Milestone.FIRST_FOREIGN_WIN)
    }

    @Test
    fun `a ladder's words in a foreign language are a win once it reaches the top`() {
        val foreign = Language.ENGLISH
        assertThat(reached(ladder(1, 3, 4, null, interfaceLanguage = foreign)))
            .doesNotContain(Milestone.FIRST_FOREIGN_WIN)
        assertThat(reached(ladder(1, 3, 4, 2, 3, 3, interfaceLanguage = foreign)))
            .containsExactly(Milestone.FIRST_FOREIGN_WIN)
    }

    @Test
    fun `a set's words in a foreign language are a win once every grid is found`() {
        val foreign = Language.ENGLISH
        assertThat(reached(grids(1, 3, 5, 2, null, interfaceLanguage = foreign)))
            .doesNotContain(Milestone.FIRST_FOREIGN_WIN)
        assertThat(reached(grids(1, 2, null, typed = 3, interfaceLanguage = foreign)))
            .doesNotContain(Milestone.FIRST_FOREIGN_WIN)
        assertThat(reached(grids(1, 3, 5, interfaceLanguage = foreign)))
            .containsExactly(Milestone.FIRST_FOREIGN_WIN)
    }

    @Test
    fun `a hundred words in the notebook`() {
        assertThat(reached(emptyList(), notebook = 99)).isEmpty()
        assertThat(reached(emptyList(), notebook = 100)).containsExactly(Milestone.HUNDRED_WORDS)
    }

    @Test
    fun `a day's daily won in all three languages`() {
        val two = listOf(daily(DAY), daily(DAY, language = Language.ENGLISH))
        assertThat(reached(two)).doesNotContain(Milestone.ONE_DAY_THREE_LANGUAGES)
        val three = two + daily(DAY, language = Language.SPANISH)
        assertThat(reached(three)).contains(Milestone.ONE_DAY_THREE_LANGUAGES)
        val otherDay = two + daily(DAY.minusDays(1), language = Language.SPANISH)
        assertThat(reached(otherDay)).doesNotContain(Milestone.ONE_DAY_THREE_LANGUAGES)
    }

    @Test
    fun `a milestone is unlocked once and never taken back`() {
        val facts = Milestones.Facts(emptyList(), 100)
        assertThat(Milestones.newlyReached(facts, emptySet())).containsExactly(Milestone.HUNDRED_WORDS)
        assertThat(Milestones.newlyReached(facts, setOf(Milestone.HUNDRED_WORDS))).isEmpty()
        // A notebook that shrinks below a hundred takes nothing away: nothing new, nothing lost.
        assertThat(Milestones.newlyReached(Milestones.Facts(emptyList(), 50), setOf(Milestone.HUNDRED_WORDS))).isEmpty()
    }

    @Test
    fun `how near each milestone is, never past it`() {
        val games = (1L..3L).map { daily(DAY.minusDays(it)) } +
            listOf(
                daily(DAY, language = Language.ENGLISH, interfaceLanguage = Language.ENGLISH),
                daily(DAY, language = Language.SPANISH, interfaceLanguage = Language.SPANISH, state = GameState.LOST),
            )
        val progress = Milestones.progress(Milestones.Facts(games, notebookSize = 42))
        assertThat(progress.getValue(Milestone.SEVEN_DAILIES_IN_A_ROW)).isEqualTo(Milestones.Progress(3, 7))
        assertThat(progress.getValue(Milestone.HUNDRED_WORDS).reached).isEqualTo(42)
        // No date has two languages won: English's is today's alone, Spanish's was missed.
        assertThat(progress.getValue(Milestone.ONE_DAY_THREE_LANGUAGES).reached).isEqualTo(1)
        assertThat(progress.getValue(Milestone.FIRST_FOREIGN_WIN).done).isFalse()

        // The dailies are five letters: one length of the four.
        assertThat(progress.getValue(Milestone.EVERY_LENGTH)).isEqualTo(Milestones.Progress(1, 4))

        val full = Milestones.progress(Milestones.Facts(emptyList(), notebookSize = 140))
        assertThat(full.getValue(Milestone.HUNDRED_WORDS).reached).isEqualTo(100)
        assertThat(full.getValue(Milestone.HUNDRED_WORDS).done).isTrue()
    }

    @Test
    fun `the three languages' progress counts one date's wins`() {
        val games = listOf(
            daily(DAY),
            daily(DAY, language = Language.ENGLISH),
            daily(DAY.minusDays(1), language = Language.SPANISH),
        )
        val progress = Milestones.progress(Milestones.Facts(games, 0)).getValue(Milestone.ONE_DAY_THREE_LANGUAGES)
        assertThat(progress.reached).isEqualTo(2)
        assertThat(progress.target).isEqualTo(3)
    }

    @Test
    fun `every length - a word found at four, five, six and seven letters in one language`() {
        // The daily gives the five.
        val three = listOf(free(solution = "lago"), daily(DAY), free(solution = "strada"))
        assertThat(Milestones.everyLength(emptyList())).isEqualTo(Milestones.Progress(0, 4))
        assertThat(Milestones.everyLength(three)).isEqualTo(Milestones.Progress(3, 4))
        assertThat(Milestones.everyLength(three).done).isFalse()
        // A second word of a length found adds nothing.
        assertThat(Milestones.everyLength(three + free(solution = "naso")).reached).isEqualTo(3)
        assertThat(Milestones.everyLength(three + free(solution = "mattina")).done).isTrue()
    }

    @Test
    fun `every length is a milestone like the others - reached with the fourth length, once`() {
        val three = listOf(free(solution = "naso"), free(), free(solution = "strada"))
        assertThat(reached(three)).doesNotContain(Milestone.EVERY_LENGTH)
        val four = three + free(solution = "mattina")
        assertThat(reached(four)).contains(Milestone.EVERY_LENGTH)
        val facts = Milestones.Facts(four, notebookSize = 0)
        assertThat(Milestones.newlyReached(facts, unlocked = emptySet())).containsExactly(Milestone.EVERY_LENGTH)
        assertThat(Milestones.newlyReached(facts, unlocked = setOf(Milestone.EVERY_LENGTH))).isEmpty()
        assertThat(Milestones.progress(facts).getValue(Milestone.EVERY_LENGTH).done).isTrue()
    }

    @Test
    fun `every length is one language's, and how near it is the nearest language's`() {
        val italian = listOf(free(solution = "lago"), daily(DAY), free(solution = "strada"))
        val english = listOf(
            free(solution = "morning", language = Language.ENGLISH),
            free(solution = "cake", language = Language.ENGLISH),
        )
        // The seven letters found in English do not close Italian's four.
        val progress = Milestones.everyLength(italian + english)
        assertThat(progress.done).isFalse()
        assertThat(progress.reached).isEqualTo(3)
        assertThat(Milestones.everyLength(english).reached).isEqualTo(2)
    }

    @Test
    fun `every length counts a game of any mode, a Bridge's grid by the length it has`() {
        val games = listOf(
            translate().copy(solution = word("strada", Language.ITALIAN)),
            free(solution = "lago").copy(mode = GameMode.Bridge, bridge = 1),
            free(solution = "mattina").copy(mode = GameMode.Bridge, bridge = 1),
            daily(DAY.minusDays(3), startedOn = DAY),
        )
        assertThat(Milestones.everyLength(games).done).isTrue()
        // A Bridge's words of three letters and of eight are not among the four.
        val outside = listOf(
            free(solution = "blu").copy(mode = GameMode.Bridge, bridge = 2),
            free(solution = "montagna").copy(mode = GameMode.Bridge, bridge = 2),
        )
        assertThat(Milestones.everyLength(outside).reached).isEqualTo(0)
    }

    @Test
    fun `every length - a word missed, a replay, a review and a lesson give nothing`() {
        val games = listOf(
            free(GameState.LOST, solution = "lago"),
            daily(DAY, practice = true),
            free(solution = "strada").copy(mode = GameMode.Review),
            free(solution = "mattina").copy(mode = GameMode.Guided),
            free(GameState.PLAYING, solution = "naso"),
        )
        assertThat(Milestones.everyLength(games).reached).isEqualTo(0)
    }

    @Test
    fun `every length - a ladder's words give the five once it reaches the top, a set's once it is found`() {
        assertThat(Milestones.everyLength(ladder(1, 3, 4, null)).reached).isEqualTo(0)
        assertThat(Milestones.everyLength(ladder(1, 3, 4, 2, 3, 3)).reached).isEqualTo(1)
        assertThat(Milestones.everyLength(grids(1, 3, 5, 2, null)).reached).isEqualTo(0)
        assertThat(Milestones.everyLength(grids(1, 3, 5)).reached).isEqualTo(1)
    }
}
