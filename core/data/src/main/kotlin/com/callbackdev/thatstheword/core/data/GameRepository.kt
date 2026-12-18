package com.callbackdev.thatstheword.core.data

import androidx.room.withTransaction
import com.callbackdev.thatstheword.core.data.db.GameEntity
import com.callbackdev.thatstheword.core.data.db.GuessEntity
import com.callbackdev.thatstheword.core.data.db.HintEntity
import com.callbackdev.thatstheword.core.data.db.ThatsTheWordDatabase
import com.callbackdev.thatstheword.core.domain.daily.DailyCalendar
import com.callbackdev.thatstheword.core.domain.game.BridgePlay
import com.callbackdev.thatstheword.core.domain.game.Concept
import com.callbackdev.thatstheword.core.domain.game.FreePlay
import com.callbackdev.thatstheword.core.domain.game.Game
import com.callbackdev.thatstheword.core.domain.game.GridSet
import com.callbackdev.thatstheword.core.domain.game.GridsPlay
import com.callbackdev.thatstheword.core.domain.game.GuidedGame
import com.callbackdev.thatstheword.core.domain.game.LadderPlay
import com.callbackdev.thatstheword.core.domain.game.Move
import com.callbackdev.thatstheword.core.domain.game.TranslatePlay
import com.callbackdev.thatstheword.core.domain.notebook.Review
import com.callbackdev.thatstheword.core.domain.progress.GameRecord
import com.callbackdev.thatstheword.core.domain.words.Alphabet
import com.callbackdev.thatstheword.core.model.GameMode
import com.callbackdev.thatstheword.core.model.GameSetup
import com.callbackdev.thatstheword.core.model.GameState
import com.callbackdev.thatstheword.core.model.HintKind
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Level
import com.callbackdev.thatstheword.core.model.Milestone
import com.callbackdev.thatstheword.core.model.NotebookEntry
import com.callbackdev.thatstheword.core.model.Word
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Provider
import kotlin.random.Random

/** What asking for a new free word came to (PLANNING.md §4.7). */
sealed interface NewFree {
    val id: Long

    /** A new word, drawn at the level asked for. */
    data class Drawn(override val id: Long) : NewFree

    /** The word under way, tried: it is left only after the player's yes, over it. */
    data class Tried(override val id: Long) : NewFree
}

/** A game as it is kept: its row's id, the game replayed from its moves, and the date it was started on. */
data class SavedGame(
    val id: Long,
    val game: Game,
    val startedOn: LocalDate,
    val practice: Boolean,
    /** A Bridge's grid: the Bridge's id, its first grid's (PLANNING.md §4.12); null otherwise. */
    val bridge: Long? = null,
    /** A Ladder's rung: the ladder's id, its first rung's (PLANNING.md §4.13); null otherwise. */
    val ladder: Long? = null,
    /** A grid of Several grids: the set's id, its first grid's (PLANNING.md §4.14); null otherwise. */
    val grids: Long? = null,
)

/**
 * The games (PLANNING.md §4.3, §5): a game is saved after every move, guess or hint, and taken up
 * where it was left, on any page, after any restart, by replaying its moves. The marks are never
 * stored.
 *
 * The clock is read afresh at every call ([clock]), so a phone carried across a time zone, or a
 * night that passes with the app open, gives the date it is now.
 */
