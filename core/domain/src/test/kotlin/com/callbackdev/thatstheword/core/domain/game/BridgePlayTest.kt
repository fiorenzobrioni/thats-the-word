package com.callbackdev.thatstheword.core.domain.game

import com.callbackdev.thatstheword.core.domain.word
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Language.ENGLISH
import com.callbackdev.thatstheword.core.model.Language.ITALIAN
import com.callbackdev.thatstheword.core.model.Language.SPANISH
import com.callbackdev.thatstheword.core.model.Word
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import kotlin.random.Random

/** A Bridge's meanings and its draw (PLANNING.md §4.12; the owner, PLANNING §15, Open 28). */
class BridgePlayTest {
    private fun w(language: Language, key: String) = word(key, language)

    // Each language's common solutions, and their translations as a glossary writes them.
    private val common: Map<Language, List<Word>> = mapOf(
        ITALIAN to listOf("gatto", "casa", "zio", "cane", "radio").map { w(ITALIAN, it) },
        ENGLISH to listOf("cat", "house", "uncle", "dog", "radio").map { w(ENGLISH, it) },
        SPANISH to listOf("gato", "casa", "tio", "perro", "radio").map { w(SPANISH, it) },
    )
    private val glossary: Map<Triple<Language, String, Language>, List<String>> = mapOf(
        Triple(ITALIAN, "gatto", ENGLISH) to listOf("cat"),
        Triple(ITALIAN, "gatto", SPANISH) to listOf("gato"),
        Triple(ENGLISH, "cat", ITALIAN) to listOf("gatto"),
        Triple(ENGLISH, "cat", SPANISH) to listOf("gato"),
        Triple(SPANISH, "gato", ITALIAN) to listOf("gatto"),
        Triple(SPANISH, "gato", ENGLISH) to listOf("cat"),
        // Casa is casa in Spanish: one found gives the other away.
        Triple(ITALIAN, "casa", ENGLISH) to listOf("house"),
        Triple(ITALIAN, "casa", SPANISH) to listOf("casa"),
        Triple(ENGLISH, "house", ITALIAN) to listOf("casa"),
        Triple(ENGLISH, "house", SPANISH) to listOf("casa"),
        Triple(SPANISH, "casa", ITALIAN) to listOf("casa"),
        Triple(SPANISH, "casa", ENGLISH) to listOf("house"),
        // Zio, with the accent the glossary writes: tío.
        Triple(ITALIAN, "zio", ENGLISH) to listOf("uncle"),
        Triple(ITALIAN, "zio", SPANISH) to listOf("tío"),
        Triple(ENGLISH, "uncle", ITALIAN) to listOf("zio"),
        Triple(ENGLISH, "uncle", SPANISH) to listOf("tío"),
        Triple(SPANISH, "tio", ITALIAN) to listOf("zio"),
        Triple(SPANISH, "tio", ENGLISH) to listOf("uncle"),
        // Cane is dog, but perro is only "dog" one way: not each the other's translation.
        Triple(ITALIAN, "cane", ENGLISH) to listOf("dog"),
        Triple(ITALIAN, "cane", SPANISH) to listOf("perro"),
        Triple(ENGLISH, "dog", ITALIAN) to listOf("cane"),
        Triple(ENGLISH, "dog", SPANISH) to listOf("perro"),
        Triple(SPANISH, "perro", ENGLISH) to listOf("dog"),
    )

    private fun concepts(vararg languages: Language) = BridgePlay.concepts(
        languages.toList(),
        { common.getValue(it) },
    ) { language, word, other ->
        val key = common.getValue(language).first { it == word }.let { found ->
            glossary.keys.firstOrNull { it.first == language && it.third == other && w(language, it.second) == found }
        }
        key?.let { glossary.getValue(it) }.orEmpty()
    }

    @Test
    fun `three words, each the others' translation both ways, none written the same`() {
        val found = concepts(ITALIAN, ENGLISH, SPANISH)
        assertThat(found).containsExactly(
            Concept(mapOf(ITALIAN to w(ITALIAN, "gatto"), ENGLISH to w(ENGLISH, "cat"), SPANISH to w(SPANISH, "gato"))),
            Concept(mapOf(ITALIAN to w(ITALIAN, "zio"), ENGLISH to w(ENGLISH, "uncle"), SPANISH to w(SPANISH, "tio"))),
        ).inOrder()
    }

    @Test
    fun `two languages need only the two`() {
        val found = concepts(ITALIAN, ENGLISH)
        // Casa / house is a Bridge in two languages; cane / dog too, perro being left out.
        assertThat(found.map { it.word(ITALIAN) }).containsExactly(
            w(ITALIAN, "gatto"),
            w(ITALIAN, "casa"),
            w(ITALIAN, "zio"),
            w(ITALIAN, "cane"),
        ).inOrder()
        assertThat(found.first().languages).containsExactly(ITALIAN, ENGLISH).inOrder()
        // In Italian and Spanish, casa / casa is the same word: left out.
        assertThat(concepts(ITALIAN, SPANISH).map { it.word(ITALIAN) }).doesNotContain(w(ITALIAN, "casa"))
    }

    @Test
    fun `the languages played - the player's, else the game's and the interface's, else all three`() {
        assertThat(BridgePlay.languagesOf(setOf(SPANISH, ITALIAN), ENGLISH, ENGLISH))
            .containsExactly(ITALIAN, SPANISH).inOrder()
        assertThat(BridgePlay.languagesOf(emptySet(), SPANISH, ENGLISH)).containsExactly(ENGLISH, SPANISH).inOrder()
        assertThat(BridgePlay.languagesOf(setOf(ITALIAN), ITALIAN, ITALIAN))
            .containsExactly(ITALIAN, ENGLISH, SPANISH).inOrder()
    }

    @Test
    fun `drawn by free play's rules - never one crossed, until they run out`() {
        val all = concepts(ITALIAN, ENGLISH, SPANISH)
        val history = listOf(all.first() to true)
        val drawn = (0 until 50).mapTo(HashSet()) { BridgePlay.draw(all, history, Random(it)) }
        assertThat(drawn).containsExactly(all.last())
        assertThat(BridgePlay.draw(all, history + (all.last() to true), Random(0))).isEqualTo(all.first())
    }
}
