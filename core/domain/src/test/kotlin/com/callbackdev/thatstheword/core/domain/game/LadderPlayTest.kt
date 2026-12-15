package com.callbackdev.thatstheword.core.domain.game

import com.callbackdev.thatstheword.core.domain.word
import com.callbackdev.thatstheword.core.domain.wordsOf
import com.callbackdev.thatstheword.core.model.GameMode
import com.callbackdev.thatstheword.core.model.GameSetup
import com.callbackdev.thatstheword.core.model.GameState
import com.callbackdev.thatstheword.core.model.HintKind
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Level
import com.callbackdev.thatstheword.core.model.Mark
import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Test
import kotlin.random.Random

/** The Ladder (PLANNING.md §4.13): the row given, the pool, the next word, the climb. */
class LadderPlayTest {
    private val words =
        wordsOf("crane", "crate", "trace", "slate", "pious", "audio", "house", "mouse", "lemon", "react")

    private fun first(solution: String, interfaceLanguage: Language = Language.ENGLISH) = Game.start(
        LadderPlay.first(
            GameSetup(
                language = Language.ENGLISH,
                mode = GameMode.Ladder(Level.BASE),
                solution = word(solution),
                interfaceLanguage = interfaceLanguage,
                hintKinds = HintKind.entries.toSet(),
            ),
        ),
    )

    private fun Game.guess(vararg keys: String): Game = keys.fold(this) { game, key ->
        (game.submit(word(key), words) as Submission.Accepted).game
    }

    @Test
    fun `the first rung has the whole pool and no row given`() {
        val game = first("crane")
        assertThat(game.setup.attempts).isEqualTo(LadderPlay.POOL)
        assertThat(game.given).isNull()
        assertThat(game.setup.hard).isFalse()
    }

    @Test
    fun `the next rung starts from the word found, on the pool it left, its row given free`() {
        val found = first("crane").guess("slate", "crane")
        val next = Game.start(LadderPlay.next(found, word("react"), emptySet()))
        assertThat(next.setup.attempts).isEqualTo(LadderPlay.POOL - 2)
        assertThat(next.attemptsLeft).isEqualTo(LadderPlay.POOL - 2)
        assertThat(next.attemptsUsed).isEqualTo(0)
        assertThat(next.given?.word).isEqualTo(word("crane"))
        // CRANE against REACT: A in place, C, R and E elsewhere, N absent.
        assertThat(next.given?.marks).containsExactly(
            Mark.ELSEWHERE,
            Mark.ELSEWHERE,
            Mark.RIGHT_PLACE,
            Mark.ABSENT,
            Mark.ELSEWHERE,
        ).inOrder()
        assertThat(next.guesses).isEmpty()
    }

    @Test
    fun `the row given is a clue, read by the keyboard and the letter hint`() {
        val found = first("crane").guess("crane")
        val next = Game.start(LadderPlay.next(found, word("crate"), setOf(HintKind.LETTER)))
            .let { Game.restore(it.setup.copy(interfaceLanguage = Language.ITALIAN), emptyList()) }
        assertThat(next.keyboard[word("n")[0]]).isEqualTo(Mark.ABSENT)
        assertThat(next.keyboard[word("c")[0]]).isEqualTo(Mark.RIGHT_PLACE)
        // C, R, A in place from the row given: the letter hint reveals the fourth place, T.
        assertThat(next.takeHint(HintKind.LETTER).revealed).isEqualTo(3)
    }

    @Test
    fun `a ladder climbs on only from a word found, below the top, with an attempt left`() {
        val found = first("crane").guess("crane")
        assertThat(LadderPlay.climbsOn(found, 1)).isTrue()
        assertThat(LadderPlay.climbsOn(found, LadderPlay.RUNGS)).isFalse()
        val lost = first("crane").guess(*Array(LadderPlay.POOL) { "slate" })
        assertThat(lost.state).isEqualTo(GameState.LOST)
        assertThat(LadderPlay.climbsOn(lost, 1)).isFalse()
        assertThrows(IllegalStateException::class.java) { LadderPlay.next(lost, word("trace"), emptySet()) }
        // A word found on the pool's last attempt: the ladder ends there.
        val last = Game.start(first("crane").setup.copy(attempts = 1)).guess("crane")
        assertThat(last.state).isEqualTo(GameState.WON)
        assertThat(LadderPlay.climbsOn(last, 1)).isFalse()
    }

