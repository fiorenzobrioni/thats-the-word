package com.callbackdev.thatstheword.core.domain.widget

import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.NotebookEntry
import java.time.LocalDate
import kotlin.random.Random

/**
 * The home-screen card «A word from your notebook» (PLANNING.md §7.9; the owner, §15, Open 34):
 * each day one word already met in a language, with what it means in the player's own.
 *
 * Which word, pure, so a test pins it:
 * - **met before today**, so the card does not change at every game of the day; only where the
 *   notebook holds nothing older (its first days) is a word of today taken;
 * - **not due for review** (its date not past), so the card never shows the answer of a review
 *   the player has still to play; in the player's own language nothing is ever due;
 * - **with something to say** ([shows]: a translation or a meaning), so the card is never a word
 *   alone;
 * - drawn from those by the date, the same all day: in turns while the words stay the same, every
 *   word once before any comes back, the turn shuffled anew each time; and **never the same word two
 *   days running**, also as new words come in (a word met changes how many there are, and so the
 *   turn: the draw then takes the next word where it would have shown yesterday's again).
 *
 * Yesterday's word is the draw's own, worked out again from the same notebook ([LOOK_BACK] days of
 * it, so a change of turn far back cannot reach today): what a past day showed is never stored.
 *
 * A review played today makes its word a candidate again, the one change the card may see in a day:
 * the player is in the game then.
 */
object NotebookPick {
    fun of(
        entries: List<NotebookEntry>,
        language: Language,
        interfaceLanguage: Language,
        today: LocalDate,
        shows: (NotebookEntry) -> Boolean,
    ): NotebookEntry? {
        // Asked once a word: what it means is read from the words' files.
        val usable = entries.filter { it.language == language }.filter(shows)
        var shown: NotebookEntry? = null
        for (back in LOOK_BACK downTo 0L) {
            val day = today.minusDays(back)
            val candidates = candidates(usable, language, interfaceLanguage, day)
            if (candidates.isEmpty()) {
                shown = null
                continue
            }
            val drawn = index(day.toEpochDay(), language, candidates.size)
            val yesterday = shown?.word
            shown = if (candidates[drawn].word == yesterday) {
                candidates[(drawn + 1) % candidates.size]
            } else {
                candidates[drawn]
            }
        }
        return shown
    }

    /**
     * The words a card may show on [day], in a fixed order: not due for review (but in the player's
     * own language, where nothing is), met before the day, or that day where none is older.
     */
    private fun candidates(
        usable: List<NotebookEntry>,
        language: Language,
        interfaceLanguage: Language,
        day: LocalDate,
    ): List<NotebookEntry> {
        val notDue = usable.filter { language == interfaceLanguage || it.reviewDue.isAfter(day) }
        val met = notDue.filter { !it.firstMet.isAfter(day) }
        val older = met.filter { it.firstMet.isBefore(day) }
        // The word last: two met the same day come in their letters' order at every reading.
        return older.ifEmpty { met }.sortedWith(compareBy<NotebookEntry>({ it.firstMet }, { it.word.toString() }))
    }

    /**
     * The day's place among [size] words: the day's place in its turn of [size] days, each turn a
     * shuffle of its own. A turn that would open on the word the last one closed on swaps its first
     * two, which leaves its own last where it was (from three words up); two words simply alternate.
     */
    private fun index(day: Long, language: Language, size: Int): Int {
        if (size <= 2) return Math.floorMod(day, size.toLong()).toInt()
        val turn = Math.floorDiv(day, size.toLong())
        val order = turnOrder(turn, language, size)
        if (order[0] == turnOrder(turn - 1, language, size)[size - 1]) {
            order[0] = order[1].also { order[1] = order[0] }
        }
        return order[Math.floorMod(day, size.toLong()).toInt()]
    }

    private fun turnOrder(turn: Long, language: Language, size: Int): MutableList<Int> =
        (0 until size).shuffled(Random(turn * LANGUAGE_SEEDS + language.ordinal)).toMutableList()

