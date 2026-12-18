package com.callbackdev.thatstheword.core.domain.game

import com.callbackdev.thatstheword.core.model.GameSetup
import com.callbackdev.thatstheword.core.model.Word
import kotlin.random.Random

/**
 * Free play's draw (PLANNING.md §4.7): a solution of the level (cumulative, the owner, PLANNING §15,
 * Open 12), never one of the language's last [RECENT] free games nor one solved in free play
 * before, until the level runs out; then the oldest come back, the word whose last free game is the
 * longest ago first.
 *
 * Its words have four letters to seven ([LENGTHS]): those a game language's player chose
 * ([letters]), five alone until then, and with several chosen one pool ([pool]) drawn by the same
 * rules (the owner, PLANNING §15, Open 39).
 */
object FreePlay {
    const val RECENT = 200

    /** The lengths free play has words of (VISION §8): four letters to seven. */
    val LENGTHS: IntRange = 4..7

    /** A game language's letters until its player chooses: five alone, 1.0's game. */
    val FIVE_LETTERS: Set<Int> = setOf(GameSetup.LENGTH)

    /**
     * A word's attempts by its length (the owner, PLANNING §15, Open 39, measured twice): seven for
     * four letters, six for five, six and seven. The short word is the hard one, with neighbours a
     * letter away that no skill tells apart (*cake*, *lake*, *take*); and a long one is not to have
     * fewer, the attempts being there for a player's mistakes. Written here alone, so that playing
     * can tune them.
     */
    fun attempts(length: Int): Int = when (length) {
        4 -> GameSetup.ATTEMPTS + 1
        5, 6, 7 -> GameSetup.ATTEMPTS
        else -> throw IllegalArgumentException("free play has no word of $length letters")
    }

    /**
     * The letters as free play can have them: what was [chosen] of [LENGTHS], the shortest first;
     * five alone when none of them is left (nothing chosen yet, or a file's stray value).
     */
    fun letters(chosen: Collection<Int>): Set<Int> =
        LENGTHS.filterTo(LinkedHashSet()) { it in chosen }.ifEmpty { FIVE_LETTERS }

    /**
     * [letters] with [length] turned on, or off when it was on. One at least stays: the only length
     * on is not turned off, and the letters come back as they were.
     */
    fun toggle(letters: Set<Int>, length: Int): Set<Int> {
        require(length in LENGTHS) { "free play has no word of $length letters" }
        val on = letters(letters)
        return when {
            length !in on -> letters(on + length)
            on.size > 1 -> on - length
            else -> on
        }
    }

    /**
     * The words drawn among when the [letters] are several: the level's words of each length,
     * [atLevel] giving a length's, as one pool, the shortest first. [draw] over it gives a length as
     * often as the level has words of it, and no word back before the others were met, whatever its
     * length. Translate's words are pooled the same way (PLANNING.md §4.10).
     */
    fun pool(letters: Set<Int>, atLevel: (Int) -> List<Word>): List<Word> = letters(letters).flatMap(atLevel)

    /**
     * The [letters] as one stretch, «four to seven», when they are three lengths or more in a row;
     * null when they are said one by one, «five», «five and six», «four, six and seven». A page's
     * line says the letters so (PLANNING.md §7.14), and the rule is one for the three languages.
     */
    fun stretch(letters: Set<Int>): IntRange? {
        val on = letters(letters)
        return (on.first()..on.last()).takeIf { on.size >= STRETCH && it.count() == on.size }
    }

    /** The fewest lengths in a row that are said as a stretch: two are an «and». */
    private const val STRETCH = 3

    /**
     * Whether the [letters] are several lengths, so that a new word's length is not known before it
     * is seen: its first row then says it (PLANNING.md §7.4). With one length on there is nothing
     * to tell.
     */
    fun several(letters: Set<Int>): Boolean = letters(letters).size > 1

    /**
     * Whether a word of [length] letters says its shape to a reader who cannot see its grid
     * (PLANNING.md §7.4): whenever the [letters] are not five alone, and for a word of another
     * length taken up after they went back to five. 1.0's game, five letters on the attempts every
     * page speaks of, says nothing more.
     */
    fun saysShape(letters: Set<Int>, length: Int): Boolean =
        letters(letters) != FIVE_LETTERS || length != GameSetup.LENGTH

    /** A past free game of the language: its solution, and whether it was solved. */
    data class Played(val solution: Word, val solved: Boolean)

    /**
     * [level] is the level's words, [history] the language's free games, oldest first; [random]
     * is injected, so a test draws the same word twice.
     */
    fun draw(level: List<Word>, history: List<Played>, random: Random): Word =
        drawAny(level, history.map { it.solution to it.solved }, random)

    /**
     * The same rules for anything drawn (a Bridge's meaning, PLANNING.md §4.12): [history] is each
     * past game's item and whether it was solved, oldest first.
     */
    fun <T> drawAny(items: List<T>, history: List<Pair<T, Boolean>>, random: Random): T {
        require(items.isNotEmpty()) { "nothing to draw" }
        val recent = history.takeLast(RECENT).mapTo(HashSet()) { it.first }
        val solved = history.filter { it.second }.mapTo(HashSet()) { it.first }
        val fresh = items.filter { it !in recent && it !in solved }
        if (fresh.isNotEmpty()) return fresh[random.nextInt(fresh.size)]
        val lastPlayed = HashMap<T, Int>()
        history.forEachIndexed { i, played -> lastPlayed[played.first] = i }
        // An item never played, if any, is the oldest of all.
        return items.minBy { lastPlayed[it] ?: -1 }
    }
}
