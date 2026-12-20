package com.callbackdev.thatstheword.core.domain.notebook

import java.time.LocalDate

/**
 * The notebook as a table to take away (PLANNING.md §11 Phase 14, Open 43 (e)): a CSV file, as
 * RFC 4180 writes one (fields between quotes when they hold a comma, a quote or a line's end; lines
 * ended by CR LF), that a spreadsheet or a flashcard app opens. Its first lines, each begun by `#`,
 * say what it is and credit the meanings' sources and their licence: a file that leaves the app
 * carries Wiktionary's text, and CC BY-SA asks for the credit wherever the text goes.
 *
 * What the columns are called and what the cells say are the interface's, given by the caller; the
 * table only writes them.
 */
object NotebookTable {
    /** The name the system's file picker offers, dated: `thatstheword-notebook-2026-12-20.csv`. */
    fun fileName(today: LocalDate): String = "thatstheword-notebook-$today.csv"

    /** [notes] as the file's first lines, then [header], then one line a row of [rows]. */
    fun csv(notes: List<String>, header: List<String>, rows: List<List<String>>): String = buildString {
        notes.forEach { append("# ").append(it.replace(LINE_END, " ")).append(CRLF) }
        (listOf(header) + rows).forEach { row ->
            row.joinTo(this, separator = ",", transform = ::field)
            append(CRLF)
        }
    }

    /** One cell: between quotes, its quotes doubled, when it holds what would end it. */
    fun field(text: String): String =
        if (text.any { it == ',' || it == '"' || it == '\n' || it == '\r' } || text.startsWith('#')) {
            "\"" + text.replace("\"", "\"\"") + "\""
        } else {
            text
        }

    private const val CRLF = "\r\n"
    private val LINE_END = Regex("[\r\n]+")
}
