package com.callbackdev.thatstheword.feature.game

import android.content.Context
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
import com.callbackdev.thatstheword.core.domain.game.Refusal
import com.callbackdev.thatstheword.core.model.GameMode
import com.callbackdev.thatstheword.core.model.GameState
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Level
import com.callbackdev.thatstheword.core.model.Word
import com.callbackdev.thatstheword.core.words.AssetWordFiles
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import java.time.Clock
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.random.Random

/**
 * Several grids through its page's view model and the real words (PLANNING.md §4.14): a set played
 * to its end, closed in the middle and taken up again; a set left for a new one.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class GridsViewModelTest {
    @get:Rule val folder = TemporaryFolder()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val rome = ZoneId.of("Europe/Rome")
    private val clock = Clock.fixed(ZonedDateTime.of(2026, 12, 15, 9, 0, 0, 0, rome).toInstant(), rome)
    private val lexicons = Lexicons(AssetWordFiles(context.assets))
    private lateinit var database: ThatsTheWordDatabase
    private lateinit var settings: SettingsRepository

    @Before
    fun open() {
        Dispatchers.setMain(Dispatchers.Unconfined)
        database =
            Room.inMemoryDatabaseBuilder(context, ThatsTheWordDatabase::class.java).allowMainThreadQueries().build()
        settings = SettingsRepository(
            PreferenceDataStoreFactory.create { folder.root.resolve("settings.preferences_pb") },
        ) { Language.ENGLISH }
    }

    @After
    fun close() {
        database.close()
        Dispatchers.resetMain()
    }

    private fun games() = GameRepository(database, lexicons) { clock }

    private fun viewModel(id: Long, savedState: SavedStateHandle = SavedStateHandle()) = GridsViewModel(
        setId = id,
        savedState = savedState,
        games = games(),
        lexicons = lexicons,
        settings = settings,
        interfaceLanguage = { Language.ENGLISH },
        notebook = NotebookRepository(database) { clock },
    )

    private fun GridsViewModel.awaitState(until: (GridsUiState) -> Boolean = { true }) =
        runBlocking { withTimeout(10_000) { state.filterNotNull().first(until) } }

    private fun GridsViewModel.type(word: Word) = word.letters.forEach(::type)

    /** The set's grids' solutions, in their order. */
    private fun solutions(id: Long): List<Word> =
        runBlocking { games().gridSet(id).first().map { it.game.setup.solution } }

    /** Waits for the saves the view model launched: every grid of the set holds [words] words, or is found. */
    private fun settle(id: Long, words: Int) = runBlocking {
        repeat(1_000) {
            val grids = games().gridSet(id).first()
            if (grids.all { it.game.moves.size >= words || it.game.state == GameState.WON }) return@runBlocking
            Thread.sleep(10)
        }
        error("the set's words were not saved")
    }

    @Test
    fun `a set played to its end, closed in the middle and taken up again`() {
        val id = runBlocking { games().gridSetGame(Language.ENGLISH, 2, Level.BASE, Language.ENGLISH, Random(5)) }
        val (first, second) = solutions(id)

        val page = viewModel(id)
        // The line under a first set, said once on this phone. Its state is the one awaited: the
        // set and the tip reach the page by two flows, and a loaded run could catch the set first.
        val opened = page.awaitState { it.tip }
        assertThat(opened.mode).isEqualTo(GameMode.Grids(2, Level.BASE))
        assertThat(opened.attempts).isEqualTo(7)
        page.type(first.letters.first())
        page.submit()
        assertThat(page.awaitState { it.refusal != null }.refusal?.reason).isEqualTo(Refusal.TooShort)
        page.delete()
        page.type(first)
        page.submit()
        val played = page.awaitState { it.attemptsUsed == 1 }
        assertThat(played.grids.map { it.state }).containsExactly(GameState.WON, GameState.PLAYING).inOrder()
        assertThat(played.refusal).isNull()
        settle(id, 1)

        // Closed in the middle: a new page, the same set, the tip not said again.
        val again = viewModel(id)
        val taken = again.awaitState()
        assertThat(taken.attemptsUsed).isEqualTo(1)
        assertThat(taken.found).isEqualTo(1)
        assertThat(taken.tip).isFalse()
        again.type(second)
        again.submit()
        val won = again.awaitState { it.over }
        assertThat(won.won).isTrue()
        assertThat(won.grids.map { it.foundOn }).containsExactly(1, 2).inOrder()
        assertThat(won.grids.all { it.meaning != null }).isTrue()
        settle(id, 2)
        // Both words in the notebook once the set ended, each with its own result.
        val kept = runBlocking {
            withTimeout(10_000) { NotebookRepository(database) { clock }.entries().first { it.size == 2 } }
        }
        assertThat(kept.map { it.word }).containsExactly(first, second)
        assertThat(again.resultFacts()?.gridsFound).isEqualTo(2)

        // As many grids again: a new set, not this one.
        var next: Long? = null
        again.next { next = it }
        runBlocking { withTimeout(10_000) { while (next == null) Thread.sleep(10) } }
        assertThat(next).isNotEqualTo(id)
        assertThat(solutions(checkNotNull(next))).hasSize(2)
    }

    @Test
    fun `a set left for a new one ends there, its grids not found`() {
        val id = runBlocking { games().gridSetGame(Language.ENGLISH, 4, Level.BASE, Language.ENGLISH, Random(9)) }
        val solutions = solutions(id)
        val page = viewModel(id)
        page.awaitState()
        // Left before a word: nothing to leave.
        page.leave()
        assertThat(page.awaitState().over).isFalse()
        page.type(solutions[2])
        page.submit()
        page.awaitState { it.attemptsUsed == 1 }
        page.leave()
        val left = page.awaitState { it.over }
        assertThat(left.conceded).isTrue()
        assertThat(left.found).isEqualTo(1)
        assertThat(left.grids.map { it.state })
            .containsExactly(GameState.LOST, GameState.LOST, GameState.WON, GameState.LOST).inOrder()
        runBlocking {
            repeat(1_000) {
                if (games().gridSetUnderWay(Language.ENGLISH) == null) return@runBlocking
                Thread.sleep(10)
            }
            error("the set was not saved as over")
        }
    }
}
