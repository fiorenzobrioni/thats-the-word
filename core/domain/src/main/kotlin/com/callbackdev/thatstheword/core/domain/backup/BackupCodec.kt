package com.callbackdev.thatstheword.core.domain.backup

import com.callbackdev.thatstheword.core.domain.daily.DailyCalendar
import com.callbackdev.thatstheword.core.domain.game.BridgePlay
import com.callbackdev.thatstheword.core.domain.game.FreePlay
import com.callbackdev.thatstheword.core.domain.game.GridSet
import com.callbackdev.thatstheword.core.domain.game.LadderClimb
import com.callbackdev.thatstheword.core.domain.game.LadderPlay
import com.callbackdev.thatstheword.core.domain.game.Move
import com.callbackdev.thatstheword.core.domain.notebook.Review
import com.callbackdev.thatstheword.core.domain.reminder.ReminderSchedule
import com.callbackdev.thatstheword.core.domain.words.Alphabet
import com.callbackdev.thatstheword.core.model.AppFont
import com.callbackdev.thatstheword.core.model.AppPalette
import com.callbackdev.thatstheword.core.model.GameMode
import com.callbackdev.thatstheword.core.model.GameSetup
import com.callbackdev.thatstheword.core.model.GameState
import com.callbackdev.thatstheword.core.model.HintKind
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Level
import com.callbackdev.thatstheword.core.model.Milestone
import com.callbackdev.thatstheword.core.model.NotebookEntry
import com.callbackdev.thatstheword.core.model.ThemeMode
import com.callbackdev.thatstheword.core.model.UserSettings
import com.callbackdev.thatstheword.core.model.Word
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

/** What reading a file came to. */
sealed interface BackupRead {
    data class Ok(val backup: Backup) : BackupRead

    /** Readable or not, not a file That's The Word wrote. */
    data object NotABackup : BackupRead

    /** A backup in a format this version does not know yet: the app needs an update to read it. */
    data class TooNew(val version: Int) : BackupRead

    /** A backup cut short, or saying something no version of the game could have written. */
    data object Damaged : BackupRead
}

/**
 * The backup file (PLANNING.md §5, VISION §11): JSON, UTF-8, one object, indented, so it can be read
 * without the app.
 *
 * - `format` is always `thatstheword-backup`; `version` is [VERSION], raised only for a change an
 *   older reader would misread (a new mode, a fourth language). An added field does not raise it:
 *   a reader skips what it does not know.
 * - A word is its key form in the keys' lower case (`citta`, `año`), as the database keeps it; a
 *   date is ISO (`2026-11-13`), an instant epoch milliseconds; the names of modes, states, hints,
 *   levels and looks are lower case. A game's moves are in the order they were made, each a guess
 *   or a hint.
 *
 * **Read whole and checked before anything is written**: [decode] returns a backup only when every
 * part of it is one the game could have written, so a restore never writes half a file, and never a
 * game that would replay into another. Strict where a value decides a mark, a date or a result (a
 * word, a move, a state, a day's counted game); lenient where a default cannot mislead (a look this
 * build does not know reads as its default; a milestone it does not know is left out).
 */
object BackupCodec {
    const val FORMAT: String = "thatstheword-backup"

