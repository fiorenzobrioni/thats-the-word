package com.callbackdev.thatstheword.core.domain.game

import com.callbackdev.thatstheword.core.domain.key
import com.callbackdev.thatstheword.core.domain.word
import com.callbackdev.thatstheword.core.domain.wordsOf
import com.callbackdev.thatstheword.core.model.GameMode
import com.callbackdev.thatstheword.core.model.GameSetup
import com.callbackdev.thatstheword.core.model.GameState
import com.callbackdev.thatstheword.core.model.HintKind
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Level
import com.callbackdev.thatstheword.core.model.Word
import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Test
import kotlin.random.Random

class FreePlayTest {
    private val level = listOf("crane", "stale", "nacho", "speed", "trace").map { word(it) }

    private fun played(key: String, solved: Boolean = true) = FreePlay.Played(word(key), solved)

    private fun draws(history: List<FreePlay.Played>, words: List<Word> = level): Set<Word> =
        (0 until 200).mapTo(HashSet()) { FreePlay.draw(words, history, Random(it)) }

    // A level with two words of four letters, one of five and six of seven.
    private val byLength = mapOf(
        4 to listOf("cake", "lake"),
        5 to listOf("crane"),
        7 to listOf("morning", "picture", "kitchen", "husband", "teacher", "weather"),
    ).mapValues { (_, keys) -> keys.map { word(it) } }

    private fun pool(vararg letters: Int) = FreePlay.pool(letters.toSet()) { byLength.getValue(it) }

    @Test
    fun `never one solved in free play before`() {
        val history = listOf(played("crane"), played("stale"))
        assertThat(draws(history)).containsExactly(word("nacho"), word("speed"), word("trace"))
    }

    @Test
    fun `never one of the last 200 free games, even missed`() {
        val history = listOf(played("crane", solved = false))
        assertThat(draws(history)).doesNotContain(word("crane"))
    }

    @Test
    fun `a missed word comes back once it is out of the last 200`() {
        val filler = (0 until FreePlay.RECENT).map { FreePlay.Played(word("zzzzz"), solved = false) }
        val history = listOf(played("crane", solved = false)) + filler
        assertThat(draws(history)).contains(word("crane"))
    }

    @Test
    fun `free play at a level where every word was played - the oldest come back`() {
        val history = listOf(played("speed"), played("crane"), played("stale"), played("nacho"), played("trace"))
        assertThat(draws(history)).containsExactly(word("speed"))
        assertThat(FreePlay.draw(level, history + played("speed"), Random(0))).isEqualTo(word("crane"))
    }

    @Test
    fun `the same random, the same word`() {
        assertThat(FreePlay.draw(level, emptyList(), Random(7))).isEqualTo(FreePlay.draw(level, emptyList(), Random(7)))
    }

    @Test
    fun `a four-letter word has seven attempts, a longer one six`() {
        assertThat(FreePlay.LENGTHS.associateWith { FreePlay.attempts(it) })
            .containsExactly(4, 7, 5, 6, 6, 6, 7, 6)
        // Free play has no shorter word and no longer one: a Bridge's three and eight letters are its own.
        assertThrows(IllegalArgumentException::class.java) { FreePlay.attempts(3) }
        assertThrows(IllegalArgumentException::class.java) { FreePlay.attempts(8) }
    }

    @Test
    fun `a four-letter word is played on its seven attempts, the last one with no hint`() {
        val short = wordsOf("cake", "lake", "make", "take", "bake", "fake", "wake", "rake")
        val start = Game.start(
            GameSetup(
                language = Language.ENGLISH,
                mode = GameMode.Free(Level.BASE),
                solution = word("cake"),
                attempts = FreePlay.attempts(4),
                interfaceLanguage = Language.ITALIAN,
                hintKinds = HintKind.entries.toSet(),
            ),
        )
        fun Game.play(vararg guesses: String) =
            guesses.fold(this) { game, guess -> (game.submit(word(guess), short) as Submission.Accepted).game }
        // Six neighbours tried, and the word still one letter away: what the seventh attempt is for.
        val six = start.play("lake", "make", "take", "bake", "fake", "wake")
        assertThat(six.state).isEqualTo(GameState.PLAYING)
        assertThat(six.attemptsLeft).isEqualTo(1)
        assertThat(six.hintsOffered).isEmpty()
        val found = six.play("cake")
        assertThat(found.state).isEqualTo(GameState.WON)
        assertThat(found.attemptsUsed).isEqualTo(7)
        assertThat(six.play("rake").state).isEqualTo(GameState.LOST)
        // A hint is an attempt of the seven, as of any game's.
        assertThat(start.takeHint(HintKind.LETTER).attemptsLeft).isEqualTo(6)
    }

    @Test
    fun `the letters never chosen are five alone, and a stray value is dropped`() {
        assertThat(FreePlay.letters(emptySet())).containsExactly(5)
        assertThat(FreePlay.letters(setOf(3, 8))).containsExactly(5)
        assertThat(FreePlay.letters(listOf(7, 4, 9, 4))).containsExactly(4, 7).inOrder()
        assertThat(FreePlay.letters(FreePlay.LENGTHS.toSet())).containsExactly(4, 5, 6, 7).inOrder()
    }

