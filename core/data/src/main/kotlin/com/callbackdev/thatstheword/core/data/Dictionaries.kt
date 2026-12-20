package com.callbackdev.thatstheword.core.data

import com.callbackdev.thatstheword.core.domain.game.BridgePlay
import com.callbackdev.thatstheword.core.domain.notebook.Dictionary
import com.callbackdev.thatstheword.core.model.Language
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The notebook's search beyond the notebook (PLANNING.md §11 Phase 14): every solution of the three
 * languages and every length, read once for an interface language, the first time a search asks
 * for it, and kept for the app's life (a few megabytes; the files themselves are the system's to
 * keep or drop, PLANNING.md §9). Built off the main thread by whoever asks.
 */
@Singleton
class Dictionaries @Inject constructor(private val lexicons: Lexicons) {
    private val dictionaries = ConcurrentHashMap<Language, Dictionary>()

    fun of(interfaceLanguage: Language): Dictionary = dictionaries.getOrPut(interfaceLanguage) {
        Dictionary.of(
            Language.entries.flatMap { language -> BridgePlay.LENGTHS.map { lexicons.of(language, it) } },
            interfaceLanguage,
        )
    }
}
