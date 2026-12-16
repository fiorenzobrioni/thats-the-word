package com.callbackdev.thatstheword.core.domain.widget

import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.NotebookEntry
import com.callbackdev.thatstheword.core.model.Word
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

/** The notebook card's word of the day and what fits it (PLANNING.md §7.9). */
class NotebookCardTest {
    private val today = LocalDate.of(2026, 12, 16)

    private fun entry(
        letter: Int,
        language: Language = Language.ITALIAN,
        firstMet: LocalDate = today.minusDays(10),
        reviewDue: LocalDate = today.plusDays(1000),
    ) = NotebookEntry(
        language = language,
        // Past the alphabet, the second letter counts on: sixty words and more stay distinct.
        word = Word.ofIndices(letter % 26, letter / 26, 0, 0, 0),
        firstMet = firstMet,
        lastMet = firstMet,
        timesMet = 1,
        solved = 1,
        missed = 0,
        withHints = 0,
        savedByHand = false,
        reviewStep = 1,
        reviewDue = reviewDue,
    )

    private fun pick(entries: List<NotebookEntry>, on: LocalDate = today, speaks: Language = Language.ENGLISH) =
        NotebookPick.of(entries, Language.ITALIAN, speaks, on) { true }

    @Test
    fun `the same word all day, and another the next`() {
        val words = (0..9).map { entry(it) }
        val first = pick(words)
        assertThat(pick(words.shuffled())).isEqualTo(first)
        assertThat(pick(words, today.plusDays(1))).isNotEqualTo(first)
    }

    @Test
    fun `never yesterday's word again, where there is another`() {
        for (count in 2..7) {
            val words = (0 until count).map { entry(it) }
            for (day in 0L..120L) {
                val date = today.plusDays(day)
                assertThat(pick(words, date)).isNotEqualTo(pick(words, date.minusDays(1)))
            }
        }
    }

    @Test
    fun `every word once before any comes back`() {
        val words = (0 until 6).map { entry(it) }
        // A turn is as many days as words, from a day that is a multiple of the count.
        val start = LocalDate.ofEpochDay(Math.floorDiv(today.toEpochDay(), 6L) * 6L)
        val turn = (0L until 6L).map { pick(words, start.plusDays(it)) }
        assertThat(turn).containsExactlyElementsIn(words)
    }

    @Test
    fun `a word due for review is never shown, its answer kept for the review`() {
        val due = entry(1, reviewDue = today)
        val overdue = entry(2, reviewDue = today.minusDays(2))
        assertThat(pick(listOf(due, overdue))).isNull()
        val later = entry(3)
        assertThat(pick(listOf(due, overdue, later))).isEqualTo(later)
    }

    @Test
    fun `in the player's own language nothing is ever due`() {
        val due = entry(1, reviewDue = today)
        assertThat(pick(listOf(due), speaks = Language.ITALIAN)).isEqualTo(due)
    }

    @Test
    fun `a word met today waits for tomorrow, unless the notebook holds nothing older`() {
        val older = entry(1)
        val new = entry(2, firstMet = today, reviewDue = today.plusDays(1))
        assertThat(pick(listOf(older, new))).isEqualTo(older)
        assertThat(pick(listOf(new))).isEqualTo(new)
    }

    @Test
    fun `only the card's language, and only a word with something to say`() {
        val english = entry(1, language = Language.ENGLISH)
        val mute = entry(2)
        assertThat(NotebookPick.of(listOf(english, mute), Language.ITALIAN, Language.ENGLISH, today) { it != mute })
            .isNull()
    }

    @Test
    fun `never yesterday's word again, also as a word is met every day`() {
        // A player of every day: one word more each day, so the number of words, and the turn, change daily.
        val words = (0 until 60).map { entry(it, firstMet = today.minusDays(60L - it)) }
        for (day in 1L..55L) {
            val date = today.minusDays(55L).plusDays(day)
            val known = words.filter { it.firstMet.isBefore(date) }
            val picked = pick(known, date)
            assertThat(picked).isNotNull()
            assertThat(picked).isNotEqualTo(pick(known, date.minusDays(1)))
        }
    }

