package com.callbackdev.thatstheword.core.model

import java.time.LocalDate

/**
 * A word met, in the notebook (VISION §9, PLANNING.md §5). The notebook gathers the solutions by
 * themselves, and a guessed word only when the player adds it from the end card (the owner,
 * PLANNING §15, Open 8): [savedByHand]. Its meanings are read from the words' files, never copied.
 *
 * Its review (PLANNING.md §4.11): [reviewStep] is the interval it is at, from 0 (one day) up;
 * [reviewDue] the date it comes back, the day after it was first met to begin with. [learned]: out of
 * the review, found again at the last interval or known by the player's word (Phase 14), until it is
 * missed in a counted game or the player reviews it again.
 */
data class NotebookEntry(
    val language: Language,
    val word: Word,
    val firstMet: LocalDate,
    val lastMet: LocalDate,
    val timesMet: Int,
    val solved: Int,
    val missed: Int,
    val withHints: Int,
    val savedByHand: Boolean,
    val reviewStep: Int = 0,
    val reviewDue: LocalDate = firstMet.plusDays(1),
    val learned: Boolean = false,
)

/**
 * The milestones' first list (VISION §11, PLANNING.md §4.8): recognition, never a key. Each is
 * unlocked once, with its date, and never taken back; its sentence is the interface's.
 */
enum class Milestone {
    /** Seven dailies of one language won in a row. */
    SEVEN_DAILIES_IN_A_ROW,

    /** A first game won in a language that is not the interface's. */
    FIRST_FOREIGN_WIN,

    /** A hundred words in the notebook. */
    HUNDRED_WORDS,

    /** One date's daily won in all three languages. */
    ONE_DAY_THREE_LANGUAGES,

    /** A word found at each of free play's lengths, four letters to seven, in one language. */
    EVERY_LENGTH,
}