    /**
     * 2: Translate's games and the reviews (PLANNING §15, 14 Dec 2026), modes a version 1 reader would
     * refuse; the Bridges and the ladders came while no release had written a file, so they are 2's too,
     * and so are free play's and Translate's words of four to seven letters (PLANNING §15, 18 Dec 2026).
     */
    const val VERSION: Int = 2

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
        prettyPrint = true
        prettyPrintIndent = "  "
    }

    /** The name offered for the file, dated so several backups sort and tell apart. */
    fun fileName(date: LocalDate): String = "thatstheword-backup-$date.json"

    fun encode(backup: Backup): String = json.encodeToString(BackupFile.serializer(), backup.toFile())

    fun decode(text: String): BackupRead {
        // An editor may have put a byte-order mark in front: it says nothing about the content.
        val body = text.removePrefix(BOM)
        val root = try {
            json.parseToJsonElement(body) as? JsonObject ?: return BackupRead.NotABackup
        } catch (_: SerializationException) {
            // Not JSON: a file of something else, or one of the game's cut short on its way here.
            return if (body.contains("\"$FORMAT\"")) BackupRead.Damaged else BackupRead.NotABackup
        }
        val format = runCatching { root["format"]?.jsonPrimitive?.content }.getOrNull()
        if (format != FORMAT) return BackupRead.NotABackup
        val version = runCatching { root["version"]?.jsonPrimitive?.intOrNull }.getOrNull()
            ?: return BackupRead.Damaged
        if (version > VERSION) return BackupRead.TooNew(version)
        if (version < 1) return BackupRead.Damaged
        return try {
            BackupRead.Ok(json.decodeFromJsonElement(BackupFile.serializer(), root).toBackup())
        } catch (_: SerializationException) {
            BackupRead.Damaged
        } catch (_: IllegalArgumentException) {
            BackupRead.Damaged
        } catch (_: IllegalStateException) {
            BackupRead.Damaged
        } catch (_: DateTimeException) {
            BackupRead.Damaged
        }
    }

    private val BOM = Char(0xFEFF).toString()
}

// The file's names, lower case; never renamed: a file written today is read by every version after.
private const val MODE_DAILY = "daily"
private const val MODE_FREE = "free"
private const val MODE_GUIDED = "guided"
private const val MODE_TRANSLATE = "translate"
private const val MODE_REVIEW = "review"
private const val MODE_BRIDGE = "bridge"
private const val MODE_LADDER = "ladder"
private const val MODE_TWO_GRIDS = "two_grids"
private const val MODE_FOUR_GRIDS = "four_grids"

private fun name(value: Enum<*>): String = value.name.lowercase(Locale.ROOT)

private inline fun <reified E : Enum<E>> enumOf(name: String?): E? =
    name?.let { n -> enumValues<E>().firstOrNull { it.name.lowercase(Locale.ROOT) == n } }

private fun languageOf(tag: String): Language = requireNotNull(Language.ofTag(tag)) { "No language is $tag" }

private fun wordOf(language: Language, key: String): Word =
    requireNotNull(Alphabet.of(language).parse(key)) { "$key is not a word of $language" }

private fun keyOf(language: Language, word: Word): String = Alphabet.of(language).keyForm(word)

private fun Backup.toFile() = BackupFile(
    format = BackupCodec.FORMAT,
    version = BackupCodec.VERSION,
    exportedAtMillis = exportedAt.toEpochMilli(),
    zone = zone,
    app = appVersion,
    settings = SettingsDto(
        gameLanguage = settings.gameLanguage.tag,
        levels = settings.levels.entries.sortedBy { it.key.ordinal }.associate { (language, level) ->
            language.tag to name(level)
        },
        hard = settings.hard,
        sound = settings.sound,
        haptics = settings.haptics,
        reducedMotion = settings.reducedMotion,
        theme = name(settings.themeMode),
        palette = name(settings.palette),
        font = name(settings.font),
        wallpaperColors = settings.wallpaperColors,
        reminder = settings.reminder,
        reminderTime = settings.reminderTime.toString(),
        bridgeLanguages = Language.entries.filter { it in settings.bridgeLanguages }.map { it.tag },
        letters = settings.letters.entries.sortedBy { it.key.ordinal }.associate { (language, lengths) ->
            language.tag to lengths.sorted()
        },
    ),
    games = games.map { game ->
        GameDto(
            language = game.language.tag,
            interfaceLanguage = game.interfaceLanguage.tag,
            mode = when (game.mode) {
                is GameMode.Daily -> MODE_DAILY
                is GameMode.Free -> MODE_FREE
                GameMode.Guided -> MODE_GUIDED
                is GameMode.Translate -> MODE_TRANSLATE
                GameMode.Review -> MODE_REVIEW
                GameMode.Bridge -> MODE_BRIDGE
                is GameMode.Ladder -> MODE_LADDER
                is GameMode.Grids -> if (game.mode.count == GameMode.Grids.TWO) MODE_TWO_GRIDS else MODE_FOUR_GRIDS
            },
            date = (game.mode as? GameMode.Daily)?.date?.toString(),
            level = when (val mode = game.mode) {
                is GameMode.Free -> name(mode.level)
                is GameMode.Translate -> name(mode.level)
                is GameMode.Ladder -> name(mode.level)
                is GameMode.Grids -> name(mode.level)
                else -> null
            },
            solution = keyOf(game.language, game.solution),
            attempts = game.attempts,
            hard = game.hard,
            status = name(game.state),
            startedAtMillis = game.startedAt.toEpochMilli(),
            startedOn = game.startedOn.toString(),
            finishedAtMillis = game.finishedAt?.toEpochMilli(),
            practice = game.practice,
            moves = game.moves.map { move ->
                when (move) {
                    is Move.Guessed -> MoveDto(guess = keyOf(game.language, move.word))
                    is Move.Hinted -> MoveDto(hint = name(move.kind))
                }
            },
            bridge = game.bridge,
            ladder = game.ladder,
            grids = game.grids,
        )
    },
    notebook = notebook.map {
        WordDto(
            language = it.language.tag,
            word = keyOf(it.language, it.word),
            firstMet = it.firstMet.toString(),
            lastMet = it.lastMet.toString(),
            timesMet = it.timesMet,
            solved = it.solved,
            missed = it.missed,
            withHints = it.withHints,
            savedByHand = it.savedByHand,
            reviewStep = it.reviewStep,
            reviewDue = it.reviewDue.toString(),
            learned = it.learned,
        )
    },
    milestones = milestones.entries.sortedBy { it.value }.map { (milestone, at) ->
        MilestoneDto(name(milestone), at.toEpochMilli())
    },
)

