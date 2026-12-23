package com.callbackdev.thatstheword.core.domain.backup

import com.callbackdev.thatstheword.core.domain.daily.DailyCalendar
import com.callbackdev.thatstheword.core.domain.game.LadderPlay
import com.callbackdev.thatstheword.core.domain.game.Move
import com.callbackdev.thatstheword.core.domain.word
import com.callbackdev.thatstheword.core.model.AppFont
import com.callbackdev.thatstheword.core.model.AppPalette
import com.callbackdev.thatstheword.core.model.GameMode
import com.callbackdev.thatstheword.core.model.GameState
import com.callbackdev.thatstheword.core.model.HintKind
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Level
import com.callbackdev.thatstheword.core.model.Milestone
import com.callbackdev.thatstheword.core.model.NotebookEntry
import com.callbackdev.thatstheword.core.model.ThemeMode
import com.callbackdev.thatstheword.core.model.UserSettings
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

/**
 * The backup file (PLANNING.md §5, §11 Phase 6): the round trip, and every file that must not be
 * restored (not a backup, a newer one, a damaged one, one that says what no game could have
 * written) told apart before anything is written.
 */
class BackupCodecTest {
    private val day = LocalDate.of(2026, 12, 13)
    private val at = Instant.parse("2026-12-13T09:30:00Z")

    private fun daily(
        language: Language,
        solution: String,
        guesses: List<String>,
        date: LocalDate = day,
        startedOn: LocalDate = date,
        practice: Int = 0,
        hints: List<HintKind> = emptyList(),
        interfaceLanguage: Language = Language.ENGLISH,
    ): BackupGame {
        val moves = hints.map { Move.Hinted(it) } + guesses.map { Move.Guessed(word(it, language)) }
        val game = BackupGame(
            language = language,
            interfaceLanguage = interfaceLanguage,
            mode = GameMode.Daily(date, DailyCalendar.numberOf(date)),
            solution = word(solution, language),
            attempts = 6,
            hard = false,
            moves = moves,
            startedAt = at,
            startedOn = startedOn,
            finishedAt = null,
            practice = practice,
        )
        return if (game.state.finished) game.copy(finishedAt = at.plusSeconds(90)) else game
    }

    private val settings = UserSettings(
        gameLanguage = Language.SPANISH,
        levels = mapOf(Language.ITALIAN to Level.ADVANCED, Language.SPANISH to Level.INTERMEDIATE),
        hard = true,
        sound = false,
        haptics = true,
        reducedMotion = true,
        themeMode = ThemeMode.DARK,
        palette = AppPalette.PAPER,
        font = AppFont.INTER,
        wallpaperColors = true,
        firstRunDone = true,
        tipsSeen = false,
        reminder = true,
        reminderTime = LocalTime.of(21, 15),
        askedNotifications = false,
    )

    private val backup = Backup(
        exportedAt = at,
        zone = "Europe/Rome",
        appVersion = "1.0.0",
        settings = settings,
        games = listOf(
            daily(Language.ITALIAN, "citta", listOf("carta", "citta")),
            daily(Language.ITALIAN, "citta", listOf("citta"), practice = 1),
            daily(Language.SPANISH, "nubes", listOf("niños", "nubes"), hints = listOf(HintKind.LETTER)),
            daily(Language.ENGLISH, "apple", listOf("arise", "angle"), date = day.minusDays(3)),
            BackupGame(
                language = Language.ENGLISH,
                interfaceLanguage = Language.ENGLISH,
                mode = GameMode.Free(Level.BASE),
                solution = word("crane"),
                attempts = 6,
                hard = true,
                moves = listOf(Move.Guessed(word("cream"))),
                startedAt = at,
                startedOn = day,
                finishedAt = null,
                practice = 0,
            ),
        ),
        notebook = listOf(
            NotebookEntry(Language.ITALIAN, word("citta", Language.ITALIAN), day, day, 1, 1, 0, 0, false),
            NotebookEntry(Language.SPANISH, word("año", Language.SPANISH), day, day, 1, 0, 0, 0, true),
        ),
        milestones = mapOf(Milestone.FIRST_FOREIGN_WIN to at),
    )

    private fun read(text: String) = BackupCodec.decode(text)

