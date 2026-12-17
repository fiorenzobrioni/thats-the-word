package com.callbackdev.thatstheword.widget

import android.content.Context
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.callbackdev.thatstheword.core.domain.daily.DayStanding
import com.callbackdev.thatstheword.core.domain.daily.DayStatus
import com.callbackdev.thatstheword.core.domain.daily.TodayWords
import com.callbackdev.thatstheword.core.model.AppPalette
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.WidgetLook
import java.time.LocalDate

/**
 * The picker's sample day (Android 15+, `providePreview`) and the settings screen's before the
 * first game: a fixed Friday, the 13th daily, Italian found in 4, English under way, Spanish
 * waiting, a streak of 6. The words are the player's language's, as the picker draws them.
 */
object WidgetSamples {
    val FourByTwo = DpSize(340.dp, 189.dp)
    val TwoByTwo = DpSize(159.dp, 189.dp)

    private val Day: LocalDate = LocalDate.of(2026, 11, 13)

    val today = TodayWords(
        date = Day,
        number = 13,
        gameLanguage = Language.ITALIAN,
        days = listOf(
            DayStanding(Language.ITALIAN, DayStatus.SOLVED, 4, 6),
            DayStanding(Language.ENGLISH, DayStatus.IN_PROGRESS, 2, 6),
            DayStanding(Language.SPANISH, DayStatus.NOT_PLAYED, 0, 6),
        ),
        streak = 6,
        streaks = mapOf(Language.ITALIAN to 6, Language.ENGLISH to 3, Language.SPANISH to 0),
    )

    fun model(
        look: WidgetLook = WidgetLook(),
        palette: AppPalette = AppPalette.DEFAULT,
        today: TodayWords = this.today,
    ): WidgetModel = WidgetModel(look = look, palette = palette, wallpaperColors = false, today = today)

    /**
     * The notebook card's sample (PLANNING.md §7.9): a word of another language than the player's,
     * met, with what it means in theirs, read from the card's own resources so it speaks the
     * interface's language; three words to review.
     */
    fun notebookModel(context: Context, look: WidgetLook = WidgetLook()): WidgetModel {
        val language = Language.ofTag(context.getString(R.string.widget_notebook_preview_language)) ?: Language.ITALIAN
        return model(look).copy(
            kind = CardKind.NOTEBOOK,
            notebook = NotebookCardDay(
                language = language,
                written = context.getString(R.string.widget_notebook_preview_word),
                translations = context.getString(R.string.widget_notebook_preview_translations),
                meaning = context.getString(R.string.widget_notebook_preview_meaning),
                due = 3,
                held = 40,
            ),
        )
    }
}