/** The file as a backup, every part checked: [require] fails it, as damaged, on anything the game could not have written. */
private fun BackupFile.toBackup(): Backup {
    val chosen = settings
    val settings = UserSettings(
        gameLanguage = languageOf(chosen.gameLanguage),
        // A level this build does not know is a level not chosen: Base, as every language starts.
        levels = chosen.levels.mapNotNull { (tag, level) ->
            enumOf<Level>(level)?.let { languageOf(tag) to it }
        }.toMap(),
        hard = chosen.hard,
        sound = chosen.sound,
        haptics = chosen.haptics,
        reducedMotion = chosen.reducedMotion,
        themeMode = enumOf<ThemeMode>(chosen.theme) ?: ThemeMode.SYSTEM,
        palette = enumOf<AppPalette>(chosen.palette) ?: AppPalette.DEFAULT,
        font = enumOf<AppFont>(chosen.font) ?: AppFont.GOOGLE_SANS,
        wallpaperColors = chosen.wallpaperColors,
        firstRunDone = true,
        tipsSeen = false,
        reminder = chosen.reminder,
        // An hour this build cannot read is the hour not chosen: the reminder's own.
        reminderTime = runCatching { LocalTime.parse(chosen.reminderTime) }.getOrDefault(ReminderSchedule.DEFAULT_TIME),
        // Whether this phone asked for the permission is this phone's: the restoring phone decides.
        askedNotifications = false,
        // A language this build does not know is left out; fewer than two is a choice not made.
        bridgeLanguages = chosen.bridgeLanguages.mapNotNullTo(HashSet()) { Language.ofTag(it) }
            .takeIf { it.size >= 2 }
            .orEmpty(),
        // A length this build does not play is left out; none left is a choice not made: five alone.
        letters = chosen.letters.entries.associate { (tag, lengths) -> languageOf(tag) to FreePlay.letters(lengths) },
    )
    val givens = givensOf(games)
    val games = games.mapIndexed { index, game -> game.toGame(givens[index]) }
    checkDays(games)
    val notebook = notebook.map { it.toEntry() }
    require(notebook.map { it.language to it.word }.toSet().size == notebook.size) { "A word kept twice" }
    return Backup(
        exportedAt = Instant.ofEpochMilli(exportedAtMillis),
        zone = zone,
        appVersion = app,
        settings = settings,
        games = games,
        notebook = notebook,
        // A milestone this build does not know is left out: a later version's, said by that version.
        milestones = milestones.mapNotNull { dto ->
            enumOf<Milestone>(dto.id)?.let { it to Instant.ofEpochMilli(dto.unlockedAtMillis) }
        }.toMap(),
    )
}

/**
 * Each game's row given (PLANNING.md §4.13): a Ladder's rung after the first has the solution of the
 * rung before it in the file; every other game has none.
 */
