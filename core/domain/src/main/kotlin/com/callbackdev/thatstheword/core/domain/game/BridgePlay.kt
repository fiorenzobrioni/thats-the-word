package com.callbackdev.thatstheword.core.domain.game

import com.callbackdev.thatstheword.core.domain.words.Alphabet
import com.callbackdev.thatstheword.core.domain.words.Lexicon
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Level
import com.callbackdev.thatstheword.core.model.Word
import kotlin.random.Random

/**
 * One meaning in the languages a Bridge is played in (PLANNING.md §4.12): a word a language,
 * *gatto / cat / gato*. Equal by its words, so a meaning drawn before is known again.
 */
data class Concept(val words: Map<Language, Word>) {
    /** The languages, in the languages' order: the Bridge's grids, left to right. */
    val languages: List<Language> get() = Language.entries.filter { it in words }

    fun word(language: Language): Word = words.getValue(language)
}

/**
 * Bridge (VISION §8, PLANNING.md §4.12; the owner, PLANNING §15, 14 Dec 2026, Open 28): one meaning
 * in the player's two or three languages, a grid a language, six attempts each, played in any
 * order; won when every grid is found.
 *
 * Its meanings are found in the words' files the app ships (the owner's choice, PLANNING §15,
 * «Phase 10c»): a word of each language, a solution of Base or Intermediate from 3 to 8 letters,
 * each the others' translation both ways (the glossary holds only reliable translations,
 * PLANNING.md §6.4), and no two written the same as typed (*bar / bar / bar*, *casa / house /
 * casa*: one found would give the other away).
 */
object BridgePlay {
    const val ATTEMPTS = 6
    val LENGTHS: IntRange = 3..8

    /** The levels a Bridge draws from in every language: the common words (the owner, Open 28). */
    val LEVEL: Level = Level.INTERMEDIATE

    /**
     * The languages a Bridge is played in: the player's [chosen] two or three; else the game
     * language and the interface's; else, when those are one, all three.
     */
    fun languagesOf(chosen: Set<Language>, gameLanguage: Language, interfaceLanguage: Language): List<Language> {
        val languages = chosen.takeIf { it.size >= 2 }
            ?: setOf(gameLanguage, interfaceLanguage).takeIf { it.size == 2 }
            ?: Language.entries.toSet()
        return Language.entries.filter { it in languages }
    }

    /**
     * Every meaning a Bridge in [languages] (two or three) can ask, in a fixed order; [lexicon]
     * gives a language's words of a length.
     */
    fun concepts(languages: List<Language>, lexicon: (Language, Int) -> Lexicon): List<Concept> {
        val words: Map<Language, Map<Word, Lexicon>> = languages.associateWith { language ->
            LENGTHS.flatMap { length ->
                val its = lexicon(language, length)
                its.solutions.at(LEVEL).map { it to its }
            }.toMap()
        }
        return concepts(languages, { words.getValue(it).keys }) { language, word, other ->
            words.getValue(language).getValue(word).gloss(word, other)?.translations.orEmpty()
        }
    }

    /**
     * The same, from [common], a language's common solutions of every length, in their order, and
     * [translations], a word's translations into another language as the glossary writes them.
     */
    fun concepts(
        languages: List<Language>,
        common: (Language) -> Collection<Word>,
        translations: (Language, Word, Language) -> List<String>,
    ): List<Concept> {
        require(languages.size in 2..3 && languages.toSet().size == languages.size) { "two or three languages" }
        val solutions = languages.associateWith { common(it).toSet() }
        val known = HashMap<Pair<Language, Word>, Map<Language, Set<Word>>>()
        fun translated(language: Language, word: Word): Map<Language, Set<Word>> = known.getOrPut(language to word) {
            languages.filter { it != language }.associateWith { other ->
                val alphabet = Alphabet.of(other)
                translations(language, word, other)
                    .mapNotNullTo(LinkedHashSet()) { alphabet.fold(it) }
                    .filterTo(LinkedHashSet()) { it in solutions.getValue(other) }
            }
        }
        val pivot = languages.first()
        val found = LinkedHashSet<Concept>()
        for (word in common(pivot)) {
            var partial = listOf(mapOf(pivot to word))
            for (other in languages.drop(1)) {
                partial =
                    partial.flatMap { words -> translated(pivot, word).getValue(other).map { words + (other to it) } }
            }
            for (words in partial) {
                if (mutual(words, ::translated) && distinct(words)) found += Concept(words)
            }
        }
        return found.toList()
    }

    /** Each word the others' translation, both ways. */
    private fun mutual(
        words: Map<Language, Word>,
        translations: (Language, Word) -> Map<Language, Set<Word>>,
    ): Boolean = words.all { (language, word) ->
        val its = translations(language, word)
        words.all { (other, translation) -> other == language || translation in its.getValue(other) }
    }

    /** No two words written the same as typed: one found would give the other away. */
    private fun distinct(words: Map<Language, Word>): Boolean {
        val keys = words.map { (language, word) -> Alphabet.of(language).keyForm(word) }
        return keys.toSet().size == keys.size
    }

    /**
     * A meaning to play: [concepts] as [concepts] gives them, [history] the past Bridges in the
     * same languages, each with whether every grid was found, oldest first; drawn by free play's
     * rules (never a recent one nor one crossed, until they run out).
     */
    fun draw(concepts: List<Concept>, history: List<Pair<Concept, Boolean>>, random: Random): Concept =
        FreePlay.drawAny(concepts, history, random)
}
