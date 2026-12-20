package com.callbackdev.thatstheword.core.domain.notebook

import com.callbackdev.thatstheword.core.domain.words.Lexicon
import com.callbackdev.thatstheword.core.domain.words.meaning
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Level
import com.callbackdev.thatstheword.core.model.Word

/**
 * The notebook's search beyond the notebook (PLANNING.md §11 Phase 14, Open 43 (f)): the words a
 * game may hide, the **solutions** of every level and length, found by what is typed. Never the
 * accepted words: among them are those the editions' labels keep out of the solutions, and the owner
 * wants an unwanted word kept out of the app (PLANNING.md §6.2). A solution with nothing to say in
 * the interface's language is left out too: the search is a dictionary's, not a list.
 *
 * A word matches as the notebook's search does ([Notebook.fold]: no case, no marks), by a written
 * form or by a translation into the interface's language; the closest first: the word itself, a
 * translation that is the query, a word or translation that begins with it, then one that holds it;
 * then the shorter, then in the letters' order.
 */
class Dictionary private constructor(private val entries: List<Entry>) {
    private class Entry(
        val language: Language,
        val word: Word,
        val written: List<String>,
        val translations: List<String>,
    )

    /** How many solutions the index holds, each with something to say. */
    val size: Int get() = entries.size

    /**
     * At most [limit] solutions matching [query], of [language] or of every one, each a language
     * and a word, none of those [leaveOut] names (the words the notebook holds). Nothing for a
     * query shorter than [MIN_QUERY] letters: a letter or two would match half the files.
     */
    fun search(
        query: String,
        language: Language?,
        limit: Int = LIMIT,
        leaveOut: (Language, Word) -> Boolean = { _, _ -> false },
    ): List<Pair<Language, Word>> {
        val wanted = Notebook.fold(query)
        if (wanted.length < MIN_QUERY) return emptyList()
        return entries.asSequence()
            .filter { language == null || it.language == language }
            .mapNotNull { entry -> rank(entry, wanted)?.let { entry to it } }
            .filterNot { (entry, _) -> leaveOut(entry.language, entry.word) }
            .sortedWith(compareBy({ it.second }, { it.first.word.length }, { it.first.written.first() }))
            .take(limit)
            .map { (entry, _) -> entry.language to entry.word }
            .toList()
    }

    private fun rank(entry: Entry, wanted: String): Int? = when {
        entry.written.any { it == wanted } -> 0
        entry.translations.any { it == wanted } -> 1
        entry.written.any { it.startsWith(wanted) } -> 2
        entry.translations.any { translation -> translation.split(' ').any { it.startsWith(wanted) } } -> 3
        entry.written.any { it.contains(wanted) } || entry.translations.any { it.contains(wanted) } -> 4
        else -> null
    }

    companion object {
        const val MIN_QUERY = 3
        const val LIMIT = 20

        /** Every solution of [lexicons] (a language and a length each), read for [interfaceLanguage]. */
        fun of(lexicons: List<Lexicon>, interfaceLanguage: Language): Dictionary = Dictionary(
            lexicons.flatMap { lexicon ->
                lexicon.solutions.at(Level.COMPLETE).mapNotNull { word ->
                    val meaning = lexicon.meaning(word, interfaceLanguage)
                    if (!meaning.known) return@mapNotNull null
                    Entry(
                        language = lexicon.language,
                        word = word,
                        written = meaning.written.map(Notebook::fold),
                        translations = meaning.translations.map(Notebook::fold),
                    )
                }
            },
        )
    }
}