    @Test
    fun `the next word shares a letter with the row given, and at most two in place`() {
        assertThat(LadderPlay.fits(word("crane"), word("react"))).isTrue()
        assertThat(LadderPlay.fits(word("crane"), word("slate"))).isTrue()
        // Nothing in common: a row that tells nothing.
        assertThat(LadderPlay.fits(word("crane"), word("pious"))).isFalse()
        // Three and four in place: little left to find.
        assertThat(LadderPlay.fits(word("crane"), word("trace"))).isFalse()
        assertThat(LadderPlay.fits(word("crane"), word("crate"))).isFalse()
        assertThat(LadderPlay.fits(word("house"), word("mouse"))).isFalse()
        assertThat(LadderPlay.fits(word("crane"), word("crane"))).isFalse()
    }

    @Test
    fun `drawn by free play's rules among the words that fit`() {
        val level = listOf("crane", "crate", "trace", "slate", "pious", "lemon").map { word(it) }
        val drawn = (0 until 200).mapTo(HashSet()) {
            LadderPlay.draw(level, word("crane"), emptyList(), Random(it))
        }
        assertThat(drawn).containsExactly(word("slate"), word("lemon"))
        val history = listOf(FreePlay.Played(word("slate"), solved = true))
        val fresh = (0 until 200).mapTo(HashSet()) { LadderPlay.draw(level, word("crane"), history, Random(it)) }
        assertThat(fresh).containsExactly(word("lemon"))
        // The first rung: any word of the level.
        val any = (0 until 300).mapTo(HashSet()) { LadderPlay.draw(level, null, emptyList(), Random(it)) }
        assertThat(any).hasSize(level.size)
    }

    @Test
    fun `a level where nothing fits still gives a next word, never the same`() {
        val level = listOf(word("crane"), word("pious"))
        assertThat(LadderPlay.draw(level, word("crane"), emptyList(), Random(1))).isEqualTo(word("pious"))
    }

    @Test
    fun `a ladder is over at the top, on a rung lost or left, or on a pool emptied`() {
        val one = first("crane").guess("slate", "crane")
        assertThat(LadderClimb(listOf(one)).over).isFalse()
        assertThat(LadderClimb(listOf(one)).climbed).isEqualTo(1)
        assertThat(LadderClimb(listOf(one)).poolLeft).isEqualTo(LadderPlay.POOL - 2)
        var rungs = listOf(one)
        for (next in listOf("trace", "slate", "lemon", "mouse")) {
            rungs = rungs + Game.start(LadderPlay.next(rungs.last(), word(next), emptySet())).guess(next)
        }
        val top = LadderClimb(rungs)
        assertThat(top.top).isTrue()
        assertThat(top.over).isTrue()
        assertThat(top.attemptsUsed).isEqualTo(6)
        assertThat(top.poolLeft).isEqualTo(LadderPlay.POOL - 6)
        val left = Game.start(LadderPlay.next(one, word("trace"), emptySet())).concede()
        assertThat(LadderClimb(listOf(one, left)).over).isTrue()
        assertThat(LadderClimb(listOf(one, left)).climbed).isEqualTo(1)
    }

    @Test
    fun `a ladder begun is left at its rung, tried or not, a first rung never tried is not`() {
        assertThat(first("crane").concedable).isFalse()
        assertThat(first("crane").guess("slate").concedable).isTrue()
        val next = Game.start(LadderPlay.next(first("crane").guess("crane"), word("trace"), emptySet()))
        assertThat(next.concedable).isTrue()
        val left = next.concede()
        assertThat(left.state).isEqualTo(GameState.LOST)
        assertThat(Game.restore(next.setup, emptyList(), conceded = true).state).isEqualTo(GameState.LOST)
    }

    @Test
    fun `a row given belongs to a Ladder's rung only, and is another word`() {
        val setup = first("crane").setup
        assertThrows(IllegalArgumentException::class.java) {
            setup.copy(mode = GameMode.Free(Level.BASE), given = word("trace"))
        }
        assertThrows(IllegalArgumentException::class.java) { setup.copy(given = word("crane")) }
    }

    @Test
    fun `hints in a foreign language cost the pool, none on its last attempt`() {
        val game = first("crane", interfaceLanguage = Language.ITALIAN)
        assertThat(game.hintsOffered).isNotEmpty()
        val hinted = game.takeHint(HintKind.TRANSLATION)
        assertThat(hinted.attemptsLeft).isEqualTo(LadderPlay.POOL - 1)
        val lastAttempt = Game.start(game.setup.copy(attempts = 1))
        assertThat(lastAttempt.hintsOffered).isEmpty()
        assertThat(first("crane").hintsOffered).isEmpty()
    }
}
