package com.callbackdev.thatstheword.core.domain.game

import com.callbackdev.thatstheword.core.domain.word
import com.callbackdev.thatstheword.core.domain.wordsOf
import com.callbackdev.thatstheword.core.model.GameMode
import com.callbackdev.thatstheword.core.model.GameSetup
import com.callbackdev.thatstheword.core.model.GameState
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Level
import com.callbackdev.thatstheword.core.model.Mark
import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Test
import kotlin.random.Random

/** Several grids (PLANNING.md §4.14): one word typed, played in every grid not yet found. */
class GridsPlayTest {
    private val words =
        wordsOf("crane", "crate", "trace", "slate", "pious", "audio", "house", "mouse", "lemon", "react")

    private fun set(vararg solutions: String, interfaceLanguage: Language = Language.ITALIAN): GridSet = GridSet(
        GridsPlay.setups(Language.ENGLISH, Level.BASE, interfaceLanguage, solutions.map { word(it) })
            .map { Game.start(it) },
    )

    private fun GridSet.guess(vararg keys: String): GridSet = keys.fold(this) { set, key ->
        (set.submit(word(key), words) as GridsSubmission.Accepted).set
    }

    @Test
    fun `two grids on seven attempts, four on nine, no Hard and no hints`() {
        val two = set("crane", "house")
        assertThat(two.attempts).isEqualTo(7)
        val four = set("crane", "house", "lemon", "audio")
        assertThat(four.attempts).isEqualTo(9)
        assertThat(four.mode).isEqualTo(GameMode.Grids(4, Level.BASE))
        // A foreign word, and still no hint: a hint is one grid's, the attempts every grid's.
        assertThat(four.grids.all { !it.setup.hintsAllowed && it.hintsOffered.isEmpty() && !it.setup.hard }).isTrue()
    }

    @Test
    fun `a set is two grids or four, each another word`() {
        assertThrows(IllegalArgumentException::class.java) { GameMode.Grids(3, Level.BASE) }
        assertThrows(IllegalArgumentException::class.java) {
            GridsPlay.setups(Language.ENGLISH, Level.BASE, Language.ITALIAN, listOf(word("crane"), word("crane")))
        }
    }

    @Test
    fun `a word typed is played in every grid, with each grid's marks`() {
        val submission = set("crane", "house").submit(word("slate"), words) as GridsSubmission.Accepted
        assertThat(submission.set.attemptsUsed).isEqualTo(1)
        assertThat(submission.set.attemptsLeft).isEqualTo(6)
        assertThat(submission.guesses.map { it?.word }).containsExactly(word("slate"), word("slate")).inOrder()
        // SLATE against CRANE: A in place, E in place; against HOUSE: S elsewhere, E in place.
        assertThat(submission.guesses[0]?.marks)
            .containsExactly(Mark.ABSENT, Mark.ABSENT, Mark.RIGHT_PLACE, Mark.ABSENT, Mark.RIGHT_PLACE).inOrder()
        assertThat(submission.guesses[1]?.marks)
            .containsExactly(Mark.ELSEWHERE, Mark.ABSENT, Mark.ABSENT, Mark.ABSENT, Mark.RIGHT_PLACE).inOrder()
    }

    @Test
    fun `a word refused is refused once, and costs nothing`() {
        val set = set("crane", "house")
        assertThat(set.submit(word("cran"), words)).isEqualTo(GridsSubmission.Refused(Refusal.TooShort))
        assertThat(set.submit(word("zzzzz"), words)).isEqualTo(GridsSubmission.Refused(Refusal.NotAWord))
        assertThat(set.attemptsUsed).isEqualTo(0)
    }

    @Test
    fun `a grid found closes, takes no more rows and keeps its own`() {
        val set = set("crane", "house").guess("slate", "crane", "mouse")
        val (found, open) = set.grids
        assertThat(found.state).isEqualTo(GameState.WON)
        assertThat(found.guesses.map { it.word }).containsExactly(word("slate"), word("crane")).inOrder()
        assertThat(open.guesses).hasSize(3)
        assertThat(set.found).isEqualTo(1)
        assertThat(set.foundOn).containsExactly(2, null).inOrder()
        assertThat(set.over).isFalse()
        // The next word goes to the open grid alone.
        val next = set.submit(word("house"), words) as GridsSubmission.Accepted
        assertThat(next.guesses[0]).isNull()
        assertThat(next.set.won).isTrue()
        assertThat(next.set.over).isTrue()
        assertThat(next.set.attemptsUsed).isEqualTo(4)
        assertThat(next.set.foundOn).containsExactly(2, 4).inOrder()
    }

