package com.callbackdev.thatstheword.core.data

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.thatstheword.core.data.db.GameEntity
import com.callbackdev.thatstheword.core.data.db.ThatsTheWordDatabase
import com.callbackdev.thatstheword.core.domain.daily.DailyCalendar
import com.callbackdev.thatstheword.core.domain.game.FreePlay
import com.callbackdev.thatstheword.core.domain.game.Game
import com.callbackdev.thatstheword.core.domain.game.GridSet
import com.callbackdev.thatstheword.core.domain.game.GridsPlay
import com.callbackdev.thatstheword.core.domain.game.GridsSubmission
import com.callbackdev.thatstheword.core.domain.game.GuidedGame
import com.callbackdev.thatstheword.core.domain.game.LadderClimb
import com.callbackdev.thatstheword.core.domain.game.LadderPlay
import com.callbackdev.thatstheword.core.domain.game.Submission
import com.callbackdev.thatstheword.core.domain.game.TranslatePlay
import com.callbackdev.thatstheword.core.model.GameMode
import com.callbackdev.thatstheword.core.model.GameState
import com.callbackdev.thatstheword.core.model.HintKind
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Level
import com.callbackdev.thatstheword.core.model.Mark
import com.callbackdev.thatstheword.core.model.Word
import com.callbackdev.thatstheword.core.words.AssetWordFiles
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.random.Random

