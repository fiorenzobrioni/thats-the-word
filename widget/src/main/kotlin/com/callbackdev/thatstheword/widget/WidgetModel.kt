package com.callbackdev.thatstheword.widget

import android.util.Log
import com.callbackdev.thatstheword.core.data.GameRepository
import com.callbackdev.thatstheword.core.data.InterfaceLanguage
import com.callbackdev.thatstheword.core.data.Lexicons
import com.callbackdev.thatstheword.core.data.NotebookRepository
import com.callbackdev.thatstheword.core.data.SettingsRepository
import com.callbackdev.thatstheword.core.domain.daily.DailyCalendar
import com.callbackdev.thatstheword.core.domain.daily.TodayWords
import com.callbackdev.thatstheword.core.domain.notebook.Review
import com.callbackdev.thatstheword.core.domain.progress.GameRecord
import com.callbackdev.thatstheword.core.domain.widget.NotebookPick
import com.callbackdev.thatstheword.core.domain.words.meaning
import com.callbackdev.thatstheword.core.model.AppPalette
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.WidgetLook
import com.callbackdev.thatstheword.core.model.Word
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

/** The game's two cards (PLANNING.md §7.8, §7.9). */
enum class CardKind {
    /** «Today's word»: today in each language, and the streak. */
    TODAY,

    /** «A word from your notebook»: one word met, and what it means. */
    NOTEBOOK,
}

/**
 * The notebook card's day (PLANNING.md §7.9): its language, the word drawn for it and what it means
 * in the player's own language, as the notebook says it; and how many of its words are due for
 * review today.
 *
 * @property written the word as it is written (*città*); null when the notebook holds none to show.
 * @property held how many words of [language] the notebook holds: none says something else than
 *   none to show today.
 * @property heldBack the words due today that the day's limit of reviews holds back for tomorrow.
 */
data class NotebookCardDay(
    val language: Language,
    val written: String?,
    val lemma: String? = null,
    val translations: String? = null,
    val meaning: String? = null,
    val due: Int = 0,
    val held: Int = 0,
    val heldBack: Int = 0,
)

/**
 * What a card knows when it draws: today's word in each language and the streak, or the notebook's
 * word of the day, read at render time from the games, the notebook and the date (PLANNING.md §7.8:
 * a card never shows a day that has ended), and the dress it is drawn in.
 *
 * @property today null when the games could not be read (an error, or a read that did not finish
 *   in time): said, not waited on. [notebook] the same, for the notebook card.
 */
data class WidgetModel(
    val look: WidgetLook,
    val palette: AppPalette,
    val wallpaperColors: Boolean,
    val today: TodayWords?,
    val kind: CardKind = CardKind.TODAY,
    val notebook: NotebookCardDay? = null,
) {
    companion object {
        /** A card that says it could not read the games, in the default dress. */
        fun unavailable(kind: CardKind = CardKind.TODAY): WidgetModel =
            WidgetModel(WidgetLook(), AppPalette.DEFAULT, false, today = null, kind = kind)
    }
}

