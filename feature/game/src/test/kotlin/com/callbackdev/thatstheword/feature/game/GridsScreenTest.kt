package com.callbackdev.thatstheword.feature.game

import android.content.Context
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.thatstheword.core.designsystem.theme.ScreenMargin
import com.callbackdev.thatstheword.core.designsystem.theme.ThatsTheWordTheme
import com.callbackdev.thatstheword.core.domain.game.Game
import com.callbackdev.thatstheword.core.domain.game.GridSet
import com.callbackdev.thatstheword.core.domain.game.GridsPlay
import com.callbackdev.thatstheword.core.domain.game.GridsSubmission
import com.callbackdev.thatstheword.core.domain.game.Refusal
import com.callbackdev.thatstheword.core.domain.game.WordList
import com.callbackdev.thatstheword.core.domain.words.Alphabet
import com.callbackdev.thatstheword.core.domain.words.Lexicon
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Letter
import com.callbackdev.thatstheword.core.model.Level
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

/**
 * A set of Several grids drawn from its states (PLANNING.md §4.14): two grids and four being played,
 * a grid found and closed, a word refused, a set won and one not found; in the three languages, at
 * twice the text size and on an open foldable; each checked for TalkBack's labels and a finger's
 * targets.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rGB-w411dp-h891dp-xxhdpi")
class GridsScreenTest {
    @get:Rule val compose = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val files = AssetWordFiles(context.assets)
    private val anyWord = WordList { true }

    /** A set in [language] on [solutions], played to [guesses]; conceded after them with [concede]. */
    private fun set(
        language: Language,
        solutions: List<String>,
        vararg guesses: String,
        concede: Boolean = false,
        ui: Language = language,
    ): GridSet {
        val alphabet = Alphabet.of(language)
        var set = GridSet(
            GridsPlay.setups(language, Level.BASE, ui, solutions.map { alphabet.parse(it)!! }).map { Game.start(it) },
        )
        for (guess in guesses) set = (set.submit(alphabet.parse(guess)!!, anyWord) as GridsSubmission.Accepted).set
        return if (concede) set.concede() else set
    }

    private fun state(
        set: GridSet,
        typed: String = "",
        refusal: Refusal? = null,
        tip: Boolean = false,
        ui: Language = set.grids.first().setup.language,
    ): GridsUiState {
        val language = set.grids.first().setup.language
        val alphabet = Alphabet.of(language)
        return GridsUiState.of(
            set = set,
            typed = typed.map { alphabet.letterOf(it)!! },
            refusal = refusal?.let { RefusalUi(it, null, 1) },
            lexicon = Lexicon(files, language),
            interfaceLanguage = ui,
            tip = tip,
        )
    }

    private val typedLetters = mutableListOf<Letter>()
    private var entered = 0
    private var next = 0

    private fun draw(state: GridsUiState, dark: Boolean = false) {
        compose.setContent {
            ThatsTheWordTheme(darkTheme = dark) {
                GridsScreen(
                    state = state,
                    onBack = {},
                    onLetter = { typedLetters += it },
                    onDelete = {},
                    onEnter = { entered++ },
                    onShare = {},
                    onNext = { next++ },
                )
            }
        }
        compose.mainClock.advanceTimeBy(3_000)
    }

    private val two = listOf("crane", "house")
    private val four = listOf("crane", "house", "lemon", "audio")

    @Test
    fun `two grids side by side read grid by grid, the row typed in both, and the keys mark each grid`() {
        draw(state(set(Language.ENGLISH, two, "slate"), typed = "mo", tip = true))
        compose.onNodeWithText("Two grids").assertIsDisplayed()
        compose.onNodeWithText("6 attempts left").assertIsDisplayed()
        compose.onNodeWithContentDescription(
            "Grid 1, row 1: S, absent; L, absent; A, right place; T, absent; E, right place",
        ).assertIsDisplayed()
        compose.onNodeWithContentDescription(
            "Grid 2, row 1: S, elsewhere; L, absent; A, absent; T, absent; E, right place",
        ).assertIsDisplayed()
        // The second grid's row is five squares: the first grid left it its whole width.
        val row = compose.onNodeWithContentDescription(
            "Grid 2, row 1: S, elsewhere; L, absent; A, absent; T, absent; E, right place",
        ).fetchSemanticsNode().boundsInRoot
        val gap = with(compose.density) { TILE_GAP.roundToPx() }
        assertThat(row.width).isEqualTo(row.height * 5 + gap * 4)
        // The row typed speaks once, from the first grid still open.
        compose.onNodeWithContentDescription("Row 2 of 7, typing: M O").assertIsDisplayed()
        compose.onNodeWithTag(GridsTags.TIP).assertIsDisplayed()
        // E is in place in both; S elsewhere in the second only; L in neither, so sunk.
        compose.onNodeWithContentDescription("E: right place in grid 1, right place in grid 2").assertIsDisplayed()
        compose.onNodeWithContentDescription("S: elsewhere in grid 2").assertIsDisplayed()
        compose.onNodeWithContentDescription("L, absent").assertIsDisplayed()
        compose.onNodeWithContentDescription("Q").performClick()
        compose.onNodeWithContentDescription("Enter").performClick()
        assertThat(typedLetters.map { it.index }).containsExactly(16)
        assertThat(entered).isEqualTo(1)
        compose.assertAccessible()
        compose.writeScreenshot("grids-two")
    }

    @Test
    fun `four grids stand in two pairs, a grid found closed and quieter`() {
        draw(state(set(Language.ENGLISH, four, "slate", "crane"), typed = "ho"))
        compose.onNodeWithText("Four grids").assertIsDisplayed()
        compose.onNodeWithText("7 attempts left").assertIsDisplayed()
        compose.onNodeWithContentDescription("Grid 1, found").assertExists()
        compose.onNodeWithContentDescription(
            "Grid 1, row 2: C, right place; R, right place; A, right place; N, right place; E, right place",
        ).assertExists()
        // The second grid still takes the word typed: it speaks for the row.
        compose.onNodeWithContentDescription("Row 3 of 9, typing: H O").assertExists()
        // Four grids are as tall as their room: nothing to scroll at the usual text size.
        val page = compose.onNodeWithTag(GridsTags.PAGE).fetchSemanticsNode()
        assertThat(page.config[SemanticsProperties.VerticalScrollAxisRange].maxValue()).isEqualTo(0f)
        compose.assertAccessible()
        compose.writeScreenshot("grids-four")
    }

    @Test
    fun `two grids side by side are never wider than their column, to the pixel`() {
        for (density in listOf(1f, 1.5f, 2f, 2.625f, 2.75f, 3f, 3.5f)) {
            with(Density(density)) {
                for (width in 320..460) {
                    val column = width.dp.roundToPx()
                    val tile = gridsTile(column, 900.dp.roundToPx(), 5, 7, 1)
                    val grid = tile.roundToPx() * 5 + TILE_GAP.roundToPx() * 4
                    assertWithMessage("${width}dp at density $density")
                        .that(grid * 2 + PAIR_GAP.roundToPx()).isAtMost(column - ScreenMargin.roundToPx() * 2)
                }
            }
        }
    }

    @Test
    fun `four grids in the dark`() {
        draw(state(set(Language.ENGLISH, four, "slate", "crane", "mouse")), dark = true)
        compose.writeScreenshot("grids-four-dark")
    }

    @Test
    fun `a word refused is said once, above the keyboard`() {
        draw(state(set(Language.ENGLISH, two, "slate"), typed = "qwxyz", refusal = Refusal.NotAWord))
        compose.onNodeWithText("Not in the list.").assertIsDisplayed()
        compose.writeScreenshot("grids-refused")
    }

    @Test
    fun `a set won says every word and the attempts it took, and offers as many grids again`() {
        draw(state(set(Language.ENGLISH, two, "slate", "house", "crane")))
        compose.onNodeWithText("That’s the word.").assertExists()
        compose.onNodeWithText("Every grid found, in 3 attempts of 7.").assertExists()
        compose.onNodeWithText("Found on attempt 2").assertExists()
        compose.onNodeWithText("Found on attempt 3").assertExists()
        compose.onNodeWithTag(GridsTags.NEXT).performClick()
        assertThat(next).isEqualTo(1)
        compose.onNodeWithText("Two more grids").assertExists()
        compose.walkPage(hasTestTag(GridsTags.PAGE), "grids-won")
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `a set not found says the grids found and the words missed, in Italian`() {
        val set = set(
            Language.ITALIAN,
            listOf("pasta", "porta", "citta", "salto"),
            "torta", "pasta", "molto", "carte", "sopra", "linea", "fiume", "notte", "gatto",
        )
        assertThat(set.over).isTrue()
        draw(state(set))
        compose.onNodeWithText("Trovata: 1 griglia su 4.").assertExists()
        compose.onNodeWithText("città").assertExists()
        compose.onNodeWithText("Altre quattro griglie").assertExists()
        compose.walkPage(hasTestTag(GridsTags.PAGE), "grids-lost-it")
    }

    @Test
    @Config(qualifiers = "es-rES-w411dp-h891dp-xxhdpi")
    fun `four grids in Spanish, the tip said once`() {
        draw(state(set(Language.SPANISH, listOf("arbol", "perro", "mujer", "noche"), "playa"), tip = true))
        compose.onNodeWithText("Cuatro cuadrículas").assertIsDisplayed()
        compose.onNodeWithTag(GridsTags.TIP).assertIsDisplayed()
        compose.walkPage(hasTestTag(GridsTags.PAGE), "grids-four-es")
    }

    @Test
    @Config(qualifiers = "es-rES-w411dp-h891dp-xxhdpi", fontScale = 2f)
    fun `four grids at twice the text size scroll, their tiles kept`() {
        draw(state(set(Language.SPANISH, listOf("arbol", "perro", "mujer", "noche"), "playa", "perro"), tip = true))
        compose.walkPage(hasTestTag(GridsTags.PAGE), "grids-four-large-text-es")
    }

    @Test
    @Config(qualifiers = "en-rGB-w411dp-h891dp-xxhdpi", fontScale = 2f)
    fun `a set ended at twice the text size scrolls to its words`() {
        draw(state(set(Language.ENGLISH, four, "slate", "crane", concede = true)))
        compose.onNodeWithText("Found: 1 grid of 4.").assertExists()
        compose.walkPage(hasTestTag(GridsTags.PAGE), "grids-left-large-text")
    }

    @Test
    @Config(qualifiers = "en-rGB-w841dp-h900dp-xxhdpi")
    fun `on an open foldable the grids keep the middle`() {
        draw(state(set(Language.ENGLISH, four, "slate", "crane")))
        compose.walkPage(hasTestTag(GridsTags.PAGE), "grids-four-foldable")
    }
}
