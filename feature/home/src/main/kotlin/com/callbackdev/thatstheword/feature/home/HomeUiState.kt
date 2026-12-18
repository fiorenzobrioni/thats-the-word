package com.callbackdev.thatstheword.feature.home

import androidx.compose.runtime.Immutable
import com.callbackdev.thatstheword.core.domain.daily.ArchiveMonth
import com.callbackdev.thatstheword.core.domain.daily.DailyCalendar
import com.callbackdev.thatstheword.core.domain.daily.DayStanding
import com.callbackdev.thatstheword.core.domain.daily.DayStatus
import com.callbackdev.thatstheword.core.domain.game.BridgePlay
import com.callbackdev.thatstheword.core.domain.game.FreePlay
import com.callbackdev.thatstheword.core.domain.notebook.Review
import com.callbackdev.thatstheword.core.domain.progress.GameRecord
import com.callbackdev.thatstheword.core.domain.progress.GridSets
import com.callbackdev.thatstheword.core.domain.progress.Ladders
import com.callbackdev.thatstheword.core.domain.progress.Streaks
import com.callbackdev.thatstheword.core.model.GameMode
import com.callbackdev.thatstheword.core.model.GameState
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Level
import com.callbackdev.thatstheword.core.model.NotebookEntry
import com.callbackdev.thatstheword.core.model.UserSettings
import com.callbackdev.thatstheword.core.model.Word
import java.time.LocalDate
import java.time.YearMonth

/**
 * Today's daily in one language, as the start page says it: waiting, under way, found in n, or
 * missed (PLANNING.md §11 Phase 4).
 *
 * @property attemptsUsed the attempts the day's counted game has used, a hint being one.
 */
@Immutable
data class LanguageToday(val language: Language, val status: DayStatus, val attemptsUsed: Int, val attempts: Int)

/**
 * The game language's free word left unfinished (PLANNING.md §4.7): its level, the attempts it has
 * used, and whether it is played in Hard.
 */
@Immutable
data class FreeUnderWay(val level: Level, val attemptsUsed: Int, val attempts: Int, val hard: Boolean)

/**
 * Translate on the start page (PLANNING.md §4.10): offered when the game language is not the
 * interface's; the word under way, if one is, with the attempts it has used.
 */
@Immutable
data class TranslateStanding(val underWay: Boolean, val attemptsUsed: Int = 0, val attempts: Int = 0)

/**
 * Review on the start page (PLANNING.md §4.11): the game language's words due today ([due], the
 * one under way among them), whether one is under way, and, when none is due, the date the next
 * comes back ([next]; null while some are due, or when none comes back).
 */
@Immutable
data class ReviewStanding(val due: Int, val underWay: Boolean, val next: LocalDate?) {
    companion object {
        /**
         * The card for [language], or null when it has nothing to say: the game language is the
         * interface's, or the notebook holds none of its words, and no review is under way. [due]
         * are the words due today, as the repository orders them; [reviewable] says whether a word
         * has something to show, as the repository reads it.
         *
         * A review under way is always a touch away, even when its word is no longer due (taken out
         * of the notebook, or the interface's language changed since): it counts as one due.
         */
        fun of(
            language: Language,
            interfaceLanguage: Language,
            entries: List<NotebookEntry>,
            records: List<GameRecord>,
            due: List<Word>,
            today: LocalDate,
            reviewable: (Word) -> Boolean,
        ): ReviewStanding? {
            val underWay = records.any {
                it.language == language && it.mode == GameMode.Review && it.state == GameState.PLAYING
            }
            if (!underWay && (language == interfaceLanguage || entries.none { it.language == language })) return null
            val shown = if (underWay) maxOf(due.size, 1) else due.size
            val next = if (shown > 0) null else Review.next(entries, language, today, reviewable)
            return ReviewStanding(shown, underWay, next)
        }
    }
}

/**
 * Bridge on the start page (PLANNING.md §4.12): the languages the next one is played in, and the
 * one under way, if any, with its grids found ([found] of [grids]) and its own languages.
 */