private fun givensOf(games: List<GameDto>): List<Word?> = games.mapIndexed { index, game ->
    val ladder = game.ladder ?: return@mapIndexed null
    if (ladder == index) return@mapIndexed null
    val before = (index - 1 downTo 0).firstOrNull { games[it].ladder == ladder }
        ?: throw IllegalArgumentException("A ladder's rung before its first")
    val previous = games[before]
    require(previous.language == game.language) { "A ladder in two languages" }
    wordOf(languageOf(previous.language), previous.solution)
}

private fun GameDto.toGame(given: Word?): BackupGame {
    val language = languageOf(language)
    val solution = wordOf(language, solution)
    val startedOn = LocalDate.parse(startedOn)
    val mode = when (mode) {
        MODE_DAILY -> {
            val date = LocalDate.parse(requireNotNull(date) { "A daily without its date" })
            require(!date.isBefore(DailyCalendar.EPOCH)) { "A daily before the first" }
            // A daily belongs to the date it was started on, or is played later from the archive.
            require(!date.isAfter(startedOn)) { "A daily started before its day" }
            GameMode.Daily(date, DailyCalendar.numberOf(date))
        }

        MODE_FREE -> {
            require(practice == 0) { "Free play replayed as practice" }
            GameMode.Free(requireNotNull(enumOf<Level>(level)) { "Free play without its level" })
        }

        MODE_GUIDED -> {
            require(practice == 0) { "The guided game replayed as practice" }
            GameMode.Guided
        }

        MODE_TRANSLATE -> {
            require(practice == 0) { "Translate replayed as practice" }
            // Translate has neither (PLANNING.md §4.10).
            require(!hard) { "Translate in Hard" }
            require(moves.none { it.hint != null }) { "A hint in Translate" }
            GameMode.Translate(requireNotNull(enumOf<Level>(level)) { "Translate without its level" })
        }

        MODE_BRIDGE -> {
            require(practice == 0) { "A Bridge replayed as practice" }
            require(!hard) { "A Bridge in Hard" }
            require(moves.none { it.hint != null }) { "A hint in a Bridge" }
            require(bridge != null) { "A Bridge's grid without its Bridge" }
            GameMode.Bridge
        }

        MODE_LADDER -> {
            require(practice == 0) { "A ladder replayed as practice" }
            // A Ladder has no Hard (PLANNING.md §4.13); its hints are free play's.
            require(!hard) { "A ladder in Hard" }
            require(ladder != null) { "A ladder's rung without its ladder" }
            GameMode.Ladder(requireNotNull(enumOf<Level>(level)) { "A ladder without its level" })
        }

        MODE_TWO_GRIDS, MODE_FOUR_GRIDS -> {
            require(practice == 0) { "A set of grids replayed as practice" }
            // Several grids have neither (PLANNING.md §4.14).
            require(!hard) { "A set of grids in Hard" }
            require(moves.none { it.hint != null }) { "A hint in a set of grids" }
            require(grids != null) { "A grid without its set" }
            GameMode.Grids(
                if (mode == MODE_TWO_GRIDS) GameMode.Grids.TWO else GameMode.Grids.FOUR,
                requireNotNull(enumOf<Level>(level)) { "A set of grids without its level" },
            )
        }

        MODE_REVIEW -> {
            require(practice == 0) { "A review replayed as practice" }
            require(!hard) { "A review in Hard" }
            require(moves.none { it.hint != null }) { "A hint in a review" }
            GameMode.Review
        }

        else -> throw IllegalArgumentException("No mode is $mode")
    }
    require(attempts >= 1) { "A game of no attempt" }
    // A Bridge's grids and the notebook's words come in every length the files hold; free play's
    // words and Translate's in its four (PLANNING.md §4.7, §4.10); every other game is five letters.
    val lengths = when (mode) {
        GameMode.Bridge, GameMode.Review -> BridgePlay.LENGTHS
        is GameMode.Free, is GameMode.Translate -> FreePlay.LENGTHS
        else -> GameSetup.LENGTH..GameSetup.LENGTH
    }
    require(solution.length in lengths) { "A word of ${solution.length} letters for $mode" }
    require(practice >= 0) { "A replay numbered below zero" }
    val moves = moves.map { move ->
        when {
            move.guess != null && move.hint == null -> {
                val word = wordOf(language, move.guess)
                require(word.length == solution.length) { "A guess of another length" }
                Move.Guessed(word)
            }

            move.hint != null && move.guess == null ->
                Move.Hinted(requireNotNull(enumOf<HintKind>(move.hint)) { "No hint is ${move.hint}" })

            else -> throw IllegalArgumentException("A move that is neither a guess nor a hint")
        }
    }
    require(moves.size <= attempts) { "More moves than attempts" }
    val hints = moves.filterIsInstance<Move.Hinted>().map { it.kind }
    require(hints.toSet().size == hints.size) { "A hint taken twice" }
    val game = BackupGame(
        language = language,
        interfaceLanguage = languageOf(interfaceLanguage),
        mode = mode,
        solution = solution,
        attempts = attempts,
        hard = hard,
        moves = moves,
        startedAt = Instant.ofEpochMilli(startedAtMillis),
        startedOn = startedOn,
        finishedAt = finishedAtMillis?.let(Instant::ofEpochMilli),
        practice = practice,
        bridge = bridge,
        ladder = ladder,
        grids = grids,
        given = given,
    )
    require(bridge == null || mode == GameMode.Bridge) { "A game in a Bridge that is not its grid" }
    require(ladder == null || mode is GameMode.Ladder) { "A game in a ladder that is not its rung" }
    require(grids == null || mode is GameMode.Grids) { "A game in a set of grids that is not its grid" }
    require(given == null || given != solution) { "A rung whose row given is its word" }
    // Hints are only in a language that is not the interface's (VISION §5).
    require(hints.isEmpty() || game.language != game.interfaceLanguage) { "A hint in the interface's language" }
    // No move after the game was over: every shorter replay is still under way.
    require((0 until moves.size).none { game.replay(moves.take(it)).state.finished }) { "A move after the end" }
    // A free word left for another says lost and replays under way: the one state the moves do not
    // say (PLANNING.md §4.7). Only free play's, a word tried, a ladder's, begun (§4.13), and a set's
    // grid, tried (§4.14).
    val conceded = status == name(GameState.LOST) && game.state == GameState.PLAYING
    require(!conceded || game.replay(moves).concedable) { "A game left that cannot be" }
    val read = game.copy(conceded = conceded)
    val state = read.state
    require(name(state) == status) { "A game that says $status and replays as $state" }
    require((finishedAtMillis != null) == state.finished) { "A finish that does not match the game" }
    return read
}

