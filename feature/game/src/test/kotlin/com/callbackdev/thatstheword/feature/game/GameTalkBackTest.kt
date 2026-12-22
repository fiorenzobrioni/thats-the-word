package com.callbackdev.thatstheword.feature.game

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.thatstheword.core.data.GameRepository
import com.callbackdev.thatstheword.core.data.Lexicons
import com.callbackdev.thatstheword.core.data.NotebookRepository
import com.callbackdev.thatstheword.core.data.SettingsRepository
import com.callbackdev.thatstheword.core.data.db.ThatsTheWordDatabase
import com.callbackdev.thatstheword.core.designsystem.theme.ThatsTheWordTheme
import com.callbackdev.thatstheword.core.domain.game.Submission
import com.callbackdev.thatstheword.core.domain.words.Alphabet
import com.callbackdev.thatstheword.core.model.HintKind
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Level
import com.callbackdev.thatstheword.core.model.Word
import com.callbackdev.thatstheword.core.testing.TalkBack
import com.callbackdev.thatstheword.core.testing.words
import com.callbackdev.thatstheword.core.words.AssetWordFiles
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.random.Random

/**
 * Whole games walked by what TalkBack hears (PLANNING.md §7.7; §11, Phase 15): the page drawn from its
 * view model, on Room, the real engine and the real words, typed as a TalkBack player types (a double
 * tap on each key), every word followed by the sentences the phone would speak ([TalkBack]): the row
 * typed read back, a word refused, the same one refused twice, a row's marks, a hint, the guided game's
 * lessons, each after the row that teaches it, the word found, the word that was not, a milestone.
 * Nothing the page says may come from a node that appears with it, which the phone does not speak.
 *
 * The guided words are the game's own; no word of a daily is written here.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rGB-w411dp-h891dp-xxhdpi")
class GameTalkBackTest {
    @get:Rule val compose = createComposeRule()

    @get:Rule val folder = TemporaryFolder()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val rome = ZoneId.of("Europe/Rome")
    private val clock = Clock.fixed(ZonedDateTime.of(2026, 11, 20, 9, 0, 0, 0, rome).toInstant(), rome)
    private val lexicons = Lexicons(AssetWordFiles(context.assets))
    private val settingsScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private lateinit var database: ThatsTheWordDatabase

    private val settings by lazy {
        SettingsRepository(
            PreferenceDataStoreFactory.create(scope = settingsScope) { File(folder.root, "settings.preferences_pb") },
        ) { Language.ENGLISH }
    }

    @Before
    fun open() {
        Dispatchers.setMain(Dispatchers.Unconfined)
        // The database answers on the thread that asks, so a state is read on the thread that made it.
        database = Room.inMemoryDatabaseBuilder(context, ThatsTheWordDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor(Runnable::run)
            .setTransactionExecutor(Runnable::run)
            .build()
    }

    @After
    fun close() {
        database.close()
        settingsScope.cancel()
        Dispatchers.resetMain()
    }

    private fun games() = GameRepository(database, lexicons) { clock }

    /** Game [id]'s page, from its view model, the clock the test's; and what TalkBack hears of it. */
    private fun page(id: Long, speaks: Language = Language.ENGLISH, askToLeave: Boolean = false): TalkBack {
        val model = GameViewModel(
            gameId = id,
            savedState = SavedStateHandle(),
            games = games(),
            lexicons = lexicons,
            settings = settings,
            interfaceLanguage = { speaks },
            notebook = NotebookRepository(database) { clock },
        )
        compose.mainClock.autoAdvance = false
        compose.setContent {
            ThatsTheWordTheme {
                val state by model.state.collectAsState()
                var asking by remember { mutableStateOf(askToLeave) }
                state?.let {
                    GameScreen(
                        state = it,
                        onBack = {},
                        onLetter = model::type,
                        onDelete = model::delete,
                        onEnter = model::submit,
                        onShare = {},
                        onTakeHint = model::takeHint,
                        askToLeave = asking,
                        onLeave = {
                            asking = false
                            model.leave()
                        },
                    )
                }
            }
        }
        // The game is read off the test's thread: the page is waited for, then listened to from its first frame.
        repeat(LOOKS) {
            if (model.state.value == null) Thread.sleep(LOOK_WAIT)
        }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        return TalkBack(compose)
    }

    /** A double tap on the key TalkBack reads as [words], whatever mark it says after its letter. */
    private fun touch(words: String) = compose.onNode(key(words)).performSemanticsAction(SemanticsActions.OnClick)

    private fun key(words: String) = hasClickAction() and SemanticsMatcher("the key $words") { node ->
        val said = node.words()
        said == words || said.startsWith("$words, ") || said.startsWith("$words: ")
    }

    /** [word] typed, each letter's row read back, and sent; what is heard once it is. */
    private fun TalkBack.send(word: String, enter: String = "Enter"): List<String> {
        word.uppercase().forEach { touch(it.toString()) }
        listen(TYPED_MILLIS)
        touch(enter)
        return listen()
    }

    /**
     * Nothing said by a node that came with its words, but the next row to type in: it tells where the
     * player stands with its first letter ("Row 2 of 6, typing: H"), and is read when it is touched.
     */
    private fun TalkBack.assertAllHeard() = assertThat(appeared.filterNot { it.endsWith(": type a word") }).isEmpty()

    private fun guided(language: Language, speaks: Language = language): Long =
        runBlocking { games().guidedGame(language, speaks) }

    private fun solution(id: Long): Word = runBlocking { checkNotNull(games().load(id)).game.setup.solution }

    /** Words of the list that are not [solution], as they are typed. */
    private fun others(language: Language, solution: Word): List<String> =
        lexicons.of(language).solutions.at(Level.BASE).filter { it != solution }
            .map { Alphabet.of(language).keyForm(it) }

    @Test
    fun `the guided game, heard from its first letter to its word`() {
        val talk = page(guided(Language.ENGLISH))
        // What to do is on the page as it opens, at rest: TalkBack reads it with the page.
        assertThat(talk.listen()).isEmpty()
        assertThat(talk.read(GameTags.PAGE))
            .contains("Find the hidden word in 6 attempts. Start with any word of 5 letters.")

        touch("E")
        assertThat(talk.listen(TYPED_MILLIS)).containsExactly("Row 1 of 6, typing: E")
        touch("Enter")
        assertThat(talk.listen()).containsExactly("Not enough letters.", "A word needs all 5 letters.").inOrder()
        // The same refusal, for the same row, is heard again: a moment of its own.
        touch("Enter")
        assertThat(talk.listen()).containsExactly("Not enough letters.")
        touch("Delete")
        assertThat(talk.listen(TYPED_MILLIS)).containsExactly("Row 1 of 6: type a word")

        assertThat(talk.send("earth")).containsExactly(
            "Row 1: E, elsewhere; A, elsewhere; R, elsewhere; T, elsewhere; H, elsewhere",
            "Round, in amber: in the word, but somewhere else.",
        ).inOrder()
        assertThat(talk.send("heart")).containsExactly(
            "Row 2: H, right place; E, right place; A, right place; R, right place; T, right place",
            "That’s the word.",
            "That is all there is to it. A new word every day, in each language.",
        ).inOrder()
        talk.assertAllHeard()
        assertThat(talk.covered()).isEmpty()
    }

    @Test
    fun `a word that is not one, refused twice, is heard twice`() {
        val id = runBlocking { games().dailyGame(Language.ENGLISH, DAY, Language.ENGLISH, hard = false) }
        val talk = page(id)
        assertThat(talk.send("qqqqq")).containsExactly("Not in the list.")
        touch("Enter")
        assertThat(talk.listen()).containsExactly("Not in the list.")
        talk.assertAllHeard()
    }

    @Test
    fun `a daily missed is told, and what the word was`() {
        val id = runBlocking { games().dailyGame(Language.ENGLISH, DAY, Language.ENGLISH, hard = false) }
        val solution = solution(id)
        val written = lexicons.of(Language.ENGLISH).forms.solutionDisplay(solution)
        val talk = page(id)
        val words = others(Language.ENGLISH, solution).take(6)
        words.dropLast(1).forEachIndexed { row, word ->
            assertThat(talk.send(word).single()).startsWith("Row ${row + 1}: ${word.first().uppercase()}, ")
        }
        val heard = talk.send(words.last())
        assertThat(heard).hasSize(3)
        assertThat(heard.first()).startsWith("Row 6: ")
        assertThat(heard.drop(1)).containsExactly("Not this time.", "The word: $written").inOrder()
        talk.assertAllHeard()
    }

    @Test
    fun `a first foreign word, with a hint, to its milestone`() {
        val id = runBlocking { games().dailyGame(Language.ITALIAN, DAY, Language.ENGLISH, hard = false) }
        val solution = solution(id)
        val typed = Alphabet.of(Language.ITALIAN).keyForm(solution)
        val talk = page(id)
        compose.onNodeWithTag(GameTags.HINTS).performSemanticsAction(SemanticsActions.OnClick)
        talk.listen()
        compose.onNodeWithTag(GameTags.hint(HintKind.LETTER)).performSemanticsAction(SemanticsActions.OnClick)
        assertThat(talk.listen())
            .containsExactly("Row 6, spent on a hint: the first letter is ${typed.first().uppercase()}.")
        val heard = talk.send(typed)
        assertThat(heard).hasSize(3)
        assertThat(heard.drop(1)).containsExactly(
            "That’s the word.",
            "Milestone: Your first word found in another language.",
        ).inOrder()
        talk.assertAllHeard()
    }

    @Test
    fun `a free word left from its question is told how it ended`() {
        val id = runBlocking { games().freeGame(Language.ENGLISH, Level.BASE, Language.ENGLISH, hard = false) }
        val solution = solution(id)
        val first = others(Language.ENGLISH, solution).first()
        runBlocking {
            val saved = checkNotNull(games().load(id)).game
            val word = checkNotNull(Alphabet.of(Language.ENGLISH).parse(first))
            val played = saved.submit(word, lexicons.of(Language.ENGLISH).accepted)
            games().save(id, (played as Submission.Accepted).game, Random(1))
        }
        val talk = page(id, askToLeave = true)
        compose.onNodeWithTag(GameTags.LEAVE_YES).performSemanticsAction(SemanticsActions.OnClick)
        val written = lexicons.of(Language.ENGLISH).forms.solutionDisplay(solution)
        assertThat(talk.listen()).containsExactly("Not this time.", "The word: $written").inOrder()
        talk.assertAllHeard()
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `the guided game in Italian`() {
        val talk = page(guided(Language.ITALIAN), speaks = Language.ITALIAN)
        touch("Invio")
        assertThat(talk.listen()).containsExactly("Mancano lettere.", "Servono tutte e 5 le lettere.").inOrder()
        val heard = talk.send("cuore", enter = "Invio")
        assertThat(heard.drop(1)).containsExactly(
            "Ecco la parola.",
            "È tutto qui. Una parola nuova ogni giorno, in ogni lingua.",
        ).inOrder()
        talk.assertAllHeard()
    }

    @Test
    @Config(qualifiers = "es-rES-w411dp-h891dp-xxhdpi")
    fun `the guided game in Spanish`() {
        val talk = page(guided(Language.SPANISH), speaks = Language.SPANISH)
        touch("Enviar")
        assertThat(talk.listen()).containsExactly("Faltan letras.", "Hacen falta las 5 letras.").inOrder()
        val heard = talk.send("amigo", enter = "Enviar")
        assertThat(heard.drop(1)).containsExactly(
            "Esa es la palabra.",
            "Eso es todo. Una palabra nueva cada día, en cada idioma.",
        ).inOrder()
        talk.assertAllHeard()
    }

    // -- Several grids ---------------------------------------------------------------------------

    private fun gridsPage(id: Long): TalkBack {
        val model = GridsViewModel(
            setId = id,
            savedState = SavedStateHandle(),
            games = games(),
            lexicons = lexicons,
            settings = settings,
            interfaceLanguage = { Language.ENGLISH },
            notebook = NotebookRepository(database) { clock },
        )
        compose.mainClock.autoAdvance = false
        compose.setContent {
            ThatsTheWordTheme {
                val state by model.state.collectAsState()
                state?.let {
                    GridsScreen(
                        state = it,
                        onBack = {},
                        onLetter = model::type,
                        onDelete = model::delete,
                        onEnter = model::submit,
                        onShare = {},
                    )
                }
            }
        }
        repeat(LOOKS) {
            if (model.state.value == null) Thread.sleep(LOOK_WAIT)
        }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        return TalkBack(compose)
    }

    private fun gridWords(id: Long): List<Word> =
        runBlocking { games().gridSet(id).first().map { it.game.setup.solution } }

    @Test
    fun `two grids, each word heard in both, to the end`() {
        val id = runBlocking { games().gridSetGame(Language.ENGLISH, 2, Level.BASE, Language.ENGLISH, Random(5)) }
        val (first, second) = gridWords(id).map { Alphabet.of(Language.ENGLISH).keyForm(it) }
        val talk = gridsPage(id)
        assertThat(talk.send("qqqqq")).containsExactly("Not in the list.")
        touch("Enter")
        assertThat(talk.listen()).containsExactly("Not in the list.")
        repeat(5) {
            touch("Delete")
            talk.listen(TYPED_MILLIS)
        }
        val both = talk.send(first).single()
        assertThat(both).startsWith("Grid 1, row 1: ${first.first().uppercase()}, right place")
        assertThat(both).contains("Grid 2, row 1: ")
        val end = talk.send(second)
        assertThat(end).hasSize(2)
        assertThat(end.first()).startsWith("Grid 2, row 2: ")
        assertThat(end.last()).isEqualTo("That’s the word.")
        talk.assertAllHeard()
        assertThat(talk.covered()).isEmpty()
    }

    @Test
    fun `two grids missed are told, and how many were found`() {
        val id = runBlocking { games().gridSetGame(Language.ENGLISH, 2, Level.BASE, Language.ENGLISH, Random(5)) }
        val solutions = gridWords(id)
        val words = lexicons.of(Language.ENGLISH).solutions.at(Level.BASE).filter { it !in solutions }
            .map { Alphabet.of(Language.ENGLISH).keyForm(it) }.take(6)
        val talk = gridsPage(id)
        assertThat(talk.send(Alphabet.of(Language.ENGLISH).keyForm(solutions.first()))).hasSize(1)
        words.dropLast(1).forEach { assertThat(talk.send(it)).hasSize(1) }
        assertThat(talk.send(words.last()).drop(1))
            .containsExactly("Not this time.", "Found: 1 grid of 2.").inOrder()
        talk.assertAllHeard()
    }

    private companion object {
        val DAY: LocalDate = LocalDate.of(2026, 11, 20)

        /** Long enough for each letter typed to be read back. */
        const val TYPED_MILLIS = 300L
        const val LOOKS = 500
        const val LOOK_WAIT = 10L
    }
}
