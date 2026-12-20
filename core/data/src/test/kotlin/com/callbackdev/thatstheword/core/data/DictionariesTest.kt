package com.callbackdev.thatstheword.core.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.thatstheword.core.domain.notebook.Notebook
import com.callbackdev.thatstheword.core.domain.words.meaning
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Level
import com.callbackdev.thatstheword.core.model.Word
import com.callbackdev.thatstheword.core.words.AssetWordFiles
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The search beyond the notebook (PLANNING.md §11 Phase 14, Open 43 (f)), on the files the app
 * ships: the solutions alone, found by a written form or a translation, the closest first.
 */
@RunWith(AndroidJUnit4::class)
class DictionariesTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val lexicons = Lexicons(AssetWordFiles(context.assets))
    private val dictionary = Dictionaries(lexicons).of(Language.ENGLISH)

    private fun written(hits: List<Pair<Language, Word>>) =
        hits.map { (language, word) -> lexicons.of(language, word.length).forms.solutionDisplay(word) }

    @Test
    fun `a word is found by its letters without its marks, the closest first`() {
        val hits = dictionary.search("citta", Language.ITALIAN)
        assertThat(written(hits).first()).isEqualTo("città")
        assertThat(written(hits).map(Notebook::fold).all { it.contains("citta") }).isTrue()
    }

    @Test
    fun `a word is found by its translation into the interface's language`() {
        val hits = dictionary.search("tree", Language.SPANISH)
        assertThat(written(hits)).contains("árbol")
        assertThat(hits.map { it.first }.toSet()).containsExactly(Language.SPANISH)
    }

    @Test
    fun `nothing for a query too short, and the words left out are left out`() {
        assertThat(dictionary.search("ci", null)).isEmpty()
        val all = dictionary.search("citta", Language.ITALIAN)
        val without = dictionary.search("citta", Language.ITALIAN) { _, word -> word == all.first().second }
        assertThat(without).doesNotContain(all.first())
        assertThat(dictionary.search("casa", null, limit = 3)).hasSize(3)
    }

    @Test
    fun `only the solutions, each with something to say`() {
        val solutions = Language.entries.sumOf { language ->
            (3..8).sumOf { length ->
                val lexicon = lexicons.of(language, length)
                lexicon.solutions.at(Level.COMPLETE).count { lexicon.meaning(it, Language.ENGLISH).known }
            }
        }
        assertThat(dictionary.size).isEqualTo(solutions)
        dictionary.search("ion", null, limit = 200).forEach { (language, word) ->
            assertThat(lexicons.of(language, word.length).solutions.levelOf(word)).isNotNull()
        }
    }
}