/**
 * The days' rules, across the games (PLANNING.md §4.6, §4.7): a day has one counted game in a
 * language, its replays numbered once each and only after it ended, and a language has one free
 * game under way at a time, one Translate word and one review.
 */
private fun checkDays(games: List<BackupGame>) {
    val dailies = games.filter { it.mode is GameMode.Daily }
    val keys = dailies.map { Triple(it.language, (it.mode as GameMode.Daily).date, it.practice) }
    require(keys.toSet().size == keys.size) { "A day's game twice" }
    val counted = dailies.filter { it.practice == 0 }.associateBy { it.language to (it.mode as GameMode.Daily).date }
    dailies.filter { it.practice > 0 }.forEach { replay ->
        val day = counted[replay.language to (replay.mode as GameMode.Daily).date]
        require(day != null && day.state.finished) { "A replay of a day with no result" }
    }
    Language.entries.forEach { language ->
        val underWay = games.count { it.language == language && it.mode is GameMode.Free && !it.state.finished }
        require(underWay <= 1) { "Two free games under way in $language" }
        val translating = games.count { it.language == language && it.mode is GameMode.Translate && !it.state.finished }
        require(translating <= 1) { "Two Translate words under way in $language" }
        val reviewing = games.count { it.language == language && it.mode == GameMode.Review && !it.state.finished }
        require(reviewing <= 1) { "Two reviews under way in $language" }
    }
    checkBridges(games)
    checkLadders(games)
    checkGridSets(games)
}

