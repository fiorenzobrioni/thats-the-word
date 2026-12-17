package com.callbackdev.thatstheword.widget.config

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.thatstheword.core.designsystem.theme.ThatsTheWordTheme
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.WidgetCardColor
import com.callbackdev.thatstheword.core.model.WidgetFinish
import com.callbackdev.thatstheword.core.model.WidgetGround
import com.callbackdev.thatstheword.core.model.WidgetLook
import com.callbackdev.thatstheword.core.testing.assertAccessible
import com.callbackdev.thatstheword.core.testing.walkPage
import com.callbackdev.thatstheword.core.testing.writeScreenshot
import com.callbackdev.thatstheword.widget.CardKind
import com.callbackdev.thatstheword.widget.WidgetSamples
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The card's settings page, drawn from its state: the card itself above, the grounds, the seven
 * colours, the opacity, the finishes; every choice saved as made. Checked for TalkBack's labels and a finger's
 * targets, walked at twice the text size and on an open foldable.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rGB-w411dp-h891dp-xxhdpi")
class WidgetConfigScreenTest {
    @get:Rule val compose = createComposeRule()

    private var look by mutableStateOf(WidgetLook())
    private var done = 0

    private fun draw(dark: Boolean = false, placed: DpSize? = null) {
        compose.setContent {
            ThatsTheWordTheme(darkTheme = dark) {
                WidgetConfigScreen(
                    look = look,
                    preview = WidgetSamples.model(),
                    placed = placed,
                    onLook = { look = it },
                    onOpacityDrag = { look = look.copy(opacityPct = it) },
                    onOpacityDone = {},
                    onDone = { done++ },
                )
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun `a ground and a colour, chosen and kept`() {
        draw(placed = DpSize(340.dp, 189.dp))
        compose.onNodeWithText("As placed").assertIsSelected()
        compose.onNodeWithTag(WidgetConfigTags.color(WidgetCardColor.CLAY)).assertIsSelected()
        compose.onNodeWithTag(WidgetConfigTags.color(WidgetCardColor.PLUM)).performScrollTo().performClick()
        assertThat(look.cardColor).isEqualTo(WidgetCardColor.PLUM)
        compose.onNodeWithText("Plum").assertExists()
        compose.onNodeWithTag(WidgetConfigTags.ground(WidgetGround.LIGHT)).performScrollTo().performClick()
        assertThat(look.ground).isEqualTo(WidgetGround.LIGHT)
        // The colour is kept while another ground is worn.
        assertThat(look.cardColor).isEqualTo(WidgetCardColor.PLUM)
        compose.onNodeWithTag(WidgetConfigTags.finish(WidgetFinish.FLAT)).performScrollTo().assertIsSelected()
        compose.onNodeWithTag(WidgetConfigTags.finish(WidgetFinish.GLOW)).performScrollTo().performClick()
        assertThat(look.finish).isEqualTo(WidgetFinish.GLOW)
        compose.onNodeWithTag(WidgetConfigTags.finish(WidgetFinish.GLOW)).assertIsSelected()
        compose.onNodeWithTag(WidgetConfigTags.SHOW_STREAK).performScrollTo().performClick()
        assertThat(look.showStreak).isFalse()
        compose.onNodeWithTag(WidgetConfigTags.SHOW_DATE).performScrollTo().performClick()
        assertThat(look.showDate).isFalse()
        compose.assertAccessible()
        compose.writeScreenshot("widget-config")
        compose.onNodeWithTag(WidgetConfigTags.RESET).performScrollTo().performClick()
        assertThat(look).isEqualTo(WidgetLook())
        compose.onNodeWithTag(WidgetConfigTags.DONE).performScrollTo().performClick()
        assertThat(done).isEqualTo(1)
    }

    @Test
    fun `the seventh colour, and every finish on it`() {
        look = WidgetLook(cardColor = WidgetCardColor.OCHRE, finish = WidgetFinish.AURORA)
        draw()
        compose.onNodeWithTag(WidgetConfigTags.color(WidgetCardColor.OCHRE)).performScrollTo().assertIsSelected()
        compose.onNodeWithText("Ochre").assertExists()
        compose.onNodeWithTag(WidgetConfigTags.finish(WidgetFinish.AURORA)).performScrollTo().assertIsSelected()
        compose.walkPage(hasTestTag(WidgetConfigTags.PAGE), "widget-config-ochre")
    }

    @Test
    @Config(qualifiers = "es-rES-w360dp-h780dp-xxhdpi")
    fun `in Spanish, on a narrow phone`() {
        draw()
        compose.walkPage(hasTestTag(WidgetConfigTags.PAGE), "widget-config-es-narrow")
    }

    @Test
    @Config(qualifiers = "it-rIT-w384dp-h832dp-xxhdpi")
    fun `on a 384dp phone, the seven colours on one row`() {
        draw()
        // Read in one scroll position: a scroll to each swatch could bring two rows to one place.
        val tops = WidgetCardColor.entries.map {
            compose.onNodeWithTag(WidgetConfigTags.color(it)).getUnclippedBoundsInRoot().top
        }
        assertThat(tops.distinct()).hasSize(1)
        compose.walkPage(hasTestTag(WidgetConfigTags.PAGE), "widget-config-it-384")
    }

    @Test
    fun `seven colours never leave one alone on a row`() {
        // A 360dp phone's strip: four over three.
        assertThat(swatchesPerRow(7, 300.dp)).isEqualTo(4)
        assertThat(swatchesPerRow(7, 351.dp)).isEqualTo(7)
        assertThat(finishTilesPerRow(4, 304.dp, fontScale = 1f)).isEqualTo(4)
        assertThat(finishTilesPerRow(4, 304.dp, fontScale = 2f)).isEqualTo(2)
    }

    @Test
    fun `the languages, one at least`() {
        draw()
        compose.onNodeWithTag(WidgetConfigTags.language(Language.SPANISH)).performScrollTo().performClick()
        compose.onNodeWithTag(WidgetConfigTags.language(Language.ENGLISH)).performScrollTo().performClick()
        assertThat(look.languages).containsExactly(Language.ITALIAN)
        // The last one cannot be taken away.
        compose.onNodeWithTag(WidgetConfigTags.language(Language.ITALIAN)).performScrollTo().assertIsNotEnabled()
        compose.onNodeWithTag(WidgetConfigTags.language(Language.SPANISH)).performScrollTo().performClick()
        assertThat(look.languages).containsExactly(Language.ITALIAN, Language.SPANISH)
        compose.walkPage(hasTestTag(WidgetConfigTags.PAGE), "widget-config-languages")
    }

    @Test
    fun `the notebook card asks for its language, and nothing of the other card`() {
        compose.setContent {
            ThatsTheWordTheme {
                WidgetConfigScreen(
                    look = look,
                    kind = CardKind.NOTEBOOK,
                    gameLanguage = Language.ENGLISH,
                    preview = WidgetSamples.notebookModel(
                        androidx.test.core.app.ApplicationProvider.getApplicationContext(),
                    ),
                    placed = null,
                    onLook = { look = it },
                    onOpacityDrag = {},
                    onOpacityDone = {},
                    onDone = {},
                )
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag(WidgetConfigTags.wordLanguage(null)).performScrollTo().assertIsSelected()
        compose.onNodeWithText("Now: English").assertExists()
        compose.onNodeWithTag(WidgetConfigTags.wordLanguage(Language.SPANISH)).performScrollTo().performClick()
        assertThat(look.wordLanguage).isEqualTo(Language.SPANISH)
        compose.onNodeWithTag(WidgetConfigTags.SHOW_STREAK).assertDoesNotExist()
        compose.onNodeWithTag(WidgetConfigTags.language(Language.ITALIAN)).assertDoesNotExist()
        compose.walkPage(hasTestTag(WidgetConfigTags.PAGE), "widget-config-notebook")
    }

    @Test
    fun `in the dark, the whole page`() {
        draw(dark = true)
        compose.walkPage(hasTestTag(WidgetConfigTags.PAGE), "widget-config-dark")
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `in Italian`() {
        draw()
        compose.walkPage(hasTestTag(WidgetConfigTags.PAGE), "widget-config-it")
    }

    @Test
    @Config(qualifiers = "en-rGB-w411dp-h891dp-xxhdpi", fontScale = 2f)
    fun `at twice the text size`() {
        draw()
        compose.walkPage(hasTestTag(WidgetConfigTags.PAGE), "widget-config-large-text")
    }

    @Test
    @Config(qualifiers = "en-rGB-w841dp-h701dp-xxhdpi")
    fun `on an open foldable`() {
        draw()
        compose.walkPage(hasTestTag(WidgetConfigTags.PAGE), "widget-config-foldable")
    }
}