    private fun ok(text: String): Backup {
        val read = read(text)
        assertThat(read).isInstanceOf(BackupRead.Ok::class.java)
        return (read as BackupRead.Ok).backup
    }

    /** The file with one piece of text replaced, as a hand or a tool might have changed it. */
    private fun edited(from: String, to: String): String {
        val text = BackupCodec.encode(backup)
        assertThat(text).contains(from)
        return text.replaceFirst(from, to)
    }

    @Test
    fun `a backup comes back as it went`() {
        val back = ok(BackupCodec.encode(backup))
        assertThat(back).isEqualTo(backup)
        assertThat(back.games.map { it.state })
            .containsExactly(GameState.WON, GameState.WON, GameState.WON, GameState.PLAYING, GameState.PLAYING)
            .inOrder()
        assertThat(back.countedGames).isEqualTo(2)
    }

    @Test
    fun `the file reads without the app`() {
        val text = BackupCodec.encode(backup)
        assertThat(text).contains("\"format\": \"thatstheword-backup\"")
        assertThat(text).contains("\"date\": \"2026-12-13\"")
        assertThat(text).contains("\"guess\": \"niños\"")
        assertThat(text).contains("\"hint\": \"letter\"")
        assertThat(text).contains("\"status\": \"won\"")
        assertThat(text).contains("\"theme\": \"dark\"")
        assertThat(BackupCodec.fileName(day)).isEqualTo("thatstheword-backup-2026-12-13.json")
    }

    @Test
    fun `a byte-order mark in front changes nothing`() {
        assertThat(ok("" + BackupCodec.encode(backup))).isEqualTo(backup)
    }

    @Test
    fun `not a backup`() {
        assertThat(read("")).isEqualTo(BackupRead.NotABackup)
        assertThat(read("Dear diary")).isEqualTo(BackupRead.NotABackup)
        assertThat(read("[1, 2, 3]")).isEqualTo(BackupRead.NotABackup)
        assertThat(read("""{"format": "tetto-backup", "version": 1}""")).isEqualTo(BackupRead.NotABackup)
        assertThat(read("""{"caps": []}""")).isEqualTo(BackupRead.NotABackup)
    }

    @Test
    fun `a newer backup asks for an update`() {
        assertThat(read(edited("\"version\": 2", "\"version\": 3"))).isEqualTo(BackupRead.TooNew(3))
    }

    @Test
    fun `a backup written before Translate reads as it was written`() {
        assertThat(ok(edited("\"version\": 2", "\"version\": 1"))).isEqualTo(backup)
    }

    private fun translate(
        moves: List<Move> = listOf(Move.Guessed(word("crane"))),
        hard: Boolean = false,
        interfaceLanguage: Language = Language.ITALIAN,
    ): BackupGame {
        val game = BackupGame(
            language = Language.ENGLISH,
            interfaceLanguage = interfaceLanguage,
            mode = GameMode.Translate(Level.INTERMEDIATE),
            solution = word("crane"),
            attempts = 4,
            hard = hard,
            moves = moves,
            startedAt = at,
            startedOn = day,
            finishedAt = null,
            practice = 0,
        )
        return if (game.state.finished) game.copy(finishedAt = at.plusSeconds(40)) else game
    }

    @Test
    fun `a Translate word comes back with its level and its four attempts`() {
        val with = backup.copy(games = backup.games + translate())
        val text = BackupCodec.encode(with)
        assertThat(text).contains("\"mode\": \"translate\"")
        val back = ok(text)
        assertThat(back).isEqualTo(with)
        assertThat(back.games.last().mode).isEqualTo(GameMode.Translate(Level.INTERMEDIATE))
        assertThat(back.countedGames).isEqualTo(3)
    }

    @Test
    fun `a review comes back, counted nowhere, and each word's interval with it`() {
        val review = translate().copy(mode = GameMode.Review)
        val notebook = backup.notebook.map { it.copy(reviewStep = 3, reviewDue = day.plusDays(14)) }
        val with = backup.copy(games = backup.games + review, notebook = notebook)
        val text = BackupCodec.encode(with)
        assertThat(text).contains("\"mode\": \"review\"")
        assertThat(text).contains("\"reviewDue\": \"2026-12-27\"")
        val back = ok(text)
        assertThat(back).isEqualTo(with)
        assertThat(back.countedGames).isEqualTo(2)
        // Two under way in one language, or in Hard, is damaged.
        val underWay = review.copy(moves = listOf(Move.Guessed(word("cream"))))
        assertThat(read(BackupCodec.encode(backup.copy(games = backup.games + underWay + underWay))))
            .isEqualTo(BackupRead.Damaged)
        assertThat(read(BackupCodec.encode(backup.copy(games = backup.games + review.copy(hard = true)))))
            .isEqualTo(BackupRead.Damaged)
    }

