package com.callbackdev.thatstheword.core.domain.notebook

import com.callbackdev.thatstheword.core.domain.DAY
import com.callbackdev.thatstheword.core.domain.daily
import com.callbackdev.thatstheword.core.domain.free
import com.callbackdev.thatstheword.core.domain.word
import com.callbackdev.thatstheword.core.model.GameMode
import com.callbackdev.thatstheword.core.model.GameState
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.NotebookEntry
import com.callbackdev.thatstheword.core.model.Word
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

/** Review's intervals and the words due (PLANNING.md §4.11; the owner, PLANNING §15, Open 27). */
class ReviewTest {
    private fun it(key: String) = word(key, Language.ITALIAN)

    private fun entry(key: String, met: LocalDate = DAY, language: Language = Language.ITALIAN) = NotebookEntry(
        language = language,
        word = word(key, language),
        firstMet = met,
        lastMet = met,
        timesMet = 1,
        solved = 1,
        missed = 0,
        withHints = 0,
        savedByHand = false,
    )

    private fun review(state: GameState, on: LocalDate = DAY, language: Language = Language.ITALIAN) =
        daily(on, state, language = language, interfaceLanguage = Language.ENGLISH).copy(
            mode = GameMode.Review,
            attempts = 4,
            attemptsUsed = 2,
        )

    private val always: (Word) -> Boolean = { true }

    @Test
    fun `a word met comes back the next day, then at each interval it is found`() {
        var entry = Notebook.afterGame(null, daily(DAY), DAY)!!
        assertThat(entry.reviewStep).isEqualTo(0)
        assertThat(entry.reviewDue).isEqualTo(DAY.plusDays(1))
        var day = entry.reviewDue
        val gaps = mutableListOf<Long>()
        repeat(8) {
            entry = Review.after(entry, won = true, date = day)
            gaps += entry.reviewDue.toEpochDay() - day.toEpochDay()
            day = entry.reviewDue
        }
        // 3, 7, 14, 30, 60, 120, then 120 again: the last interval holds.
        assertThat(gaps).containsExactly(3L, 7L, 14L, 30L, 60L, 120L, 120L, 120L).inOrder()
    }

    @Test
    fun `a word found again at the last interval is learned, and out of the review`() {
        var entry = Notebook.afterGame(null, daily(DAY), DAY)!!
        var day = entry.reviewDue
        // Six reviews found take it to the last interval, still reviewed.
        repeat(6) {
            entry = Review.after(entry, won = true, date = day)
            day = entry.reviewDue
        }
        assertThat(entry.reviewStep).isEqualTo(Review.INTERVALS.lastIndex)
        assertThat(entry.learned).isFalse()
        // The seventh, at 120 days: learned.
        entry = Review.after(entry, won = true, date = day)
        assertThat(entry.learned).isTrue()
        assertThat(Review.due(listOf(entry), emptyList(), Language.ITALIAN, Language.ENGLISH, entry.reviewDue, always))
            .isEmpty()
        assertThat(Review.next(listOf(entry), Language.ITALIAN, day, always)).isNull()
        // Found in a game, it stays learned; found with a hint, it stays as it was.
        val found = Notebook.afterGame(entry, free(GameState.WON), day.plusDays(5))!!
        assertThat(found.learned).isTrue()
        assertThat(Notebook.afterGame(entry, daily(day.plusDays(5), hints = 1), day.plusDays(5))!!.learned).isTrue()
        // Missed in a counted game: reviewed again, from the first interval.
        val missed = Notebook.afterGame(entry, free(GameState.LOST), day.plusDays(5))!!
        assertThat(missed.learned).isFalse()
        assertThat(missed.reviewStep).isEqualTo(0)
        assertThat(missed.reviewDue).isEqualTo(day.plusDays(6))
    }

