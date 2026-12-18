package com.callbackdev.thatstheword.core.domain.share

import com.callbackdev.thatstheword.core.domain.game.FreePlay
import com.callbackdev.thatstheword.core.domain.game.Game
import com.callbackdev.thatstheword.core.domain.game.GridSet
import com.callbackdev.thatstheword.core.domain.game.GridsPlay
import com.callbackdev.thatstheword.core.domain.game.GridsSubmission
import com.callbackdev.thatstheword.core.domain.game.LadderClimb
import com.callbackdev.thatstheword.core.domain.game.LadderPlay
import com.callbackdev.thatstheword.core.domain.game.Submission
import com.callbackdev.thatstheword.core.domain.word
import com.callbackdev.thatstheword.core.domain.wordsOf
import com.callbackdev.thatstheword.core.model.GameMode
import com.callbackdev.thatstheword.core.model.GameSetup
import com.callbackdev.thatstheword.core.model.HintKind
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Level
import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Test
import java.time.LocalDate

class ShareTextTest {
    private val words = wordsOf("crane", "nacho", "trace", "react", "stale", "slate", "crank")
    private val labels = ShareText.Labels(
        appName = "That’s The Word",
        languageName = "English",
        modeName = "Free play",
        hard = "Hard",
        hints = { if (it == 1) "1 hint" else "$it hints" },
    )

    private fun game(mode: GameMode = GameMode.Daily(LocalDate.of(2027, 3, 14), 123), hard: Boolean = false) =
        Game.start(
            GameSetup(
                language = Language.ENGLISH,
                mode = mode,
                solution = word("crane"),
                hard = hard,
                interfaceLanguage = Language.ITALIAN,
                hintKinds = HintKind.entries.toSet(),
            ),
        )

    private fun Game.play(vararg guesses: String) =
        guesses.fold(this) { g, w -> (g.submit(word(w), words) as Submission.Accepted).game }

    @Test
    fun `a daily won, without the word`() {
        val text = ShareText.of(game().play("nacho", "trace", "crane"), labels)
        assertThat(text).isEqualTo(
            """
            That’s The Word · #123 · English · 3/6

            🟠🟠🟠▫️▫️
            ▫️🟦🟦🟠🟦
            🟦🟦🟦🟦🟦
            """.trimIndent(),
        )
        assertThat(text.lowercase()).doesNotContain("crane")
    }

    @Test
    fun `Hard and the hints are said, and a hint's attempt is in the score`() {
        val text = ShareText.of(game(hard = true).takeHint(HintKind.TRANSLATION).play("crank", "crane"), labels)
        assertThat(
            text.lines().take(2),
        ).containsExactly("That’s The Word · #123 · English · 3/6", "Hard · 1 hint").inOrder()
        assertThat(text.lines().drop(3)).hasSize(2)
    }

    @Test
    fun `a game lost says X`() {
        val text = ShareText.of(
            game(GameMode.Free(Level.BASE)).play("nacho", "trace", "react", "stale", "slate", "crank"),
            labels,
        )
        assertThat(text.lines().first()).isEqualTo("That’s The Word · Free play · English · X/6")
    }

    @Test
    fun `a four-letter word says its seven attempts, on rows as long as the word`() {
        val short = wordsOf("cake", "lake", "tack")
        val game = Game.start(
            GameSetup(
                language = Language.ENGLISH,
                mode = GameMode.Free(Level.BASE),
                solution = word("cake"),
                attempts = FreePlay.attempts(4),
                interfaceLanguage = Language.ENGLISH,
            ),
        )
        val won = listOf("tack", "lake", "cake").fold(game) { g, w ->
            (g.submit(word(w), short) as Submission.Accepted).game
        }
        assertThat(ShareText.of(won, labels)).isEqualTo(
            """
            That’s The Word · Free play · English · 3/7

            ▫️🟦🟠🟠
            ▫️🟦🟦🟦
            🟦🟦🟦🟦
            """.trimIndent(),
        )
    }

    @Test
    fun `the marks keep their shapes - a square here, a circle elsewhere`() {
        assertThat(ShareText.RIGHT_PLACE).isEqualTo("🟦")
        assertThat(ShareText.ELSEWHERE).isEqualTo("🟠")
        assertThat(ShareText.ABSENT).isEqualTo("▫️")
    }

    @Test
    fun `a ladder says its rungs and its pool, each rung's attempts, never a word`() {
        val ladderLabels = labels.copy(modeName = "Ladder")
        val first = Game.start(
            LadderPlay.first(
                GameSetup(
                    language = Language.ENGLISH,
                    mode = GameMode.Ladder(Level.BASE),
                    solution = word("crane"),
                    interfaceLanguage = Language.ITALIAN,
                    hintKinds = HintKind.entries.toSet(),
                ),
            ),
        ).play("nacho", "trace", "crane")
        val second = Game.start(LadderPlay.next(first, word("slate"), HintKind.entries.toSet()))
            .takeHint(HintKind.DEFINITION)
            .play("stale", "slate")
        val third = Game.start(LadderPlay.next(second, word("react"), emptySet())).play("trace").concede()
        val text = ShareText.of(LadderClimb(listOf(first, second, third)), ladderLabels)
        assertThat(text).isEqualTo(
            """
            That’s The Word · Ladder · English · 2/5 · 7/18
            1 hint

            3 · 3 · X
            """.trimIndent(),
        )
        assertThat(text).doesNotContain("CRANE")
        assertThrows(IllegalArgumentException::class.java) {
            ShareText.of(LadderClimb(listOf(first)), ladderLabels)
        }
    }

    @Test
    fun `a set says its kind and the attempts it took, each grid's attempt, never a word`() {
        val gridsLabels = labels.copy(modeName = "Four grids")
        var set = GridSet(
            GridsPlay.setups(
                Language.ENGLISH,
                Level.BASE,
                Language.ITALIAN,
                listOf("crane", "slate", "react", "trace").map {
                    word(it)
                },
            )
                .map { Game.start(it) },
        )
        fun type(vararg keys: String) = keys.forEach { key ->
            set = (set.submit(word(key), words) as GridsSubmission.Accepted).set
        }
        type("stale", "crane", "slate", "react")
        assertThrows(IllegalArgumentException::class.java) { ShareText.of(set, gridsLabels) }
        val left = set.concede()
        assertThat(ShareText.of(left, gridsLabels)).isEqualTo(
            """
            That’s The Word · Four grids · English · X/9

            2 · 3 · 4 · X
            """.trimIndent(),
        )
        type("trace")
        val text = ShareText.of(set, gridsLabels)
        assertThat(text).isEqualTo(
            """
            That’s The Word · Four grids · English · 5/9

            2 · 3 · 4 · 5
            """.trimIndent(),
        )
        assertThat(text).doesNotContain("CRANE")
    }
}