    @Test
    fun `a word of a length the files do not hold is damaged, not a crash`() {
        // A review of nine letters, a notebook word of nine, a daily of four.
        val review = translate(moves = emptyList()).copy(mode = GameMode.Review, solution = word("crocodile"))
        assertThat(read(BackupCodec.encode(backup.copy(games = backup.games + review)))).isEqualTo(BackupRead.Damaged)
        val long = backup.notebook.first().copy(word = word("brillanti", Language.ITALIAN))
        assertThat(read(BackupCodec.encode(backup.copy(notebook = backup.notebook + long))))
            .isEqualTo(BackupRead.Damaged)
        val short = daily(Language.ITALIAN, "cane", emptyList(), date = day.minusDays(5))
        assertThat(read(BackupCodec.encode(backup.copy(games = backup.games + short)))).isEqualTo(BackupRead.Damaged)
        // A review of three letters is a word the files hold.
        val three = translate(moves = emptyList()).copy(mode = GameMode.Review, solution = word("cat"))
        assertThat(ok(BackupCodec.encode(backup.copy(games = backup.games + three))).games).hasSize(6)
    }

    @Test
    fun `a word learned comes back learned, and a file written before it reads as still reviewed`() {
        val learned = backup.notebook.mapIndexed { i, it -> it.copy(learned = i == 0) }
        val text = BackupCodec.encode(backup.copy(notebook = learned))
        assertThat(text).contains("\"learned\": true")
        assertThat(ok(text).notebook).isEqualTo(learned)
        val before = text.replace(Regex(",\\s*\"learned\": (true|false)"), "")
        assertThat(before).doesNotContain("learned")
        assertThat(ok(before).notebook.map { it.learned }).containsExactly(false, false)
    }

    @Test
    fun `a word due the day it was first met is read, as a phone carried west can write it`() {
        val due = backup.notebook.map { it.copy(reviewDue = it.firstMet) }
        assertThat(ok(BackupCodec.encode(backup.copy(notebook = due))).notebook).isEqualTo(due)
    }

    @Test
    fun `a word written before the reviews comes back the day after it was last met`() {
        val text = BackupCodec.encode(
            backup,
        ).replace(Regex(",\\s*\"reviewStep\": 0,\\s*\"reviewDue\": \"[0-9-]+\""), "")
        assertThat(text).doesNotContain("reviewDue")
        val back = ok(text)
        assertThat(back.notebook.map { it.reviewDue }).containsExactly(day.plusDays(1), day.plusDays(1))
        // An interval there is not is damaged.
        assertThat(read(BackupCodec.encode(backup).replace("\"reviewStep\": 0", "\"reviewStep\": 9")))
            .isEqualTo(BackupRead.Damaged)
    }

    /** A Bridge's grids appended to [backup]'s games: the first's place in the list is the Bridge's. */
    private fun bridge(vararg grids: Pair<Language, String>, guesses: Boolean = true): List<BackupGame> {
        val first = backup.games.size
        return grids.map { (language, key) ->
            val solution = word(key, language)
            val game = BackupGame(
                language = language,
                interfaceLanguage = Language.ENGLISH,
                mode = GameMode.Bridge,
                solution = solution,
                attempts = 6,
                hard = false,
                moves = if (guesses) listOf(Move.Guessed(solution)) else emptyList(),
                startedAt = at,
                startedOn = day,
                finishedAt = null,
                practice = 0,
                bridge = first,
            )
            if (game.state.finished) game.copy(finishedAt = at.plusSeconds(30)) else game
        }
    }

