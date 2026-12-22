package com.callbackdev.thatstheword.feature.game

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.thatstheword.core.designsystem.theme.ScreenMargin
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
import com.callbackdev.thatstheword.core.model.Level
import com.callbackdev.thatstheword.core.model.Milestone
import com.callbackdev.thatstheword.core.model.NotebookEntry
import com.callbackdev.thatstheword.core.model.Word
import com.callbackdev.thatstheword.core.testing.assertAccessible
import com.callbackdev.thatstheword.core.testing.walkPage
import com.callbackdev.thatstheword.core.testing.writeScreenshot
import com.callbackdev.thatstheword.core.words.AssetWordFiles
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import kotlin.math.roundToInt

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
        letters: Set<Int>? = null,
    ): GameUiState {
        val alphabet = Alphabet.of(game.setup.language)
        return GameUiState.of(
            game = game,
            typed = typed.map { alphabet.letterOf(it)!! },
            refusal = refusal?.let { RefusalUi(it, letter, 1) },
            lexicon = Lexicon(files, game.setup.language, game.setup.length),
            practice = practice,
            notebook = notebook,
            milestones = milestones,
            lessons = lessons,
            reviewsLeft = reviewsLeft,
            bridge = bridge,
            ladder = ladder,
            ladderTip = ladderTip,
            letters = letters,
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

    @Test
    @Config(qualifiers = "en-rGB-w360dp-h760dp-xhdpi")
    fun `a Translate word of seven letters says its length first, as a free word does, on its four rows`() {
        val new = state(translate(Language.ITALIAN, "mattina", ui = Language.ENGLISH), letters = everyLength)
        assertThat(new.opens).isTrue()
        drawStill({ new })
        val first = "Row 1 of 4: type a word"
        // TalkBack has the shape with the title from the first instant; the eye waits for the page.
        compose.onNodeWithContentDescription("Translate. A word of seven letters. Four attempts.").assertExists()
        compose.mainClock.advanceTimeBy(OPENING_WAIT_MILLIS - 20)
        assertThat(tilesDrawn(first, 0, 7)).doesNotContain(true)
        compose.mainClock.advanceTimeBy(285)
        assertThat(tilesDrawn(first, 0, 7)).containsExactly(true, true, true, true, false, false, false).inOrder()
        assertThat(tilesDrawn(first, 1, 7)).doesNotContain(true)
        compose.mainClock.autoAdvance = true
        compose.mainClock.advanceTimeBy(3_000)
        assertThat(tilesDrawn(first, 3, 7)).doesNotContain(false)
        // The word asked stands above the grid as it does at five letters, and the row is whole.
        compose.onNodeWithText("Find it in Italian").assertIsDisplayed()
        compose.onNodeWithText("morning", substring = true).assertIsDisplayed()
        assertRowOfSquares(first, 7)
        assertPageStill()
        compose.assertAccessible()
        compose.writeScreenshot("game-translate-seven")
    }

    @Test
    @Config(qualifiers = "it-rIT-w320dp-h640dp-xhdpi")
    fun `a Translate word of four letters on the narrowest phone, in Italian`() {
        val game = translate(Language.ENGLISH, "lake", "cake", ui = Language.ITALIAN)
        val four = state(game, typed = "la", letters = setOf(4, 5))
        // A word under way has said its length already; its title still says the grid's shape.
        assertThat(four.opens).isFalse()
        draw(four)
        compose.onNodeWithContentDescription("Traduci. Una parola di quattro lettere. Quattro tentativi.")
            .assertExists()
        compose.onNodeWithText("Trovala in inglese").assertIsDisplayed()
        compose.onNodeWithText("lago", substring = true).assertIsDisplayed()
        assertRowOfSquares(context.getString(R.string.row_typing, 2, 4, "L A"), 4)
        compose.assertAccessible()
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-translate-four-it")
    }

    @Test
    @Config(qualifiers = "es-rES-w320dp-h640dp-xhdpi", fontScale = 2f)
    fun `a Translate word of seven letters found, on the narrowest phone at twice the text size, in Spanish`() {
        val found = state(
            translate(Language.ENGLISH, "morning", "medical", "morning", ui = Language.SPANISH),
            letters = everyLength,
        )
        draw(found)
        compose.onNodeWithContentDescription("Traduce. Una palabra de siete letras. Cuatro intentos.").assertExists()
        compose.onNodeWithText("Encontrada en 2 intentos de 4.").assertExists()
        compose.assertAccessible()
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-translate-seven-large-text-es")
    }

    @Test
    fun `Translate at five letters alone says no shape and opens at rest, as it did`() {
        val five = state(translate(Language.ITALIAN, "cuore", ui = Language.ENGLISH), letters = setOf(5))
        assertThat(five.opens).isFalse()
        assertThat(five.shapeSaid).isFalse()
        // Before the letters were read for it, and for a page that has none: the same.
        assertThat(state(translate(Language.ITALIAN, "cuore", ui = Language.ENGLISH)).shapeSaid).isFalse()
        draw(five)
        compose.onNodeWithText("Translate").assertIsDisplayed()
        compose.onAllNodes(hasContentDescription("A word of", substring = true)).assertCountEquals(0)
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
        // The row's sentence for TalkBack; `GameTalkBackTest` hears it told once the reveal ends.
        compose.onAllNodesWithContentDescription(
            "Row 2: T, right place; R, right place; A, right place; I, right place; N, right place",
        ).assertCountEquals(1)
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

    @Test
    fun `a tile is as large as its room, and a long word's row never wider than its column`() {
        with(Density(2f)) {
            val room = 500.dp.roundToPx()
            // A phone 360dp wide: five letters at the largest, then what the column gives.
            assertThat(tileSize(360.dp.roundToPx(), room, 5, 6)).isEqualTo(56.dp)
            assertThat(tileSize(360.dp.roundToPx(), room, 6, 6)).isEqualTo(49.5.dp)
            assertThat(tileSize(360.dp.roundToPx(), room, 7, 6)).isEqualTo(41.5.dp)
            assertThat(tileSize(360.dp.roundToPx(), room, 8, 6)).isEqualTo(35.5.dp)
            assertThat(tileSize(320.dp.roundToPx(), room, 7, 6)).isEqualTo(36.dp)
            // Seven rows in the room they have: a tile and its gap less for each.
            assertThat(tileSize(360.dp.roundToPx(), 425.dp.roundToPx(), 4, 7)).isEqualTo(53.dp)
            // Too little room down: never under 44dp, and the page scrolls...
            assertThat(tileSize(360.dp.roundToPx(), 200.dp.roundToPx(), 5, 6)).isEqualTo(44.dp)
            // ...but a long word's row is the column's before it is anything else.
            assertThat(tileSize(320.dp.roundToPx(), 200.dp.roundToPx(), 8, 6)).isEqualTo(30.5.dp)
        }
        // Whatever the screen, a row is its tiles and their gaps as the layout rounds them, and
        // never a pixel wider than the column.
        for (density in listOf(1f, 1.5f, 2f, 2.625f, 2.75f, 3f, 3.5f)) {
            with(Density(density)) {
                for (width in 280..460) {
                    for (length in 3..8) {
                        val column = width.dp.roundToPx()
                        val tile = tileSize(column, 600.dp.roundToPx(), length, 6)
                        val row = tile.roundToPx() * length + TILE_GAP.roundToPx() * (length - 1)
                        assertWithMessage("$length letters, ${width}dp at density $density")
                            .that(row).isAtMost(column - ScreenMargin.roundToPx() * 2)
                    }
                }
            }
        }
    }

    /** A free word of any length (PLANNING.md §11 Phase 13) in [language], on [attempts], played to [guesses]. */
    private fun free(
        language: Language,
        solution: String,
        attempts: Int,
        vararg guesses: String,
        ui: Language = language,
    ): Game {
        val alphabet = Alphabet.of(language)
        val word = alphabet.parse(solution)!!
        var game = Game.start(
            GameSetup(
                language = language,
                mode = GameMode.Free(Level.BASE),
                solution = word,
                attempts = attempts,
                interfaceLanguage = ui,
                hintKinds = Lexicon(files, language, word.length).hintKinds(word, ui),
            ),
        )
        for (guess in guesses) game = (game.submit(alphabet.parse(guess)!!, anyWord) as Submission.Accepted).game
        return game
    }

    /**
     * The row TalkBack reads as [description] is [length] squares and their gaps: as tall as one
     * tile and as wide as all of them, so none gave its width to the others.
     */
    private fun assertRowOfSquares(description: String, length: Int) {
        val row = compose.onNodeWithContentDescription(description).fetchSemanticsNode().boundsInRoot
        val gap = with(compose.density) { TILE_GAP.roundToPx() }
        assertWithMessage("«$description»: $length tiles, each as wide as it is tall")
            .that(row.width).isEqualTo(row.height * length + gap * (length - 1))
    }

    /** The page has nothing to scroll: the grid, and what stands around it, fit above the keyboard. */
    private fun assertPageStill() {
        val page = compose.onNodeWithTag(GameTags.PAGE).fetchSemanticsNode()
        assertThat(page.config[SemanticsProperties.VerticalScrollAxisRange].maxValue()).isEqualTo(0f)
    }

    @Test
    @Config(qualifiers = "en-rGB-w360dp-h760dp-xhdpi")
    fun `a Bridge's word of eight letters is whole on a phone`() {
        val italian = grid(Language.ITALIAN, "montagna", "montagna")
        val english = grid(Language.ENGLISH, "mountain", "building")
        val spanish = grid(Language.SPANISH, "montaña")
        draw(state(english, typed = "moun", bridge = bridgeOf(2, italian, english, spanish)))
        assertRowOfSquares("Row 2 of 6, typing: M O U N", 8)
        compose.assertAccessible()
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-bridge-eight")
    }

    @Test
    @Config(qualifiers = "es-rES-w320dp-h640dp-xhdpi", fontScale = 2f)
    fun `a Bridge's long word on the narrowest phone at twice the text size, in Spanish`() {
        val italian = grid(Language.ITALIAN, "montagna", "medicina", ui = Language.SPANISH)
        val spanish = grid(Language.SPANISH, "montaña", ui = Language.SPANISH)
        draw(state(italian, typed = "mon", bridge = bridgeOf(1, italian, spanish)))
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-bridge-eight-large-text-es")
    }

    @Test
    @Config(qualifiers = "it-rIT-w320dp-h640dp-xhdpi")
    fun `a review's word of seven letters on the narrowest phone, in Italian`() {
        draw(state(review(Language.SPANISH, "montaña", "medalla", ui = Language.ITALIAN), typed = "mon"))
        assertRowOfSquares(context.getString(R.string.row_typing, 2, 4, "M O N"), 7)
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-review-seven-it")
    }

    @Test
    @Config(qualifiers = "en-rGB-w360dp-h760dp-xhdpi")
    fun `four letters on seven rows keep their room above the keyboard`() {
        draw(state(free(Language.ENGLISH, "lake", 7, "cake", "take"), typed = "ma"))
        assertRowOfSquares("Row 3 of 7, typing: M A", 4)
        assertPageStill()
        compose.assertAccessible()
        compose.writeScreenshot("game-four-letters")
    }

    @Test
    @Config(qualifiers = "en-rGB-w320dp-h640dp-xhdpi")
    fun `seven letters on six rows on the narrowest phone`() {
        draw(state(free(Language.ENGLISH, "morning", 6, "medical", "mention"), typed = "mor"))
        assertRowOfSquares("Row 3 of 6, typing: M O R", 7)
        compose.assertAccessible()
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-seven-letters-narrow")
    }

    @Test
    @Config(qualifiers = "en-rGB-w320dp-h560dp-xhdpi")
    fun `four letters' seventh row is whole on a short window, the page gone down to it`() {
        draw(state(free(Language.ENGLISH, "lake", 7, "cake", "take", "make", "bake", "wake", "fake"), typed = "la"))
        // The rows have more than the window's room here, so the page scrolls: to the row typed in.
        val page = compose.onNodeWithTag(GameTags.PAGE).fetchSemanticsNode()
        assertThat(page.config[SemanticsProperties.VerticalScrollAxisRange].maxValue()).isGreaterThan(0f)
        assertRowOfSquares("Row 7 of 7, typing: L A", 4)
        compose.writeScreenshot("game-four-letters-short")
    }

    @Test
    @Config(qualifiers = "en-rGB-w320dp-h560dp-xhdpi")
    fun `a hint taken on a short window is whole in its row, and the row typed in comes back with a letter`() {
        val playing = free(Language.ITALIAN, "casa", 7, "cosa", ui = Language.ENGLISH)
        var state by mutableStateOf(state(playing))
        compose.setContent {
            ThatsTheWordTheme {
                GameScreen(state = state, onBack = {}, onLetter = {}, onDelete = {}, onEnter = {}, onShare = {})
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
        assertRowOfSquares("Row 2 of 7: type a word", 4)
        // The first hint is drawn in the last row, under the window's edge until the page goes to it.
        val hinted = playing.takeHint(HintKind.LETTER)
        state = state(hinted)
        compose.mainClock.advanceTimeBy(1_000)
        val hint = compose.onNodeWithTag(GameTags.hintRow(HintKind.LETTER)).fetchSemanticsNode().boundsInRoot
        val gap = with(compose.density) { TILE_GAP.roundToPx() }
        assertThat(hint.width).isEqualTo(hint.height * 4 + gap * 3)
        compose.writeScreenshot("game-four-letters-short-hint")
        state = state(hinted, typed = "c")
        compose.mainClock.advanceTimeBy(1_000)
        assertRowOfSquares("Row 2 of 7, typing: C", 4)
    }

    private val everyLength = setOf(4, 5, 6, 7)

    /** The page of [state] drawn with the clock in the test's hand, so an opening is seen as it goes. */
    private fun drawStill(state: () -> GameUiState, reducedMotion: Boolean? = null) {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            ThatsTheWordTheme(reducedMotion = reducedMotion) {
                GameScreen(state = state(), onBack = {}, onLetter = {}, onDelete = {}, onEnter = {}, onShare = {})
            }
        }
    }

    /**
     * Which tiles of the grid's row [row] (0 its first) are drawn now, read from the page's picture:
     * a tile that has not arrived leaves the page's ground where it will stand. [first] is the first
     * row as TalkBack reads it, there from the first instant whatever the eye is shown.
     */
    private fun tilesDrawn(first: String, row: Int, length: Int): List<Boolean> {
        val bounds = compose.onNodeWithContentDescription(first).fetchSemanticsNode().boundsInRoot
        val pixels = compose.onRoot().captureToImage().toPixelMap()
        val tile = bounds.height.roundToInt()
        val step = tile + with(compose.density) { TILE_GAP.roundToPx() }
        val left = bounds.left.roundToInt()
        val middle = bounds.top.roundToInt() + row * step + tile / 2
        // The page's margin beside the row: the ground a tile is drawn on.
        val ground = pixels[left - 3, middle]
        return List(length) { i -> (0 until tile).any { x -> pixels[left + i * step + x, middle] != ground } }
    }

    @Test
    @Config(qualifiers = "en-rGB-w360dp-h760dp-xhdpi")
    fun `a new word of several lengths says its length first, a tile at a time, then its rows`() {
        val new = state(free(Language.ENGLISH, "morning", 6), letters = everyLength)
        assertThat(new.opens).isTrue()
        drawStill({ new })
        val first = "Row 1 of 6: type a word"
        // TalkBack has the row, and the title, from the first instant: no animation gates them.
        compose.onNodeWithContentDescription(first).assertExists()
        compose.onNodeWithContentDescription("Free play. A word of seven letters. Six attempts.").assertExists()
        assertThat(tilesDrawn(first, 0, 7)).doesNotContain(true)
        compose.writeScreenshot("game-opening-1")
        // The page comes in first.
        compose.mainClock.advanceTimeBy(OPENING_WAIT_MILLIS - 20)
        assertThat(tilesDrawn(first, 0, 7)).doesNotContain(true)
        // Then a tile's beat apart, left to right: a quarter of a second on four are there, three to come.
        compose.mainClock.advanceTimeBy(285)
        assertThat(tilesDrawn(first, 0, 7)).containsExactly(true, true, true, true, false, false, false).inOrder()
        assertThat(tilesDrawn(first, 1, 7)).doesNotContain(true)
        compose.writeScreenshot("game-opening-2")
        // The last one lands, and only then the rows under it, together.
        compose.mainClock.advanceTimeBy(200)
        assertThat(tilesDrawn(first, 0, 7)).doesNotContain(false)
        assertThat(tilesDrawn(first, 1, 7)).doesNotContain(true)
        compose.mainClock.advanceTimeBy(120)
        assertThat(tilesDrawn(first, 1, 7)).doesNotContain(false)
        assertThat(tilesDrawn(first, 5, 7)).doesNotContain(false)
        compose.writeScreenshot("game-opening-3")
        compose.mainClock.autoAdvance = true
        compose.mainClock.advanceTimeBy(3_000)
        assertRowOfSquares(first, 7)
        compose.assertAccessible()
        compose.writeScreenshot("game-opening-4")
    }

    @Test
    @Config(qualifiers = "it-rIT-w360dp-h760dp-xhdpi")
    fun `a key typed while a word opens is on its tile at once, in Italian`() {
        val game = free(Language.ITALIAN, "vaso", 7)
        var state by mutableStateOf(state(game, letters = setOf(4, 5)))
        drawStill({ state })
        val first = context.getString(R.string.row_waiting, 1, 7)
        compose.onNodeWithContentDescription("Gioco libero. Una parola di quattro lettere. Sette tentativi.")
            .assertExists()
        compose.mainClock.advanceTimeBy(OPENING_WAIT_MILLIS + 115)
        assertThat(tilesDrawn(first, 0, 4)).containsExactly(true, true, false, false).inOrder()
        // Three letters before the third tile has begun to arrive: each is where it was typed.
        state = state(game, typed = "nas", letters = setOf(4, 5))
        compose.mainClock.advanceTimeByFrame()
        val typing = context.getString(R.string.row_typing, 1, 7, "N A S")
        assertThat(tilesDrawn(typing, 0, 4)).containsExactly(true, true, true, false).inOrder()
        compose.writeScreenshot("game-opening-typed-it")
        compose.mainClock.autoAdvance = true
        compose.mainClock.advanceTimeBy(3_000)
        assertThat(tilesDrawn(typing, 0, 4)).doesNotContain(false)
        assertThat(tilesDrawn(typing, 6, 4)).doesNotContain(false)
    }

    @Test
    fun `a word opens only when its length is to tell, and once, so the phone turned finds it at rest`() {
        // One length alone: the grid is there with the page. The title still says a shape that is not 1.0's.
        val seven = state(free(Language.ENGLISH, "morning", 6), letters = setOf(7))
        assertThat(seven.opens).isFalse()
        assertThat(seven.shapeSaid).isTrue()
        // A word taken up, and a word with a key typed, are drawn at rest whatever the letters.
        assertThat(state(free(Language.ENGLISH, "morning", 6, "medical"), letters = everyLength).opens).isFalse()
        assertThat(state(free(Language.ENGLISH, "morning", 6), typed = "m", letters = everyLength).opens).isFalse()
        // Five alone, and a game not played at the letters: 1.0's page, to the eye and to TalkBack.
        val five = state(free(Language.ENGLISH, "train", 6), letters = setOf(5))
        assertThat(five.opens).isFalse()
        assertThat(five.shapeSaid).isFalse()
        assertThat(state(game(Language.ENGLISH, "train")).shapeSaid).isFalse()
        // A long word under way when the letters went back to five still says what it is.
        assertThat(state(free(Language.ENGLISH, "morning", 6, "medical"), letters = setOf(5)).shapeSaid).isTrue()

        val restoration = StateRestorationTester(compose)
        val new = state(free(Language.ENGLISH, "lake", 7), letters = everyLength)
        compose.mainClock.autoAdvance = false
        restoration.setContent {
            ThatsTheWordTheme {
                GameScreen(state = new, onBack = {}, onLetter = {}, onDelete = {}, onEnter = {}, onShare = {})
            }
        }
        val first = "Row 1 of 7: type a word"
        assertThat(tilesDrawn(first, 0, 4)).doesNotContain(true)
        compose.mainClock.advanceTimeBy(2_000)
        assertThat(tilesDrawn(first, 6, 4)).doesNotContain(false)
        // The phone turned: the word has said its length, and is drawn at rest.
        restoration.emulateSavedInstanceStateRestore()
        compose.mainClock.advanceTimeByFrame()
        assertThat(tilesDrawn(first, 0, 4)).doesNotContain(false)
        assertThat(tilesDrawn(first, 6, 4)).doesNotContain(false)
    }

    @Test
    @Config(qualifiers = "es-rES-w360dp-h760dp-xhdpi")
    fun `with less motion asked for the grid is there at once, in Spanish`() {
        val new = state(free(Language.SPANISH, "camino", 6), letters = everyLength)
        drawStill({ new }, reducedMotion = true)
        val first = context.getString(R.string.row_waiting, 1, 6)
        assertThat(tilesDrawn(first, 0, 6)).doesNotContain(false)
        assertThat(tilesDrawn(first, 5, 6)).doesNotContain(false)
        compose.onNodeWithContentDescription("Juego libre. Una palabra de seis letras. Seis intentos.").assertExists()
        compose.assertAccessible()
    }

    @Test
    fun `one length alone is there with the page, and five alone says no shape`() {
        val seven = state(free(Language.ENGLISH, "morning", 6), letters = setOf(7))
        var state by mutableStateOf(seven)
        drawStill({ state })
        val first = "Row 1 of 6: type a word"
        assertThat(tilesDrawn(first, 0, 7)).doesNotContain(false)
        assertThat(tilesDrawn(first, 5, 7)).doesNotContain(false)
        compose.onNodeWithContentDescription("Free play. A word of seven letters. Six attempts.").assertExists()
        // 1.0's game: the title is the game's name and nothing more.
        compose.mainClock.autoAdvance = true
        state = state(free(Language.ENGLISH, "train", 6), letters = setOf(5))
        compose.waitForIdle()
        compose.onNodeWithText("Free play").assertExists()
        compose.onAllNodes(hasContentDescription("A word of", substring = true)).assertCountEquals(0)
    }

    @Test
    @Config(qualifiers = "en-rGB-w841dp-h701dp-xxhdpi")
    fun `a long word on an open foldable keeps the largest tile`() {
        val italian = grid(Language.ITALIAN, "montagna")
        val english = grid(Language.ENGLISH, "mountain", "building")
        draw(state(english, typed = "moun", bridge = bridgeOf(2, italian, english)))
        assertRowOfSquares("Row 2 of 6, typing: M O U N", 8)
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-bridge-eight-foldable")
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
    fun `the word that completes the four lengths says Every length on its end card`() {
        val last = state(
            free(Language.ENGLISH, "morning", 6, "medical", "morning"),
            milestones = listOf(Milestone.EVERY_LENGTH),
            letters = everyLength,
        )
        draw(last)
        compose.onNodeWithTag(GameTags.MILESTONE).assertExists()
        compose.onNodeWithText("A word found at every length, from four letters to seven.").assertExists()
        compose.assertAccessible()
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-won-every-length")
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `Every length on the end card, in Italian`() {
        draw(state(free(Language.ITALIAN, "lago", 7, "lago"), milestones = listOf(Milestone.EVERY_LENGTH)))
        compose.onNodeWithText("Una parola trovata per ogni lunghezza, da quattro lettere a sette.").assertExists()
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-won-every-length-it")
    }

    @Test
    @Config(qualifiers = "es-rES-w320dp-h640dp-xhdpi", fontScale = 2f)
    fun `Every length on the end card in Spanish, on the narrowest phone at twice the text size`() {
        draw(state(free(Language.SPANISH, "camino", 6, "camino"), milestones = listOf(Milestone.EVERY_LENGTH)))
        compose.onNodeWithText("Una palabra hallada de cada longitud, de cuatro letras a siete.").assertExists()
        compose.assertAccessible()
        compose.walkPage(hasTestTag(GameTags.PAGE), "game-won-every-length-large-text-es")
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