/** The games kept (PLANNING.md §12): saved after every move, taken up where they were, one counted daily a day. */
@RunWith(AndroidJUnit4::class)
class GameRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val rome = ZoneId.of("Europe/Rome")
    private var clock: Clock = Clock.fixed(ZonedDateTime.of(2026, 11, 20, 21, 30, 0, 0, rome).toInstant(), rome)
    private val today = LocalDate.of(2026, 11, 20)
    private val lexicons = Lexicons(AssetWordFiles(context.assets))
    private lateinit var database: ThatsTheWordDatabase

    @Before
    fun open() {
        database =
            Room.inMemoryDatabaseBuilder(context, ThatsTheWordDatabase::class.java).allowMainThreadQueries().build()
    }

    @After
    fun close() = database.close()

    /** A fresh repository on the same database: the app closed and opened again. */
    private fun repository() = GameRepository(database, lexicons) { clock }

    /** A word that is surely accepted and is not today's: another day's daily. */
    private fun otherWord(language: Language): Word {
        val daily = lexicons.of(language).daily
        val number = DailyCalendar(clock).number(today)
        return (1..daily.size).asSequence().map { daily.word(it) }.first { it != daily.word(number) }
    }

    @Test
    fun `a daily is saved after every guess and taken up where it was left`() = runTest {
        val id = repository().dailyGame(Language.ITALIAN, today, Language.ITALIAN, hard = false)
        val start = repository().load(id)!!
        assertThat(start.game.setup.mode).isEqualTo(GameMode.Daily(today, DailyCalendar(clock).number(today)))
        assertThat(
            start.game.setup.solution,
        ).isEqualTo(lexicons.of(Language.ITALIAN).daily.word(DailyCalendar(clock).number(today)))
        assertThat(start.startedOn).isEqualTo(today)

        val accepted = start.game.submit(
            otherWord(Language.ITALIAN),
            lexicons.of(Language.ITALIAN).accepted,
        ) as Submission.Accepted
        repository().save(id, accepted.game)

        // Closed in the middle, and opened again.
        val again = repository().load(id)!!
        assertThat(again.game.moves).isEqualTo(accepted.game.moves)
        assertThat(again.game.guesses.single().marks).isEqualTo(accepted.guess.marks)
        assertThat(again.game.state).isEqualTo(GameState.PLAYING)

        val won = again.game.submit(
            again.game.setup.solution,
            lexicons.of(Language.ITALIAN).accepted,
        ) as Submission.Accepted
        repository().save(id, won.game)
        val finished = repository().load(id)!!
        assertThat(finished.game.state).isEqualTo(GameState.WON)
        assertThat(finished.game.guesses.last().marks).containsExactlyElementsIn(List(5) { Mark.RIGHT_PLACE })
        assertThat(database.games().game(id)!!.finishedAt).isNotNull()
    }

    @Test
    fun `a day has one counted daily a language`() = runTest {
        val first = repository().dailyGame(Language.SPANISH, today, Language.ITALIAN, hard = false)
        assertThat(repository().dailyGame(Language.SPANISH, today, Language.ITALIAN, hard = true)).isEqualTo(first)
        assertThat(repository().dailyGame(Language.ENGLISH, today, Language.ITALIAN, hard = false)).isNotEqualTo(first)

        val counted = database.games().game(first)!!
        assertThrows(SQLiteConstraintException::class.java) {
            kotlinx.coroutines.runBlocking { database.games().insertGame(counted.copy(id = 0)) }
        }
        // A replay of a finished day is practice, numbered, and does not collide.
        database.games().insertGame(counted.copy(id = 0, practice = 1))
        database.games().insertGame(counted.copy(id = 0, practice = 2))
    }

    @Test
    fun `a daily started before midnight stays the earlier date's`() = runTest {
        clock = Clock.fixed(ZonedDateTime.of(2026, 11, 20, 23, 58, 0, 0, rome).toInstant(), rome)
        val id = repository().dailyGame(Language.ENGLISH, today, Language.ENGLISH, hard = false)
        clock = Clock.fixed(ZonedDateTime.of(2026, 11, 21, 0, 3, 0, 0, rome).toInstant(), rome)
        val game = repository().load(id)!!
        val won = game.game.submit(
            game.game.setup.solution,
            lexicons.of(Language.ENGLISH).accepted,
        ) as Submission.Accepted
        repository().save(id, won.game)

        val record = repository().records().first().single()
        assertThat(record.daily?.date).isEqualTo(today)
        assertThat(record.startedOn).isEqualTo(today)
        assertThat(record.onItsDate).isTrue()
        assertThat(record.state).isEqualTo(GameState.WON)
        assertThat(record.attemptsUsed).isEqualTo(1)
    }

    @Test
    fun `a hint is saved among the moves and replayed`() = runTest {
        // Italian played by an English speaker: hints are offered.
        val id = repository().dailyGame(Language.ITALIAN, today, Language.ENGLISH, hard = false)
        val start = repository().load(id)!!.game
        assertThat(start.hintsOffered).contains(HintKind.LETTER)
        val guessed = (
            start.submit(
                otherWord(Language.ITALIAN),
                lexicons.of(Language.ITALIAN).accepted,
            ) as Submission.Accepted
            ).game
        val hinted = guessed.takeHint(HintKind.LETTER)
        repository().save(id, hinted)

        val again = repository().load(id)!!.game
        assertThat(again.moves).isEqualTo(hinted.moves)
        assertThat(again.revealed).isEqualTo(hinted.revealed)
        assertThat(again.attemptsLeft).isEqualTo(4)
        assertThat(repository().records().first().single().hints).isEqualTo(1)
    }

    @Test
    fun `a game's moves go with it`() = runTest {
        val id = repository().dailyGame(Language.ENGLISH, today, Language.ENGLISH, hard = false)
        val game = repository().load(id)!!.game
        repository().save(
            id,
            (
                game.submit(
                    otherWord(Language.ENGLISH),
                    lexicons.of(Language.ENGLISH).accepted,
                ) as Submission.Accepted
                ).game,
        )
        assertThat(database.games().guesses(id)).hasSize(1)

        database.games().deleteGame(id)
        assertThat(database.games().guesses(id)).isEmpty()
        assertThat(repository().load(id)).isNull()
    }

    @Test
    fun `the daily of a date after today is not started`() = runTest {
        assertThrows(IllegalArgumentException::class.java) {
            kotlinx.coroutines.runBlocking {
                repository().dailyGame(Language.ENGLISH, today.plusDays(1), Language.ENGLISH, hard = false)
            }
        }
        assertThat(repository().records().first()).isEmpty()
    }

    @Test
    fun `the stored forms are the keys' lower case`() = runTest {
        val id = repository().dailyGame(Language.SPANISH, today, Language.SPANISH, hard = false)
        val row: GameEntity = database.games().game(id)!!
        assertThat(row.solution).matches("[a-zñ]{5}")
        assertThat(row.language).isEqualTo("es")
        assertThat(row.status).isEqualTo(GameRepository.STATUS_PLAYING)
    }

    /** Plays [id] to its end: won with its solution, or lost with [other] six times. */
    private suspend fun finish(id: Long, won: Boolean) {
        var game = repository().load(id)!!.game
        val accepted = lexicons.of(game.setup.language, game.setup.length).accepted
        val word = if (won) game.setup.solution else otherWord(game.setup.language)
        while (!game.state.finished) game = (game.submit(word, accepted) as Submission.Accepted).game
        repository().save(id, game)
    }

    @Test
    fun `a finished day is replayed as practice, and the first result stands`() = runTest {
        val counted = repository().dailyGame(Language.ITALIAN, today, Language.ITALIAN, hard = false)
        assertThrows(IllegalArgumentException::class.java) {
            kotlinx.coroutines.runBlocking {
                repository().practiceGame(Language.ITALIAN, today, Language.ITALIAN, false)
            }
        }
        finish(counted, won = false)

        val first = repository().practiceGame(Language.ITALIAN, today, Language.ITALIAN, hard = false)
        assertThat(first).isNotEqualTo(counted)
        assertThat(repository().load(first)!!.practice).isTrue()
        assertThat(
            repository().load(first)!!.game.setup.solution,
        ).isEqualTo(repository().load(counted)!!.game.setup.solution)
        // Left unfinished, it is taken up; finished, the next is a new one.
        assertThat(repository().practiceGame(Language.ITALIAN, today, Language.ITALIAN, hard = false)).isEqualTo(first)
        finish(first, won = true)
        val second = repository().practiceGame(Language.ITALIAN, today, Language.ITALIAN, hard = false)
        assertThat(second).isNotEqualTo(first)
        // The counted game is still the day's.
        assertThat(repository().dailyGame(Language.ITALIAN, today, Language.ITALIAN, hard = false)).isEqualTo(counted)

        val records = repository().records().first()
        assertThat(records.count { it.practice }).isEqualTo(2)
        assertThat(
            com.callbackdev.thatstheword.core.domain.daily.Dailies.status(records, Language.ITALIAN, today),
        ).isEqualTo(com.callbackdev.thatstheword.core.domain.daily.DayStatus.MISSED)
    }

    @Test
    fun `an archive daily is the earlier date's, started today`() = runTest {
        val earlier = today.minusDays(3)
        val id = repository().dailyGame(Language.SPANISH, earlier, Language.ITALIAN, hard = false)
        val saved = repository().load(id)!!
        assertThat((saved.game.setup.mode as GameMode.Daily).date).isEqualTo(earlier)
        assertThat(saved.startedOn).isEqualTo(today)
        assertThat(
            saved.game.setup.solution,
        ).isEqualTo(lexicons.of(Language.SPANISH).daily.word(DailyCalendar(clock).number(earlier)))
    }

    @Test
    fun `free play takes up its unfinished game, then draws a new word at the level`() = runTest {
        val first = repository().freeGame(
            Language.ENGLISH,
            Level.BASE,
            Language.ITALIAN,
            hard = false,
            random = Random(1),
        )
        val game = repository().load(first)!!.game
        assertThat(game.setup.mode).isEqualTo(GameMode.Free(Level.BASE))
        assertThat(lexicons.of(Language.ENGLISH).solutions.levelOf(game.setup.solution)).isEqualTo(Level.BASE)
        // Under way: taken up, even when another level is asked for now.
        assertThat(
            repository().freeGame(Language.ENGLISH, Level.ADVANCED, Language.ITALIAN, false, Random(2)),
        ).isEqualTo(first)
        finish(first, won = true)
        val second = repository().freeGame(Language.ENGLISH, Level.ADVANCED, Language.ITALIAN, false, Random(1))
        assertThat(second).isNotEqualTo(first)
        val next = repository().load(second)!!.game
        assertThat(next.setup.mode).isEqualTo(GameMode.Free(Level.ADVANCED))
        // A word solved in free play is not drawn again while the level has others.
        assertThat(next.setup.solution).isNotEqualTo(game.setup.solution)
        // Each language has its own free game.
        assertThat(repository().freeGame(Language.ITALIAN, Level.BASE, Language.ITALIAN, false)).isNotEqualTo(second)
    }

    @Test
    fun `free play draws among the letters chosen, each word on its length's attempts`() = runTest {
        suspend fun draw(seed: Int, vararg letters: Int) = repository()
            .freeGame(Language.ENGLISH, Level.BASE, Language.ENGLISH, false, Random(seed), letters.toSet())
        // Four letters alone: a four-letter word, on seven attempts.
        val short = draw(1, 4)
        val four = repository().load(short)!!.game.setup
        assertThat(four.length).isEqualTo(4)
        assertThat(four.attempts).isEqualTo(7)
        assertThat(lexicons.of(Language.ENGLISH, 4).solutions.levelOf(four.solution)).isEqualTo(Level.BASE)
        // Under way: taken up as it is, though the letters chosen now are others.
        assertThat(draw(2, 7)).isEqualTo(short)
        finish(short, won = true)
        // The next word comes at the letters chosen now: seven, on six attempts.
        val long = draw(2, 7)
        val seven = repository().load(long)!!.game.setup
        assertThat(seven.length).isEqualTo(7)
        assertThat(seven.attempts).isEqualTo(6)
        assertThat(lexicons.of(Language.ENGLISH, 7).solutions.levelOf(seven.solution)).isEqualTo(Level.BASE)
        finish(long, won = true)
        // Several lengths are one pool: each comes, and none that was not chosen.
        val lengths = (0 until 12).map { seed ->
            val id = draw(seed, 4, 6, 7)
            finish(id, won = true)
            repository().load(id)!!.game.setup.length
        }
        assertThat(lengths.toSet()).containsExactly(4, 6, 7)
        // No word found comes back while the pool has others, whatever its length.
        val words = database.games().freeGames(Language.ENGLISH.tag).map { it.solution }
        assertThat(words).containsNoDuplicates()
        // Nothing chosen: five letters on six attempts, as before there was a choice.
        val plain = repository().load(repository().freeGame(Language.ENGLISH, Level.BASE, Language.ENGLISH, false))!!
        assertThat(plain.game.setup.length).isEqualTo(5)
        assertThat(plain.game.setup.attempts).isEqualTo(6)
    }

    @Test
    fun `a new free word is drawn at the letters chosen`() = runTest {
        val drawn = repository()
            .newFreeGame(Language.SPANISH, Level.BASE, Language.SPANISH, hard = false, letters = setOf(6))
        assertThat(drawn).isInstanceOf(NewFree.Drawn::class.java)
        assertThat(repository().load(drawn.id)!!.game.setup.length).isEqualTo(6)
    }

    @Test
    fun `the words free play draws among are counted, at each level and the letters chosen`() {
        Language.entries.forEach { language ->
            Level.entries.forEach { level ->
                val each = FreePlay.LENGTHS.associateWith { lexicons.of(language, it).solutions.at(level).size }
                assertThat(repository().freeWords(language, level, setOf(5))).isEqualTo(each.getValue(5))
                assertThat(repository().freeWords(language, level, setOf(4, 7)))
                    .isEqualTo(each.getValue(4) + each.getValue(7))
                assertThat(
                    repository().freeWords(language, level, FreePlay.LENGTHS.toSet()),
                ).isEqualTo(each.values.sum())
                // Nothing chosen is five alone, as the draw reads it.
                assertThat(repository().freeWords(language, level, emptySet())).isEqualTo(each.getValue(5))
            }
            // A length opens words at every level: the line never says fewer for one more length.
            assertThat(repository().freeWords(language, Level.BASE, FreePlay.LENGTHS.toSet()))
                .isGreaterThan(repository().freeWords(language, Level.BASE, setOf(5)))
        }
    }

    @Test
    fun `a long word's hints are read in its own length's files`() = runTest {
        val drawn = repository()
            .freeGame(Language.ITALIAN, Level.BASE, Language.ENGLISH, false, Random(1), letters = setOf(7))
        val setup = repository().load(drawn)!!.game.setup
        assertThat(setup.hintKinds)
            .isEqualTo(lexicons.of(Language.ITALIAN, 7).hintKinds(setup.solution, Language.ENGLISH))
        // *società*: its meaning is found by its written form, which the seven-letter file alone holds.
        val accented = database.games().insertGame(database.games().game(drawn)!!.copy(id = 0, solution = "societa"))
        assertThat(repository().load(accented)!!.game.setup.hintKinds).contains(HintKind.TRANSLATION)
    }

    @Test
    fun `a Translate word is drawn among those with a translation, taken up, and counted apart`() = runTest {
        val first = repository().translateGame(Language.ITALIAN, Level.BASE, Language.ENGLISH, Random(1))!!
        val game = repository().load(first)!!.game
        val lexicon = lexicons.of(Language.ITALIAN)
        assertThat(game.setup.mode).isEqualTo(GameMode.Translate(Level.BASE))
        assertThat(game.setup.attempts).isEqualTo(4)
        assertThat(game.setup.hard).isFalse()
        assertThat(game.hintsOffered).isEmpty()
        assertThat(lexicon.solutions.levelOf(game.setup.solution)).isEqualTo(Level.BASE)
        assertThat(lexicon.gloss(game.setup.solution, Language.ENGLISH)?.translations).isNotEmpty()
        // Under way: taken up, whatever level is asked for now; free play is another game.
        assertThat(repository().translateGame(Language.ITALIAN, Level.COMPLETE, Language.ENGLISH)).isEqualTo(first)
        assertThat(repository().freeGame(Language.ITALIAN, Level.BASE, Language.ENGLISH, false)).isNotEqualTo(first)
        finish(first, won = false)
        val record = repository().records().first().single { it.mode is GameMode.Translate }
        assertThat(record.state).isEqualTo(GameState.LOST)
        assertThat(record.attemptsUsed).isEqualTo(4)
        val second = repository().translateGame(Language.ITALIAN, Level.BASE, Language.ENGLISH, Random(1))
        assertThat(second).isNotEqualTo(first)
    }

    @Test
    fun `a Translate word is drawn among free play's letters, on four attempts at every length`() = runTest {
        suspend fun draw(seed: Int, vararg letters: Int) = repository()
            .translateGame(Language.ITALIAN, Level.BASE, Language.ENGLISH, Random(seed), letters.toSet())!!
        // Seven letters alone: a seven-letter word with a translation to show, on Translate's four attempts.
        val long = draw(1, 7)
        val seven = repository().load(long)!!.game.setup
        assertThat(seven.length).isEqualTo(7)
        assertThat(seven.attempts).isEqualTo(4)
        assertThat(seven.mode).isEqualTo(GameMode.Translate(Level.BASE))
        val lexicon = lexicons.of(Language.ITALIAN, 7)
        assertThat(lexicon.solutions.levelOf(seven.solution)).isEqualTo(Level.BASE)
        assertThat(lexicon.gloss(seven.solution, Language.ENGLISH)?.translations).isNotEmpty()
        // Under way: taken up as it is, though the letters chosen now are others.
        assertThat(draw(2, 4)).isEqualTo(long)
        finish(long, won = true)
        // The next word comes at the letters chosen now: four, still on four attempts.
        val short = draw(2, 4)
        val four = repository().load(short)!!.game.setup
        assertThat(four.length).isEqualTo(4)
        assertThat(four.attempts).isEqualTo(4)
        finish(short, won = true)
        // Several lengths are one pool: only the lengths chosen come, each of them does, and no word twice.
        val lengths = List(40) { seed ->
            val id = draw(seed, 4, 6, 7)
            finish(id, won = true)
            repository().load(id)!!.game.setup.length
        }
        assertThat(lengths.toSet()).containsExactly(4, 6, 7)
        val words = database.games().translateGames(Language.ITALIAN.tag).map { it.solution }
        assertThat(words).containsNoDuplicates()
        // Nothing chosen: five letters, as before there was a choice.
        val plain = repository().load(repository().translateGame(Language.ITALIAN, Level.BASE, Language.ENGLISH)!!)!!
        assertThat(plain.game.setup.length).isEqualTo(5)
        assertThat(plain.game.setup.attempts).isEqualTo(4)
        // Free play's word is another game, drawn from its own history.
        assertThat(repository().freeGame(Language.ITALIAN, Level.BASE, Language.ENGLISH, false, letters = setOf(7)))
            .isNotEqualTo(plain.id)
    }

    @Test
    fun `a word met comes back the next day for review, found again moves on, counted nowhere`() = runTest {
        // An Italian word found today, by a player of English.
        val daily = repository().dailyGame(Language.ITALIAN, today, Language.ENGLISH, hard = false)
        finish(daily, won = true)
        val notebook = NotebookRepository(database) { clock }
        val word = notebook.entries().first().single().word
        // Nothing is due today: it was met today.
        assertThat(repository().reviewGame(Language.ITALIAN, Language.ENGLISH)).isNull()
        clock = Clock.offset(clock, java.time.Duration.ofDays(1))
        // Not in the interface's own language.
        assertThat(repository().reviewGame(Language.ITALIAN, Language.ITALIAN)).isNull()
        val review = repository().reviewGame(Language.ITALIAN, Language.ENGLISH)!!
        val game = repository().load(review)!!.game
        assertThat(game.setup.mode).isEqualTo(GameMode.Review)
        assertThat(game.setup.solution).isEqualTo(word)
        assertThat(game.setup.attempts).isEqualTo(4)
        assertThat(game.hintsOffered).isEmpty()
        // Taken up while under way.
        assertThat(repository().reviewGame(Language.ITALIAN, Language.ENGLISH)).isEqualTo(review)
        finish(review, won = true)
        val entry = notebook.entries().first().single()
        assertThat(entry.reviewStep).isEqualTo(1)
        assertThat(entry.reviewDue).isEqualTo(today.plusDays(4))
        // Nothing else of the word moved: met once, found once.
        assertThat(entry.timesMet).isEqualTo(1)
        assertThat(entry.solved).isEqualTo(1)
        // Done for today: nothing more is due, and the review counts in no statistics.
        assertThat(repository().reviewGame(Language.ITALIAN, Language.ENGLISH)).isNull()
        assertThat(repository().records().first().count { it.counted }).isEqualTo(1)
    }

    @Test
    fun `a review missed sends the word back to the next day`() = runTest {
        val daily = repository().dailyGame(Language.SPANISH, today, Language.ITALIAN, hard = false)
        finish(daily, won = false)
        clock = Clock.offset(clock, java.time.Duration.ofDays(2))
        val review = repository().reviewGame(Language.SPANISH, Language.ITALIAN)!!
        finish(review, won = false)
        val entry = NotebookRepository(database) { clock }.entries().first().single()
        assertThat(entry.reviewStep).isEqualTo(0)
        assertThat(entry.reviewDue).isEqualTo(today.plusDays(3))
    }

    @Test
    fun `a Bridge is a grid a language, of its own lengths, taken up, its words in the notebook`() = runTest {
        val languages = listOf(Language.ITALIAN, Language.ENGLISH, Language.SPANISH)
        val opened = repository().bridgeGame(
            languages,
            Language.ENGLISH,
            start = Language.SPANISH,
            random = Random(3),
        )!!
        val first = repository().load(opened)!!
        assertThat(first.game.setup.mode).isEqualTo(GameMode.Bridge)
        assertThat(first.game.setup.language).isEqualTo(Language.SPANISH)
        val bridge = database.games().game(opened)!!.bridge!!
        val grids = repository().bridgeGrids(bridge).first()
        assertThat(grids.map { it.game.setup.language }).containsExactlyElementsIn(languages).inOrder()
        grids.forEach { grid ->
            val setup = grid.game.setup
            assertThat(setup.attempts).isEqualTo(6)
            assertThat(setup.hard).isFalse()
            assertThat(grid.game.hintsOffered).isEmpty()
            assertThat(lexicons.of(setup.language, setup.length).solutions.levelOf(setup.solution)).isNotNull()
        }
        // Under way: taken up, whatever languages are asked for now, at the grid not yet finished.
        finish(opened, won = true)
        // A grid over writes nothing in the notebook yet: its translations would give the others away.
        assertThat(NotebookRepository(database) { clock }.entries().first()).isEmpty()
        val again = repository().bridgeGame(
            listOf(Language.ITALIAN, Language.ENGLISH),
            Language.ENGLISH,
            Language.SPANISH,
        )
        assertThat(again).isEqualTo(grids.first().id)
        grids.filter { it.id != opened }.forEach { finish(it.id, won = true) }
        // Each word met is in the notebook, in its language; each grid counted as a Bridge's.
        val notebook = NotebookRepository(database) { clock }.entries().first()
        assertThat(notebook.map { it.language }.toSet()).containsExactlyElementsIn(languages)
        val records = repository().records().first()
        assertThat(records.filter { it.counted && it.mode == GameMode.Bridge }).hasSize(3)
        assertThat(records.map { it.bridge }.toSet()).containsExactly(bridge)
        // Over: a new Bridge is drawn, another meaning.
        val next = repository().bridgeGame(languages, Language.ENGLISH, Language.ITALIAN, Random(3))!!
        assertThat(database.games().game(next)!!.bridge).isNotEqualTo(bridge)
    }

    @Test
    fun `the Bridges in the shipped words - every pair and the three, none written twice the same`() {
        val repository = repository()
        val sets = listOf(
            listOf(Language.ITALIAN, Language.ENGLISH),
            listOf(Language.ITALIAN, Language.SPANISH),
            listOf(Language.ENGLISH, Language.SPANISH),
            listOf(Language.ITALIAN, Language.ENGLISH, Language.SPANISH),
        )
        for (languages in sets) {
            val concepts = repository.concepts(languages)
            assertThat(concepts.size).isAtLeast(500)
            concepts.forEach { concept ->
                val keys = concept.words.map { (language, word) ->
                    com.callbackdev.thatstheword.core.domain.words.Alphabet.of(language).keyForm(word)
                }
                assertThat(keys.toSet()).hasSize(keys.size)
            }
        }
    }

    @Test
    fun `there is nothing to translate in the interface's own language`() = runTest {
        assertThat(repository().translateGame(Language.ITALIAN, Level.BASE, Language.ITALIAN)).isNull()
    }

    @Test
    fun `every language pair has words to translate at every level and every length free play has`() {
        for (language in Language.entries) {
            for (shown in Language.entries.filter { it != language }) {
                for (level in Level.entries) {
                    val each = FreePlay.LENGTHS.associateWith { length ->
                        TranslatePlay.words(lexicons.of(language, length), level, shown)
                    }
                    // No choice of letters leaves Translate's button with nothing to open.
                    each.forEach { (length, words) ->
                        assertWithMessage("$language for $shown, $level, $length letters").that(words).isNotEmpty()
                    }
                    // The letters chosen are one pool, the shortest first: each length's words, whole.
                    val pool = TranslatePlay.words(FreePlay.LENGTHS.toSet(), level, shown) { lexicons.of(language, it) }
                    assertThat(pool).containsExactlyElementsIn(each.values.flatten()).inOrder()
                    assertThat(TranslatePlay.words(setOf(6), level, shown) { lexicons.of(language, it) })
                        .containsExactlyElementsIn(each.getValue(6)).inOrder()
                }
            }
        }
    }

    @Test
    fun `every language pair has words to translate at Base, none shown as itself`() {
        for (language in Language.entries) {
            for (shown in Language.entries.filter { it != language }) {
                val lexicon = lexicons.of(language)
                val words = com.callbackdev.thatstheword.core.domain.game.TranslatePlay.words(
                    lexicon,
                    Level.BASE,
                    shown,
                )
                assertThat(words.size).isAtLeast(100)
                val alphabet = com.callbackdev.thatstheword.core.domain.words.Alphabet.of(language)
                words.forEach { word ->
                    val prompt = lexicon.gloss(word, shown)!!.translations
                    assertThat(prompt.map { alphabet.fold(it) }).doesNotContain(word)
                }
            }
        }
    }

    @Test
    fun `a new free word - a word never tried gives way, a word tried is asked about, a word left is lost`() = runTest {
        // Nothing under way: a word drawn.
        val first = repository().newFreeGame(Language.ENGLISH, Level.BASE, Language.ITALIAN, hard = false)
        assertThat(first).isInstanceOf(NewFree.Drawn::class.java)

        // Never tried: it gives way without a trace, and the new word is at the level asked for.
        val second = repository().newFreeGame(Language.ENGLISH, Level.ADVANCED, Language.ITALIAN, hard = false)
        assertThat(second).isInstanceOf(NewFree.Drawn::class.java)
        assertThat(repository().load(first.id)).isNull()
        assertThat(repository().load(second.id)!!.game.setup.mode).isEqualTo(GameMode.Free(Level.ADVANCED))

        // Tried: nothing is left here; its id comes back, for the question over it.
        val game = repository().load(second.id)!!.game
        val daily = lexicons.of(Language.ENGLISH).daily
        val guess = (1..daily.size).asSequence().map { daily.word(it) }.first { it != game.setup.solution }
        val accepted = game.submit(guess, lexicons.of(Language.ENGLISH).accepted) as Submission.Accepted
        repository().save(second.id, accepted.game)
        assertThat(repository().newFreeGame(Language.ENGLISH, Level.BASE, Language.ITALIAN, hard = false))
            .isEqualTo(NewFree.Tried(second.id))
        assertThat(repository().load(second.id)!!.game.state).isEqualTo(GameState.PLAYING)

        // Left, as the game page leaves it: lost, over, taken up left, its word in the notebook.
        repository().save(second.id, accepted.game.concede())
        val left = repository().load(second.id)!!.game
        assertThat(left.state).isEqualTo(GameState.LOST)
        assertThat(left.conceded).isTrue()
        assertThat(left.attemptsUsed).isEqualTo(1)
        val record = repository().records().first().single { it.mode is GameMode.Free }
        assertThat(record.state).isEqualTo(GameState.LOST)
        assertThat(record.counted).isTrue()
        assertThat(NotebookRepository(database) { clock }.size().first()).isEqualTo(1)
        val third = repository().newFreeGame(Language.ENGLISH, Level.BASE, Language.ITALIAN, hard = false)
        assertThat(third).isInstanceOf(NewFree.Drawn::class.java)
        assertThat(third.id).isNotEqualTo(second.id)
    }

    /** [game] with [word] guessed, as the game page submits it. */
    private fun guessed(game: Game, word: Word) =
        (game.submit(word, lexicons.of(game.setup.language).accepted) as Submission.Accepted).game

    @Test
    fun `a ladder climbs rung by rung, each from the word found, on the pool left, its words in the notebook`() =
        runTest {
            val id = repository().ladderGame(Language.ENGLISH, Level.BASE, Language.ITALIAN, Random(4))
            val first = repository().load(id)!!
            assertThat(first.ladder).isEqualTo(id)
            assertThat(first.game.setup.mode).isEqualTo(GameMode.Ladder(Level.BASE))
            assertThat(first.game.setup.attempts).isEqualTo(LadderPlay.POOL)
            assertThat(first.game.given).isNull()
            assertThat(first.game.setup.hintKinds).isNotEmpty()
            // Taken up, not drawn again.
            assertThat(repository().ladderGame(Language.ENGLISH, Level.ADVANCED, Language.ITALIAN)).isEqualTo(id)

            // A word tried, then found: the next rung starts at once from it, on what is left.
            val other = lexicons.of(Language.ENGLISH).solutions.at(Level.BASE).first { it != first.game.setup.solution }
            val found = guessed(guessed(first.game, other), first.game.setup.solution)
            repository().save(id, found, Random(5))
            val rungs = repository().ladderRungs(id).first()
            assertThat(rungs).hasSize(2)
            val second = rungs.last()
            assertThat(second.ladder).isEqualTo(id)
            assertThat(second.game.given?.word).isEqualTo(first.game.setup.solution)
            assertThat(second.game.setup.attempts).isEqualTo(LadderPlay.POOL - 2)
            assertThat(LadderPlay.fits(first.game.setup.solution, second.game.setup.solution)).isTrue()
            assertThat(repository().ladderUnderWay(Language.ENGLISH)).isEqualTo(second.id)
            assertThat(repository().ladderGame(Language.ENGLISH, Level.BASE, Language.ITALIAN)).isEqualTo(second.id)
            // The word found is in the notebook, the rung counted; the ladder is not over yet.
            assertThat(NotebookRepository(database) { clock }.size().first()).isEqualTo(1)
            val records = repository().records().first()
            assertThat(records.map { it.ladder }).containsExactly(id, id)
            assertThat(LadderClimb(rungs.map { it.game }).over).isFalse()

            // Left at a rung never tried: the ladder is over at one rung, its word in the notebook as missed.
            assertThat(repository().newLadder(Language.ENGLISH, Level.BASE, Language.ITALIAN))
                .isEqualTo(NewFree.Tried(second.id))
            repository().save(second.id, second.game.concede())
            val left = repository().ladderRungs(id).first()
            assertThat(left).hasSize(2)
            assertThat(left.last().game.state).isEqualTo(GameState.LOST)
            assertThat(LadderClimb(left.map { it.game }).over).isTrue()
            assertThat(LadderClimb(left.map { it.game }).climbed).isEqualTo(1)
            assertThat(NotebookRepository(database) { clock }.size().first()).isEqualTo(2)
            assertThat(repository().ladderUnderWay(Language.ENGLISH)).isNull()

            // Another ladder: a first rung never tried gives way without a trace.
            val next = repository().newLadder(Language.ENGLISH, Level.BASE, Language.ITALIAN, Random(6))
            assertThat(next).isInstanceOf(NewFree.Drawn::class.java)
            val again = repository().newLadder(Language.ENGLISH, Level.BASE, Language.ITALIAN, Random(7))
            assertThat(again).isInstanceOf(NewFree.Drawn::class.java)
            assertThat(repository().load(next.id)).isNull()
            assertThat(repository().load(again.id)!!.ladder).isEqualTo(again.id)
        }

    @Test
    fun `a ladder ends at the top, and on a pool emptied on a word found`() = runTest {
        val id = repository().ladderGame(Language.ITALIAN, Level.BASE, Language.ITALIAN, Random(8))
        var rung = repository().load(id)!!
        repeat(LadderPlay.RUNGS) { step ->
            repository().save(rung.id, guessed(rung.game, rung.game.setup.solution), Random(step))
            val rungs = repository().ladderRungs(id).first()
            rung = rungs.last()
        }
        val rungs = repository().ladderRungs(id).first()
        assertThat(rungs).hasSize(LadderPlay.RUNGS)
        val climb = LadderClimb(rungs.map { it.game })
        assertThat(climb.top).isTrue()
        assertThat(climb.poolLeft).isEqualTo(LadderPlay.POOL - LadderPlay.RUNGS)
        assertThat(repository().ladderUnderWay(Language.ITALIAN)).isNull()
        // Their words are drawn from the level, none twice.
        assertThat(rungs.map { it.game.setup.solution }.toSet()).hasSize(LadderPlay.RUNGS)
    }

    /** A set's grids as the game page holds them, ids and set. */
    private suspend fun gridSet(id: Long): Pair<List<Long>, GridSet> {
        val grids = repository().gridSet(id).first()
        return grids.map { it.id } to GridSet(grids.map { it.game })
    }

    private fun typed(set: GridSet, word: Word) =
        (set.submit(word, lexicons.of(set.grids.first().setup.language).accepted) as GridsSubmission.Accepted).set

    @Test
    fun `a set of grids is drawn, taken up, saved word by word, and its words go in the notebook at its end`() =
        runTest {
            val id = repository().gridSetGame(Language.ENGLISH, 2, Level.BASE, Language.ITALIAN, Random(4))
            val (ids, set) = gridSet(id)
            assertThat(ids.first()).isEqualTo(id)
            assertThat(set.mode).isEqualTo(GameMode.Grids(2, Level.BASE))
            assertThat(set.attempts).isEqualTo(GridsPlay.attempts(2))
            assertThat(set.grids.map { it.setup.solution }.toSet()).hasSize(2)
            assertThat(set.grids.all { it.setup.hintKinds.isEmpty() }).isTrue()
            // Taken up, whatever kind and level is asked.
            assertThat(repository().gridSetGame(Language.ENGLISH, 4, Level.ADVANCED, Language.ITALIAN)).isEqualTo(id)
            assertThat(repository().gridSetUnderWay(Language.ENGLISH)).isEqualTo(id)
            assertThat(repository().gridSetUnderWay(Language.ITALIAN)).isNull()

            // The first grid found: it closes, the other takes the next word alone.
            val (a, b) = set.grids.map { it.setup.solution }
            val other = lexicons.of(Language.ENGLISH).solutions.at(Level.BASE).first { it != a && it != b }
            val one = typed(typed(set, other), a)
            assertThat(repository().saveSet(ids, one)).isEmpty()
            val (_, saved) = gridSet(id)
            assertThat(saved.guesses).isEqualTo(one.guesses)
            assertThat(saved.foundOn).containsExactly(2, null).inOrder()
            // Nothing in the notebook while the set is under way: one word written would say the others' level.
            assertThat(NotebookRepository(database) { clock }.size().first()).isEqualTo(0)
            assertThat(repository().records().first().map { it.grids }).containsExactly(id, id)

            // Left after the player's yes: over, the grid still open lost, both words in the notebook.
            assertThat(repository().newGridSet(Language.ENGLISH, 2, Level.BASE, Language.ITALIAN))
                .isEqualTo(NewFree.Tried(id))
            repository().saveSet(ids, saved.concede())
            val (_, left) = gridSet(id)
            assertThat(left.over).isTrue()
            assertThat(left.foundOn).containsExactly(2, null).inOrder()
            assertThat(NotebookRepository(database) { clock }.size().first()).isEqualTo(2)
            assertThat(repository().gridSetUnderWay(Language.ENGLISH)).isNull()

            // A new set: one never tried gives way without a trace.
            val next = repository().newGridSet(Language.ENGLISH, 4, Level.BASE, Language.ITALIAN, Random(6))
            assertThat(next).isInstanceOf(NewFree.Drawn::class.java)
            assertThat(gridSet(next.id).second.count).isEqualTo(4)
            val again = repository().newGridSet(Language.ENGLISH, 2, Level.BASE, Language.ITALIAN, Random(7))
            assertThat(again).isInstanceOf(NewFree.Drawn::class.java)
            assertThat(repository().gridSet(next.id).first()).isEmpty()
            assertThat(gridSet(again.id).second.count).isEqualTo(2)
        }

    @Test
    fun `a set found counts once, as a set, with each grid found on its own word`() = runTest {
        val id = repository().gridSetGame(Language.ITALIAN, 4, Level.BASE, Language.ITALIAN, Random(9))
        var (ids, set) = gridSet(id)
        for (word in set.grids.map { it.setup.solution }.reversed()) {
            set = typed(set, word)
            repository().saveSet(ids, set)
        }
        val (_, won) = gridSet(id)
        assertThat(won.won).isTrue()
        assertThat(won.foundOn).containsExactly(4, 3, 2, 1).inOrder()
        assertThat(repository().gridSetUnderWay(Language.ITALIAN)).isNull()
        val records = repository().records().first()
        assertThat(records.map { it.state }.toSet()).containsExactly(GameState.WON)
        assertThat(NotebookRepository(database) { clock }.size().first()).isEqualTo(4)
    }

    @Test
    fun `Hard chosen before the first move holds, and after it the game keeps its own`() = runTest {
        val id = repository().dailyGame(Language.ENGLISH, today, Language.ENGLISH, hard = false)
        repository().dailyGame(Language.ENGLISH, today, Language.ENGLISH, hard = true)
        assertThat(repository().load(id)!!.game.setup.hard).isTrue()

        val accepted = repository().load(id)!!.game.submit(
            otherWord(Language.ENGLISH),
            lexicons.of(Language.ENGLISH).accepted,
        ) as Submission.Accepted
        repository().save(id, accepted.game)
        repository().dailyGame(Language.ENGLISH, today, Language.ENGLISH, hard = false)
        assertThat(repository().load(id)!!.game.setup.hard).isTrue()
    }

    @Test
    fun `the guided game is the language's fixed word, taken up, then started afresh, and counted nowhere`() = runTest {
        val id = repository().guidedGame(Language.SPANISH, Language.ITALIAN)
        val game = repository().load(id)!!.game
        assertThat(game.setup.mode).isEqualTo(GameMode.Guided)
        assertThat(game.setup.solution).isEqualTo(GuidedGame.solution(Language.SPANISH))
        assertThat(game.setup.hard).isFalse()
        // A foreign game has its hints, a lesson's too.
        assertThat(game.setup.hintKinds).contains(HintKind.LETTER)
        assertThat(repository().guidedGame(Language.SPANISH, Language.ITALIAN)).isEqualTo(id)
        finish(id, won = true)
        val again = repository().guidedGame(Language.SPANISH, Language.ITALIAN)
        assertThat(again).isNotEqualTo(id)
        // A lesson: no word kept, no milestone (a first win in another language would have been one).
        assertThat(NotebookRepository(database) { clock }.entries().first()).isEmpty()
        assertThat(NotebookRepository(database) { clock }.milestones().first()).isEmpty()
        assertThat(repository().records().first().none { it.counted }).isTrue()
    }

    @Test
    fun `today's word is finished once its counted game is won or lost`() = runTest {
        assertThat(repository().dailyFinished(Language.ITALIAN, today)).isFalse()
        val id = repository().dailyGame(Language.ITALIAN, today, Language.ITALIAN, hard = false)
        assertThat(repository().dailyFinished(Language.ITALIAN, today)).isFalse()
        finish(id, won = false)
        assertThat(repository().dailyFinished(Language.ITALIAN, today)).isTrue()
        assertThat(repository().dailyFinished(Language.ENGLISH, today)).isFalse()
    }
}