    @Test
    fun `a Bridge's grids come back together, and its languages with the choices`() {
        val with = backup.copy(
            games = backup.games + bridge(Language.ITALIAN to "gatto", Language.SPANISH to "gato"),
            settings = settings.copy(bridgeLanguages = setOf(Language.ITALIAN, Language.SPANISH)),
        )
        val text = BackupCodec.encode(with)
        assertThat(text).contains("\"mode\": \"bridge\"")
        assertThat(text).contains("\"bridge\": 5")
        val back = ok(text)
        assertThat(back).isEqualTo(with)
        assertThat(back.countedGames).isEqualTo(4)
    }

    @Test
    fun `a Bridge of one grid, a language twice, or two under way is damaged`() {
        fun damaged(grids: List<BackupGame>) = assertThat(
            read(BackupCodec.encode(backup.copy(games = backup.games + grids))),
        ).isEqualTo(BackupRead.Damaged)
        damaged(bridge(Language.ITALIAN to "gatto"))
        damaged(bridge(Language.ITALIAN to "gatto", Language.ITALIAN to "cuore"))
        // A grid that names a Bridge that is not one.
        damaged(bridge(Language.ITALIAN to "gatto", Language.SPANISH to "gato").map { it.copy(bridge = 0) })
        val one = bridge(Language.ITALIAN to "gatto", Language.SPANISH to "gato", guesses = false)
        val two = one.map { it.copy(bridge = backup.games.size + 2) }
        damaged(one + two)
    }

    /**
     * A ladder's rungs appended to [backup]'s games (PLANNING.md §4.13): each entry a rung's word
     * and its guesses, the first on the whole pool, each after on what the one before left.
     */
    private fun ladder(vararg rungs: Pair<String, List<String>>, first: Int = backup.games.size): List<BackupGame> {
        var pool = LadderPlay.POOL
        var given: String? = null
        return rungs.map { (key, guesses) ->
            val game = BackupGame(
                language = Language.ENGLISH,
                interfaceLanguage = Language.ITALIAN,
                mode = GameMode.Ladder(Level.BASE),
                solution = word(key),
                attempts = pool,
                hard = false,
                moves = guesses.map { Move.Guessed(word(it)) },
                startedAt = at,
                startedOn = day,
                finishedAt = null,
                practice = 0,
                ladder = first,
                given = given?.let { word(it) },
            )
            pool -= guesses.size
            given = key
            if (game.state.finished) game.copy(finishedAt = at.plusSeconds(40)) else game
        }
    }

    @Test
    fun `a ladder's rungs come back in order, each with its row given`() {
        val rungs = ladder("crane" to listOf("slate", "crane"), "react" to listOf("react"), "lemon" to listOf("house"))
        val with = backup.copy(games = backup.games + rungs)
        val text = BackupCodec.encode(with)
        assertThat(text).contains("\"mode\": \"ladder\"")
        assertThat(text).contains("\"ladder\": 5")
        assertThat(text).doesNotContain("given")
        val back = ok(text)
        assertThat(back).isEqualTo(with)
        assertThat(back.games.last().given).isEqualTo(word("react"))
        assertThat(back.games.last().attempts).isEqualTo(LadderPlay.POOL - 3)
    }

    @Test
    fun `a ladder left at a rung never tried comes back left`() {
        val rungs = ladder("crane" to listOf("crane"), "react" to emptyList())
        val left = rungs.dropLast(1) + rungs.last().copy(conceded = true, finishedAt = at.plusSeconds(50))
        val with = backup.copy(games = backup.games + left)
        val back = ok(BackupCodec.encode(with))
        assertThat(back.games.last().state).isEqualTo(GameState.LOST)
        assertThat(back.games.last().conceded).isTrue()
    }

    @Test
    fun `a ladder that could not have been is damaged`() {
        fun damaged(games: List<BackupGame>) = assertThat(
            read(BackupCodec.encode(backup.copy(games = backup.games + games))),
        ).isEqualTo(BackupRead.Damaged)
        val rungs = ladder("crane" to listOf("crane"), "react" to listOf("react"))
        // A rung after a word not found.
        val notFound = ladder("crane" to listOf("slate"), "react" to listOf("react"))
        damaged(listOf(notFound.first().copy(conceded = true, finishedAt = at)) + notFound.drop(1))
        // A rung on a pool it was not left.
        damaged(rungs.take(1) + rungs.last().copy(attempts = 10))
        // The first on another pool.
        damaged(rungs.map { it.copy(attempts = it.attempts - 1) })
        // A word found with no next rung, below the top.
        damaged(rungs)
        // In Hard.
        damaged(rungs.map { it.copy(hard = true) })
        // Two under way in a language.
        val one = ladder("crane" to emptyList())
        damaged(one + ladder("slate" to emptyList(), first = backup.games.size + 1))
        // Six rungs.
        val six = ladder(
            "crane" to listOf("crane"),
            "react" to listOf("react"),
            "lemon" to listOf("lemon"),
            "house" to listOf("house"),
            "mouse" to listOf("mouse"),
            "slate" to listOf("slate"),
        )
        damaged(six)
    }

