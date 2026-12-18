package com.callbackdev.thatstheword.core.data

import com.callbackdev.thatstheword.core.domain.words.Lexicon
import com.callbackdev.thatstheword.core.domain.words.WordFiles
import com.callbackdev.thatstheword.core.model.GameSetup
import com.callbackdev.thatstheword.core.model.Language
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The three game languages' words of every length, each opened the first time it is asked for and
 * kept for the app's life: a file is mapped once, and its pages are the system's to keep or drop
 * (PLANNING.md §9). Five letters are the daily's; free play has four to seven (PLANNING.md §4.7),
 * and a Bridge plays every length (PLANNING.md §4.12).
 */
@Singleton
class Lexicons @Inject constructor(private val files: WordFiles) {
    private val lexicons = ConcurrentHashMap<Pair<Language, Int>, Lexicon>()

    fun of(language: Language, length: Int = GameSetup.LENGTH): Lexicon =
        lexicons.getOrPut(language to length) { Lexicon(files, language, length) }
}