@Immutable
data class BridgeStanding(
    val languages: List<Language>,
    val underWay: Boolean = false,
    val found: Int = 0,
    val grids: Int = 0,
) {
    companion object {
        fun of(settings: UserSettings, interfaceLanguage: Language, records: List<GameRecord>): BridgeStanding {
            val languages = BridgePlay.languagesOf(settings.bridgeLanguages, settings.gameLanguage, interfaceLanguage)
            val underWay = records.filter { it.mode == GameMode.Bridge }
                .groupBy { it.bridge }
                .values
                .firstOrNull { grids -> grids.any { it.state == GameState.PLAYING } }
                ?: return BridgeStanding(languages)
            return BridgeStanding(
                languages = languages,
                underWay = true,
                found = underWay.count { it.state == GameState.WON },
                grids = underWay.size,
            )
        }
    }
}

/**
 * Several grids on the start page (PLANNING.md §4.14): the game language's set under way, if one
 * is, with how many grids it holds, how many are found and the attempts left; [begun] once a word
 * is typed in it, when a new set asks first whether to leave it.
 */
@Immutable
data class GridsStanding(
    val underWay: Boolean = false,
    val count: Int = 0,
    val found: Int = 0,
    val attemptsLeft: Int = 0,
    val begun: Boolean = false,
) {
    companion object {
        fun of(records: List<GameRecord>, language: Language): GridsStanding {
            val set = GridSets.of(records.filter { it.language == language })
                .lastOrNull { !it.over }
                ?: return GridsStanding()
            return GridsStanding(
                underWay = true,
                count = set.grids.size,
                found = set.found,
                attemptsLeft = set.grids.first().attempts - set.attemptsUsed,
                begun = set.attemptsUsed > 0,
            )
        }
    }
}

/**
 * The Ladder on the start page (PLANNING.md §4.13): the game language's ladder under way, if one
 * is, with its rung, the words found and the attempts its pool still holds; [begun] once a move is
 * made on it, when a new ladder asks first whether to leave it.
 */
@Immutable
data class LadderStanding(
    val underWay: Boolean = false,
    val rung: Int = 0,
    val climbed: Int = 0,
    val poolLeft: Int = 0,
    val begun: Boolean = false,
) {
    companion object {
        fun of(records: List<GameRecord>, language: Language): LadderStanding {
            val ladder = Ladders.of(records.filter { it.language == language })
                .lastOrNull { ladder -> ladder.rungs.last().state == GameState.PLAYING }
                ?: return LadderStanding()
            val rung = ladder.rungs.last()
            return LadderStanding(
                underWay = true,
                rung = ladder.rungs.size,
                climbed = ladder.climbed,
                poolLeft = rung.attempts - rung.attemptsUsed,
                begun = ladder.rungs.size > 1 || rung.attemptsUsed > 0,
            )
        }
    }
}

/**
 * Where Hard stands for the game language's two games the page opens (PLANNING.md §4.4), said on
 * their cards: Settings' switch applies to every word not yet begun, and a word begun keeps the
 * rule it started with.
 *
 * @property today today's word is played in Hard, or will be; a day finished says how it was.
 * @property free free play's word is played in Hard: the one under way, or the next.
 */
@Immutable
data class HardStanding(val today: Boolean, val free: Boolean) {
    companion object {
        /** A game begun keeps its own Hard; one not yet tried takes the switch's when it is taken up. */
        internal fun of(setting: Boolean, today: GameRecord?, free: GameRecord?): HardStanding {
            fun begun(record: GameRecord?) = record != null && record.attemptsUsed > 0
            val todayBegun = begun(today) || today?.state?.finished == true
            return HardStanding(
                today = if (todayBegun && today != null) today.hard else setting,
                free = if (begun(free) && free != null) free.hard else setting,
            )
        }
    }
}

/**
 * The start page, all of it, from the settings, the games and the date (PLANNING.md §11 Phase 4):
 * drawn from this alone, so a test draws any day without a database.
 *
 * @property languages today's daily in each of the three languages, in the languages' order.
 * @property streak the game language's streak running today (PLANNING.md §4.8).
 * @property month the calendar's month shown, in the game language.
 * @property level free play's level in the game language.
 * @property letters the letters of free play's words in the game language (PLANNING.md §4.7).
 * @property freeWords how many words free play draws among, at the level and the letters chosen;
 *   zero when they were not counted, and the page then says the letters alone.
 * @property freeUnderWay the game language's free game left unfinished, if one is.
 * @property hard the Hard option, for every word not yet begun (PLANNING.md §4.4).
 * @property hardStanding which of the page's games Hard holds for.
 * @property notebookSize how many words the notebook holds, in every language: its card is drawn
 *   once it holds one.
 */
