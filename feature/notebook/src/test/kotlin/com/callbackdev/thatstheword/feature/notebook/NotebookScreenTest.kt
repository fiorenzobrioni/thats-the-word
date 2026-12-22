package com.callbackdev.thatstheword.feature.notebook

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.filterToOne
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onChildren
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.thatstheword.core.designsystem.theme.ThatsTheWordTheme
import com.callbackdev.thatstheword.core.domain.words.Alphabet
import com.callbackdev.thatstheword.core.domain.words.Lexicon
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.NotebookEntry
import com.callbackdev.thatstheword.core.testing.TalkBack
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
 * The notebook drawn from its states (PLANNING.md §12), its words read from the real words' files:
 * the words met with their meanings, the search, the languages, a word opened, the empty notebook;
 * in the three languages, dark, at twice the text size and on an open foldable.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rGB-w411dp-h891dp-xxhdpi")
class NotebookScreenTest {
    @get:Rule val compose = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val files = AssetWordFiles(context.assets)
    private val day = LocalDate.of(2026, 11, 20)

    private fun entry(
        language: Language,
        key: String,
        daysAgo: Long,
        solved: Int = 1,
        missed: Int = 0,
        hints: Int = 0,
        byHand: Boolean = false,
        due: LocalDate? = null,
    ) = NotebookEntry(
        language = language,
        word = Alphabet.of(language).parse(key)!!,
        firstMet = day.minusDays(daysAgo + 10),
        lastMet = day.minusDays(daysAgo),
        timesMet = maxOf(1, solved + missed),
        solved = solved,
        missed = missed,
        withHints = hints,
        savedByHand = byHand,
        reviewDue = due ?: day.minusDays(daysAgo + 9),
    )

    private val entries = listOf(
        entry(Language.ITALIAN, "citta", 0, hints = 1),
        entry(Language.SPANISH, "arbol", 1, solved = 2, missed = 1),
        entry(Language.ITALIAN, "torta", 2, solved = 0, byHand = true),
        entry(Language.ENGLISH, "apple", 3, solved = 0, missed = 1),
        entry(Language.SPANISH, "nubes", 4, solved = 0, byHand = true, due = day.plusDays(13)),
    )

    private fun words(speaks: Language) =
        entries.map { NotebookWordUi.of(it, Lexicon(files, it.language), speaks, day) }

    private var query: String? = null
    private var language: Language? = Language.ENGLISH
    private var kind: WordKind? = WordKind.MISSED
    private var takenOut: String? = null
    private var putBack: String? = null
    private var reviewed: Language? = null
    private var known: Pair<String, Boolean>? = null
    private var added: String? = null

