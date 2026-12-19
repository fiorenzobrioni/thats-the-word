package com.callbackdev.thatstheword.widget

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.thatstheword.core.domain.words.Alphabet
import com.callbackdev.thatstheword.core.domain.words.Lexicon
import com.callbackdev.thatstheword.core.domain.words.meaning
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.words.AssetWordFiles
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale

/**
 * The notebook card's sample in each interface language (PLANNING.md §7.9): a word the game could
 * hide, in another language than the player's, saying what a placed card would say of it. The
 * sample is a string and the card reads the words' files, so a sample written by hand, or left
 * behind by a rebuild of the words, shows a card no player would see: it is told here.
 */
@RunWith(AndroidJUnit4::class)
class NotebookSampleTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val files = AssetWordFiles(context.assets)

    private fun resources(locale: Locale) =
        context.createConfigurationContext(Configuration(context.resources.configuration).apply { setLocale(locale) })

    @Test
    fun `the sample says what the words' files say of its word`() {
        for (locale in listOf(Locale.ENGLISH, Locale.ITALIAN, Locale.forLanguageTag("es"))) {
            val speaks = checkNotNull(Language.ofTag(locale.language))
            val day = checkNotNull(WidgetSamples.notebookModel(resources(locale)).notebook)
            assertWithMessage("$locale's sample is a word of another language").that(day.language).isNotEqualTo(speaks)

            val written = checkNotNull(day.written)
            val word = checkNotNull(Alphabet.of(day.language).fold(written)) { "«$written» in ${day.language}" }
            val lexicon = Lexicon(files, day.language, word.length)
            assertWithMessage("«$written» is a word the game could hide in ${day.language}")
                .that(lexicon.solutions.levelOf(word))
                .isNotNull()

            // As `WidgetModelLoader` builds a placed card's day from the same meaning.
            val meaning = lexicon.meaning(word, speaks)
            assertWithMessage("«$written» as it is written").that(meaning.written.first()).isEqualTo(written)
            assertWithMessage("«$written» is its own lemma").that(meaning.lemma).isNull()
            assertWithMessage("«$written» in $speaks")
                .that(meaning.translations.joinToString(", "))
                .isEqualTo(day.translations)
            assertWithMessage("what «$written» means in $speaks").that(meaning.meaning).isEqualTo(day.meaning)
        }
    }
}
