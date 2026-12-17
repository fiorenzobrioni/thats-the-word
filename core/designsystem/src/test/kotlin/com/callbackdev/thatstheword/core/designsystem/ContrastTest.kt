package com.callbackdev.thatstheword.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.callbackdev.thatstheword.core.designsystem.theme.FeedbackColors
import com.callbackdev.thatstheword.core.designsystem.theme.PictureColors
import com.callbackdev.thatstheword.core.designsystem.theme.accentOn
import com.callbackdev.thatstheword.core.designsystem.theme.schemeFor
import com.callbackdev.thatstheword.core.designsystem.theme.widgetCardContainer
import com.callbackdev.thatstheword.core.model.AppPalette
import com.callbackdev.thatstheword.core.model.WidgetCardColor
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test

/**
 * Every ink the app sets text in reads on every ground it stands on, in both dresses and both
 * themes: WCAG's 4.5:1 for text, the Accessibility Scanner's threshold. The generated schemes are
 * never hand-edited, so this pins the pairs the screens use. A screen that sets text on a new pair
 * adds it here; the feedback's colours have their own pairs.
 */
class ContrastTest {
    private val dresses = AppPalette.entries.flatMap { palette ->
        listOf(false, true).map { dark ->
            Dress("$palette ${if (dark) "dark" else "light"}", schemeFor(palette, dark))
        }
    }

    private class Dress(val name: String, val scheme: ColorScheme)

    @Test
    fun `text reads on every ground it is set on`() {
        for (dress in dresses) {
            val s = dress.scheme
            val grounds = listOf(
                "surface" to s.surface,
                "surfaceContainerLow" to s.surfaceContainerLow,
                "surfaceContainer" to s.surfaceContainer,
                // A tile before its feedback: the start page's word, the letters being typed.
                "surfaceContainerHigh" to s.surfaceContainerHigh,
                "surfaceContainerHighest" to s.surfaceContainerHighest,
            )
            for ((ground, color) in grounds) {
                expect(dress, "onSurface on $ground", s.onSurface, color)
                expect(dress, "onSurfaceVariant on $ground", s.onSurfaceVariant, color)
                expect(dress, "primary on $ground", s.primary, color)
                expect(dress, "error on $ground", s.error, color)
            }
            expect(dress, "onPrimary on primary", s.onPrimary, s.primary)
            expect(dress, "onPrimaryContainer on primaryContainer", s.onPrimaryContainer, s.primaryContainer)
            expect(dress, "onSecondaryContainer on secondaryContainer", s.onSecondaryContainer, s.secondaryContainer)
            expect(dress, "onErrorContainer on errorContainer", s.onErrorContainer, s.errorContainer)
            expect(dress, "inverseOnSurface on inverseSurface", s.inverseOnSurface, s.inverseSurface)
        }
    }

    @Test
    fun `the accent reads wherever it is spent`() {
        // The app's own colour (PLANNING.md §7.12): a line set on a page's grounds, a button's words
        // on its ground, in every dress and theme; and on a dark page the button stands apart from
        // the page by more than its words alone.
        for (dress in dresses) {
            val s = dress.scheme
            val accent = accentOn(s.surface)
            val grounds = listOf(
                "surface" to s.surface,
                "surfaceContainerLow" to s.surfaceContainerLow,
                "surfaceContainer" to s.surfaceContainer,
                "surfaceContainerHigh" to s.surfaceContainerHigh,
                // A milestone's note.
                "surfaceContainerHighest" to s.surfaceContainerHighest,
            )
            for ((ground, color) in grounds) expect(dress, "the accent's ink on $ground", accent.ink, color)
            expect(dress, "a button's words on the accent", accent.onGround, accent.ground)
            // Today's button stands on the page's group.
            assertWithMessage("${dress.name}: the accent's button on its card")
                .that(contrast(accent.ground, s.surfaceContainer)).isAtLeast(BUTTON_CONTRAST)
        }
    }

    @Test
    fun `every letter reads on its mark`() {
        // The feedback's own colours, the same in every dress and theme (PLANNING.md §7.2).
        expect(null, "a letter in its right place", FeedbackColors.OnRightPlace, FeedbackColors.RightPlace)
        expect(null, "a letter elsewhere", FeedbackColors.OnElsewhere, FeedbackColors.Elsewhere)
        for (dress in dresses) {
            val s = dress.scheme
            // An absent letter's tile, and an absent letter's key, sunk into the page.
            expect(dress, "an absent letter", s.onSurfaceVariant, s.surfaceContainerHighest)
            expect(dress, "an absent key", s.onSurfaceVariant, s.surfaceContainerLow)
            // A key not yet tried, and Enter and Delete.
            expect(dress, "an untried key", s.onSurface, s.surfaceContainerHighest)
        }
    }

    @Test
    fun `the right place stands out on a dark page by its rim`() {
        // Where the ink blue is nearly the page's darkness and an absent letter's (both square),
        // its rim is what sets it apart: 3:1 from every dark ground, the contrast a shape needs.
        for (dress in dresses.filter { it.scheme.surface.luminance() < 0.2f }) {
            val s = dress.scheme
            val grounds = listOf(s.surface, s.surfaceContainerLow, s.surfaceContainer, s.surfaceContainerHighest)
            for (ground in grounds) {
                assertWithMessage("${dress.name}: the right place's rim on its ground")
                    .that(contrast(FeedbackColors.RightPlaceRim, ground))
                    .isAtLeast(3.0)
            }
        }
        // Every dark dress is a dark page to the rim, and no light one is.
        assertThat(dresses.count { it.scheme.surface.luminance() < 0.2f }).isEqualTo(AppPalette.entries.size)
        assertWithMessage("the rim beside the ink blue itself")
            .that(contrast(FeedbackColors.RightPlaceRim, FeedbackColors.RightPlace))
            .isAtLeast(3.0)
    }

    @Test
    fun `the shared picture reads`() {
        // One look on every phone (PLANNING.md §7.6): its words and its numbers on its ground.
        expect(null, "the picture's ink", PictureColors.Ink, PictureColors.Ground)
        expect(null, "the picture's quiet ink", PictureColors.QuietInk, PictureColors.Ground)
    }

    @Test
    fun `the home-screen card's inks read on each of its colours`() {
        // The card's colour grounds carry white, and its quiet ink at 75% (docs/adr/0004).
        for (color in WidgetCardColor.entries) {
            val ground = widgetCardContainer(color)
            expect(null, "white on the $color card", Color.White, ground)
            expect(null, "the quiet ink on the $color card", Color.White.copy(alpha = 0.75f), ground)
            // A word found's tiles take the right place's light tone on a dark card (the ink blue
            // is as dark as the cards: `CardPalette.found`), 3:1 from the ground, the contrast a
            // shape needs.
            assertWithMessage("the found tiles on the $color card")
                .that(contrast(FeedbackColors.RightPlaceRim, ground))
                .isAtLeast(3.0)
        }
    }

    private fun expect(dress: Dress?, what: String, ink: Color, ground: Color) {
        val ratio = contrast(ink.compositeOver(ground), ground)
        assertWithMessage(
            "${dress?.name ?: "feedback"}: $what is ${"%.2f".format(ratio)}:1",
        ).that(ratio).isAtLeast(TEXT_CONTRAST)
    }

    private fun contrast(a: Color, b: Color): Double {
        val (light, dark) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (light + 0.05) / (dark + 0.05)
    }

    private companion object {
        const val TEXT_CONTRAST = 4.5

        /** A filled button against the card it stands on: WCAG's 3:1 for a control's shape. */
        const val BUTTON_CONTRAST = 3.0
    }
}