    private const val LANGUAGE_SEEDS = 31L

    /** The days before today the draw is worked out over: enough for yesterday's word to be its own. */
    private const val LOOK_BACK = 7L
}

/** The parts of the notebook card, in the order it draws them. */
enum class NotebookPart { EYEBROW, WORD, TRANSLATIONS, MEANING, REVIEW }

/**
 * A part as the widget measured it at the card's width: [lines] it takes in the launcher's face at
 * [sp], and the [height] in dp those lines stand in, as a `TextView` lays them out (a part that
 * would not fit in [NotebookFit.MAX_LINES] lines is never offered).
 */
data class MeasuredPart(val part: NotebookPart, val sp: Float, val lines: Int, val height: Float)

/**
 * What the notebook card draws in a grant (PLANNING.md §7.9), pure: the widget measures each part
 * at the card's width, this keeps what fits the height. Nothing is cut: a part that does not fit
 * whole, at any of the sizes it is offered at, is left out, in the order the card can best spare it ([KEEP]): the word first, then what it
 * means (the translations, then the definition), then the eyebrow, and last the line of words to
 * review. The word is offered at several sizes; the largest that leaves room for the translations
 * wins.
 */
object NotebookFit {
    const val MAX_LINES = 3

    /** The order parts are kept in: the first is given up last. */
    val KEEP: List<NotebookPart> = listOf(
        NotebookPart.WORD,
        NotebookPart.TRANSLATIONS,
        NotebookPart.MEANING,
        NotebookPart.EYEBROW,
        NotebookPart.REVIEW,
    )

    /**
     * The parts to draw, in drawing order, from [words] (the word at each size it may take, largest
     * first) and [others], in [height] dp. Empty where not even the word fits.
     */
    fun plan(height: Float, words: List<MeasuredPart>, others: List<MeasuredPart>): List<MeasuredPart> {
        val offered = others.filter { it.lines in 1..MAX_LINES }
        val fits = words.filter { it.lines in 1..MAX_LINES }
        if (fits.isEmpty()) return emptyList()
        // The largest word that still leaves the translations (or, without them, the meaning) room.
        val second = offered.firstOrNull { it.part == NotebookPart.TRANSLATIONS }
            ?: offered.firstOrNull { it.part == NotebookPart.MEANING }
        val word = fits.firstOrNull { w -> second == null || heightOf(listOf(w, second)) <= height }
            ?: fits.last()
        val kept = mutableListOf(word)
        if (heightOf(kept) > height) return emptyList()
        // A part may be offered at several sizes, largest first: the first that fits is kept.
        for (part in KEEP.drop(1)) {
            offered.filter { it.part == part }.firstOrNull { heightOf(kept + it) <= height }?.let { kept += it }
        }
        return kept.sortedBy { it.part.ordinal }
    }

    /** The height [parts] take: each its own, measured, and a gap between two. */
    fun heightOf(parts: List<MeasuredPart>): Float =
        parts.sumOf { it.height.toDouble() }.toFloat() + (parts.size - 1).coerceAtLeast(0) * GAP

    /** The air between two parts. */
    const val GAP = 4f
}

/**
 * What the notebook card says where it has no word to show (PLANNING.md §7.9), so it never says
 * something the notebook does not hold: [EMPTY], no word of the language yet; [ALL_DUE], every word
 * waiting for its review, so many today, and a touch opens it; [REVIEWED], the day's reviews done
 * and the words the day's limit held back waiting for tomorrow; [NOTHING], words that have nothing
 * to say in the player's language, and none to review.
 */
enum class NotebookMessage {
    EMPTY,
    ALL_DUE,
    REVIEWED,
    NOTHING,
    ;

    companion object {
        /** From how many words the notebook [held] in the language, [due] today and [heldBack] for tomorrow. */
        fun of(held: Int, due: Int, heldBack: Int): NotebookMessage = when {
            held == 0 -> EMPTY
            due > 0 -> ALL_DUE
            heldBack > 0 -> REVIEWED
            else -> NOTHING
        }
    }
}