    @Test
    fun `with no word to show, the card says what the notebook holds`() {
        assertThat(NotebookMessage.of(held = 0, due = 0, heldBack = 0)).isEqualTo(NotebookMessage.EMPTY)
        assertThat(NotebookMessage.of(held = 5, due = 5, heldBack = 0)).isEqualTo(NotebookMessage.ALL_DUE)
        assertThat(NotebookMessage.of(held = 30, due = 2, heldBack = 10)).isEqualTo(NotebookMessage.ALL_DUE)
        // The day's twenty reviews done, the rest due tomorrow: never «0 words to review».
        assertThat(NotebookMessage.of(held = 30, due = 0, heldBack = 10)).isEqualTo(NotebookMessage.REVIEWED)
        assertThat(NotebookMessage.of(held = 3, due = 0, heldBack = 0)).isEqualTo(NotebookMessage.NOTHING)
    }

    /** A part as the widget measures it, its lines at the family's 1.32 em at [scale]. */
    private fun part(part: NotebookPart, sp: Float, lines: Int, scale: Float = 1f) =
        MeasuredPart(part, sp, lines, CardFit.line(sp, scale) * lines)

    private fun word(sp: Float, lines: Int = 1) = part(NotebookPart.WORD, sp, lines)

    private val words = listOf(word(22f), word(16f), word(13f))
    private val eyebrow = part(NotebookPart.EYEBROW, 11f, 1)
    private val translations = part(NotebookPart.TRANSLATIONS, 16f, 1)
    private val meaning = part(NotebookPart.MEANING, 13f, 2)
    private val review = part(NotebookPart.REVIEW, 13f, 1)
    private val all = listOf(eyebrow, translations, meaning, review)

    @Test
    fun `the translations a step smaller before the eyebrow`() {
        // 22 + 16 does not stand in 44 dp; 13 + 13 does, and the eyebrow is given up first.
        val smaller = part(NotebookPart.TRANSLATIONS, 13f, 1)
        val plan = NotebookFit.plan(44f, words, listOf(eyebrow, translations, smaller))
        assertThat(plan.map { it.part }).contains(NotebookPart.TRANSLATIONS)
    }

    @Test
    fun `a tall card says everything, in its order`() {
        val plan = NotebookFit.plan(161f, words, all)
        assertThat(plan.map { it.part }).containsExactlyElementsIn(NotebookPart.entries).inOrder()
        assertThat(plan.first { it.part == NotebookPart.WORD }.sp).isEqualTo(22f)
    }

    @Test
    fun `a row keeps the word and its translations, and gives up the rest in order`() {
        val plan = NotebookFit.plan(73f, words, all)
        assertThat(plan.map { it.part }).containsAtLeast(NotebookPart.WORD, NotebookPart.TRANSLATIONS).inOrder()
        assertThat(plan.map { it.part }).doesNotContain(NotebookPart.REVIEW)
        assertThat(NotebookFit.heightOf(plan)).isAtMost(73f)
    }

    @Test
    fun `a smaller word before a lost translation`() {
        // 22 sp and 16 sp do not stand together in 45 dp; 16 and 16 do.
        val plan = NotebookFit.plan(45f, words, listOf(translations))
        assertThat(plan.map { it.part }).containsExactly(NotebookPart.WORD, NotebookPart.TRANSLATIONS).inOrder()
        assertThat(plan.first().sp).isLessThan(22f)
    }

    @Test
    fun `nothing cut - a part longer than its lines is never drawn, and no room means no word`() {
        val long = part(NotebookPart.MEANING, 13f, NotebookFit.MAX_LINES + 1)
        assertThat(NotebookFit.plan(400f, words, listOf(long)).map { it.part }).containsExactly(NotebookPart.WORD)
        assertThat(NotebookFit.plan(5f, words, all)).isEmpty()
    }

    @Test
    fun `at twice the text size, what fits is still all whole`() {
        for (height in listOf(73f, 161f, 177f, 265f)) {
            val large = (words + all).map { part(it.part, it.sp, it.lines, scale = 2f) }
            val plan = NotebookFit.plan(
                height,
                large.filter { it.part == NotebookPart.WORD },
                large.filter { it.part != NotebookPart.WORD },
            )
            assertThat(NotebookFit.heightOf(plan)).isAtMost(height)
        }
    }
}