/**
 * A set of Several grids (PLANNING.md §4.14): each grid names the set's first, which names itself;
 * as many grids as its kind, in one language at one level, each another word, on the same
 * attempts (a set keeps those it was started on, should the kind's change); the same words typed in each until it was found, a set left with every grid still open
 * left with it; one set under way a language.
 */
private fun checkGridSets(games: List<BackupGame>) {
    val sets = games.withIndex()
        .mapNotNull { (index, game) -> game.grids?.let { it to index } }
        .groupBy({ it.first }, { it.second })
    val underWay = HashMap<Language, Int>()
    for ((first, indices) in sets) {
        require(indices.first() == first) { "A set whose first grid is not its own" }
        val those = indices.map { games[it] }
        val mode = those.first().mode as GameMode.Grids
        require(those.size == mode.count) { "A set of ${mode.count} grids with ${those.size}" }
        require(those.all { it.mode == mode && it.language == those.first().language }) { "A set of two kinds" }
        require(those.map { it.solution }.toSet().size == those.size) { "A set with a word twice" }
        // Replayed as the file says it, a grid left lost: grids that do not agree are no set.
        val set = GridSet(those.map { it.replay(it.moves) })
        require(those.none { it.conceded } || set.over) { "A set left with a grid still open" }
        if (!set.over) underWay.merge(those.first().language, 1, Int::plus)
    }
    require(underWay.values.all { it <= 1 }) { "Two sets of grids under way in a language" }
}

/**
 * A Ladder's rungs (PLANNING.md §4.13): each names its first rung, which names itself; at most five,
 * in one language at one level; the first on the whole pool, each after it on what the one before
 * left, and only after a word found; every rung but the last over, and the last a ladder over or
 * under way, never one that climbs on with no next rung; one ladder under way a language.
 */
private fun checkLadders(games: List<BackupGame>) {
    val ladders = games.withIndex()
        .mapNotNull { (index, game) -> game.ladder?.let { it to index } }
        .groupBy({ it.first }, { it.second })
    val underWay = HashMap<Language, Int>()
    for ((first, rungs) in ladders) {
        require(rungs.first() == first) { "A ladder whose first rung is not its own" }
        val those = rungs.map { games[it] }
        require(those.size <= LadderPlay.RUNGS) { "A ladder of ${those.size} rungs" }
        require(those.map { it.mode }.toSet().size == 1) { "A ladder at two levels" }
        require(those.first().attempts == LadderPlay.POOL) { "A ladder's pool of ${those.first().attempts}" }
        val climb = those.map { it.replay(it.moves) }
        for (i in 1 until climb.size) {
            require(LadderPlay.climbsOn(climb[i - 1], i)) { "A rung after a word not found" }
            require(those[i].attempts == climb[i - 1].attemptsLeft) { "A rung on a pool it was not left" }
        }
        val ladder = LadderClimb(climb)
        require(climb.dropLast(1).all { it.state.finished }) { "A rung under way below another" }
        require(!climb.last().state.finished || ladder.over) { "A ladder that climbs on with no next rung" }
        if (!ladder.over) underWay.merge(those.first().language, 1, Int::plus)
    }
    require(underWay.values.all { it <= 1 }) { "Two ladders under way in a language" }
}

/**
 * A Bridge's grids (PLANNING.md §4.12): each names its first grid, which names itself; two or three
 * grids, each in its own language, started the same day; one Bridge under way at a time.
 */
private fun checkBridges(games: List<BackupGame>) {
    val bridges = games.withIndex()
        .mapNotNull { (index, game) -> game.bridge?.let { it to index } }
        .groupBy({ it.first }, { it.second })
    var underWay = 0
    for ((first, grids) in bridges) {
        require(first in grids && grids.first() == first) { "A Bridge whose first grid is not its own" }
        val those = grids.map { games[it] }
        require(those.size in 2..3) { "A Bridge of ${those.size} grids" }
        require(those.map { it.language }.toSet().size == those.size) { "A Bridge with a language twice" }
        require(those.map { it.startedOn }.toSet().size == 1) { "A Bridge started on two days" }
        if (those.any { !it.state.finished }) underWay++
    }
    require(underWay <= 1) { "Two Bridges under way" }
}

