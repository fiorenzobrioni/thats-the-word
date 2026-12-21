package com.callbackdev.thatstheword.core.designsystem

import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.thatstheword.core.designsystem.components.ChoiceSegments
import com.callbackdev.thatstheword.core.designsystem.theme.ThatsTheWordTheme
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Every choice stands in the middle of the track, whichever of them needs a second line; and where
 * a word would be broken in two, they stand one under the other.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
class ChoiceSegmentsTest {
    @get:Rule val compose = createComposeRule()

    private fun draw(options: List<String>) {
        compose.setContent {
            ThatsTheWordTheme {
                ChoiceSegments(
                    options = options,
                    selected = options.first(),
                    label = { it },
                    onSelect = {},
                    tag = { "choice $it" },
                    modifier = Modifier.width(320.dp).testTag(TRACK),
                )
            }
        }
    }

    private fun assertCentred(options: List<String>) {
        val track = compose.onNodeWithTag(TRACK).getUnclippedBoundsInRoot()
        options.forEach { option ->
            val choice = compose.onNodeWithTag("choice $option").getUnclippedBoundsInRoot()
            val words = compose.onNodeWithText(option, useUnmergedTree = true).getUnclippedBoundsInRoot()
            assertWithMessage("the height of «$option»").that(choice.height.value)
                .isWithin(TOLERANCE).of(track.height.value)
            assertWithMessage("the middle of «$option»").that(words.middle).isWithin(TOLERANCE).of(track.middle)
        }
    }

    @Test
    fun `one line stays in the middle beside a choice of two`() {
        val options = listOf("Come il telefono", "Meno", "Pieno")
        draw(options)
        val two = compose.onNodeWithText(options[0], useUnmergedTree = true).getUnclippedBoundsInRoot()
        val one = compose.onNodeWithText(options[1], useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertThat(two.height.value).isGreaterThan(one.height.value * 1.5f)
        assertCentred(options)
    }

    @Test
    fun `choices of one line each keep the track's least height`() {
        val options = listOf("Tutto", "Meno", "Pieno")
        draw(options)
        assertThat(compose.onNodeWithTag(TRACK).getUnclippedBoundsInRoot().height.value).isWithin(TOLERANCE).of(48f)
        assertCentred(options)
    }

    @Test
    @Config(qualifiers = "en-rGB-w411dp-h891dp-xxhdpi", fontScale = 2f)
    fun `a word that would be broken puts the choices one under the other, each on one line`() {
        val options = listOf("Italian", "English", "Spanish")
        draw(options)
        val track = compose.onNodeWithTag(TRACK).getUnclippedBoundsInRoot()
        val choices = options.map { compose.onNodeWithTag("choice $it").getUnclippedBoundsInRoot() }
        choices.forEach { assertThat(it.width.value).isWithin(TOLERANCE).of(track.width.value) }
        choices.zipWithNext { above, below ->
            assertThat(below.top.value).isWithin(TOLERANCE).of(above.bottom.value)
            assertThat(below.height.value).isWithin(TOLERANCE).of(above.height.value)
        }
        options.forEach { option ->
            val layouts = mutableListOf<TextLayoutResult>()
            compose.onNodeWithText(option, useUnmergedTree = true)
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            assertWithMessage("the lines of «$option»").that(layouts.single().lineCount).isEqualTo(1)
        }
    }

    private val DpRect.middle: Float get() = (top.value + bottom.value) / 2f

    private companion object {
        const val TRACK = "track"

        /** A pixel or two of rounding, in dp. */
        const val TOLERANCE = 0.7f
    }
}
