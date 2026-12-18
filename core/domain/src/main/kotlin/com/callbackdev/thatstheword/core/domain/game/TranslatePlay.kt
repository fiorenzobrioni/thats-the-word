package com.callbackdev.thatstheword.core.domain.game

import com.callbackdev.thatstheword.core.domain.words.Alphabet
import com.callbackdev.thatstheword.core.domain.words.Lexicon
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Level
import com.callbackdev.thatstheword.core.model.Word
import kotlin.random.Random

/**
 * Translate (VISION §8, PLANNING.md §4.10): a word shown in the interface language, its translation
 * to find in the game language. Its words are the level's that have a translation into the
 * interface language (only a reliable one is in the glossary: PLANNING.md §6.4), and none whose
 * translation is the word itself (*radio*, *piano*: the word shown would be the answer). It draws
 * by free play's rules, over Translate's own history, and among free play's letters: it follows
 * them as it follows the level, on its four attempts whatever the word's length.
 */
object TranslatePlay {
    /**
     * The words of [level] that Translate can ask, in the order of the level; [translations] gives
     * a word's translations into the interface language, best first.
     */
    fun words(level: List<Word>, alphabet: Alphabet, translations: (Word) -> List<String>): List<Word> =
        level.filter { word ->
            val shown = translations(word)
            shown.isNotEmpty() && shown.none { alphabet.fold(it) == word }
        }

    /** The [lexicon]'s words at [level] that Translate can ask a player of [interfaceLanguage]. */
    fun words(lexicon: Lexicon, level: Level, interfaceLanguage: Language): List<Word> {
        require(interfaceLanguage != lexicon.language) { "Translate is played in a language not the interface's" }
        val alphabet = Alphabet.of(lexicon.language)
        return words(lexicon.solutions.at(level), alphabet) { prompt(lexicon, it, interfaceLanguage) }
    }

    /**
     * The words Translate can ask at [level] when free play's [letters] are chosen (PLANNING.md
     * §4.10): each length's own, [lexicon] giving a length's files, as one pool, the shortest first,
     * as free play's are ([FreePlay.pool]). A length comes as often as it has words to translate.
     */
    fun words(letters: Set<Int>, level: Level, interfaceLanguage: Language, lexicon: (Int) -> Lexicon): List<Word> =
        FreePlay.pool(letters) { length -> words(lexicon(length), level, interfaceLanguage) }

    /** What Translate shows for [solution]: its translations into [interfaceLanguage], best first. */
    fun prompt(lexicon: Lexicon, solution: Word, interfaceLanguage: Language): List<String> =
        lexicon.gloss(solution, interfaceLanguage)?.translations.orEmpty()

    /**
     * A word to translate: [words] as [words] gives them, [history] Translate's past games of the
     * language, oldest first, drawn by free play's rules (never a recent one nor one solved, until
     * they run out).
     */
    fun draw(words: List<Word>, history: List<FreePlay.Played>, random: Random): Word =
        FreePlay.draw(words, history, random)
}