    @Test
    fun `any grid may be found first, and the set is won on the word that finds the last`() {
        val set = set("crane", "house").guess("house")
        assertThat(set.foundOn).containsExactly(null, 1).inOrder()
        val won = set.guess("crane")
        assertThat(won.won).isTrue()
        assertThat(won.attemptsUsed).isEqualTo(2)
    }

    @Test
    fun `out of attempts, the grids not found are lost and the set is over`() {
        val set = set("crane", "house").guess("crane", "slate", "pious", "audio", "lemon", "react", "trace")
        assertThat(set.attemptsLeft).isEqualTo(0)
        assertThat(set.over).isTrue()
        assertThat(set.won).isFalse()
        assertThat(set.found).isEqualTo(1)
        assertThat(set.grids.map { it.state }).containsExactly(GameState.WON, GameState.LOST).inOrder()
        assertThat(set.submit(word("house"), words)).isEqualTo(GridsSubmission.Refused(Refusal.Finished))
    }

    @Test
    fun `a set is left only once a word was tried, every open grid lost with it`() {
        val fresh = set("crane", "house")
        assertThat(fresh.concedable).isFalse()
        assertThrows(IllegalStateException::class.java) { fresh.concede() }
        val left = fresh.guess("crane", "slate").concede()
        assertThat(left.over).isTrue()
        assertThat(left.grids.map { it.state }).containsExactly(GameState.WON, GameState.LOST).inOrder()
        assertThat(left.foundOn).containsExactly(1, null).inOrder()
        assertThat(left.concedable).isFalse()
    }

    @Test
    fun `a key marks each open grid, and sinks only when no open grid has its letter`() {
        val set = set("crane", "house").guess("slate")
        val s = word("s")[0]
        val l = word("l")[0]
        val e = word("e")[0]
        assertThat(set.marks(s)).containsExactly(Mark.ABSENT, Mark.ELSEWHERE).inOrder()
        assertThat(set.marks(e)).containsExactly(Mark.RIGHT_PLACE, Mark.RIGHT_PLACE).inOrder()
        assertThat(set.sunk(s)).isFalse()
        assertThat(set.sunk(l)).isTrue()
        // CRANE found: its grid says nothing more, and S is in no open grid's word but HOUSE's.
        val found = set.guess("crane")
        assertThat(found.marks(word("c")[0])).containsExactly(null, Mark.ABSENT).inOrder()
        assertThat(found.sunk(word("c")[0])).isTrue()
        assertThat(found.sunk(word("n")[0])).isTrue()
        assertThat(found.sunk(s)).isFalse()
    }

    @Test
    fun `grids that do not share their words are no set`() {
        val (a, b) = GridsPlay.setups(
            Language.ENGLISH,
            Level.BASE,
            Language.ITALIAN,
            listOf(word("crane"), word("house")),
        )
        assertThrows(IllegalArgumentException::class.java) {
            GridSet(listOf(Game.restore(a, listOf(Move.Guessed(word("slate")))), Game.start(b)))
        }
        // A grid behind the others is only one found.
        assertThrows(IllegalArgumentException::class.java) {
            GridSet(
                listOf(
                    Game.restore(a, listOf(Move.Guessed(word("slate")))),
                    Game.restore(b, listOf(Move.Guessed(word("slate")), Move.Guessed(word("mouse")))),
                ),
            )
        }
    }

    @Test
    fun `the words are each another, drawn by free play's rules`() {
        val level = listOf("crane", "crate", "trace", "slate", "house").map { word(it) }
        val played =
            listOf(FreePlay.Played(word("crane"), solved = true), FreePlay.Played(word("crate"), solved = false))
        repeat(20) { seed ->
            val drawn = GridsPlay.draw(level, 2, played, Random(seed))
            assertThat(drawn.toSet()).hasSize(2)
            // The recent and the solved wait while fresh words are left.
            assertThat(drawn).containsNoneOf(word("crane"), word("crate"))
        }
        val four = GridsPlay.draw(level, 4, played, Random(1))
        assertThat(four.toSet()).hasSize(4)
        assertThrows(IllegalArgumentException::class.java) { GridsPlay.draw(level.take(3), 4, emptyList(), Random(1)) }
    }
}