class GameRepository @Inject constructor(
    private val database: ThatsTheWordDatabase,
    private val lexicons: Lexicons,
    private val clock: Provider<Clock>,
) {
    private val dao = database.games()
    private val notebook = NotebookRepository(database, clock)

    private fun calendar() = DailyCalendar(clock.get())

    /**
     * The id of [language]'s counted daily of [date], started now if it was not (the owner,
     * PLANNING §15, Open 9: a daily belongs to the date it was started on, and a day has one
     * counted game). [hard] and [interfaceLanguage] are read at the start and hold for the game;
     * a game taken up before its first move takes the Hard chosen since (PLANNING.md §4.4).
     */
    suspend fun dailyGame(language: Language, date: LocalDate, interfaceLanguage: Language, hard: Boolean): Long =
        database.withTransaction {
            dao.countedDaily(language.tag, date.toEpochDay())?.let { takeUp(it, hard) }
                ?: insertDaily(language, date, interfaceLanguage, hard, practice = 0)
        }

    /**
     * The id of a replay of [language]'s daily of [date] as practice (PLANNING.md §4.6): not
     * counted, not in the calendar. A replay left unfinished is taken up; otherwise a new one is
     * started, numbered after the day's others. Only a day already finished is replayed.
     */
    suspend fun practiceGame(language: Language, date: LocalDate, interfaceLanguage: Language, hard: Boolean): Long =
        database.withTransaction {
            val counted = dao.countedDaily(language.tag, date.toEpochDay())
            require(counted != null && counted.status != STATUS_PLAYING) {
                "the daily of $date has no result to replay"
            }
            val replays = dao.practiceDailies(language.tag, date.toEpochDay())
            replays.lastOrNull { it.status == STATUS_PLAYING }?.let { takeUp(it, hard) }
                ?: insertDaily(
                    language,
                    date,
                    interfaceLanguage,
                    hard,
                    practice =
                    (replays.maxOfOrNull { it.practice } ?: 0) + 1,
                )
        }

    /**
     * The id of a free game in [language] (PLANNING.md §4.7): the one left unfinished, taken up
     * wherever it was, whatever its level and its length; otherwise a new word drawn at [level]
     * among the words of the [letters] chosen, as one pool, never one of the language's last 200 free
     * games nor one solved in free play, until they run out. Its attempts are its length's
     * ([FreePlay.attempts]). One free game a language is under way at a time, so a word is never
     * left behind unseen.
     */
    suspend fun freeGame(
        language: Language,
        level: Level,
        interfaceLanguage: Language,
        hard: Boolean,
        random: Random = Random.Default,
        letters: Set<Int> = FreePlay.FIVE_LETTERS,
    ): Long = database.withTransaction {
        val history = dao.freeGames(language.tag)
        history.lastOrNull { it.status == STATUS_PLAYING }?.let { return@withTransaction takeUp(it, hard) }
        val alphabet = Alphabet.of(language)
        val played = history.map { FreePlay.Played(alphabet.parseStored(it.solution), it.status == STATUS_WON) }
        val words = FreePlay.pool(letters) { length -> lexicons.of(language, length).solutions.at(level) }
        val solution = FreePlay.draw(words, played, random)
        val now = clock.get()
        dao.insertGame(
            GameEntity(
                language = language.tag,
                mode = MODE_FREE,
                dailyDate = null,
                level = level.code,
                solution = alphabet.keyForm(solution),
                length = solution.length,
                attempts = FreePlay.attempts(solution.length),
                hard = hard,
                uiLanguage = interfaceLanguage.tag,
                status = STATUS_PLAYING,
                startedAt = Instant.now(now).toEpochMilli(),
                startedOn = LocalDate.now(now).toEpochDay(),
                finishedAt = null,
                practice = 0,
            ),
        )
    }

    /**
     * A new free word asked for in [language] (PLANNING.md §4.7; the owner, §15, 13 Nov 2026): a
     * word under way and tried is not left here, its id returned for the question asked over it
     * ([NewFree.Tried]); a word under way never tried is no game, and gives way without a trace;
     * then a new word is drawn at [level], among the [letters] chosen ([NewFree.Drawn]).
     */
    suspend fun newFreeGame(
        language: Language,
        level: Level,
        interfaceLanguage: Language,
        hard: Boolean,
        random: Random = Random.Default,
        letters: Set<Int> = FreePlay.FIVE_LETTERS,
    ): NewFree = database.withTransaction {
        dao.freeGames(language.tag).lastOrNull { it.status == STATUS_PLAYING }?.let { underWay ->
            if (dao.moveCount(underWay.id) > 0) return@withTransaction NewFree.Tried(underWay.id)
            dao.deleteGame(underWay.id)
        }
        NewFree.Drawn(freeGame(language, level, interfaceLanguage, hard, random, letters))
    }

    /**
     * The id of a Translate word in [language] (PLANNING.md §4.10): the one under way taken up,
     * wherever it was, whatever its level and its length (one a language, never left for another);
     * otherwise a word drawn at [level] among those [interfaceLanguage] can be shown, of free play's
     * [letters] as one pool, by free play's rules over Translate's own history. Four attempts at
     * every length; never Hard, never with hints. Null when the level has no such word, or the two
     * languages are one: then there is nothing to translate.
     */
    suspend fun translateGame(
        language: Language,
        level: Level,
        interfaceLanguage: Language,
        random: Random = Random.Default,
        letters: Set<Int> = FreePlay.FIVE_LETTERS,
    ): Long? = database.withTransaction {
        val history = dao.translateGames(language.tag)
        history.lastOrNull { it.status == STATUS_PLAYING }?.let { return@withTransaction it.id }
        if (language == interfaceLanguage) return@withTransaction null
        val words = TranslatePlay.words(letters, level, interfaceLanguage) { length -> lexicons.of(language, length) }
        if (words.isEmpty()) return@withTransaction null
        val alphabet = Alphabet.of(language)
        val played = history.map { FreePlay.Played(alphabet.parseStored(it.solution), it.status == STATUS_WON) }
        val solution = TranslatePlay.draw(words, played, random)
        val now = clock.get()
        dao.insertGame(
            GameEntity(
                language = language.tag,
                mode = MODE_TRANSLATE,
                dailyDate = null,
                level = level.code,
                solution = alphabet.keyForm(solution),
                length = solution.length,
                attempts = GameSetup.TRANSLATE_ATTEMPTS,
                hard = false,
                uiLanguage = interfaceLanguage.tag,
                status = STATUS_PLAYING,
                startedAt = Instant.now(now).toEpochMilli(),
                startedOn = LocalDate.now(now).toEpochDay(),
                finishedAt = null,
                practice = 0,
            ),
        )
    }

    /** Each set of languages' Bridge meanings, found once (PLANNING.md §4.12): the files do not change. */
    private val concepts = java.util.concurrent.ConcurrentHashMap<List<Language>, List<Concept>>()

    /** The meanings a Bridge in [languages] can ask, found in the words' files the first time. */
    fun concepts(languages: List<Language>): List<Concept> = concepts.getOrPut(languages) {
        BridgePlay.concepts(languages) { language, length -> lexicons.of(language, length) }
    }

    /**
     * A Bridge (PLANNING.md §4.12): the one under way taken up, whatever its languages (one at a
     * time); otherwise a meaning in [languages] drawn by free play's rules over the Bridges in the
     * same languages, a grid a language, each a game of its own held by the first's id. Returns the
     * id of the grid to open: [start]'s, if the Bridge has one not finished, else the first not
     * finished. Null when [languages] have no meaning in common.
     */
    suspend fun bridgeGame(
        languages: List<Language>,
        interfaceLanguage: Language,
        start: Language,
        random: Random = Random.Default,
    ): Long? = database.withTransaction {
        val all = dao.bridgeGames()
        val byBridge = all.groupBy { it.bridge }
        byBridge.values.firstOrNull { grids -> grids.any { it.status == STATUS_PLAYING } }?.let { grids ->
            return@withTransaction gridToOpen(grids, start)
        }
        val asked = concepts(languages)
        if (asked.isEmpty()) return@withTransaction null
        val history = byBridge.values.mapNotNull { grids ->
            val words = grids.associate { grid ->
                val language = languageOf(grid.language)
                language to Alphabet.of(language).parseStored(grid.solution)
            }
            if (words.keys.toList() != languages) null else Concept(words) to grids.all { it.status == STATUS_WON }
        }
        val concept = BridgePlay.draw(asked, history, random)
        val now = clock.get()
        var first: Long? = null
        val grids = concept.languages.map { language ->
            val solution = concept.word(language)
            val entity = GameEntity(
                language = language.tag,
                mode = MODE_BRIDGE,
                dailyDate = null,
                level = null,
                solution = Alphabet.of(language).keyForm(solution),
                length = solution.length,
                attempts = BridgePlay.ATTEMPTS,
                hard = false,
                uiLanguage = interfaceLanguage.tag,
                status = STATUS_PLAYING,
                startedAt = Instant.now(now).toEpochMilli(),
                startedOn = LocalDate.now(now).toEpochDay(),
                finishedAt = null,
                practice = 0,
                bridge = first,
            )
            val id = dao.insertGame(entity)
            if (first == null) {
                first = id
                dao.setBridge(id, id)
            }
            entity.copy(id = id)
        }
        gridToOpen(grids, start)
    }

    private fun gridToOpen(grids: List<GameEntity>, start: Language): Long {
        val open = grids.filter { it.status == STATUS_PLAYING }.ifEmpty { grids }
        return (open.firstOrNull { it.language == start.tag } ?: open.first()).id
    }

    /** A Bridge's grids, replayed, as they change: the first's id is the Bridge's. */
    fun bridgeGrids(bridge: Long): Flow<List<SavedGame>> = dao.observeBridge(bridge)
        .distinctUntilChanged()
        .map { rows -> rows.map { load(it) } }

    /**
     * The id of a ladder's rung in [language] (PLANNING.md §4.13): the rung under way taken up,
     * wherever it was, whatever its level (one ladder a language); otherwise the first rung of a new
     * ladder, its word drawn at [level] by free play's rules over the language's past rungs, on the
     * whole pool. Never Hard; hints as free play's, in a language not the interface's.
     */
    suspend fun ladderGame(
        language: Language,
        level: Level,
        interfaceLanguage: Language,
        random: Random = Random.Default,
    ): Long = database.withTransaction {
        val history = dao.ladderGames(language.tag)
        history.lastOrNull { it.status == STATUS_PLAYING }?.let { return@withTransaction it.id }
        val solution = drawRung(language, level, previous = null, history = history, random = random)
        val id = insertRung(language, level, interfaceLanguage, solution, LadderPlay.POOL, ladder = null)
        dao.setLadder(id, id)
        id
    }

    /**
     * A new ladder asked for in [language] (PLANNING.md §4.13, as free play's §4.7): a ladder under
     * way and begun (a word tried, or a rung climbed) is not left here, its rung's id returned for
     * the question asked over it ([NewFree.Tried]); a first rung never tried gives way without a
     * trace; then a new ladder is started at [level] ([NewFree.Drawn]).
     */
    suspend fun newLadder(
        language: Language,
        level: Level,
        interfaceLanguage: Language,
        random: Random = Random.Default,
    ): NewFree = database.withTransaction {
        dao.ladderGames(language.tag).lastOrNull { it.status == STATUS_PLAYING }?.let { underWay ->
            if (underWay.ladder != underWay.id || dao.moveCount(underWay.id) > 0) {
                return@withTransaction NewFree.Tried(underWay.id)
            }
            dao.deleteGame(underWay.id)
        }
        NewFree.Drawn(ladderGame(language, level, interfaceLanguage, random))
    }

    /** The language's ladder under way, its rung's id; null when none is. */
    suspend fun ladderUnderWay(language: Language): Long? =
        dao.ladderGames(language.tag).lastOrNull { it.status == STATUS_PLAYING }?.id

    /** A ladder's rungs, replayed, as they change: the first's id is the ladder's. */
    fun ladderRungs(ladder: Long): Flow<List<SavedGame>> = dao.observeLadder(ladder)
        .distinctUntilChanged()
        .map { rows -> rows.map { load(it) } }

    /** A rung's word: one of [level] that fits the [previous] rung's, by free play's rules over [history]. */
    private fun drawRung(
        language: Language,
        level: Level,
        previous: Word?,
        history: List<GameEntity>,
        random: Random,
    ): Word {
        val alphabet = Alphabet.of(language)
        val played = history.filter { it.status != STATUS_PLAYING }
            .map { FreePlay.Played(alphabet.parseStored(it.solution), it.status == STATUS_WON) }
        return LadderPlay.draw(lexicons.of(language).solutions.at(level), previous, played, random)
    }

    private suspend fun insertRung(
        language: Language,
        level: Level,
        interfaceLanguage: Language,
        solution: Word,
        attempts: Int,
        ladder: Long?,
    ): Long {
        val now = clock.get()
        return dao.insertGame(
            GameEntity(
                language = language.tag,
                mode = MODE_LADDER,
                dailyDate = null,
                level = level.code,
                solution = Alphabet.of(language).keyForm(solution),
                length = solution.length,
                attempts = attempts,
                hard = false,
                uiLanguage = interfaceLanguage.tag,
                status = STATUS_PLAYING,
                startedAt = Instant.now(now).toEpochMilli(),
                startedOn = LocalDate.now(now).toEpochDay(),
                finishedAt = null,
                practice = 0,
                ladder = ladder,
            ),
        )
    }

    /**
     * A set of Several grids in [language] (PLANNING.md §4.14): the set under way taken up, whatever
     * its kind and level (one set a language); otherwise a new set of [count] grids, its words drawn
     * at [level] by free play's rules over the language's past grids, each grid a game of its own
     * held by the first's id. Returns the set's id, its first grid's. Never Hard, never with hints.
     */
    suspend fun gridSetGame(
        language: Language,
        count: Int,
        level: Level,
        interfaceLanguage: Language,
        random: Random = Random.Default,
    ): Long = database.withTransaction {
        val history = dao.gridGames(language.tag)
        setUnderWay(history)?.let { return@withTransaction it }
        val alphabet = Alphabet.of(language)
        val played = history.filter { it.status != STATUS_PLAYING }
            .map { FreePlay.Played(alphabet.parseStored(it.solution), it.status == STATUS_WON) }
        val words = GridsPlay.draw(lexicons.of(language).solutions.at(level), count, played, random)
        val now = clock.get()
        var first: Long? = null
        for (setup in GridsPlay.setups(language, level, interfaceLanguage, words)) {
            val id = dao.insertGame(
                GameEntity(
                    language = language.tag,
                    mode = modeNameOf(setup.mode),
                    dailyDate = null,
                    level = level.code,
                    solution = alphabet.keyForm(setup.solution),
                    length = setup.length,
                    attempts = setup.attempts,
                    hard = false,
                    uiLanguage = interfaceLanguage.tag,
                    status = STATUS_PLAYING,
                    startedAt = Instant.now(now).toEpochMilli(),
                    startedOn = LocalDate.now(now).toEpochDay(),
                    finishedAt = null,
                    practice = 0,
                    grids = first,
                ),
            )
            if (first == null) {
                first = id
                dao.setGrids(id, id)
            }
        }
        checkNotNull(first)
    }

    /**
     * A new set asked for in [language] (PLANNING.md §4.14, as free play's §4.7): a set under way
     * and tried is not left here, its id returned for the question asked over it ([NewFree.Tried]);
     * a set never tried gives way without a trace; then a new set of [count] grids is started at
     * [level] ([NewFree.Drawn]).
     */
    suspend fun newGridSet(
        language: Language,
        count: Int,
        level: Level,
        interfaceLanguage: Language,
        random: Random = Random.Default,
    ): NewFree = database.withTransaction {
        setUnderWay(dao.gridGames(language.tag))?.let { set ->
            val grids = dao.gridSet(set)
            if (grids.any { dao.moveCount(it.id) > 0 }) return@withTransaction NewFree.Tried(set)
            grids.forEach { dao.deleteGame(it.id) }
        }
        NewFree.Drawn(gridSetGame(language, count, level, interfaceLanguage, random))
    }

    /** The language's set of grids under way, its id; null when none is. */
    suspend fun gridSetUnderWay(language: Language): Long? = setUnderWay(dao.gridGames(language.tag))

    private fun setUnderWay(history: List<GameEntity>): Long? =
        history.firstOrNull { it.status == STATUS_PLAYING }?.grids

    /** A set's grids, replayed, as they change: the first's id is the set's. */
    fun gridSet(grids: Long): Flow<List<SavedGame>> = dao.observeGridSet(grids)
        .distinctUntilChanged()
        .map { rows -> rows.map { load(it) } }

    /**
     * Saves a set's grids, [ids] in its order, as [set] has them now, in one transaction: a word
     * typed is in every grid it was played in, or in none (PLANNING.md §4.14). The move that ends
     * the set writes every grid's word in the notebook, each with its own result, and asks the
     * milestones; those reached are returned, for the end card to say once.
     */
    suspend fun saveSet(ids: List<Long>, set: GridSet): Set<Milestone> {
        require(ids.size == set.count) { "a set saved with ${ids.size} ids for ${set.count} grids" }
        return database.withTransaction {
            val before = ids.zip(set.grids).map { (id, game) -> writeMoves(id, game) }
            val grids = checkNotNull(before.first().grids) { "no set to save" }
            if (before.any { it.status == STATUS_PLAYING } && set.over) afterGridSet(grids) else emptySet()
        }
    }

    /**
     * The id of a review in [language] (PLANNING.md §4.11): the one under way taken up; otherwise
     * the first word due today, by [dueReviews]. Four attempts, never Hard, never with hints. Null
     * when nothing is due: the day's reviews are done, or there is nothing to review.
     */
    suspend fun reviewGame(language: Language, interfaceLanguage: Language): Long? = database.withTransaction {
        dao.reviewGames(language.tag).lastOrNull { it.status == STATUS_PLAYING }?.let { return@withTransaction it.id }
        val entries = database.notebook().allEntries().map(NotebookRepository::entryOf)
        val records = dao.summaries().map { recordOf(it, clock.get()) }
        val solution = dueReviews(entries, records, language, interfaceLanguage).firstOrNull()
            ?: return@withTransaction null
        val now = clock.get()
        dao.insertGame(
            GameEntity(
                language = language.tag,
                mode = MODE_REVIEW,
                dailyDate = null,
                level = null,
                solution = Alphabet.of(language).keyForm(solution),
                length = solution.length,
                attempts = GameSetup.TRANSLATE_ATTEMPTS,
                hard = false,
                uiLanguage = interfaceLanguage.tag,
                status = STATUS_PLAYING,
                startedAt = Instant.now(now).toEpochMilli(),
                startedOn = LocalDate.now(now).toEpochDay(),
                finishedAt = null,
                practice = 0,
            ),
        )
    }

    /**
     * [language]'s words due for review today, in the order they come (PLANNING.md §4.11): from the
     * notebook's [entries] and every game's [records], the words of every length with something
     * to show a player of [interfaceLanguage].
     */
    fun dueReviews(
        entries: List<NotebookEntry>,
        records: List<GameRecord>,
        language: Language,
        interfaceLanguage: Language,
    ): List<Word> = Review.due(
        entries,
        records,
        language,
        interfaceLanguage,
        LocalDate.now(clock.get()),
        reviewable(language, interfaceLanguage),
    )

    /**
     * Whether a word of [language] can be reviewed by a player of [interfaceLanguage]: of a length
     * the files hold (a Bridge's words too, PLANNING.md §4.12) and with something to show (§4.11).
     */
    fun reviewable(language: Language, interfaceLanguage: Language): (Word) -> Boolean = { word ->
        word.length in BridgePlay.LENGTHS &&
            !Review.prompt(lexicons.of(language, word.length), word, interfaceLanguage).empty
    }

    /**
     * The id of the guided first game in [language] (PLANNING.md §11 Phase 7): the one under way
     * taken up, else a new one on the language's fixed word. Never Hard: it teaches the rules, not
     * the harder one. Started again from Settings ("How to play") as often as the player likes; a
     * lesson, so it is counted nowhere.
     */
    suspend fun guidedGame(language: Language, interfaceLanguage: Language): Long = database.withTransaction {
        dao.guidedGames(language.tag).lastOrNull { it.status == STATUS_PLAYING }?.let { return@withTransaction it.id }
        val solution = GuidedGame.solution(language)
        val now = clock.get()
        dao.insertGame(
            GameEntity(
                language = language.tag,
                mode = MODE_GUIDED,
                dailyDate = null,
                level = null,
                solution = Alphabet.of(language).keyForm(solution),
                length = solution.length,
                attempts = GameSetup.ATTEMPTS,
                hard = false,
                uiLanguage = interfaceLanguage.tag,
                status = STATUS_PLAYING,
                startedAt = Instant.now(now).toEpochMilli(),
                startedOn = LocalDate.now(now).toEpochDay(),
                finishedAt = null,
                practice = 0,
            ),
        )
    }

    /**
     * Whether [language]'s word of [date] is finished, its counted game won or lost: the daily
     * reminder stays quiet then (PLANNING.md §8).
     */
    suspend fun dailyFinished(language: Language, date: LocalDate): Boolean =
        dao.countedDaily(language.tag, date.toEpochDay())?.let { it.status != STATUS_PLAYING } ?: false

    /** A game taken up: before its first move it takes the Hard chosen now; after, it keeps its own. */
    private suspend fun takeUp(game: GameEntity, hard: Boolean): Long {
        if (game.status == STATUS_PLAYING && game.hard != hard && dao.moveCount(game.id) == 0) {
            dao.updateHard(game.id, hard)
        }
        return game.id
    }

    private suspend fun insertDaily(
        language: Language,
        date: LocalDate,
        interfaceLanguage: Language,
        hard: Boolean,
        practice: Int,
    ): Long {
        val calendar = calendar()
        val lexicon = lexicons.of(language)
        val number = calendar.number(date)
        require(calendar.isPlayable(date, lexicon.daily.size)) { "the daily of $date is not playable" }
        val solution = lexicon.daily.word(number)
        val now = clock.get()
        return dao.insertGame(
            GameEntity(
                language = language.tag,
                mode = MODE_DAILY,
                dailyDate = date.toEpochDay(),
                level = null,
                solution = Alphabet.of(language).keyForm(solution),
                length = solution.length,
                attempts = GameSetup.ATTEMPTS,
                hard = hard,
                uiLanguage = interfaceLanguage.tag,
                status = STATUS_PLAYING,
                startedAt = Instant.now(now).toEpochMilli(),
                startedOn = LocalDate.now(now).toEpochDay(),
                finishedAt = null,
                practice = practice,
            ),
        )
    }

    /**
     * How many words free play draws among in [language] at [level] and the [letters] chosen
     * (PLANNING.md §4.7): what the choice's line says, so a player sees what a length opens.
     */
    fun freeWords(language: Language, level: Level, letters: Set<Int>): Int =
        FreePlay.letters(letters).sumOf { length -> lexicons.of(language, length).solutions.count(level) }

    /** How many dailies [language]'s schedule holds: the archive's last date (PLANNING.md §4.6). */
    fun scheduleLength(language: Language): Int = lexicons.of(language).daily.size

    /** A game, replayed from its moves; null once it is gone. */
    fun game(id: Long): Flow<SavedGame?> = dao.observeGame(id)
        .distinctUntilChanged()
        .map { entity -> entity?.let { load(it) } }

    suspend fun load(id: Long): SavedGame? = dao.game(id)?.let { load(it) }

    private suspend fun load(entity: GameEntity): SavedGame {
        val language = languageOf(entity.language)
        val alphabet = Alphabet.of(language)
        // A ladder's rung after the first starts from the word the one before found (§4.13).
        val given = entity.ladder?.takeIf { it != entity.id }?.let { ladder ->
            givenOf(entity, dao.ladder(ladder))?.let { alphabet.parseStored(it) }
        }
        val moves = (
            dao.guesses(entity.id).map { it.position to Move.Guessed(alphabet.parseStored(it.word)) } +
                dao.hints(entity.id).map { it.position to Move.Hinted(hintOf(it.kind)) }
            ).sortedBy { it.first }.map { it.second }
        return SavedGame(
            id = entity.id,
            // Lost with attempts left: a free word left for another (PLANNING.md §4.7).
            game = Game.restore(setupOf(entity, given), moves, conceded = entity.status == STATUS_LOST),
            startedOn = LocalDate.ofEpochDay(entity.startedOn),
            practice = entity.practice > 0,
            bridge = entity.bridge,
            ladder = entity.ladder,
            grids = entity.grids,
        )
    }

    /**
     * Saves [game]'s moves that are not saved yet, and where it stands, in one transaction: a
     * crash between two moves loses nothing that was played. The move that ends the game writes
     * its solution in the notebook (not a replay's: PLANNING.md §4.6) and asks the milestones, in
     * the same transaction; the milestones it reached are returned, for the end card to say once.
     * A ladder's word found starts its next rung at once, in the same transaction (§4.13), its word
     * drawn with [random], so a ladder is never found between two rungs.
     */
    suspend fun save(id: Long, game: Game, random: Random = Random.Default): Set<Milestone> = database.withTransaction {
        val entity = writeMoves(id, game)
        if (entity.status == STATUS_PLAYING && game.state.finished) {
            val record = GameRecord.of(game, LocalDate.ofEpochDay(entity.startedOn), entity.practice > 0)
            // A review moves its word's interval, and nothing else (PLANNING.md §4.11).
            if (game.setup.mode == GameMode.Review) {
                notebook.afterReview(game.setup.language, game.setup.solution, game.state == GameState.WON)
            }
            entity.ladder?.let { ladder -> climbOn(entity, ladder, game, random) }
            val bridge = entity.bridge
            val grids = entity.grids
            when {
                bridge != null -> afterBridgeGrid(bridge)
                grids != null -> afterGridSet(grids)
                else -> notebook.afterGame(record)
            }
        } else {
            emptySet()
        }
    }

    /**
     * [game]'s moves not saved yet, and where it stands (inside a transaction); returns its row as it
     * was before.
     */
    private suspend fun writeMoves(id: Long, game: Game): GameEntity {
        val alphabet = Alphabet.of(game.setup.language)
        val entity = checkNotNull(dao.game(id)) { "no game $id to save" }
        val saved = dao.guesses(id).size + dao.hints(id).size
        for (position in saved until game.moves.size) {
            when (val move = game.moves[position]) {
                is Move.Guessed -> dao.insertGuess(GuessEntity(id, position, alphabet.keyForm(move.word)))
                is Move.Hinted -> dao.insertHint(HintEntity(id, position, move.kind.name.lowercase()))
            }
        }
        // A grid found keeps the time it was found: a set's later words leave it as it was.
        if (entity.status == STATUS_PLAYING || !game.state.finished) {
            val finishedAt = if (game.state.finished) Instant.now(clock.get()).toEpochMilli() else null
            dao.updateStatus(id, statusOf(game.state), finishedAt)
        }
        return entity
    }

    /**
     * A set of grids over (inside its transaction): its words go into the notebook only once every
     * grid is over, each with its own game's result (PLANNING.md §4.14), as a Bridge's do; the
     * milestones are asked then.
     */
    private suspend fun afterGridSet(grids: Long): Set<Milestone> {
        val set = dao.gridSet(grids)
        if (set.any { it.status == STATUS_PLAYING }) return emptySet()
        val reached = LinkedHashSet<Milestone>()
        for (grid in set) {
            val saved = load(grid)
            reached += notebook.afterGame(GameRecord.of(saved.game, saved.startedOn))
        }
        return reached
    }

    /**
     * A Bridge's grid over (inside its transaction): its words go into the notebook only once every
     * grid is over, each with its own game's result. One written sooner, with its translations,
     * would give the grids still played away (PLANNING.md §4.12). The milestones are asked then.
     */
    private suspend fun afterBridgeGrid(bridge: Long): Set<Milestone> {
        val grids = dao.bridge(bridge)
        if (grids.any { it.status == STATUS_PLAYING }) return emptySet()
        val reached = LinkedHashSet<Milestone>()
        for (grid in grids) {
            val saved = load(grid)
            reached += notebook.afterGame(GameRecord.of(saved.game, saved.startedOn))
        }
        return reached
    }

    /**
     * A ladder's rung over (inside its transaction): a word found below the top, with an attempt
     * left, starts the next rung on the pool it left, its word fitting the one found (§4.13).
     */
    private suspend fun climbOn(entity: GameEntity, ladder: Long, game: Game, random: Random) {
        val rungs = dao.ladder(ladder)
        if (!LadderPlay.climbsOn(game, rungs.indexOfFirst { it.id == entity.id } + 1)) return
        if (rungs.last().id != entity.id) return
        val language = game.setup.language
        val mode = game.setup.mode as GameMode.Ladder
        val solution = drawRung(language, mode.level, game.setup.solution, dao.ladderGames(language.tag), random)
        insertRung(language, mode.level, game.setup.interfaceLanguage, solution, game.attemptsLeft, ladder)
    }

    /** Every game as the progress reads it (PLANNING.md §4.8), in the order they were started. */
    fun records(): Flow<List<GameRecord>> = dao.observeSummaries().map { rows ->
        rows.map { recordOf(it, clock.get()) }
    }

    private fun setupOf(entity: GameEntity, given: Word? = null): GameSetup {
        val language = languageOf(entity.language)
        val interfaceLanguage = languageOf(entity.uiLanguage)
        val solution = Alphabet.of(language).parseStored(entity.solution)
        val setup = GameSetup(
            language = language,
            mode = modeOf(entity, clock.get()),
            solution = solution,
            attempts = entity.attempts,
            hard = entity.hard,
            interfaceLanguage = interfaceLanguage,
            given = given,
        )
        // Translate's word shown is its hint already, and a review's (PLANNING.md §4.10, §4.11).
        return if (setup.hintsAllowed) {
            // The word's own length's files: a free word is not always five letters (§4.7).
            setup.copy(hintKinds = lexicons.of(language, solution.length).hintKinds(solution, interfaceLanguage))
        } else {
            setup
        }
    }

    companion object {
        const val MODE_DAILY = "daily"
        const val MODE_FREE = "free"
        const val MODE_GUIDED = "guided"
        const val MODE_TRANSLATE = "translate"
        const val MODE_REVIEW = "review"
        const val MODE_BRIDGE = "bridge"
        const val MODE_LADDER = "ladder"
        const val MODE_TWO_GRIDS = "two_grids"
        const val MODE_FOUR_GRIDS = "four_grids"
        const val STATUS_PLAYING = "playing"
        const val STATUS_WON = "won"
        const val STATUS_LOST = "lost"

        internal fun languageOf(tag: String): Language = Language.ofTag(tag) ?: error("no language is $tag")

        internal fun hintOf(kind: String): HintKind = HintKind.valueOf(kind.uppercase())

        internal fun statusOf(state: GameState): String = when (state) {
            GameState.PLAYING -> STATUS_PLAYING
            GameState.WON -> STATUS_WON
            GameState.LOST -> STATUS_LOST
        }

        internal fun stateOf(status: String): GameState = when (status) {
            STATUS_PLAYING -> GameState.PLAYING
            STATUS_WON -> GameState.WON
            STATUS_LOST -> GameState.LOST
            else -> error("no state is $status")
        }

        internal fun Alphabet.parseStored(keyForm: String): Word =
            parse(keyForm) ?: error("$keyForm is not a word of $language")
    }
}
