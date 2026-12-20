package com.callbackdev.thatstheword.feature.notebook

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.thatstheword.core.domain.words.Lexicon
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Level
import com.callbackdev.thatstheword.core.model.NotebookEntry
import com.callbackdev.thatstheword.core.words.AssetWordFiles
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * The notebook's page with thousands of words (PLANNING.md §11 Phase 14, Open 43 (g)): every word
 * worked out again at each change, measured on 3,000 entries of the real files, a thousand a
 * language at every length. The bound is generous (a JVM is not a phone): it catches a page that
 * grows slow by an order, and the time measured is printed for the log.
 */
@RunWith(AndroidJUnit4::class)
class NotebookSpeedTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val files = AssetWordFiles(context.assets)
    private val day = LocalDate.of(2026, 12, 20)

    @Test
    fun `three thousand words are worked out in well under a second a thousand`() {
        val lexicons = Language.entries.flatMap { language -> (3..8).map { Lexicon(files, language, it) } }
        val entries = Language.entries.flatMap { language ->
            lexicons.filter { it.language == language }
                .flatMap { lexicon -> lexicon.solutions.at(Level.COMPLETE).take(250) }
                .take(1_000)
                .mapIndexed { i, word ->
                    NotebookEntry(
                        language = language,
                        word = word,
                        firstMet = day.minusDays(i.toLong()),
                        lastMet = day.minusDays(i.toLong()),
                        timesMet = 1,
                        solved = 1,
                        missed = 0,
                        withHints = 0,
                        savedByHand = false,
                    )
                }
        }
        assertThat(entries).hasSize(3_000)
        val byLength = lexicons.associateBy { it.language to it.length }
        fun work() = entries.map {
            NotebookWordUi.of(it, byLength.getValue(it.language to it.word.length), Language.ENGLISH, day)
        }
        // The first reading maps the files; the page pays it once, at its first drawing.
        val first = timed { work() }
        val again = (1..3).minOf { timed { work() } }
        val state = timed { NotebookUiState.of(work(), "cit", null) }
        println("Notebook of 3,000 words: first ${first}ms, then ${again}ms, with a search ${state}ms")
        assertThat(again).isLessThan(3_000)
    }

    private fun timed(block: () -> Unit): Long {
        val start = System.nanoTime()
        block()
        return (System.nanoTime() - start) / 1_000_000
    }
}
