package com.callbackdev.thatstheword.core.model

import java.time.LocalDate

/** What kind of game it is (PLANNING.md §4.3); 1.1 and 1.2 add theirs. */
sealed interface GameMode {
    /**
     * The daily of a local [date], its [number] counted from the epoch (PLANNING.md §4.6). A daily
     * belongs to the date it was started on (the owner, PLANNING §15, Open 9).
     */
    data class Daily(val date: LocalDate, val number: Int) : GameMode

    /** Free play, at a [level] of the game language (PLANNING.md §4.7). */
    data class Free(val level: Level) : GameMode

    /** The guided first game, a fixed easy word (VISION §12). */
    data object Guided : GameMode

    /**
     * Translate (VISION §8, PLANNING.md §4.10): a word shown in the interface language, to find in
     * the game language, drawn at free play's [level]. Free play only (the owner, PLANNING §15,
     * 14 Dec 2026): no calendar, no streak.
     */
    data class Translate(val level: Level) : GameMode

    /**
     * Review (VISION §8, PLANNING.md §4.11): a word of the notebook come back, its meaning shown in
     * the interface language, to find again. Study, not a result: counted nowhere but in the word's
     * interval (the owner, PLANNING §15, Open 27).
     */
    data object Review : GameMode

    /**
     * One grid of a Bridge (VISION §8, PLANNING.md §4.12): one meaning in the player's two or three
     * languages, a grid a language, played in any order. Free play only (the owner, PLANNING §15,
     * 14 Dec 2026).
     */
    data object Bridge : GameMode

    /**
     * One rung of a Ladder (VISION §8, PLANNING.md §4.13; the owner, PLANNING §15, Open 31): five
     * words on one pool of attempts, each word found the next one's first row. Drawn at free play's
     * [level]; free play only, in every language.
     */
    data class Ladder(val level: Level) : GameMode

    /**
     * One grid of a set of Several grids (VISION §8, PLANNING.md §4.14; the owner, PLANNING §15,
     * Open 32): [count] words, two or four, found in parallel with the same attempts, every word
     * typed played in every grid not yet found. Drawn at free play's [level]; free play only, in
     * every language.
     */
    data class Grids(val count: Int, val level: Level) : GameMode {
        init {
            require(count == TWO || count == FOUR) { "two grids or four" }
        }

        companion object {
            const val TWO = 2
            const val FOUR = 4
        }
    }
}

/** The three hints, each once a game, each at the cost of one attempt (PLANNING.md §4.5). */
enum class HintKind {
    /** The solution's translation in the interface language. */
    TRANSLATION,

    /** A definition in the interface language. */
    DEFINITION,

    /** The leftmost position not yet found, revealed in its right place. */
    LETTER,
}

/**
 * Everything a game is decided by before its first guess (PLANNING.md §4.3).
 *
 * [hintKinds] are the hints this solution can give: a word with no translation or no definition
 * in the interface language offers no such hint. A game in the interface's own language offers none
 * (VISION §5), nor does Translate, whose word shown is the hint already ([hintsAllowed]).
 *
 * [given] is a Ladder's row given (PLANNING.md §4.13): the last rung's solution, the first row of
 * this one, marked as any guess and costing no attempt; null in every other game.
 */
data class GameSetup(
    val language: Language,
    val mode: GameMode,
    val solution: Word,
    val attempts: Int = ATTEMPTS,
    val hard: Boolean = false,
    val interfaceLanguage: Language,
    val hintKinds: Set<HintKind> = emptySet(),
    val given: Word? = null,
) {
    val length: Int get() = solution.length

    /** Whether this game can have hints at all (PLANNING.md §4.5, §4.10, §4.12, §4.14). */
    val hintsAllowed: Boolean
        get() = interfaceLanguage != language &&
            mode !is GameMode.Translate &&
            mode != GameMode.Review &&
            mode != GameMode.Bridge &&
            mode !is GameMode.Grids

    init {
        require(attempts >= 1) { "a game needs an attempt" }
        require(given == null || mode is GameMode.Ladder) { "only a Ladder's rung has a row given" }
        require(given == null || (given.length == solution.length && given != solution)) {
            "a row given is another word of the same length"
        }
    }

    companion object {
        /** 1.0's game: five letters, six attempts (VISION §8). */
        const val LENGTH = 5
        const val ATTEMPTS = 6

        /** Translate's attempts (VISION §8, «about 4»): the word shown narrows it already. Review's too. */
        const val TRANSLATE_ATTEMPTS = 4
    }
}

/** Where a game stands (PLANNING.md §4.3). A finished game takes nothing more. */
enum class GameState {
    PLAYING,
    WON,
    LOST,
    ;

    val finished: Boolean get() = this != PLAYING
}