@Immutable
data class HomeUiState(
    val gameLanguage: Language,
    val today: LocalDate,
    val number: Int,
    val languages: List<LanguageToday>,
    val streak: Int,
    val month: ArchiveMonth,
    val level: Level,
    val freeUnderWay: FreeUnderWay?,
    val hard: Boolean,
    val notebookSize: Int = 0,
    val letters: Set<Int> = FreePlay.FIVE_LETTERS,
    val freeWords: Int = 0,
    val hardStanding: HardStanding = HardStanding(today = hard, free = hard),
    /** Translate's card, or null when the game language is the interface's: nothing to translate. */
    val translate: TranslateStanding? = null,
    /** Review's card, or null when there is nothing to review in the game language (see [ReviewStanding.of]). */
    val review: ReviewStanding? = null,
    /** Bridge's card: always there, in two languages at least. */
    val bridge: BridgeStanding = BridgeStanding(listOf(gameLanguage)),
    /** The Ladder's card: always there, in every game language. */
    val ladder: LadderStanding = LadderStanding(),
    /** Several grids' card: always there, in every game language. */
    val grids: GridsStanding = GridsStanding(),
) {
    val gameLanguageToday: LanguageToday get() = languages.first { it.language == gameLanguage }

    companion object {
        /**
         * The page for [settings] and [records] on the [calendar]'s today; [month] is the
         * calendar's month asked for (null: today's), [scheduleLength] how many dailies the game
         * language's schedule holds; [interfaceLanguage] the one the page speaks, which decides
         * whether Translate is offered (null: not asked, none); [freeWords] counts free play's words
         * at the level and the letters of the settings, as the words' files hold them.
         */
        fun of(
            settings: UserSettings,
            records: List<GameRecord>,
            calendar: DailyCalendar,
            month: YearMonth?,
            scheduleLength: Int,
            notebookSize: Int = 0,
            interfaceLanguage: Language? = null,
            review: ReviewStanding? = null,
            freeWords: Int = 0,
        ): HomeUiState {
            val today = calendar.today()
            val language = settings.gameLanguage
            val free = records.lastOrNull {
                it.language == language && it.mode is GameMode.Free && it.state == GameState.PLAYING
            }
            val daily = records.firstOrNull {
                it.language == language && !it.practice && it.daily?.date == today
            }
            return HomeUiState(
                gameLanguage = language,
                today = today,
                number = calendar.number(today),
                languages = Language.entries.map { languageToday(records, it, today) },
                streak = Streaks.current(records, language, today),
                month = ArchiveMonth.of(month ?: YearMonth.from(today), records, language, calendar, scheduleLength),
                level = settings.levelOf(language),
                freeUnderWay = free?.let {
                    FreeUnderWay(
                        level = (it.mode as GameMode.Free).level,
                        attemptsUsed = it.attemptsUsed,
                        attempts = it.attempts,
                        hard = it.hard,
                    )
                },
                hard = settings.hard,
                notebookSize = notebookSize,
                letters = settings.lettersOf(language),
                freeWords = freeWords,
                hardStanding = HardStanding.of(settings.hard, daily, free),
                translate = if (interfaceLanguage == null || interfaceLanguage == language) {
                    null
                } else {
                    records.lastOrNull {
                        it.language == language && it.mode is GameMode.Translate && it.state == GameState.PLAYING
                    }.let { TranslateStanding(it != null, it?.attemptsUsed ?: 0, it?.attempts ?: 0) }
                },
                review = review,
                bridge = BridgeStanding.of(settings, interfaceLanguage ?: language, records),
                ladder = LadderStanding.of(records, language),
                grids = GridsStanding.of(records, language),
            )
        }

        // The card on the home screen reads the same standing (TodayWords): the two never disagree.
        private fun languageToday(records: List<GameRecord>, language: Language, today: LocalDate): LanguageToday =
            DayStanding.of(records, language, today).let {
                LanguageToday(it.language, it.status, it.attemptsUsed, it.attempts)
            }
    }
}
