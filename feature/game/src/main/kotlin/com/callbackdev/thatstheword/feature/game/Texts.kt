package com.callbackdev.thatstheword.feature.game

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import com.callbackdev.thatstheword.core.domain.game.Refusal
import com.callbackdev.thatstheword.core.model.GameMode
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Mark

/** The name of a game that is not a daily, as its title and its shared result say it. */
@StringRes
internal fun modeName(mode: GameMode): Int = when (mode) {
    is GameMode.Translate -> R.string.game_translate
    GameMode.Review -> R.string.game_review
    GameMode.Bridge -> R.string.game_bridge
    GameMode.Guided -> R.string.game_guided
    is GameMode.Ladder -> R.string.game_ladder
    is GameMode.Grids -> if (mode.count == GameMode.Grids.TWO) R.string.game_two_grids else R.string.game_four_grids
    else -> R.string.game_free
}

@StringRes
internal fun languageName(language: Language): Int = when (language) {
    Language.ITALIAN -> R.string.language_it
    Language.ENGLISH -> R.string.language_en
    Language.SPANISH -> R.string.language_es
}

/**
 * A game's [title] as TalkBack hears it when the word's length is something to tell (PLANNING.md
 * §7.4): the title, then the grid's shape, «Free play. A word of seven letters. Six attempts.». What
 * the eye is told by the first row arriving, and by the grid itself.
 */
@Composable
internal fun titleWithShape(title: String, letters: Int, attempts: Int): String {
    val locale = LocalConfiguration.current.locales[0]
    // The attempts open a sentence: their capital is drawn, as every capital is.
    val down = numberWord(attempts).replaceFirstChar { it.titlecase(locale) }
    return stringResource(R.string.game_title_shape, title, numberWord(letters), down)
}

/** A length or its attempts in words, as a sentence says them; a number the game has no word for, in figures. */
@Composable
private fun numberWord(number: Int): String = when (number) {
    4 -> stringResource(R.string.game_number_four)
    5 -> stringResource(R.string.game_number_five)
    6 -> stringResource(R.string.game_number_six)
    7 -> stringResource(R.string.game_number_seven)
    else -> number.toString()
}

/** A mark's name in the key under the grid: a word or two, capitalised as a label. */
@StringRes
internal fun keyName(mark: Mark): Int = when (mark) {
    Mark.RIGHT_PLACE -> R.string.key_right_place
    Mark.ELSEWHERE -> R.string.key_elsewhere
    Mark.ABSENT -> R.string.key_absent
}

@StringRes
internal fun markName(mark: Mark): Int = when (mark) {
    Mark.RIGHT_PLACE -> R.string.mark_right_place
    Mark.ELSEWHERE -> R.string.mark_elsewhere
    Mark.ABSENT -> R.string.mark_absent
}

/** A revealed row as TalkBack reads it, one sentence (PLANNING.md §7.7): "Row 2: C, elsewhere; A, right place; …". */
@Composable
internal fun rowSentence(number: Int, row: RowUi): String =
    stringResource(R.string.row_revealed, number, marksSentence(row))

/** A row's letters with their marks, as TalkBack reads them: "C, elsewhere; A, right place; …". */
@Composable
internal fun marksSentence(row: RowUi): String {
    val resources = LocalResources.current
    return row.letters.indices.joinToString("; ") { i ->
        resources.getString(
            R.string.letter_mark,
            row.letters[i].toString(),
            resources.getString(markName(row.marks[i])),
        )
    }
}

/** What a word not found was, as TalkBack is told it: "The word: heart". */
@Composable
internal fun theWordWas(written: String): String =
    stringResource(R.string.bridge_word_found, stringResource(R.string.end_the_word), written)

/** The line above the keyboard: why the word was refused (PLANNING.md §7.3). */
@Composable
internal fun refusalText(refusal: RefusalUi): String? = when (val reason = refusal.reason) {
    Refusal.TooShort -> stringResource(R.string.refusal_too_short)

    Refusal.NotAWord -> stringResource(R.string.refusal_not_a_word)

    is Refusal.MustBeAt -> {
        val ordinals = stringArrayResource(R.array.ordinals)
        stringResource(R.string.refusal_must_be_at, ordinals[reason.position], refusal.letter.toString())
    }

    is Refusal.MustContain -> pluralStringResource(
        R.plurals.refusal_must_contain,
        reason.times,
        reason.times,
        refusal.letter.toString(),
    )

    Refusal.Finished -> null
}
