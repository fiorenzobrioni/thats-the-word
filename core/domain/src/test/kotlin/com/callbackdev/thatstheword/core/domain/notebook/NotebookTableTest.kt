package com.callbackdev.thatstheword.core.domain.notebook

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate

/** The notebook's table (PLANNING.md §11 Phase 14, Open 43 (e)): a CSV file as RFC 4180 writes one. */
class NotebookTableTest {
    @Test
    fun `the notes first, then the header and a line a word, each ended by CR LF`() {
        val text = NotebookTable.csv(
            notes = listOf("That's The Word, the notebook", "Meanings: Wiktionary's contributors, CC BY-SA 4.0"),
            header = listOf("Word", "Language", "Translations"),
            rows = listOf(listOf("città", "Italian", "city, town"), listOf("árbol", "Spanish", "tree")),
        )
        assertThat(text).isEqualTo(
            "# That's The Word, the notebook\r\n" +
                "# Meanings: Wiktionary's contributors, CC BY-SA 4.0\r\n" +
                "Word,Language,Translations\r\n" +
                "città,Italian,\"city, town\"\r\n" +
                "árbol,Spanish,tree\r\n",
        )
    }

    @Test
    fun `a cell that would end itself is quoted, its quotes doubled`() {
        assertThat(NotebookTable.field("plain")).isEqualTo("plain")
        assertThat(NotebookTable.field("a, b")).isEqualTo("\"a, b\"")
        assertThat(NotebookTable.field("the \"real\" one")).isEqualTo("\"the \"\"real\"\" one\"")
        assertThat(NotebookTable.field("two\nlines")).isEqualTo("\"two\nlines\"")
        // A cell that begins as a note would be read as one.
        assertThat(NotebookTable.field("#1")).isEqualTo("\"#1\"")
        assertThat(NotebookTable.field("")).isEqualTo("")
    }

    @Test
    fun `a note keeps to its line, and the file is named by its day`() {
        assertThat(NotebookTable.csv(listOf("one\r\ntwo"), listOf("A"), emptyList())).isEqualTo("# one two\r\nA\r\n")
        assertThat(NotebookTable.fileName(LocalDate.of(2026, 12, 20))).isEqualTo("thatstheword-notebook-2026-12-20.csv")
    }
}
