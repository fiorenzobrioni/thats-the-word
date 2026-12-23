package com.callbackdev.thatstheword.core.words

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.thatstheword.core.domain.words.Alphabet
import com.callbackdev.thatstheword.core.domain.words.Lexicon
import com.callbackdev.thatstheword.core.model.Language
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test
import org.junit.runner.RunWith
import java.util.zip.CRC32

/**
 * A day's word is the same on every phone and in every version (PLANNING.md §6.5): the schedule only
 * grows at its end. `tools/words/` refuses to change an entry; this refuses a file changed by any other
 * hand, or a decoder that reads it otherwise. **From 1.0.0, the first release, a value here that fails is
 * a fault in the change that made it fail, never a value to write again.** A schedule made longer passes:
 * only the days it had are looked at. A checksum, so no word of a day is written here.
 */
@RunWith(AndroidJUnit4::class)
class ScheduleContractTest {
    private val files = AssetWordFiles(ApplicationProvider.getApplicationContext<android.content.Context>().assets)

    @Test
    fun `the first ten years of days are the words they were, in every language`() {
        for (language in Language.entries) {
            val daily = Lexicon(files, language).daily
            assertThat(daily.size).isAtLeast(DAYS)
            val alphabet = Alphabet.of(language)
            val crc = CRC32()
            for (day in 1..DAYS) crc.update("${alphabet.keyForm(daily.word(day))}\n".toByteArray())
            assertWithMessage("$language").that(crc.value).isEqualTo(SCHEDULES.getValue(language))
        }
    }

    private companion object {
        /** The days the schedules held when they were pinned: 1 December 2026 to 1 December 2036. */
        const val DAYS = 3_654

        /** The CRC-32 of each language's days, a word a line in its key form. */
        val SCHEDULES = mapOf(
            Language.ITALIAN to 1_496_072_349L,
            Language.ENGLISH to 2_400_222_137L,
            Language.SPANISH to 2_856_110_731L,
        )
    }
}