    /**
     * A set of grids appended to [backup]'s games (PLANNING.md §4.14): its words, and the words
     * typed, each grid taking them until it is found.
     */
    private fun grids(
        solutions: List<String>,
        typed: List<String>,
        first: Int = backup.games.size,
        left: Boolean = false,
    ): List<BackupGame> = solutions.map { key ->
        val found = typed.indexOf(key)
        val moves = (if (found >= 0) typed.take(found + 1) else typed).map { Move.Guessed(word(it)) }
        val game = BackupGame(
            language = Language.ENGLISH,
            interfaceLanguage = Language.ITALIAN,
            mode = GameMode.Grids(solutions.size, Level.BASE),
            solution = word(key),
            attempts = if (solutions.size == 2) 7 else 9,
            hard = false,
            moves = moves,
            startedAt = at,
            startedOn = day,
            finishedAt = null,
            practice = 0,
            grids = first,
        ).let { if (left && !it.state.finished) it.copy(conceded = true) else it }
        if (game.state.finished) game.copy(finishedAt = at.plusSeconds(60)) else game
    }

    @Test
    fun `a set of grids comes back, each grid with the words it took`() {
        val set = grids(listOf("crane", "react", "lemon", "house"), listOf("slate", "react", "crane"))
        val with = backup.copy(games = backup.games + set)
        val text = BackupCodec.encode(with)
        assertThat(text).contains("\"mode\": \"four_grids\"")
        assertThat(text).contains("\"grids\": 5")
        val back = ok(text)
        assertThat(back).isEqualTo(with)
        assertThat(back.games.map { it.state }.takeLast(4)).containsExactly(
            GameState.WON,
            GameState.WON,
            GameState.PLAYING,
            GameState.PLAYING,
        ).inOrder()
        val two = grids(listOf("crane", "react"), listOf("slate", "react"), left = true)
        val left = ok(BackupCodec.encode(backup.copy(games = backup.games + two)))
        // CRANE left with the set, REACT found before it was.
        assertThat(left.games.takeLast(2).map { it.conceded }).containsExactly(true, false).inOrder()
        assertThat(left.games.last().mode).isEqualTo(GameMode.Grids(2, Level.BASE))
    }

    @Test
    fun `a set of grids that could not have been is damaged`() {
        fun damaged(games: List<BackupGame>) = assertThat(
            read(BackupCodec.encode(backup.copy(games = backup.games + games))),
        ).isEqualTo(BackupRead.Damaged)
        val set = grids(listOf("crane", "react"), listOf("slate"))
        // Three grids in a set of two.
        damaged(set + set.first().copy(solution = word("lemon")))
        // A word twice.
        damaged(set.map { it.copy(solution = word("crane")) })
        // A grid that took a word the other did not.
        damaged(listOf(set.first(), set.last().copy(moves = listOf(Move.Guessed(word("house"))))))
        // A grid behind the other, not found.
        damaged(listOf(set.first(), set.last().copy(moves = emptyList())))
        // In Hard, or with a hint.
        damaged(set.map { it.copy(hard = true) })
        damaged(set.map { it.copy(moves = listOf(Move.Hinted(HintKind.LETTER))) })
        // Left with a grid still open.
        damaged(listOf(set.first().copy(conceded = true, finishedAt = at), set.last()))
        // Two under way in a language.
        damaged(set + grids(listOf("lemon", "house"), emptyList(), first = backup.games.size + 2))
    }