private fun WordDto.toEntry(): NotebookEntry {
    val language = languageOf(language)
    val entry = NotebookEntry(
        language = language,
        word = wordOf(language, word),
        firstMet = LocalDate.parse(firstMet),
        lastMet = LocalDate.parse(lastMet),
        timesMet = timesMet,
        solved = solved,
        missed = missed,
        withHints = withHints,
        savedByHand = savedByHand,
        reviewStep = reviewStep,
        // Before the reviews, a word was last met on its last date: it comes back the day after.
        reviewDue = reviewDue?.let(LocalDate::parse) ?: LocalDate.parse(lastMet).plusDays(1),
        learned = learned,
    )
    require(!entry.lastMet.isBefore(entry.firstMet)) { "A word last met before it was first" }
    require(reviewStep in Review.INTERVALS.indices) { "A review at an interval there is not" }
    require(!entry.reviewDue.isBefore(entry.firstMet)) { "A word due for review before it was met" }
    // Only the lengths the words' files hold: any other would be a word no game could have met.
    require(entry.word.length in BridgePlay.LENGTHS) { "A word of ${entry.word.length} letters" }
    require(listOf(timesMet, solved, missed, withHints).all { it >= 0 }) { "A count below zero" }
    require(timesMet >= 1) { "A word never met" }
    require(solved + missed > 0 || savedByHand) { "A word no game hid and no hand kept" }
    require(withHints <= solved + missed) { "More games with hints than games" }
    return entry
}

@Serializable
internal data class BackupFile(
    val format: String,
    val version: Int,
    val exportedAtMillis: Long,
    val zone: String = "",
    val app: String = "",
    val settings: SettingsDto,
    val games: List<GameDto> = emptyList(),
    val notebook: List<WordDto> = emptyList(),
    val milestones: List<MilestoneDto> = emptyList(),
)

@Serializable
internal data class SettingsDto(
    val gameLanguage: String,
    val levels: Map<String, String> = emptyMap(),
    val hard: Boolean = false,
    val sound: Boolean = true,
    val haptics: Boolean = true,
    val reducedMotion: Boolean? = null,
    val theme: String = "system",
    val palette: String = "vivid",
    val font: String = "google_sans",
    val wallpaperColors: Boolean = false,
    val reminder: Boolean = false,
    val reminderTime: String = "20:00",
    /** A Bridge's languages as the player chose them (PLANNING.md §4.12); none: not chosen. */
    val bridgeLanguages: List<String> = emptyList(),
    /** Each game language's lengths of free play's words (PLANNING.md §4.7); none: five alone. */
    val letters: Map<String, List<Int>> = emptyMap(),
)

@Serializable
internal data class GameDto(
    val language: String,
    val interfaceLanguage: String,
    val mode: String,
    val date: String? = null,
    val level: String? = null,
    val solution: String,
    val attempts: Int,
    val hard: Boolean = false,
    val status: String,
    val startedAtMillis: Long,
    val startedOn: String,
    val finishedAtMillis: Long? = null,
    val practice: Int = 0,
    val moves: List<MoveDto> = emptyList(),
    /** A Bridge's grid: the place of its Bridge's first grid among the games (PLANNING.md §4.12). */
    val bridge: Int? = null,
    /** A Ladder's rung: the place of its ladder's first rung among the games (PLANNING.md §4.13). */
    val ladder: Int? = null,
    /** A grid of Several grids: the place of its set's first grid among the games (PLANNING.md §4.14). */
    val grids: Int? = null,
)

/** A move: a guess's key form, or a hint's kind; never both. */
@Serializable
internal data class MoveDto(val guess: String? = null, val hint: String? = null)

@Serializable
internal data class WordDto(
    val language: String,
    val word: String,
    val firstMet: String,
    val lastMet: String,
    val timesMet: Int,
    val solved: Int = 0,
    val missed: Int = 0,
    val withHints: Int = 0,
    val savedByHand: Boolean = false,
    /** The word's review (PLANNING.md §4.11); a file written before it reads as a word never reviewed. */
    val reviewStep: Int = 0,
    val reviewDue: String? = null,
    /** Out of the review (PLANNING.md §4.11, Phase 14); a file written before it reads as a word still reviewed. */
    val learned: Boolean = false,
)

@Serializable
internal data class MilestoneDto(val id: String, val unlockedAtMillis: Long)
