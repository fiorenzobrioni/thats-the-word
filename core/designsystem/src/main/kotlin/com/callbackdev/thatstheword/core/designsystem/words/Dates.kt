package com.callbackdev.thatstheword.core.designsystem.words

import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.callbackdev.thatstheword.core.designsystem.R
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/*
 * A date inside a sentence (PLANNING.md §7.1), with the article its language puts before it. Italian
 * elides that article before the 8th and the 11th, "l’8 gennaio", "dall’11 gennaio", so the two days
 * have strings of their own; a sentence takes the date and its article as one piece.
 */

/** "on 9 January", "il 9 gennaio", "el 9 de enero"; with its year when asked for. */
@Composable
fun onDate(date: LocalDate, withYear: Boolean): String = stringResource(
    dated(date, R.string.date_on, R.string.date_on_elided),
    dayAndMonth(date, withYear),
)

/** "since 9 January", "dal 9 gennaio", "desde el 9 de enero"; with its year when asked for. */
@Composable
fun sinceDate(date: LocalDate, withYear: Boolean): String = stringResource(
    dated(date, R.string.date_since, R.string.date_since_elided),
    dayAndMonth(date, withYear),
)

/** The 8th and the 11th are the days Italian says from a vowel, "otto" and "undici". */
@StringRes
private fun dated(date: LocalDate, @StringRes whole: Int, @StringRes elided: Int): Int =
    if (date.dayOfMonth in FROM_A_VOWEL) elided else whole

/** In the language's own order: "9 January 2027", "9 gennaio 2027", "9 de enero de 2027". */
@Composable
private fun dayAndMonth(date: LocalDate, withYear: Boolean): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(date, locale, withYear) {
        val skeleton = if (withYear) "dMMMMy" else "dMMMM"
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, skeleton), locale).format(date)
    }
}

private val FROM_A_VOWEL = setOf(8, 11)