    @Test
    fun `Translate in Hard, with a hint, or two under way is damaged`() {
        fun damaged(vararg games: BackupGame) = assertThat(
            read(BackupCodec.encode(backup.copy(games = backup.games + games))),
        ).isEqualTo(BackupRead.Damaged)
        damaged(translate(hard = true))
        damaged(translate(moves = listOf(Move.Hinted(HintKind.LETTER))))
        val underWay = translate(moves = listOf(Move.Guessed(word("cream"))))
        damaged(underWay, underWay)
        // Two under way in two languages are two words.
        val other = underWay.copy(
            language = Language.SPANISH,
            solution = word("nubes", Language.SPANISH),
            moves = emptyList(),
        )
        assertThat(ok(BackupCodec.encode(backup.copy(games = backup.games + underWay + other))).games).hasSize(7)
    }

    @Test
    fun `a file cut short is damaged`() {
        val text = BackupCodec.encode(backup)
        assertThat(read(text.substring(0, text.length / 2))).isEqualTo(BackupRead.Damaged)
        assertThat(read(edited("\"version\": 2", "\"version\": \"one\""))).isEqualTo(BackupRead.Damaged)
        assertThat(read(edited("\"version\": 2", "\"version\": 0"))).isEqualTo(BackupRead.Damaged)
    }

    @Test
    fun `a field missing is damaged, a field unknown is skipped`() {
        assertThat(read(edited("\"solution\": \"citta\",", ""))).isEqualTo(BackupRead.Damaged)
        assertThat(ok(edited("\"zone\":", "\"weather\": \"fair\",\n  \"zone\":"))).isEqualTo(backup)
    }

    @Test
    fun `a word no keyboard types is damaged`() {
        assertThat(read(edited("\"guess\": \"carta\"", "\"guess\": \"car7a\""))).isEqualTo(BackupRead.Damaged)
        assertThat(read(edited("\"guess\": \"carta\"", "\"guess\": \"cart\""))).isEqualTo(BackupRead.Damaged)
        // Ñ is Spanish's alone.
        assertThat(read(edited("\"solution\": \"citta\"", "\"solution\": \"cañta\""))).isEqualTo(BackupRead.Damaged)
    }

    @Test
    fun `a game that replays into another result is damaged`() {
        // Said won, its moves lose nothing yet: it is under way.
        assertThat(read(edited("\"status\": \"playing\"", "\"status\": \"won\""))).isEqualTo(BackupRead.Damaged)
        // A move after the word was found.
        assertThat(
            read(
                edited(
                    "{\n          \"guess\": \"citta\"\n        }",
                    "{\n          \"guess\": \"citta\"\n        }, {\"guess\": \"carta\"}",
                ),
            ),
        ).isEqualTo(BackupRead.Damaged)
        // More moves than attempts.
        assertThat(read(edited("\"attempts\": 6", "\"attempts\": 1"))).isEqualTo(BackupRead.Damaged)
    }

    @Test
    fun `a free word left for another comes back left`() {
        val left = BackupGame(
            language = Language.ENGLISH,
            interfaceLanguage = Language.ENGLISH,
            mode = GameMode.Free(Level.ADVANCED),
            solution = word("crane"),
            attempts = 6,
            hard = false,
            moves = listOf(Move.Guessed(word("cream"))),
            startedAt = at,
            startedOn = day,
            finishedAt = at.plusSeconds(60),
            practice = 0,
            conceded = true,
        )
        val with = backup.copy(games = backup.games + left)
        val text = BackupCodec.encode(with)
        val back = ok(text)
        assertThat(back).isEqualTo(with)
        assertThat(back.games.last().state).isEqualTo(GameState.LOST)
        assertThat(back.countedGames).isEqualTo(3)
        // A daily is never left: one that says lost and replays under way is damaged.
        assertThat(read(edited("\"status\": \"playing\"", "\"status\": \"lost\""))).isEqualTo(BackupRead.Damaged)
    }

    @Test
    fun `a move that is neither or both is damaged`() {
        assertThat(read(edited("\"hint\": \"letter\"", "\"hint\": \"phone a friend\""))).isEqualTo(BackupRead.Damaged)
        assertThat(
            read(edited("\"hint\": \"letter\"", "\"hint\": \"letter\", \"guess\": \"nubes\"")),
        ).isEqualTo(BackupRead.Damaged)
    }

    @Test
    fun `a hint in the interface's own language is damaged`() {
        val own = backup.copy(
            games = listOf(
                daily(
                    Language.ENGLISH,
                    "apple",
                    listOf("apple"),
                    hints = listOf(HintKind.TRANSLATION),
                    interfaceLanguage = Language.ENGLISH,
                ),
            ),
        )
        assertThat(read(BackupCodec.encode(own))).isEqualTo(BackupRead.Damaged)
    }

