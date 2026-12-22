package com.callbackdev.thatstheword.core.designsystem.words

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * A date inside a sentence (PLANNING.md §7.1), on every day of a month: Italian elides the article
 * before the 8th and the 11th and before no other, and the other two languages never do.
 */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "en-rGB-w411dp-h2400dp")
class DatesTest {
    @get:Rule val compose = createComposeRule()

    private fun everyDay(on: (Int) -> String, since: (Int) -> String) {
        val days = (1..31).map { LocalDate.of(2027, 1, it) }
        compose.setContent {
            Column {
                days.forEach {
                    Text(onDate(it, withYear = false))
                    Text(sinceDate(it, withYear = true))
                }
            }
        }
        for (day in 1..31) {
            compose.onNodeWithText(on(day)).assertIsDisplayed()
            compose.onNodeWithText(since(day)).assertIsDisplayed()
        }
    }

    @Test
    fun `in English`() = everyDay(on = { "on $it January" }, since = { "since $it January 2027" })

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h2400dp")
    fun `in Italian - the 8th and the 11th elide the article`() = everyDay(
        on = { if (it == 8 || it == 11) "l’$it gennaio" else "il $it gennaio" },
        since = { if (it == 8 || it == 11) "dall’$it gennaio 2027" else "dal $it gennaio 2027" },
    )

    @Test
    @Config(qualifiers = "es-rES-w411dp-h2400dp")
    fun `in Spanish`() = everyDay(on = { "el $it de enero" }, since = { "desde el $it de enero de 2027" })
}