    @Test
    fun `a word known by the player's word, and reviewed again`() {
        val met = entry("cuore").copy(reviewStep = 2, reviewDue = DAY.plusDays(4))
        val known = Review.known(met)
        assertThat(known).isEqualTo(met.copy(learned = true))
        assertThat(Review.due(listOf(known), emptyList(), Language.ITALIAN, Language.ENGLISH, DAY.plusDays(9), always))
            .isEmpty()
        // Reviewed again: due today, at the first interval.
        val again = Review.again(known, DAY.plusDays(9))
        assertThat(again).isEqualTo(met.copy(reviewStep = 0, reviewDue = DAY.plusDays(9)))
        assertThat(Review.due(listOf(again), emptyList(), Language.ITALIAN, Language.ENGLISH, DAY.plusDays(9), always))
            .containsExactly(it("cuore"))
    }

    @Test
    fun `a review missed sends the word back to the first interval`() {
        val far = entry("cuore").copy(reviewStep = 4, reviewDue = DAY)
        val missed = Review.after(far, won = false, date = DAY)
        assertThat(missed.reviewStep).isEqualTo(0)
        assertThat(missed.reviewDue).isEqualTo(DAY.plusDays(1))
        // Nothing else of the word changes.
        assertThat(missed.copy(reviewStep = far.reviewStep, reviewDue = far.reviewDue)).isEqualTo(far)
    }

    @Test
    fun `a word met again in a game moves by that game's result`() {
        val first = Notebook.afterGame(null, daily(DAY), DAY)!!.copy(reviewStep = 2)
        val later = DAY.plusDays(10)
        val found = Notebook.afterGame(first, free(GameState.WON), later)!!
        assertThat(found.reviewStep).isEqualTo(3)
        assertThat(found.reviewDue).isEqualTo(later.plusDays(14))
        val missed = Notebook.afterGame(first, free(GameState.LOST), later)!!
        assertThat(missed.reviewStep).isEqualTo(0)
        assertThat(missed.reviewDue).isEqualTo(later.plusDays(1))
    }

    @Test
    fun `a phone carried west never makes a word due before it was met`() {
        val met = entry("cuore", met = DAY).copy(lastMet = DAY.plusDays(1))
        // Its date read a day behind the last meeting, then missed: back to one day after the meeting.
        val missed = Review.after(met, won = false, date = DAY)
        assertThat(missed.reviewDue).isEqualTo(DAY.plusDays(2))
    }

    @Test
    fun `a word found again with a hint stays where it was in its review`() {
        val first = Notebook.afterGame(null, daily(DAY), DAY)!!.copy(reviewStep = 2, reviewDue = DAY.plusDays(7))
        val later = DAY.plusDays(10)
        val hinted = Notebook.afterGame(first, daily(later, hints = 1), later)!!
        assertThat(hinted.reviewStep).isEqualTo(2)
        assertThat(hinted.reviewDue).isEqualTo(DAY.plusDays(7))
        // The game is still counted in the word's own lines.
        assertThat(hinted.withHints).isEqualTo(1)
        assertThat(hinted.timesMet).isEqualTo(2)
        // Missed with a hint is missed: back to the first.
        val missed = Notebook.afterGame(first, daily(later, GameState.LOST, hints = 1), later)!!
        assertThat(missed.reviewStep).isEqualTo(0)
    }

    @Test
    fun `a review is study, not a result - counted nowhere, nothing kept in the notebook`() {
        val record = review(GameState.WON)
        assertThat(record.counted).isFalse()
        assertThat(Notebook.afterGame(entry("cuore"), record, DAY)).isNull()
    }