    private fun draw(state: NotebookUiState, dark: Boolean = false) {
        compose.setContent {
            ThatsTheWordTheme(darkTheme = dark) {
                NotebookScreen(
                    state = state,
                    onBack = {},
                    onQuery = { query = it },
                    onLanguage = { language = it },
                    onKind = { kind = it },
                    onTakeOut = { takenOut = it },
                    onPutBack = { putBack = it },
                    onReview = { reviewed = it },
                    onKnown = { id, isKnown -> known = id to isKnown },
                    onAdd = { added = it },
                )
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
    }

    @Test
    fun `the words met, each with what it means, the latest first`() {
        draw(NotebookUiState.of(words(Language.ENGLISH), "", null))
        compose.onNodeWithContentDescription("5 words", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("città").assertIsDisplayed()
        compose.onNodeWithText("city, town").assertIsDisplayed()
        compose.onNodeWithText("Found with hints · 20 November").assertIsDisplayed()
        compose.onNodeWithText("árbol").assertIsDisplayed()
        compose.onNodeWithText("Found, sometimes missed · 19 November").assertIsDisplayed()
        compose.onNodeWithText("Kept by hand · 18 November").assertIsDisplayed()
        compose.assertAccessible()
        compose.writeScreenshot("notebook")
    }

    @Test
    fun `a word opened says the rest`() {
        draw(NotebookUiState.of(words(Language.ENGLISH), "", null))
        compose.onNodeWithTag(NotebookTags.word("es:arbol")).performClick()
        compose.onNodeWithText("Met 3 times since 9 November.").assertIsDisplayed()
        compose.writeScreenshot("notebook-opened")
    }

    @Test
    fun `the search forgives the accents, and the languages filter`() {
        val all = words(Language.ENGLISH)
        val found = NotebookUiState.of(all, "citta", null)
        assertThat(found.words.map { it.written }).containsExactly("città")
        // A translation is searched too.
        assertThat(NotebookUiState.of(all, "tree", null).words.map { it.written }).containsExactly("árbol")
        val spanish = NotebookUiState.of(all, "", Language.SPANISH)
        assertThat(spanish.words.map { it.language }.toSet()).containsExactly(Language.SPANISH)
        assertThat(spanish.languages).containsExactly(Language.ITALIAN, Language.ENGLISH, Language.SPANISH).inOrder()

        draw(found)
        compose.onNodeWithTag(NotebookTags.SEARCH).performTextInput("x")
        assertThat(query).contains("x")
        compose.onNodeWithContentDescription("Clear the search").performClick()
        assertThat(query).isEmpty()
        compose.onNodeWithTag(NotebookTags.LANGUAGES).onChildren().filterToOne(hasText("All")).performClick()
        assertThat(language).isNull()
        compose.writeScreenshot("notebook-search")
    }

    @Test
    fun `a word opened is taken out, and its row brings it back`() {
        draw(NotebookUiState.of(words(Language.ENGLISH), "", null))
        compose.onNodeWithTag(NotebookTags.word("it:citta")).performClick()
        compose.onNodeWithText("Take it out of the notebook").assertIsDisplayed()
        compose.assertAccessible()
        compose.onNodeWithTag(NotebookTags.takeOut("it:citta")).performClick()
        assertThat(takenOut).isEqualTo("it:citta")
    }

    @Test
    fun `a word taken out keeps its place, and its row brings it back`() {
        // Taken out, in its place: the line said, «Undo» beside it; the count without it.
        val out = words(Language.ENGLISH).map { if (it.id == "it:citta") it.copy(takenOut = true) else it }
        val state = NotebookUiState.of(out, "", null)
        assertThat(state.total).isEqualTo(4)
        assertThat(state.words.first().takenOut).isTrue()
        draw(state)
        compose.onNodeWithText("città is out of the notebook.").assertIsDisplayed()
        compose.assertAccessible()
        compose.writeScreenshot("notebook-taken-out")
        compose.onNodeWithTag(NotebookTags.putBack("it:citta")).performClick()
        assertThat(putBack).isEqualTo("it:citta")
    }

    @Test
    fun `the last word taken out keeps its row`() {
        val last = words(Language.ENGLISH).take(1).map { it.copy(takenOut = true) }
        draw(NotebookUiState.of(last, "", null))
        compose.onNodeWithText("città is out of the notebook.").assertIsDisplayed()
        compose.onNodeWithText("Undo").assertIsDisplayed()
    }

    @Test
    fun `the words to review today, and where a word stands in its review`() {
        val reviews =
            listOf(ReviewDue(Language.ITALIAN, 2), ReviewDue(Language.SPANISH, 1), ReviewDue(Language.ENGLISH, 0))
        val state = NotebookUiState.of(words(Language.ENGLISH), "", null, reviews = reviews)
        // A language with nothing due says nothing.
        assertThat(state.reviews.map { it.language }).containsExactly(Language.ITALIAN, Language.SPANISH).inOrder()
        // A language chosen shows its own alone.
        assertThat(NotebookUiState.of(words(Language.ENGLISH), "", Language.SPANISH, reviews = reviews).reviews)
            .containsExactly(ReviewDue(Language.SPANISH, 1))

        // The interface's own words are never reviewed; the others are due, or come back on a date.
        val byId = words(Language.ENGLISH).associateBy { it.id }
        assertThat(byId.getValue("en:apple").review).isNull()
        assertThat(byId.getValue("it:citta").review).isEqualTo(WordReview.Due)
        assertThat(byId.getValue("es:nubes").review).isEqualTo(WordReview.ComesBack(day.plusDays(13)))

        draw(state)
        compose.onNodeWithText("2 words to review today.").assertIsDisplayed()
        compose.onNodeWithText("1 word to review today.").assertIsDisplayed()
        compose.assertAccessible()
        compose.writeScreenshot("notebook-reviews")
        compose.onNodeWithTag(NotebookTags.review(Language.SPANISH)).onChildren()
            .filterToOne(hasText("Review")).performClick()
        assertThat(reviewed).isEqualTo(Language.SPANISH)

        compose.onNodeWithTag(NotebookTags.word("es:nubes")).performScrollTo().performClick()
        compose.onNodeWithText("Back for review on 3 December.").assertExists()
        compose.onNodeWithTag(NotebookTags.word("it:citta")).performScrollTo().performClick()
        compose.onNodeWithText("To review.").assertExists()
    }

    @Test
    fun `a word learned has its mark, and is reviewed again by hand`() {
        val learned = entry(Language.ITALIAN, "fiume", 0).copy(learned = true)
        val words = listOf(NotebookWordUi.of(learned, Lexicon(files, Language.ITALIAN), Language.ENGLISH, day)) +
            words(Language.ENGLISH)
        assertThat(words.first().review).isEqualTo(WordReview.Learned)
        draw(NotebookUiState.of(words, "", null))
        compose.onNodeWithContentDescription("Learned", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag(NotebookTags.word("it:fiume")).performClick()
        compose.onNodeWithText("Learned. It no longer comes back for review.").assertIsDisplayed()
        compose.assertAccessible()
        compose.writeScreenshot("notebook-learned")
        compose.onNodeWithTag(NotebookTags.known("it:fiume")).performClick()
        assertThat(known).isEqualTo("it:fiume" to false)
        // A word still reviewed is known by the player's word.
        compose.onNodeWithTag(NotebookTags.LIST).performScrollToNode(hasTestTag(NotebookTags.word("it:citta")))
        compose.onNodeWithTag(NotebookTags.word("it:citta")).performClick()
        compose.onNodeWithTag(NotebookTags.LIST).performScrollToNode(hasTestTag(NotebookTags.known("it:citta")))
        compose.onNodeWithTag(NotebookTags.known("it:citta")).performClick()
        assertThat(known).isEqualTo("it:citta" to true)
        // A word of the interface's own language is not reviewed: neither.
        compose.onNodeWithTag(NotebookTags.LIST).performScrollToNode(hasTestTag(NotebookTags.word("en:apple")))
        compose.onNodeWithTag(NotebookTags.word("en:apple")).performClick()
        compose.onNodeWithTag(NotebookTags.known("en:apple")).assertDoesNotExist()
    }

    @Test
    fun `the words filtered by how they were met`() {
        val all = words(Language.ENGLISH)
        val state = NotebookUiState.of(all, "", null)
        assertThat(state.kinds).containsExactly(WordKind.MISSED, WordKind.WITH_HINTS, WordKind.KEPT_BY_HAND).inOrder()
        assertThat(NotebookUiState.of(all, "", null, WordKind.MISSED).words.map { it.written })
            .containsExactly("árbol", "apple").inOrder()
        assertThat(NotebookUiState.of(all, "", null, WordKind.WITH_HINTS).words.map { it.written })
            .containsExactly("città")
        assertThat(NotebookUiState.of(all, "", null, WordKind.KEPT_BY_HAND).words.map { it.written })
            .containsExactly("torta", "nubes").inOrder()
        // A kind that holds every word shown, or none, would change nothing: not offered.
        val english = NotebookUiState.of(all, "", Language.ENGLISH)
        assertThat(english.kinds).isEmpty()
        // The kind chosen stays offered, to be let go.
        assertThat(NotebookUiState.of(all, "", Language.ENGLISH, WordKind.KEPT_BY_HAND).kinds)
            .containsExactly(WordKind.KEPT_BY_HAND)

        draw(NotebookUiState.of(all, "", null, WordKind.MISSED))
        compose.onNodeWithTag(NotebookTags.KINDS).assertIsDisplayed()
        compose.onNodeWithText("Kept by hand").performClick()
        assertThat(kind).isEqualTo(WordKind.KEPT_BY_HAND)
        compose.onNodeWithTag(NotebookTags.KINDS).onChildren().filterToOne(hasText("All")).performClick()
        assertThat(kind).isNull()
        compose.assertAccessible()
        compose.writeScreenshot("notebook-missed")
    }

    @Test
    fun `a search beyond the notebook finds the game's words, and adds one`() {
        val lexicon = Lexicon(files, Language.SPANISH)
        val found = listOf("playa", "plaza").map {
            DictionaryWordUi.of(Language.SPANISH, Alphabet.of(Language.SPANISH).parse(it)!!, lexicon, Language.ENGLISH)
        }
        val state = NotebookUiState.of(words(Language.ENGLISH), "pla", null, dictionary = found)
        assertThat(state.words).isEmpty()
        // A kind chosen is the notebook's own: the dictionary keeps out of it.
        assertThat(
            NotebookUiState.of(words(Language.ENGLISH), "pla", null, WordKind.MISSED, dictionary = found).dictionary,
        )
            .isEmpty()
        draw(state)
        compose.onNodeWithText("None of your words matches.").assertIsDisplayed()
        compose.onNodeWithTag(NotebookTags.DICTIONARY).assertIsDisplayed()
        compose.onNodeWithText("playa").assertIsDisplayed()
        compose.assertAccessible()
        compose.writeScreenshot("notebook-dictionary")
        compose.onNodeWithContentDescription("Add plaza to the notebook").performClick()
        assertThat(added).isEqualTo("es:plaza")
    }

    @Test
    fun `a search that finds nothing says so`() {
        draw(NotebookUiState.of(words(Language.ENGLISH), "zzz", null))
        compose.onNodeWithText("No word matches.").assertIsDisplayed()
    }

    @Test
    fun `an empty notebook says what will gather there`() {
        draw(NotebookUiState.of(emptyList(), "", null))
        compose.onNodeWithText("No word yet. The words of your games gather here.").assertIsDisplayed()
        compose.assertAccessible()
        compose.writeScreenshot("notebook-empty")
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `in Italian`() {
        draw(NotebookUiState.of(words(Language.ITALIAN), "", null))
        compose.onNodeWithText("Trovata con aiuti · 20 novembre").assertIsDisplayed()
        compose.walkPage(hasTestTag(NotebookTags.LIST), "notebook-it")
    }

    @Test
    @Config(qualifiers = "es-rES-w411dp-h891dp-xxhdpi")
    fun `in Spanish`() {
        draw(NotebookUiState.of(words(Language.SPANISH), "", null))
        compose.walkPage(hasTestTag(NotebookTags.LIST), "notebook-es")
    }

    @Test
    fun `dark`() {
        draw(NotebookUiState.of(words(Language.ENGLISH), "", null), dark = true)
        compose.assertAccessible()
        compose.writeScreenshot("notebook-dark")
    }

    @Test
    @Config(qualifiers = "en-rGB-w411dp-h891dp-xxhdpi", fontScale = 2f)
    fun `at twice the text size`() {
        draw(NotebookUiState.of(words(Language.ENGLISH), "", null))
        compose.walkPage(hasTestTag(NotebookTags.LIST), "notebook-large-text")
    }

    @Test
    @Config(qualifiers = "en-rGB-w841dp-h701dp-xxhdpi")
    fun `on an open foldable`() {
        draw(NotebookUiState.of(words(Language.ENGLISH), "", null))
        compose.walkPage(hasTestTag(NotebookTags.LIST), "notebook-foldable")
    }

    @Test
    fun `a word taken out is told to TalkBack, brought back and taken out again too`() {
        val met = NotebookUiState.of(words(Language.ENGLISH), "", null)
        val without = NotebookUiState.of(
            words(Language.ENGLISH).map { if (it.id == "it:citta") it.copy(takenOut = true) else it },
            "",
            null,
        )
        var state by mutableStateOf(met)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            ThatsTheWordTheme {
                NotebookScreen(state = state, onBack = {}, onQuery = {}, onLanguage = {})
            }
        }
        compose.mainClock.advanceTimeByFrame()
        val talk = TalkBack(compose)
        repeat(2) {
            state = without
            assertThat(talk.listen()).containsExactly("città is out of the notebook.")
            state = met
            assertThat(talk.listen()).isEmpty()
        }
        assertThat(talk.appeared).isEmpty()
    }
}