    @Test
    fun `the days' rules are kept`() {
        // A day's counted game twice.
        val twice = backup.copy(games = backup.games + backup.games.first())
        assertThat(read(BackupCodec.encode(twice))).isEqualTo(BackupRead.Damaged)
        // A replay of a day that has no result.
        val orphan = backup.copy(games = listOf(daily(Language.ITALIAN, "citta", listOf("citta"), practice = 1)))
        assertThat(read(BackupCodec.encode(orphan))).isEqualTo(BackupRead.Damaged)
        // A daily started before its own day, or before the first.
        val early = backup.copy(
            games = listOf(daily(Language.ITALIAN, "citta", emptyList(), startedOn = day.minusDays(1))),
        )
        assertThat(read(BackupCodec.encode(early))).isEqualTo(BackupRead.Damaged)
        val beforeTheFirst = backup.copy(
            games = listOf(daily(Language.ITALIAN, "citta", emptyList(), date = DailyCalendar.EPOCH.minusDays(1))),
        )
        assertThat(read(BackupCodec.encode(beforeTheFirst))).isEqualTo(BackupRead.Damaged)
        // Two free games under way in one language.
        val free = backup.games.last()
        assertThat(read(BackupCodec.encode(backup.copy(games = backup.games + free)))).isEqualTo(BackupRead.Damaged)
    }

    @Test
    fun `a finish that does not match the game is damaged`() {
        val unfinished = backup.copy(games = listOf(backup.games.first().copy(finishedAt = null)))
        assertThat(read(BackupCodec.encode(unfinished))).isEqualTo(BackupRead.Damaged)
    }

    @Test
    fun `the notebook's rows are checked`() {
        assertThat(read(edited("\"timesMet\": 1", "\"timesMet\": -1"))).isEqualTo(BackupRead.Damaged)
        assertThat(
            read(edited("\"lastMet\": \"2026-12-13\"", "\"lastMet\": \"2026-12-12\"")),
        ).isEqualTo(BackupRead.Damaged)
        val twice = backup.copy(notebook = backup.notebook + backup.notebook.first())
        assertThat(read(BackupCodec.encode(twice))).isEqualTo(BackupRead.Damaged)
    }

    @Test
    fun `a look or a milestone this version does not know is left at its default`() {
        val back = ok(edited("\"theme\": \"dark\"", "\"theme\": \"sepia\""))
        assertThat(back.settings.themeMode).isEqualTo(ThemeMode.SYSTEM)
        val milestone = ok(edited("\"id\": \"first_foreign_win\"", "\"id\": \"a_thousand_words\""))
        assertThat(milestone.milestones).isEmpty()
        val level = ok(edited("\"it\": \"advanced\"", "\"it\": \"legendary\""))
        assertThat(level.settings.levels).doesNotContainKey(Language.ITALIAN)
        val hour = ok(edited("\"reminderTime\": \"21:15\"", "\"reminderTime\": \"teatime\""))
        assertThat(hour.settings.reminderTime).isEqualTo(LocalTime.of(20, 0))
    }

    @Test
    fun `the reminder and its hour travel, whether this phone asked for notifications does not`() {
        val back = ok(BackupCodec.encode(backup.copy(settings = settings.copy(askedNotifications = true))))
        assertThat(back.settings.reminder).isTrue()
        assertThat(back.settings.reminderTime).isEqualTo(LocalTime.of(21, 15))
        assertThat(back.settings.askedNotifications).isFalse()
    }

    @Test
    fun `a backup written before the reminder reads with it off`() {
        val text = BackupCodec.encode(backup)
            .replace(",\n    \"reminder\": true", "")
            .replace(",\n    \"reminderTime\": \"21:15\"", "")
        assertThat(text).doesNotContain("reminder")
        val back = ok(text)
        assertThat(back.settings.reminder).isFalse()
        assertThat(back.settings.reminderTime).isEqualTo(LocalTime.of(20, 0))
    }

    @Test
    fun `an unknown language is damaged, where it decides the words`() {
        assertThat(read(edited("\"gameLanguage\": \"es\"", "\"gameLanguage\": \"fr\""))).isEqualTo(BackupRead.Damaged)
    }

