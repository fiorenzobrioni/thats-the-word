package com.callbackdev.thatstheword.feature.guide

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.thatstheword.core.designsystem.theme.ThatsTheWordTheme
import com.callbackdev.thatstheword.core.testing.walkPage
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The guide (PLANNING.md §7.10), walked whole in the three languages, dark, at twice the text size
 * and on an open foldable: a heading first, every target and label checked on every screen, no
 * text cut; its examples drawn and the keyboard's read on a touch.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rGB-w411dp-h891dp-xxhdpi")
class GuideScreenTest {
    @get:Rule val compose = createComposeRule()

    private var back = 0

    private fun draw(dark: Boolean = false) {
        compose.setContent { ThatsTheWordTheme(darkTheme = dark) { GuideScreen(onBack = { back++ }) } }
        compose.waitForIdle()
    }

    private fun walk(name: String) = compose.walkPage(hasTestTag(GuideTags.PAGE), name, maxScreens = 60)

    @Test
    fun `in English, the whole guide`() {
        draw()
        walk("guide")
    }

    @Test
    fun `the examples are drawn, and a key says its mark when touched`() {
        draw()
        compose.onNodeWithTag(GuideTags.RULES_ROW).performScrollTo().assertExists()
        compose.onNodeWithTag(GuideTags.TWICE_ROW).performScrollTo().assertExists()
        compose.onNodeWithText("Touch a key").performScrollTo().assertExists()
        compose.onNodeWithTag(GuideTags.key('T')).performScrollTo().performClick()
        compose.onNodeWithText("T, elsewhere").assertExists()
        // The short word's two tries, each read as a row of the game is.
        compose.onNodeWithTag(GuideTags.SHORT).performScrollTo().assertExists()
        compose.onNodeWithContentDescription(
            "Example row: L, not in the word; A, in its place; K, in its place; E, in its place",
        ).assertExists()
        compose.onNodeWithContentDescription(
            "Example row: T, not in the word; A, in its place; K, in its place; E, in its place",
        ).assertExists()
        compose.onNodeWithText(
            "An example: the word to find is CAKE. LAKE, then TAKE: three letters in their place each time, " +
                "and the word still to find.",
        ).assertExists()
        compose.onNodeWithTag(GuideTags.LADDER).performScrollTo().assertExists()
        compose.onNodeWithTag(GuideTags.GRIDS_KEY).performScrollTo().assertExists()
        compose.onNodeWithTag(GuideTags.SHARE).performScrollTo().assertExists()
        compose.onNodeWithText("Back", useUnmergedTree = true).assertDoesNotExist()
        assertThat(back).isEqualTo(0)
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `in Italian`() {
        draw()
        walk("guide-it")
    }

    @Test
    @Config(qualifiers = "es-rES-w411dp-h891dp-xxhdpi")
    fun `in Spanish`() {
        draw()
        walk("guide-es")
    }

    @Test
    fun `in the dark`() {
        draw(dark = true)
        walk("guide-dark")
    }

    @Test
    @Config(qualifiers = "en-rGB-w411dp-h891dp-xxhdpi", fontScale = 2f)
    fun `at twice the text size`() {
        draw()
        walk("guide-large-text")
    }

    @Test
    @Config(qualifiers = "es-rES-w841dp-h701dp-xxhdpi")
    fun `on an open foldable`() {
        draw()
        walk("guide-foldable")
    }
}
