package com.callbackdev.thatstheword.feature.game

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.thatstheword.core.designsystem.theme.ThatsTheWordTheme
import com.callbackdev.thatstheword.core.domain.game.Game
import com.callbackdev.thatstheword.core.domain.game.GuidedGame
import com.callbackdev.thatstheword.core.domain.game.Lesson
import com.callbackdev.thatstheword.core.domain.game.Refusal
import com.callbackdev.thatstheword.core.domain.game.Submission
import com.callbackdev.thatstheword.core.domain.game.WordList
import com.callbackdev.thatstheword.core.domain.words.Alphabet
import com.callbackdev.thatstheword.core.domain.words.Lexicon
import com.callbackdev.thatstheword.core.model.GameMode
import com.callbackdev.thatstheword.core.model.GameSetup
import com.callbackdev.thatstheword.core.model.HintKind
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Letter
import com.callbackdev.thatstheword.core.model.Milestone
import com.callbackdev.thatstheword.core.model.NotebookEntry
import com.callbackdev.thatstheword.core.model.Word
import com.callbackdev.thatstheword.core.testing.assertAccessible
import com.callbackdev.thatstheword.core.testing.walkPage
import com.callbackdev.thatstheword.core.testing.writeScreenshot
import com.callbackdev.thatstheword.core.words.AssetWordFiles
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/**
 * The game page drawn from its states (PLANNING.md §12): a game being played, a word refused, a
 * word found, a word not found; in the three languages, dark, on a small phone, at twice the text
 * size and on an open foldable; each checked for TalkBack's labels and a finger's targets.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rGB-w411dp-h891dp-xxhdpi")
class GameScreenTest {
    @get:Rule val compose = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val files = AssetWordFiles(context.assets)
    private val anyWord = WordList { true }

    private fun game(
        language: Language,
        solution: String,
        vararg guesses: String,
        hard: Boolean = false,
        ui: Language = language,
    ): Game {
        val alphabet = Alphabet.of(language)
        var game = Game.start(
            GameSetup(
                language = language,
                mode = GameMode.Daily(LocalDate.of(2026, 11, 20), 9),
                solution = alphabet.parse(solution)!!,
                hard = hard,
                interfaceLanguage = ui,
                hintKinds = Lexicon(files, language).hintKinds(alphabet.parse(solution)!!, ui),
            ),
        )
        for (guess in guesses) game = (game.submit(alphabet.parse(guess)!!, anyWord) as Submission.Accepted).game
        return game
    }

    /** The guided first game in [language], played to [guesses], for a player speaking [ui]. */
    private fun guided(language: Language, vararg guesses: String, ui: Language = language): Game {
        val alphabet = Alphabet.of(language)
        val solution = GuidedGame.solution(language)
        var game = Game.start(
            GameSetup(
                language = language,
                mode = GameMode.Guided,
                solution = solution,
                interfaceLanguage = ui,
                hintKinds = Lexicon(files, language).hintKinds(solution, ui),
            ),
        )
        for (guess in guesses) game = (game.submit(alphabet.parse(guess)!!, anyWord) as Submission.Accepted).game
        return game
    }

    private fun state(
        game: Game,
        typed: String = "",
        refusal: Refusal? = null,
        letter: Char? = null,
        practice: Boolean = false,
        notebook: Map<Word, NotebookEntry> = emptyMap(),
        milestones: List<Milestone> = emptyList(),
        lessons: List<Lesson> = emptyList(),
        reviewsLeft: Int = 0,
        bridge: BridgeUi? = null,
        ladder: LadderUi? = null,
        ladderTip: Boolean = false,
    ): GameUiState {
        val alphabet = Alphabet.of(game.setup.language)
        return GameUiState.of(
            game = game,
            typed = typed.map { alphabet.letterOf(it)!! },
            refusal = refusal?.let { RefusalUi(it, letter, 1) },
            lexicon = Lexicon(files, game.setup.language),
            practice = practice,
            notebook = notebook,
            milestones = milestones,
            lessons = lessons,
            reviewsLeft = reviewsLeft,
            bridge = bridge,
            ladder = ladder,
            ladderTip = ladderTip,
        )
    }

    private val typedLetters = mutableListOf<Letter>()
    private var entered = 0

    private val hintsTaken = mutableListOf<HintKind>()
    private val toggled = mutableListOf<Int>()
    private val gridsOpened = mutableListOf<Long>()

    private var guideOpened = 0

    private fun draw(state: GameUiState, dark: Boolean = false, hintsOpen: Boolean = false) {
        compose.setContent {
            ThatsTheWordTheme(darkTheme = dark) {
                GameScreen(
                    state = state,
                    onBack = {},
                    onLetter = { typedLetters += it },
                    onDelete = {},
                    onEnter = { entered++ },
                    onShare = {},
                    onTakeHint = { hintsTaken += it },
                    onToggleNotebook = { toggled += it },
                    hintsOpenAtStart = hintsOpen,
                    onOpenGrid = { gridsOpened += it },
                    onGuide = { guideOpened++ },
                )
            }
        }
        compose.mainClock.advanceTimeBy(3_000)
    }

    @Test
    fun `a game being played reads row by row, and its keys type`() {
        draw(state(game(Language.ENGLISH, "train", "steam"), typed = "pl"))
        compose.onNodeWithContentDescription(
            "Row 1: S, absent; T, elsewhere; E, absent; A, elsewhere; M, absent",
        ).assertIsDisplayed()
        compose.onNodeWithContentDescription("Row 2 of 6, typing: P L").assertIsDisplayed()
        // The marks' key under the grid, while the game is played.
        compose.onNodeWithText("Right place").assertIsDisplayed()
        compose.onNodeWithText("Elsewhere").assertIsDisplayed()
        compose.onNodeWithText("Not in the word").assertIsDisplayed()
        compose.onNodeWithContentDescription("T, elsewhere").assertIsDisplayed()
        compose.onNodeWithContentDescription("S, absent").assertIsDisplayed()
        compose.onNodeWithContentDescription("Q").performClick()
        compose.onNodeWithContentDescription("Enter").performClick()
        assertThat(typedLetters.map { it.index }).containsExactly(16)
        assertThat(entered).isEqualTo(1)
        compose.assertAccessible()
        compose.writeScreenshot("game-playing")
    }

    @Test
    fun `a word refused is said above the keyboard`() {
        draw(state(game(Language.ENGLISH, "train", "steam"), typed = "qwxyz", refusal = Refusal.NotAWord))
        compose.onNodeWithText("Not in the list.").assertIsDisplayed()
        compose.writeScreenshot("game-refused")
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `Hard's refusal names the position, in Italian`() {
        val game = game(Language.ITALIAN, "pasta", "salto", hard = true)
        draw(state(game, typed = "torta", refusal = Refusal.MustBeAt(1, Letter(0)), letter = 'A'))
        compose.onNodeWithText("La seconda lettera dev’essere A.").assertIsDisplayed()
        compose.onNodeWithContentDescription("Italiano · #9 · difficile", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Al posto giusto").assertIsDisplayed()
        compose.onNodeWithContentDescription(
            "Riga 1: S, altrove; A, al posto giusto; L, assente; T, al posto giusto; O, assente",
        )
            .assertIsDisplayed()
        compose.writeScreenshot("game-hard-it")
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `a word found says its name and is written with its accents`() {
        draw(state(game(Language.ITALIAN, "citta", "torta", "citta")))
        compose.onNodeWithText("Ecco la parola.").assertExists()
        compose.onNodeWithText("città").assertExists()
        compose.onNodeWithText("Trovata in 2 tentativi su 6.").assertExists()
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-won-it")
    }

    @Test
    fun `a day replayed as practice says so, offers it again and shares nothing`() {
        draw(state(game(Language.ENGLISH, "train", "steam", "train"), practice = true))
        compose.onNodeWithContentDescription("English · #9 · practice", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Practice: the day keeps its first result.").assertExists()
        compose.onNodeWithText("Play it again, as practice").assertExists()
        compose.onNodeWithText("Share the result").assertDoesNotExist()
        compose.onNodeWithText("Right place").assertDoesNotExist()
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-practice")
    }

    @Test
    @Config(qualifiers = "es-rES-w411dp-h891dp-xxhdpi")
    fun `a free word found offers another, in Spanish`() {
        val alphabet = Alphabet.of(Language.SPANISH)
        var game = Game.start(
            GameSetup(
                language = Language.SPANISH,
                mode = GameMode.Free(com.callbackdev.thatstheword.core.model.Level.BASE),
                solution = alphabet.parse("arbol")!!,
                interfaceLanguage = Language.SPANISH,
            ),
        )
        game = (game.submit(alphabet.parse("arbol")!!, anyWord) as Submission.Accepted).game
        draw(state(game))
        compose.onNodeWithText("Otra palabra").assertExists()
        compose.onNodeWithText("Compartir el resultado").assertExists()
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-free-es")
    }

    /** A Translate word (PLANNING.md §4.10) in [language], for a player speaking [ui], played to [guesses]. */
    private fun translate(language: Language, solution: String, vararg guesses: String, ui: Language): Game {
        val alphabet = Alphabet.of(language)
        var game = Game.start(
            GameSetup(
                language = language,
                mode = GameMode.Translate(com.callbackdev.thatstheword.core.model.Level.BASE),
                solution = alphabet.parse(solution)!!,
                attempts = GameSetup.TRANSLATE_ATTEMPTS,
                interfaceLanguage = ui,
            ),
        )
        for (guess in guesses) game = (game.submit(alphabet.parse(guess)!!, anyWord) as Submission.Accepted).game
        return game
    }

    @Test
    fun `Translate shows the word to find above four rows, and no hints`() {
        draw(state(translate(Language.ITALIAN, "cuore", "fiore", ui = Language.ENGLISH), typed = "cu"))
        compose.onNodeWithText("Find it in Italian").assertIsDisplayed()
        compose.onNodeWithText("heart", substring = true).assertIsDisplayed()
        compose.onNodeWithContentDescription("Italian", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Translate").assertIsDisplayed()
        compose.onNodeWithContentDescription("Row 2 of 4, typing: C U").assertIsDisplayed()
        compose.onNodeWithTag(GameTags.HINTS).assertDoesNotExist()
        compose.assertAccessible()
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-translate")
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `a Translate word found keeps the word asked, and offers another, in Italian`() {
        draw(state(translate(Language.SPANISH, "arbol", "rubio", "arbol", ui = Language.ITALIAN)))
        compose.onNodeWithText("Trovala in spagnolo").assertExists()
        compose.onNodeWithTag(GameTags.PROMPT).assertExists()
        compose.onNodeWithText("Trovata in 2 tentativi su 4.").assertExists()
        compose.onNodeWithTag(GameTags.NEXT).assertExists()
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-translate-won-it")
    }

    @Test
    @Config(qualifiers = "es-rES-w411dp-h891dp-xxhdpi", fontScale = 2f)
    fun `Translate at twice the text size, in Spanish`() {
        draw(state(translate(Language.ENGLISH, "heart", "earth", ui = Language.SPANISH)))
        compose.onNodeWithText("Encuéntrala en inglés").assertExists()
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-translate-large-text-es")
    }

    /** A review (PLANNING.md §4.11) of [solution] in [language], for a player speaking [ui], played to [guesses]. */
    private fun review(language: Language, solution: String, vararg guesses: String, ui: Language): Game {
        val alphabet = Alphabet.of(language)
        var game = Game.start(
            GameSetup(
                language = language,
                mode = GameMode.Review,
                solution = alphabet.parse(solution)!!,
                attempts = GameSetup.TRANSLATE_ATTEMPTS,
                interfaceLanguage = ui,
            ),
        )
        for (guess in guesses) game = (game.submit(alphabet.parse(guess)!!, anyWord) as Submission.Accepted).game
        return game
    }

    @Test
    fun `a review shows the word's translations and meaning above four rows, and no hints`() {
        draw(state(review(Language.ITALIAN, "cuore", "fiore", ui = Language.ENGLISH)))
        compose.onNodeWithText("Review").assertIsDisplayed()
        compose.onNodeWithText("Find it in Italian").assertIsDisplayed()
        compose.onNodeWithText("heart", substring = true).assertIsDisplayed()
        compose.onNodeWithTag(GameTags.HINTS).assertDoesNotExist()
        compose.onNodeWithContentDescription("Row 2 of 4: type a word").assertExists()
        compose.assertAccessible()
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-review")
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `a review found offers the next while words are due, and nothing to share, in Italian`() {
        draw(state(review(Language.SPANISH, "arbol", "arbol", ui = Language.ITALIAN), reviewsLeft = 3))
        compose.onNodeWithText("La prossima da ripassare").assertExists()
        compose.onNodeWithText("Condividi il risultato").assertDoesNotExist()
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-review-won-it")
    }

    @Test
    fun `the last review of the day offers nothing next`() {
        draw(state(review(Language.ITALIAN, "cuore", "cuore", ui = Language.ENGLISH), reviewsLeft = 0))
        compose.onNodeWithTag(GameTags.NEXT).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "es-rES-w411dp-h891dp-xxhdpi", fontScale = 2f)
    fun `a review at twice the text size, in Spanish`() {
        draw(state(review(Language.ENGLISH, "heart", "earth", ui = Language.SPANISH)))
        compose.onNodeWithText("Repaso").assertExists()
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-review-large-text-es")
    }

    /** A Bridge's grid in [language] of [solution], played to [guesses], for a player speaking [ui]. */
    private fun grid(
        language: Language,
        solution: String,
        vararg guesses: String,
        ui: Language = Language.ENGLISH,
    ): Game {
        val alphabet = Alphabet.of(language)
        var game = Game.start(
            GameSetup(
                language = language,
                mode = GameMode.Bridge,
                solution = alphabet.parse(solution)!!,
                interfaceLanguage = ui,
            ),
        )
        for (guess in guesses) game = (game.submit(alphabet.parse(guess)!!, anyWord) as Submission.Accepted).game
        return game
    }

    private fun bridgeOf(shown: Long, vararg grids: Game): BridgeUi = BridgeUi.of(
        shown,
        grids.mapIndexed { i, game -> (i + 1L) to game },
    ) { game -> Lexicon(files, game.setup.language, game.setup.length).forms.solutionDisplay(game.setup.solution) }

    @Test
    fun `a Bridge's grid shows its grids, a touch away, and the words already found`() {
        val italian = grid(Language.ITALIAN, "zio", "zio")
        val english = grid(Language.ENGLISH, "uncle", "under")
        val spanish = grid(Language.SPANISH, "tio")
        val bridge = bridgeOf(2, italian, english, spanish)
        draw(state(english, typed = "un", bridge = bridge))
        compose.onNodeWithText("Bridge").assertIsDisplayed()
        compose.onNodeWithText("Words found: 1 of 3.").assertIsDisplayed()
        compose.onNodeWithText("Italian: zio").assertIsDisplayed()
        compose.onNodeWithContentDescription("Row 2 of 6, typing: U N").assertIsDisplayed()
        compose.onNodeWithTag(GameTags.HINTS).assertDoesNotExist()
        compose.onNodeWithTag(GameTags.bridgeGrid(Language.SPANISH)).performClick()
        assertThat(gridsOpened).containsExactly(3L)
        compose.assertAccessible()
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-bridge")
    }

    @Test
    fun `a grid found while others are left says no meaning yet, and offers the next`() {
        val italian = grid(Language.ITALIAN, "zio", "zio")
        val english = grid(Language.ENGLISH, "uncle")
        draw(state(italian, bridge = bridgeOf(1, italian, english)))
        compose.onNodeWithText("The next word").assertExists()
        compose.onNodeWithTag(GameTags.MEANING).assertDoesNotExist()
        compose.onNodeWithText("Share the result").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `a Bridge over explains its word and offers another, in Italian`() {
        val italian = grid(Language.ITALIAN, "zio", "zio", ui = Language.ITALIAN)
        val english = grid(Language.ENGLISH, "uncle", "under", "uncle", ui = Language.ITALIAN)
        val spanish = grid(
            Language.SPANISH, "tio", "rio", "mio", "pio", "lio", "dio", "fio", ui = Language.ITALIAN,
        )
        draw(state(english, bridge = bridgeOf(2, italian, english, spanish)))
        compose.onNodeWithText("Parole trovate: 2 su 3.").assertExists()
        compose.onNodeWithText("Spagnolo, sfuggita: tío").assertExists()
        compose.onNodeWithText("Un altro ponte").assertExists()
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-bridge-over-it")
    }

    @Test
    @Config(qualifiers = "es-rES-w411dp-h891dp-xxhdpi", fontScale = 2f)
    fun `a Bridge at twice the text size, in Spanish`() {
        val italian = grid(Language.ITALIAN, "gatto", "gatto", ui = Language.SPANISH)
        val english = grid(Language.ENGLISH, "cat", "car", ui = Language.SPANISH)
        val spanish = grid(Language.SPANISH, "gato", ui = Language.SPANISH)
        draw(state(spanish, bridge = bridgeOf(3, italian, english, spanish)))
        compose.onNodeWithText("Puente").assertExists()
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-bridge-large-text-es")
    }

    /**
     * A Ladder's rung in [language] on [solution]: [attempts] from the pool, the word before
     * [given] as its first row, played to [guesses].
     */
    private fun rung(
        language: Language,
        solution: String,
        given: String?,
        attempts: Int,
        vararg guesses: String,
        ui: Language = language,
    ): Game {
        val alphabet = Alphabet.of(language)
        val word = alphabet.parse(solution)!!
        return guesses.fold(
            Game.start(
                GameSetup(
                    language = language,
                    mode = GameMode.Ladder(com.callbackdev.thatstheword.core.model.Level.INTERMEDIATE),
                    solution = word,
                    attempts = attempts,
                    given = given?.let { alphabet.parse(it)!! },
                    interfaceLanguage = ui,
                    hintKinds = Lexicon(files, language).hintKinds(word, ui),
                ),
            ),
        ) { game, guess -> (game.submit(alphabet.parse(guess)!!, anyWord) as Submission.Accepted).game }
    }

    /** The ladder of its [rungs] in order, the last shown. */
    private fun ladderOf(vararg rungs: Game): LadderUi =
        checkNotNull(LadderUi.of(rungs.size.toLong(), rungs.mapIndexed { i, rung -> (i + 1L) to rung }, rungs.last()))

    @Test
    fun `a ladder's first rung shows its steps and its pool, and no row given`() {
        val first = rung(Language.ENGLISH, "crane", null, 18, "slate")
        val state = state(first, typed = "tr", ladder = ladderOf(first))
        assertThat(state.gridRows).isEqualTo(6)
        draw(state)
        compose.onNodeWithText("Ladder").assertIsDisplayed()
        compose.onNodeWithText("Rung 1 of 5").assertIsDisplayed()
        compose.onNodeWithText("17 attempts left").assertIsDisplayed()
        compose.onNodeWithTag(GameTags.GIVEN).assertDoesNotExist()
        compose.onNodeWithContentDescription("Row 2 of 18, typing: T R").assertIsDisplayed()
        compose.onNodeWithTag(GameTags.MARKS_KEY).assertIsDisplayed()
        compose.assertAccessible()
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-ladder")
    }

    @Test
    fun `a rung after the first starts from the word found, the line said under the grid`() {
        val first = rung(Language.ENGLISH, "crane", null, 18, "slate", "crane")
        val second = rung(Language.ENGLISH, "react", "crane", 16)
        val state = state(second, ladder = ladderOf(first, second), ladderTip = true)
        // The row given and five rows: a grid's six.
        assertThat(state.gridRows).isEqualTo(5)
        draw(state)
        compose.onNodeWithText("Rung 2 of 5").assertIsDisplayed()
        compose.onNodeWithText("16 attempts left").assertIsDisplayed()
        compose.onNodeWithContentDescription(
            "Given, from the word before: C, elsewhere; R, elsewhere; A, right place; N, absent; E, elsewhere",
        ).assertIsDisplayed()
        compose.onNodeWithTag(GameTags.LADDER_TIP).assertIsDisplayed()
        compose.onNodeWithTag(GameTags.MARKS_KEY).assertDoesNotExist()
        compose.onNodeWithContentDescription("Row 1 of 16: type a word").assertIsDisplayed()
        compose.assertAccessible()
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-ladder-given")
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `a rung given its row, in Italian`() {
        val first = rung(Language.ITALIAN, "carte", null, 18, "porte", "carte")
        val second = rung(Language.ITALIAN, "cuore", "carte", 16, "torre")
        draw(state(second, ladder = ladderOf(first, second), ladderTip = true))
        compose.onNodeWithText("Gradino 2 di 5").assertIsDisplayed()
        compose.onNodeWithText("Restano 15 tentativi").assertIsDisplayed()
        compose.onNodeWithText("La parola trovata è la prima riga di questa. Non costa tentativi.").assertIsDisplayed()
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-ladder-given-it")
    }

    @Test
    @Config(qualifiers = "es-rES-w411dp-h891dp-xxhdpi", fontScale = 2f)
    fun `a rung given its row at twice the text size, in Spanish`() {
        val first = rung(Language.SPANISH, "carta", null, 18, "nubes", "carta")
        val second = rung(Language.SPANISH, "arbol", "carta", 16)
        draw(state(second, ladder = ladderOf(first, second), ladderTip = true))
        compose.onNodeWithText("Peldaño 2 de 5").assertExists()
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-ladder-given-large-text-es")
    }

    @Test
    fun `a rung that needs more rows grows its grid, the row typed in sight`() {
        val first =
            rung(Language.ENGLISH, "crane", null, 18, "slate", "plate", "train", "steam", "plant", "brain", "grain")
        val state = state(first, typed = "c", ladder = ladderOf(first))
        assertThat(state.gridRows).isEqualTo(8)
        draw(state)
        compose.onNodeWithContentDescription("Row 8 of 18, typing: C").assertIsDisplayed()
        compose.writeScreenshot("game-ladder-long")
    }

    @Test
    fun `a rung found below the top offers the next, and nothing to share`() {
        val first = rung(Language.ENGLISH, "crane", null, 18, "slate", "crane")
        val second = rung(Language.ENGLISH, "react", "crane", 16, "trace", "react")
        draw(state(second, ladder = ladderOf(first, second)))
        compose.onNodeWithText("That’s the word.").assertExists()
        compose.onNodeWithText("Rung 2 of 5 climbed. 14 attempts left.").assertExists()
        compose.onNodeWithText("The next rung").assertExists()
        compose.onNodeWithText("Share the result").assertDoesNotExist()
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-ladder-climbed")
    }

    @Test
    fun `a ladder climbed to the top says so, shares and offers another`() {
        val words = listOf("crane", "react", "trace", "train", "plant")
        var attempts = 18
        val rungs = words.mapIndexed { i, word ->
            val guesses = if (i % 2 == 0) arrayOf("steam", word) else arrayOf(word)
            rung(Language.ENGLISH, word, words.getOrNull(i - 1), attempts, *guesses).also { attempts = it.attemptsLeft }
        }
        draw(state(rungs.last(), ladder = ladderOf(*rungs.toTypedArray())))
        compose.onNodeWithText("The ladder is climbed, with 10 attempts to spare.").assertExists()
        compose.onNodeWithText("Another ladder").assertExists()
        compose.onNodeWithText("Share the result").assertExists()
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-ladder-top")
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `a ladder that ends on a word not found says the words it found, in Italian`() {
        val first = rung(Language.ITALIAN, "carte", null, 18, "porte", "torre", "carte")
        val second = rung(Language.ITALIAN, "cuore", "carte", 15, "torre", "cuore")
        val third = rung(Language.ITALIAN, "porte", "cuore", 13, "carte", "torre")
            .let { game ->
                (1..11).fold(game) { g, _ ->
                    (g.submit(Alphabet.of(Language.ITALIAN).parse("torre")!!, anyWord) as Submission.Accepted).game
                }
            }
        draw(state(third, ladder = ladderOf(first, second, third)))
        compose.onNodeWithText("La scala finisce qui: 2 parole trovate su 5.").assertExists()
        compose.onNodeWithText("Un’altra scala").assertExists()
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-ladder-over-it")
    }

    @Test
    fun `a ladder past its start is asked about before it is left`() {
        val first = rung(Language.ENGLISH, "crane", null, 18, "slate", "crane")
        val second = rung(Language.ENGLISH, "react", "crane", 16)
        drawAsking(second, {}, {}, ladder = ladderOf(first, second))
        compose.onNodeWithText("Leave this ladder?").assertIsDisplayed()
        compose.writeScreenshot("game-leave-ladder")
    }

    @Test
    fun `a word not found shows it`() {
        draw(state(game(Language.ENGLISH, "train", "steam", "plant", "brain", "grain", "drain", "crane")))
        compose.onNodeWithText("Not this time.").assertExists()
        compose.onNodeWithText("All 6 attempts used.").assertExists()
        compose.onNodeWithText("train").assertExists()
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-lost")
    }

    @Test
    fun `a free word left for another shows it, and offers another`() {
        val alphabet = Alphabet.of(Language.ENGLISH)
        var game = Game.start(
            GameSetup(
                language = Language.ENGLISH,
                mode = GameMode.Free(com.callbackdev.thatstheword.core.model.Level.ADVANCED),
                solution = alphabet.parse("train")!!,
                interfaceLanguage = Language.ENGLISH,
            ),
        )
        game = (game.submit(alphabet.parse("steam")!!, anyWord) as Submission.Accepted).game
        game = (game.submit(alphabet.parse("plant")!!, anyWord) as Submission.Accepted).game
        draw(state(game.concede()))
        compose.onNodeWithText("Not this time.").assertExists()
        compose.onNodeWithText("Left after 2 attempts of 6.").assertExists()
        compose.onNodeWithText("Another word").assertExists()
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-left")
    }

    private fun freeUnderWay(language: Language, solution: String, vararg guesses: String): Game {
        val alphabet = Alphabet.of(language)
        return guesses.fold(
            Game.start(
                GameSetup(
                    language = language,
                    mode = GameMode.Free(com.callbackdev.thatstheword.core.model.Level.ADVANCED),
                    solution = alphabet.parse(solution)!!,
                    interfaceLanguage = language,
                ),
            ),
        ) { game, guess -> (game.submit(alphabet.parse(guess)!!, anyWord) as Submission.Accepted).game }
    }

    private fun drawAsking(game: Game, onLeave: () -> Unit, onKeep: () -> Unit, ladder: LadderUi? = null) {
        compose.setContent {
            ThatsTheWordTheme {
                GameScreen(
                    state = state(game, ladder = ladder),
                    onBack = {},
                    onLetter = {},
                    onDelete = {},
                    onEnter = {},
                    onShare = {},
                    askToLeave = true,
                    onLeave = onLeave,
                    onKeep = onKeep,
                )
            }
        }
        compose.mainClock.advanceTimeBy(3_000)
    }

    @Test
    fun `a free word tried is asked about over its rows, and kept or left`() {
        var left = 0
        var kept = 0
        drawAsking(freeUnderWay(Language.ENGLISH, "train", "steam", "plant"), { left++ }, { kept++ })
        compose.onNodeWithTag(GameTags.LEAVE_DIALOG).assertIsDisplayed()
        compose.onNodeWithText("Leave this word?").assertIsDisplayed()
        compose.writeScreenshot("game-leave")
        compose.onNodeWithTag(GameTags.LEAVE_NO).performClick()
        assertThat(kept).isEqualTo(1)
        compose.onNodeWithTag(GameTags.LEAVE_YES).performClick()
        assertThat(left).isEqualTo(1)
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `the question in Italian`() {
        drawAsking(freeUnderWay(Language.ITALIAN, "cuore", "carte", "porte"), {}, {})
        compose.onNodeWithText("Lasciare questa parola?").assertIsDisplayed()
        compose.writeScreenshot("game-leave-it")
    }

    @Test
    @Config(qualifiers = "es-rES-w411dp-h891dp-xxhdpi")
    fun `the question in Spanish`() {
        drawAsking(freeUnderWay(Language.SPANISH, "arbol", "nubes", "carta"), {}, {})
        compose.onNodeWithText("¿Dejar esta palabra?").assertIsDisplayed()
        compose.writeScreenshot("game-leave-es")
    }

    @Test
    fun `a word that ended meanwhile is not asked about`() {
        drawAsking(freeUnderWay(Language.ENGLISH, "train", "steam", "train"), {}, {})
        compose.onNodeWithTag(GameTags.LEAVE_DIALOG).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "es-rES-w411dp-h891dp-xxhdpi")
    fun `the Spanish keyboard has its Ñ`() {
        draw(state(game(Language.SPANISH, "arbol", "nubes")))
        compose.onNodeWithContentDescription("Ñ").assertIsDisplayed()
        compose.onNodeWithContentDescription("Enviar").assertIsDisplayed()
        compose.onNodeWithContentDescription("Fila 1: N, no está; U, no está; B, en su sitio; E, no está; S, no está")
            .assertIsDisplayed()
        compose.assertAccessible()
        compose.writeScreenshot("game-es")
    }

    @Test
    fun `dark`() {
        draw(state(game(Language.ENGLISH, "train", "steam", "brain"), typed = "t"), dark = true)
        compose.assertAccessible()
        compose.writeScreenshot("game-dark")
    }

    @Test
    fun `a word found while the page is open is played, then the card rises`() {
        val playing = game(Language.ENGLISH, "train", "steam")
        var state by mutableStateOf(state(playing, typed = "train"))
        compose.setContent {
            ThatsTheWordTheme {
                GameScreen(state = state, onBack = {}, onLetter = {}, onDelete = {}, onEnter = {}, onShare = {})
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithContentDescription("Enter").assertIsDisplayed()
        val won = (playing.submit(Alphabet.of(Language.ENGLISH).parse("train")!!, anyWord) as Submission.Accepted).game
        compose.mainClock.autoAdvance = false
        state = state(won)
        compose.mainClock.advanceTimeBy(300)
        compose.writeScreenshot("game-revealing")
        compose.mainClock.autoAdvance = true
        // The row's sentence for TalkBack, and the same sentence announced once the reveal ends.
        compose.onAllNodesWithContentDescription(
            "Row 2: T, right place; R, right place; A, right place; I, right place; N, right place",
        ).assertCountEquals(2)
        compose.mainClock.advanceTimeBy(3_000)
        compose.onNodeWithTag(GameTags.END_CARD).assertExists()
        compose.onNodeWithContentDescription("Enter").assertDoesNotExist()
        compose.writeScreenshot("game-found-here")
    }

    @Test
    @Config(qualifiers = "en-rGB-w360dp-h640dp-xhdpi")
    fun `on a small phone`() {
        draw(state(game(Language.ENGLISH, "train", "steam", "brain"), typed = "gr"))
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-small")
    }

    @Test
    @Config(qualifiers = "en-rGB-w411dp-h891dp-xxhdpi", fontScale = 2f)
    fun `at twice the text size`() {
        draw(state(game(Language.ENGLISH, "train", "steam", "brain"), typed = "gr", refusal = Refusal.TooShort))
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-large-text")
    }

    @Test
    @Config(qualifiers = "en-rGB-w411dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the end at twice the text size`() {
        draw(state(game(Language.ENGLISH, "train", "steam", "train")))
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-won-large-text")
    }

    @Test
    @Config(qualifiers = "en-rGB-w841dp-h701dp-xxhdpi")
    fun `on an open foldable`() {
        draw(state(game(Language.ENGLISH, "train", "steam", "brain"), typed = "gr"))
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-foldable")
    }

    /** An Italian word, played with the interface in English: the hints are there. */
    private fun foreign(vararg guesses: String) = game(Language.ITALIAN, "citta", *guesses, ui = Language.ENGLISH)

    @Test
    fun `the hints open in the keyboard's place, their cost said, and a touch takes one`() {
        draw(state(foreign("torta")))
        compose.onNodeWithContentDescription("Hints").assertIsDisplayed().performClick()
        compose.onNodeWithTag(GameTags.HINTS_PANEL).assertIsDisplayed()
        compose.onNodeWithText("Each costs an attempt: a row of the grid is spent.").assertIsDisplayed()
        compose.onNodeWithContentDescription("Q").assertDoesNotExist()
        compose.assertAccessible()
        compose.writeScreenshot("game-hints")
        compose.onNodeWithTag(GameTags.hint(HintKind.LETTER)).performClick()
        assertThat(hintsTaken).containsExactly(HintKind.LETTER)
        // The keyboard is back, the hint taken.
        compose.onNodeWithContentDescription("Q").assertIsDisplayed()
    }

    @Test
    fun `a game in the interface's own language has no hints`() {
        draw(state(game(Language.ENGLISH, "train", "steam")))
        compose.onNodeWithContentDescription("Hints").assertDoesNotExist()
    }

    @Test
    fun `the hints taken are drawn in the rows they spent, the last first`() {
        val game = foreign("torta").takeHint(HintKind.TRANSLATION).takeHint(HintKind.LETTER)
        val state = state(game)
        assertThat(state.takenHints.map { it.kind }).containsExactly(HintKind.TRANSLATION, HintKind.LETTER).inOrder()
        draw(state)
        val translation = state.takenHints.first().text
        assertThat(translation).isNotEmpty()
        compose.onNodeWithContentDescription("Row 6, spent on a hint. Translation: $translation").assertIsDisplayed()
        compose.onNodeWithContentDescription("Row 5, spent on a hint: the first letter is C.").assertIsDisplayed()
        // The row to type says where the player stands, even with nothing typed yet.
        compose.onNodeWithContentDescription("Row 2 of 6: type a word").assertIsDisplayed()
        compose.assertAccessible()
        compose.writeScreenshot("game-hints-taken")
    }

    @Test
    fun `with one attempt left the hints say why they cannot be taken`() {
        draw(state(foreign("torta", "pasta", "salto", "porta", "tetto")), hintsOpen = true)
        compose.onNodeWithTag(GameTags.hint(HintKind.TRANSLATION)).assertIsNotEnabled()
        compose.onAllNodesWithText("Not on the last attempt").assertCountEquals(3)
        compose.writeScreenshot("game-hints-last")
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the hints at twice the text size, in Italian`() {
        draw(state(game(Language.SPANISH, "arbol", "nubes", ui = Language.ITALIAN)), hintsOpen = true)
        compose.onNodeWithText("Torna alla tastiera").assertExists()
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-hints-large-text-it")
    }

    @Test
    fun `the end explains the words, offers the notebook and says a milestone`() {
        val alphabet = Alphabet.of(Language.ITALIAN)
        val torta = alphabet.parse("torta")!!
        val done = state(
            foreign("torta", "pasta", "citta"),
            notebook = mapOf(
                alphabet.parse("citta")!! to entry(alphabet.parse("citta")!!, savedByHand = false),
                torta to entry(torta, savedByHand = true),
            ),
            milestones = listOf(Milestone.FIRST_FOREIGN_WIN),
        )
        draw(done)
        compose.onNodeWithText("città").assertExists()
        compose.onNodeWithTag(GameTags.MEANING).assertExists()
        compose.onNodeWithText("Kept in your notebook.").assertExists()
        compose.onNodeWithText("Your first word found in another language.").assertExists()
        compose.onNodeWithContentDescription("Take torta out of the notebook").assertExists()
        compose.onNodeWithContentDescription("Add pasta to the notebook").performScrollTo().performClick()
        assertThat(toggled).containsExactly(1)
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-won-meanings")
    }

    @Test
    @Config(qualifiers = "es-rES-w411dp-h891dp-xxhdpi")
    fun `the end in the game's own language gives the definitions, in Spanish`() {
        draw(state(game(Language.SPANISH, "arbol", "nubes", "arbol")))
        compose.onNodeWithText("árbol").assertExists()
        compose.onNodeWithContentDescription("Añade nubes al cuaderno").assertExists()
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-won-meanings-es")
    }

    @Test
    @Config(qualifiers = "en-rGB-w411dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the meanings at twice the text size`() {
        draw(state(foreign("torta", "pasta", "citta"), milestones = listOf(Milestone.HUNDRED_WORDS)))
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-won-meanings-large-text")
    }

    private fun entry(word: Word, savedByHand: Boolean) = NotebookEntry(
        language = Language.ITALIAN,
        word = word,
        firstMet = LocalDate.of(2026, 11, 20),
        lastMet = LocalDate.of(2026, 11, 20),
        timesMet = 1,
        solved = if (savedByHand) 0 else 1,
        missed = 0,
        withHints = 0,
        savedByHand = savedByHand,
    )

    @Test
    fun `the guided game asks for its first word under the grid, in place of the key`() {
        draw(state(guided(Language.ENGLISH), lessons = listOf(Lesson.FIRST_GUESS)))
        compose.onNodeWithText("First game", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag(GameTags.COACH).assertExists()
        compose.onNodeWithContentDescription(
            "Find the hidden word in 6 attempts. Start with any word of 5 letters.",
        ).assertIsDisplayed()
        compose.onNodeWithText("Right place").assertDoesNotExist()
        compose.assertAccessible()
        compose.writeScreenshot("game-guided-start")
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `a guided row says each new mark beside its tile, in Italian`() {
        // RUOTA against CUORE: U and O in their places, R elsewhere, T and A absent.
        val game = guided(Language.ITALIAN, "ruota")
        draw(state(game, lessons = listOf(Lesson.RIGHT_PLACE, Lesson.ELSEWHERE, Lesson.ABSENT)))
        compose.onNodeWithText("Quadrata, in inchiostro: la lettera è al suo posto.", useUnmergedTree = true)
            .assertIsDisplayed()
        compose.onNodeWithText("Tonda, in ambra: è nella parola, ma altrove.", useUnmergedTree = true)
            .assertIsDisplayed()
        compose.onNodeWithText("Affondata: la lettera non è nella parola.", useUnmergedTree = true)
            .assertIsDisplayed()
        compose.assertAccessible()
        compose.writeScreenshot("game-guided-marks-it")
    }

    @Test
    fun `with nothing new to say, the guided game shows the key of the marks`() {
        draw(state(guided(Language.ENGLISH, "pious", "lymph")))
        compose.onNodeWithTag(GameTags.COACH).assertDoesNotExist()
        compose.onNodeWithText("Right place").assertIsDisplayed()
    }

    @Test
    fun `a foreign guided game points at the hints`() {
        draw(state(guided(Language.SPANISH, "playa", "mundo", ui = Language.ENGLISH), lessons = listOf(Lesson.HINTS)))
        compose.onNodeWithContentDescription("Stuck? The bulb above gives a hint, for one attempt.").assertIsDisplayed()
        compose.onNodeWithTag(GameTags.HINTS).assertIsDisplayed()
        compose.assertAccessible()
        compose.writeScreenshot("game-guided-hints")
    }

    @Test
    fun `only the guided game's end offers the guide`() {
        draw(state(game(Language.ENGLISH, "train", "train")))
        compose.onNodeWithTag(GameTags.GUIDE).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "es-rES-w411dp-h891dp-xxhdpi")
    fun `the guided game ends with the game itself, nothing to share, in Spanish`() {
        draw(state(guided(Language.SPANISH, "mundo", "amigo")))
        compose.onNodeWithText("Esa es la palabra.").assertExists()
        compose.onNodeWithTag(GameTags.LESSON_DONE).assertExists()
        compose.onNodeWithText("Eso es todo. Una palabra nueva cada día, en cada idioma.").assertExists()
        compose.onNodeWithText("Empezar a jugar").assertExists()
        compose.onNodeWithText("Compartir el resultado").assertDoesNotExist()
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-guided-end-es")
        // The first run's last word: the guide, quiet, under the way into the game.
        compose.onNodeWithText("Lee la guía").performScrollTo().performClick()
        assertThat(guideOpened).isEqualTo(1)
    }
}