    @Test
    fun `the first run reads as done, the tips as the phone's`() {
        val back = ok(BackupCodec.encode(backup.copy(settings = settings.copy(firstRunDone = false, tipsSeen = true))))
        assertThat(back.settings.firstRunDone).isTrue()
        assertThat(back.settings.tipsSeen).isFalse()
    }

    @Test
    fun `an empty phone's backup comes back empty`() {
        val empty = backup.copy(games = emptyList(), notebook = emptyList(), milestones = emptyMap())
        assertThat(ok(BackupCodec.encode(empty))).isEqualTo(empty)
    }

    private fun played(
        solution: String,
        attempts: Int,
        vararg guesses: String,
        mode: GameMode = GameMode.Free(Level.BASE),
        interfaceLanguage: Language = Language.ENGLISH,
    ): BackupGame {
        val game = BackupGame(
            language = Language.ENGLISH,
            interfaceLanguage = interfaceLanguage,
            mode = mode,
            solution = word(solution),
            attempts = attempts,
            hard = false,
            moves = guesses.map { Move.Guessed(word(it)) },
            startedAt = at,
            startedOn = day,
            finishedAt = null,
            practice = 0,
        )
        return if (game.state.finished) game.copy(finishedAt = at.plusSeconds(60)) else game
    }

    @Test
    fun `free play's words of four letters to seven come back, each on its attempts`() {
        val short = played("cake", 7, "lake", "cake")
        val long = played("morning", 6, "morning")
        val shown =
            played("kitchen", 4, "kitchen", mode = GameMode.Translate(Level.BASE), interfaceLanguage = Language.ITALIAN)
        val with = backup.copy(games = backup.games + short + long + shown)
        val back = ok(BackupCodec.encode(with))
        assertThat(back).isEqualTo(with)
        assertThat(back.games.takeLast(3).map { it.solution.length to it.attempts })
            .containsExactly(4 to 7, 7 to 6, 7 to 4)
            .inOrder()
        // Three letters and eight are a Bridge's and the notebook's, never free play's nor Translate's.
        for (other in listOf(played("cat", 6, "cat"), played("mountain", 6, "mountain"))) {
            assertThat(
                read(BackupCodec.encode(backup.copy(games = backup.games + other))),
            ).isEqualTo(BackupRead.Damaged)
            val translated = other.copy(mode = GameMode.Translate(Level.BASE), interfaceLanguage = Language.ITALIAN)
            assertThat(read(BackupCodec.encode(backup.copy(games = backup.games + translated))))
                .isEqualTo(BackupRead.Damaged)
        }
    }

    @Test
    fun `each language's letters travel, and a length the game does not play is left out`() {
        val chosen = settings.copy(letters = mapOf(Language.ITALIAN to setOf(4, 7), Language.ENGLISH to setOf(6)))
        val text = BackupCodec.encode(backup.copy(settings = chosen))
        val back = ok(text).settings
        assertThat(back.letters).isEqualTo(chosen.letters)
        assertThat(back.lettersOf(Language.SPANISH)).containsExactly(5)
        // Changed by hand: what free play has no words of is dropped, and nothing left is five alone.
        val italian = Regex("\"it\": \\[\\s*4,\\s*7\\s*]")
        assertThat(italian.containsMatchIn(text)).isTrue()
        assertThat(
            ok(text.replace(italian, "\"it\": [3, 7, 12, 7]")).settings.lettersOf(Language.ITALIAN),
        ).containsExactly(7)
        assertThat(ok(text.replace(italian, "\"it\": [3, 8]")).settings.lettersOf(Language.ITALIAN)).containsExactly(5)
        assertThat(read(text.replace(italian, "\"fr\": [5]"))).isEqualTo(BackupRead.Damaged)
    }

    @Test
    fun `a backup written before the letters reads with five alone`() {
        val text = BackupCodec.encode(backup).replace(Regex(",\\s*\"letters\": \\{\\s*}"), "")
        assertThat(text).doesNotContain("letters")
        val back = ok(text)
        assertThat(back).isEqualTo(backup)
        assertThat(Language.entries.map { back.settings.lettersOf(it) }.toSet()).containsExactly(setOf(5))
    }
}