/** Reads a [WidgetModel]: the games, the notebook, the settings, the card's look and today's date. */
@Singleton
class WidgetModelLoader
@Inject
constructor(
    private val games: GameRepository,
    private val settings: SettingsRepository,
    private val looks: WidgetLookStore,
    private val clock: Provider<Clock>,
    private val notebook: NotebookRepository,
    private val lexicons: Lexicons,
    private val interfaceLanguage: InterfaceLanguage,
) {
    /**
     * [appWidgetId]'s model, in its stored look, or in [chosen]: the settings page's, which reads the
     * card's day with a choice not yet saved.
     */
    suspend fun load(appWidgetId: Int, kind: CardKind = CardKind.TODAY, chosen: WidgetLook? = null): WidgetModel {
        val current = settings.current()
        val look = chosen ?: looks.lookFor(appWidgetId)
        val records = games.records().first()
        val calendar = DailyCalendar(clock.get())
        return WidgetModel(
            look = look,
            palette = current.palette,
            wallpaperColors = current.wallpaperColors,
            today = TodayWords.of(records, current.gameLanguage, calendar),
            kind = kind,
            notebook = if (kind == CardKind.NOTEBOOK) {
                notebookDay(look.wordLanguage ?: current.gameLanguage, records, calendar.today())
            } else {
                null
            },
        )
    }

    /** [language]'s word of the day from the notebook, as the card shows it (PLANNING.md §7.9). */
    private suspend fun notebookDay(language: Language, records: List<GameRecord>, today: LocalDate): NotebookCardDay {
        val entries = notebook.entries().first()
        val speaks = interfaceLanguage.current()
        fun meaningOf(word: Word) = lexicons.of(language, word.length).meaning(word, speaks)
        val picked = NotebookPick.of(entries, language, speaks, today) { meaningOf(it.word).known }
        val reviewable = { word: Word -> !Review.prompt(lexicons.of(language, word.length), word, speaks).empty }
        val due = Review.due(entries, records, language, speaks, today, reviewable).size
        val held = entries.count { it.language == language }
        val meaning = picked?.let { meaningOf(it.word) }
            ?: return NotebookCardDay(
                language,
                written = null,
                due = due,
                held = held,
                heldBack = Review.heldBack(entries, records, language, speaks, today, reviewable),
            )
        return NotebookCardDay(
            language = language,
            written = meaning.written.first(),
            lemma = meaning.lemma,
            translations = meaning.translations.takeIf { it.isNotEmpty() }?.joinToString(", "),
            meaning = meaning.meaning,
            due = due,
            held = held,
        )
    }

    /**
     * [load] for a card that is waiting to be drawn: never longer than [LOAD_TIMEOUT_MILLIS] and
     * never an exception, because Glance shows its loading spinner until `provideContent` is
     * reached and a card stuck on it says nothing to anybody. A failure is logged under [TAG] and
     * drawn as a card that says the games could not be read; the next redraw tries again.
     */
    suspend fun loadForCard(appWidgetId: Int, kind: CardKind = CardKind.TODAY): WidgetModel =
        guardedLoad(LOAD_TIMEOUT_MILLIS, "card $appWidgetId", kind) { load(appWidgetId, kind) }

    companion object {
        /** The log tag of everything the cards report: `adb logcat -s ThatsTheWordCard`. */
        const val TAG: String = "ThatsTheWordCard"

        /** A read is a few queries on the phone's own storage; ten seconds is something wrong. */
        const val LOAD_TIMEOUT_MILLIS: Long = 10_000L
    }
}

/**
 * [load], bounded by [timeoutMillis] and never throwing but for cancellation: a failure is logged
 * as [what] and becomes [WidgetModel.unavailable]. Split off the loader so a test can pin it.
 */
internal suspend fun guardedLoad(
    timeoutMillis: Long,
    what: String,
    kind: CardKind = CardKind.TODAY,
    load: suspend () -> WidgetModel,
): WidgetModel = try {
    withTimeout(timeoutMillis) { load() }
} catch (e: TimeoutCancellationException) {
    logWidgetFailure("Reading the games for $what took over $timeoutMillis ms", e)
    WidgetModel.unavailable(kind)
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    logWidgetFailure("Reading the games for $what failed", e)
    WidgetModel.unavailable(kind)
}

/** A failure, in the log; quiet on a JVM without Android's log, where the tests run. */
internal fun logWidgetFailure(message: String, error: Throwable) {
    runCatching { Log.w(WidgetModelLoader.TAG, message, error) }
}

/** A line of what the cards did, for `adb logcat -s ThatsTheWordCard`. */
internal fun logWidget(message: String) {
    runCatching { Log.i(WidgetModelLoader.TAG, message) }
}