    @Test
    fun `the words due, the longest overdue first, then the earliest met`() {
        val entries = listOf(
            entry("cuore").copy(reviewDue = DAY),
            entry("gatto", met = DAY.minusDays(9)).copy(reviewDue = DAY.minusDays(3)),
            entry("verde", met = DAY.minusDays(20)).copy(reviewDue = DAY),
            entry("fiore").copy(reviewDue = DAY.plusDays(1)),
            entry("heart", language = Language.ENGLISH).copy(reviewDue = DAY),
        )
        val due = Review.due(entries, emptyList(), Language.ITALIAN, Language.ENGLISH, DAY, always)
        assertThat(due).containsExactly(it("gatto"), it("verde"), it("cuore")).inOrder()
        // Some due today: the next come tomorrow.
        assertThat(Review.next(entries, Language.ITALIAN, DAY, always)).isEqualTo(DAY.plusDays(1))
        // A word with nothing to show is never waited for.
        val later = entries.filter { it.reviewDue.isAfter(DAY) }
        assertThat(Review.next(later, Language.ITALIAN, DAY, always)).isEqualTo(DAY.plusDays(1))
        assertThat(Review.next(entries, Language.ITALIAN, DAY) { it == it("fiore") }).isEqualTo(DAY.plusDays(1))
        assertThat(Review.next(entries, Language.ITALIAN, DAY) { false }).isNull()
    }

    @Test
    fun `no review in the interface's own language`() {
        val entries = listOf(entry("cuore").copy(reviewDue = DAY))
        assertThat(Review.due(entries, emptyList(), Language.ITALIAN, Language.ITALIAN, DAY, always)).isEmpty()
    }

    @Test
    fun `a word with nothing to show is not offered`() {
        val entries = listOf(entry("cuore").copy(reviewDue = DAY), entry("gatto").copy(reviewDue = DAY))
        val due = Review.due(entries, emptyList(), Language.ITALIAN, Language.ENGLISH, DAY) { it != it("cuore") }
        assertThat(due).containsExactly(it("gatto"))
    }

    @Test
    fun `at most twenty reviews a language a day, those finished today counted`() {
        val keys = (0 until 30).map { i -> "a" + ('a' + i / 26) + ('a' + i % 26) + "aa" }
        val entries = keys.map { entry(it).copy(reviewDue = DAY) }
        val none = emptyList<com.callbackdev.thatstheword.core.domain.progress.GameRecord>()
        assertThat(Review.due(entries, none, Language.ITALIAN, Language.ENGLISH, DAY, always)).hasSize(20)
        val done = List(15) { review(GameState.WON) } + review(GameState.LOST) +
            // Under way, yesterday's, or another language's: not today's finished.
            review(GameState.PLAYING) + review(GameState.WON, on = DAY.minusDays(1)) +
            review(GameState.WON, language = Language.SPANISH)
        assertThat(Review.due(entries, done, Language.ITALIAN, Language.ENGLISH, DAY, always)).hasSize(4)
        val all = done + List(10) { review(GameState.WON) }
        assertThat(Review.due(entries, all, Language.ITALIAN, Language.ENGLISH, DAY, always)).isEmpty()
    }

    @Test
    fun `the words the day's limit holds back are counted apart, for tomorrow`() {
        val keys = (0 until 30).map { i -> "a" + ('a' + i / 26) + ('a' + i % 26) + "aa" }
        val entries = keys.map { entry(it).copy(reviewDue = DAY) }
        val none = emptyList<com.callbackdev.thatstheword.core.domain.progress.GameRecord>()
        assertThat(Review.heldBack(entries, none, Language.ITALIAN, Language.ENGLISH, DAY, always)).isEqualTo(10)
        // The day's reviews done: every word still due waits for tomorrow, none is offered today.
        val done = List(20) { review(GameState.WON) }
        assertThat(Review.due(entries, done, Language.ITALIAN, Language.ENGLISH, DAY, always)).isEmpty()
        assertThat(Review.heldBack(entries, done, Language.ITALIAN, Language.ENGLISH, DAY, always)).isEqualTo(30)
        // Nothing is held back where nothing is due, nor in the interface's own language.
        assertThat(Review.heldBack(entries.take(5), none, Language.ITALIAN, Language.ENGLISH, DAY, always)).isEqualTo(0)
        assertThat(Review.heldBack(entries, done, Language.ITALIAN, Language.ITALIAN, DAY, always)).isEqualTo(0)
        // A word with nothing to show is never waited for.
        assertThat(Review.heldBack(entries, done, Language.ITALIAN, Language.ENGLISH, DAY) { false }).isEqualTo(0)
    }
}