    @Test
    fun `a length is turned on and off, and the last one on stays`() {
        assertThat(FreePlay.toggle(FreePlay.FIVE_LETTERS, 7)).containsExactly(5, 7).inOrder()
        assertThat(FreePlay.toggle(setOf(6, 7), 4)).containsExactly(4, 6, 7).inOrder()
        assertThat(FreePlay.toggle(setOf(5, 7), 5)).containsExactly(7)
        assertThat(FreePlay.toggle(setOf(7), 7)).containsExactly(7)
        assertThrows(IllegalArgumentException::class.java) { FreePlay.toggle(FreePlay.FIVE_LETTERS, 8) }
    }

    @Test
    fun `a new word's length is to tell when the letters are several, and only then`() {
        assertThat(FreePlay.several(FreePlay.FIVE_LETTERS)).isFalse()
        assertThat(FreePlay.several(setOf(7))).isFalse()
        assertThat(FreePlay.several(setOf(5, 6))).isTrue()
        assertThat(FreePlay.several(setOf(4, 5, 6, 7))).isTrue()
        // What free play cannot have is not a length: five alone again.
        assertThat(FreePlay.several(emptySet())).isFalse()
        assertThat(FreePlay.several(setOf(5, 9))).isFalse()
    }

    @Test
    fun `a word says its shape whenever it may not be five letters on six attempts`() {
        // 1.0's game says nothing more than it did.
        assertThat(FreePlay.saysShape(FreePlay.FIVE_LETTERS, 5)).isFalse()
        assertThat(FreePlay.saysShape(emptySet(), 5)).isFalse()
        // Any other choice: every word says it, the five-letter one too, for it might have been another.
        assertThat(FreePlay.saysShape(setOf(5, 6), 5)).isTrue()
        assertThat(FreePlay.saysShape(setOf(5, 6), 6)).isTrue()
        assertThat(FreePlay.saysShape(setOf(7), 7)).isTrue()
        assertThat(FreePlay.saysShape(setOf(4, 5, 6, 7), 4)).isTrue()
        // A long word under way, taken up after the letters went back to five.
        assertThat(FreePlay.saysShape(FreePlay.FIVE_LETTERS, 7)).isTrue()
    }

    @Test
    fun `three lengths in a row or more are said as a stretch, the others one by one`() {
        assertThat(FreePlay.stretch(setOf(4, 5, 6, 7))).isEqualTo(4..7)
        assertThat(FreePlay.stretch(setOf(4, 5, 6))).isEqualTo(4..6)
        assertThat(FreePlay.stretch(setOf(7, 5, 6))).isEqualTo(5..7)
        // Two are an «and», whether they stand in a row or not.
        assertThat(FreePlay.stretch(setOf(5, 6))).isNull()
        assertThat(FreePlay.stretch(setOf(4, 7))).isNull()
        assertThat(FreePlay.stretch(setOf(4, 5, 7))).isNull()
        assertThat(FreePlay.stretch(setOf(4, 6, 7))).isNull()
        assertThat(FreePlay.stretch(setOf(6))).isNull()
        // Nothing chosen is five alone.
        assertThat(FreePlay.stretch(emptySet())).isNull()
        // Every choice a player can make is said one way or the other.
        val choices = (1 until 16).map { bits ->
            FreePlay.LENGTHS.filterIndexedTo(HashSet()) { i, _ ->
                bits shr i and 1 ==
                    1
            }
        }
        assertThat(choices.count { FreePlay.stretch(it) != null }).isEqualTo(3)
    }

    @Test
    fun `several lengths are one pool, the shortest first`() {
        assertThat(pool(7, 4).map { it.key() })
            .containsExactly("cake", "lake", "morning", "picture", "kitchen", "husband", "teacher", "weather")
            .inOrder()
        assertThat(pool(5)).containsExactly(word("crane"))
        // Nothing chosen: five letters, as before there was a choice.
        assertThat(pool()).containsExactly(word("crane"))
    }

    @Test
    fun `in one pool a length comes as often as the level has words of it`() {
        val words = pool(4, 7)
        val drawn = (0 until 4000).map { FreePlay.draw(words, emptyList(), Random(it)) }
        assertThat(drawn.toSet()).containsExactlyElementsIn(words)
        // Two words of eight have four letters: a four-letter word one time in four.
        assertThat(drawn.count { it.length == 4 }).isIn(900..1100)
    }

    @Test
    fun `in one pool no word comes back before the others were met, whatever its length`() {
        val words = pool(4, 7)
        val short = listOf(played("cake"), played("lake"))
        assertThat(draws(short, words).map { it.length }.toSet()).containsExactly(7)
        // Every word found: the oldest comes back, a short one before the long ones met after it.
        val all = short + byLength.getValue(7).map { FreePlay.Played(it, solved = true) }
        assertThat(draws(all, words)).containsExactly(word("cake"))
    }

    @Test
    fun `a length turned off leaves its words out of the draw, and its games in the history`() {
        // Seven letters were played, and are off now: the four-letter words alone come.
        val history = listOf(played("morning"), played("picture", solved = false), played("cake"))
        assertThat(draws(history, pool(4))).containsExactly(word("lake"))
        // Turned on again, a word found then is still found.
        assertThat(draws(history, pool(4, 7))).containsNoneOf(word("morning"), word("picture"), word("cake"))
    }
}
