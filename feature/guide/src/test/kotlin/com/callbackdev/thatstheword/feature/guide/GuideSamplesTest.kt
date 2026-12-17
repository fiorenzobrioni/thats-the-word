package com.callbackdev.thatstheword.feature.guide

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.thatstheword.core.domain.game.LadderPlay
import com.callbackdev.thatstheword.core.domain.words.Alphabet
import com.callbackdev.thatstheword.core.domain.words.Lexicon
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Mark
import com.callbackdev.thatstheword.core.words.AssetWordFiles
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale

/**
 * The guide's examples in each interface language (PLANNING.md §7.10): every word a word of the game,
 * the word to find one the game could ask, and each example showing what its caption says, as the
 * engine marks it. A translator who changes a word and breaks an example is told here.
 */
@RunWith(AndroidJUnit4::class)
class GuideSamplesTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val files = AssetWordFiles(context.assets)

    private fun resources(locale: Locale) =
        context.createConfigurationContext(Configuration(context.resources.configuration).apply { setLocale(locale) })

    private val locales = listOf(Locale.ENGLISH, Locale.ITALIAN, Locale.forLanguageTag("es"))

    @Test
    fun `every example is a word of the game, and shows what its caption says`() {
        for (locale in locales) {
            val c = resources(locale)
            val language = checkNotNull(Language.ofTag(c.getString(R.string.guide_sample_language)))
            assertWithMessage(
                "$locale's examples are in its own language",
            ).that(language.tag).isEqualTo(locale.language)
            val lexicon = Lexicon(files, language)
            val alphabet = Alphabet.of(language)
            val forms = listOf(
                R.string.guide_sample_solution,
                R.string.guide_sample_try,
                R.string.guide_sample_twice,
                R.string.guide_sample_next,
            ).map { c.getString(it) }
            for (form in forms) {
                val word = alphabet.parse(form)
                assertWithMessage("«$form» in $language").that(word).isNotNull()
                assertWithMessage(
                    "«$form» is accepted in $language",
                ).that(lexicon.accepted.contains(checkNotNull(word))).isTrue()
            }
            // The words to find are ones the game could ask: solutions, both of the Ladder's.
            for (form in listOf(forms[0], forms[3])) {
                assertWithMessage("«$form» is a solution in $language")
                    .that(lexicon.solutions.levelOf(checkNotNull(alphabet.parse(form))))
                    .isNotNull()
            }
            val samples = GuideSamples.of(language.tag, forms[0], forms[1], forms[2], forms[3], locale)
            // The first try shows the three marks, each beside its words in the guide.
            assertWithMessage("$language's try").that(samples.tryRow.map { it.mark }.toSet())
                .containsExactly(Mark.RIGHT_PLACE, Mark.ELSEWHERE, Mark.ABSENT)
            // The try with a letter twice: a letter typed more often than the word has it, one of
            // its copies in its place and another sunk.
            val twice = samples.twiceRow.groupBy { it.letter }.values.firstOrNull { copies ->
                copies.size >= 2 && copies.any { it.mark == Mark.RIGHT_PLACE } && copies.any { it.mark == Mark.ABSENT }
            }
            assertWithMessage("$language's try with a letter twice").that(twice).isNotNull()
            // The caption names that letter.
            val letter = checkNotNull(twice).first().letter
            assertThat(c.getString(R.string.guide_rules_twice_caption, "", "")).contains(" $letter ")
            // The Ladder's next word is one the Ladder could draw after the first.
            assertWithMessage("$language's ladder").that(
                LadderPlay.fits(checkNotNull(alphabet.parse(forms[0])), checkNotNull(alphabet.parse(forms[3]))),
            ).isTrue()
            assertThat(samples.foundRow.all { it.mark == Mark.RIGHT_PLACE }).isTrue()
            // The shared text: the three tries, the last all in place, and never the word.
            val text = samples.shareText("That’s The Word", "x")
            assertThat(text.lines()).hasSize(5)
            assertThat(text.uppercase(locale)).doesNotContain(samples.solutionShown)
        }
    }

    @Test
    fun `a key keeps its letter's best mark`() {
        val samples = GuideSamples.of("en", "plant", "train", "paper", "panel", Locale.ENGLISH)
        val keys = samples.keys.associate { it.letter to it.mark }
        // A: in its place in TRAIN, elsewhere in PAPER: the key keeps its place.
        assertThat(keys['A']).isEqualTo(Mark.RIGHT_PLACE)
        assertThat(keys['P']).isEqualTo(Mark.RIGHT_PLACE)
        assertThat(keys['R']).isEqualTo(Mark.ABSENT)
        assertThat(keys['T']).isEqualTo(Mark.ELSEWHERE)
    }
}
