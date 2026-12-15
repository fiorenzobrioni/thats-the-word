package com.callbackdev.thatstheword.core.domain.game

import com.callbackdev.thatstheword.core.domain.word
import com.callbackdev.thatstheword.core.domain.words.Alphabet
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Word
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import kotlin.random.Random

/** Translate's words and its draw (PLANNING.md §4.10). */
class TranslatePlayTest {
    private val italian = Alphabet.of(Language.ITALIAN)
    private fun it(key: String) = word(key, Language.ITALIAN)

    // Italian words with their English translations, as a glossary gives them.
    private val translations: Map<Word, List<String>> = mapOf(
        it("gatto") to listOf("cat"),
        it("cuore") to listOf("heart"),
        it("radio") to listOf("radio"),
        it("piano") to listOf("floor", "piano"),
        it("citta") to listOf("city", "town"),
        it("verde") to emptyList(),
    )
    private val level = listOf("gatto", "cuore", "radio", "piano", "citta", "verde").map(::it)

    private fun words() = TranslatePlay.words(level, italian) { translations[it].orEmpty() }

    @Test
    fun `only a word with a translation, in the level's order`() {
        assertThat(words()).containsExactly(it("gatto"), it("cuore"), it("citta")).inOrder()
    }

    @Test
    fun `never a word whose translation is the word itself`() {
        // Radio and piano: the word shown would be the answer.
        assertThat(words()).containsNoneOf(it("radio"), it("piano"))
    }

    @Test
    fun `a translation is compared as typed, its accents dropped`() {
        // An English word for an Italian player: naïve is naive as typed.
        val shown = mapOf(word("naive") to listOf("naïve"), word("pasta") to listOf("pasta asciutta"))
        val words = TranslatePlay.words(shown.keys.toList(), Alphabet.of(Language.ENGLISH)) { shown[it].orEmpty() }
        assertThat(words).containsExactly(word("pasta"))
    }

    @Test
    fun `drawn by free play's rules over Translate's own history`() {
        val history = listOf(FreePlay.Played(it("gatto"), solved = true), FreePlay.Played(it("cuore"), solved = false))
        val drawn = (0 until 100).mapTo(HashSet()) { TranslatePlay.draw(words(), history, Random(it)) }
        assertThat(drawn).containsExactly(it("citta"))
    }
}
