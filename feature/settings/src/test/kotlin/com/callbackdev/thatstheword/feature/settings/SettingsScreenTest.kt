package com.callbackdev.thatstheword.feature.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.thatstheword.core.designsystem.theme.ThatsTheWordTheme
import com.callbackdev.thatstheword.core.model.AppFont
import com.callbackdev.thatstheword.core.model.AppPalette
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Level
import com.callbackdev.thatstheword.core.model.ThemeMode
import com.callbackdev.thatstheword.core.model.UserSettings
import com.callbackdev.thatstheword.core.reminder.ReminderBlock
import com.callbackdev.thatstheword.core.testing.assertAccessible
import com.callbackdev.thatstheword.core.testing.walkPage
import com.callbackdev.thatstheword.core.testing.writeScreenshot
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalTime

/**
 * Settings drawn from its states (PLANNING.md §12): how to play first, every choice with its line,
 * the reminder on, and blocked; in the three languages, dark, at twice the text size and on an open
 * foldable; the licences' page.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rGB-w411dp-h891dp-xxhdpi")
class SettingsScreenTest {
    @get:Rule val compose = createComposeRule()

    private val settings = UserSettings(
        gameLanguage = Language.ITALIAN,
        levels = mapOf(Language.ITALIAN to Level.INTERMEDIATE),
        hard = false,
        sound = true,
        haptics = true,
        reducedMotion = null,
        themeMode = ThemeMode.SYSTEM,
        palette = AppPalette.VIVID,
        font = AppFont.GOOGLE_SANS,
        wallpaperColors = false,
        firstRunDone = true,
        tipsSeen = true,
        reminder = false,
        reminderTime = LocalTime.of(20, 0),
        askedNotifications = false,
    )

    private val chosen = mutableListOf<Any?>()
    private var guided = 0

    private fun draw(
        state: SettingsUiState,
        dark: Boolean = false,
        block: ReminderBlock = ReminderBlock.NONE,
        homeCard: HomeCard = HomeCard.ADD,
    ) {
        compose.setContent {
            ThatsTheWordTheme(darkTheme = dark) {
                SettingsScreen(
                    state = state,
                    onBack = {},
                    reminderBlock = block,
                    version = "0.7.0",
                    homeCard = homeCard,
                    actions = SettingsActions(
                        gameLanguage = { chosen += it },
                        level = { chosen += it },
                        letters = { chosen += "letters $it" },
                        hard = { chosen += "hard $it" },
                        reminder = { chosen += "reminder $it" },
                        motion = { chosen += "motion $it" },
                        palette = { chosen += it },
                        font = { chosen += it },
                        playGuided = { guided++ },
                        guide = { chosen += "guide" },
                        addCard = { chosen += "card" },
                        licences = { chosen += "licences" },
                        openLink = { chosen += it },
                    ),
                )
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
    }

    @Test
    fun `the guide comes first, and a touch opens it`() {
        draw(SettingsUiState(settings, Language.ENGLISH))
        compose.onNodeWithTag(SettingsTags.GUIDE).assertIsDisplayed().performClick()
        assertThat(chosen).containsExactly("guide")
    }

    @Test
    fun `how to play comes after the guide, with its sample row and the first game again`() {
        draw(SettingsUiState(settings, Language.ENGLISH))
        compose.onNodeWithContentDescription("How to play").assertExists()
        compose.onNodeWithContentDescription(
            "An example row: P, right place; L, not in the word; A, elsewhere; N, not in the word; T, right place",
        ).performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag(SettingsTags.PLAY_GUIDED).performScrollTo().performClick()
        assertThat(guided).isEqualTo(1)
        compose.assertAccessible()
        compose.writeScreenshot("settings-top")
    }

    @Test
    fun `every choice is said with its line, and a touch chooses`() {
        draw(SettingsUiState(settings, Language.ENGLISH))
        compose.onNodeWithTag(SettingsTags.gameLanguage(Language.ITALIAN)).assertIsSelected()
        compose.onNodeWithText("In Italian. Each language keeps its own; today’s word is the same for everyone.")
            .performScrollTo()
            .assertIsDisplayed()
        compose.onNodeWithTag(SettingsTags.level(Level.INTERMEDIATE)).assertIsSelected()
        compose.onNodeWithTag(SettingsTags.gameLanguage(Language.SPANISH)).performClick()
        compose.onNodeWithTag(SettingsTags.level(Level.ADVANCED)).performScrollTo().performClick()
        compose.onNodeWithTag(SettingsTags.HARD).performScrollTo().performClick()
        compose.onNodeWithTag(SettingsTags.motion(true)).performScrollTo().performClick()
        compose.onNodeWithTag(SettingsTags.dress(AppPalette.PAPER)).performScrollTo().performClick()
        compose.onNodeWithTag(SettingsTags.font(AppFont.INTER)).performScrollTo().performClick()
        assertThat(chosen).containsExactly(
            Language.SPANISH,
            Level.ADVANCED,
            "hard true",
            "motion true",
            AppPalette.PAPER,
            AppFont.INTER,
        ).inOrder()
        compose.onNodeWithTag(SettingsTags.SOUND).performScrollTo().assertIsOn()
        compose.onNodeWithText("That’s The Word sends nothing").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("0.7.0").performScrollTo().assertIsDisplayed()
        compose.walkPage(hasTestTag(SettingsTags.PAGE), "settings")
    }

    @Test
    fun `free play's letters stand beside its level - five alone until chosen, and the last one on stays`() {
        val state = SettingsUiState(settings, Language.ENGLISH, freeWords = 407)
        assertThat(state.letters).containsExactly(5)
        draw(state)
        compose.onNodeWithText("Free play’s letters").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("In Italian. Today’s word always has five.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Five letters, six attempts").performScrollTo().assertIsOn()
            .assertIsNotEnabled()
        compose.onNodeWithContentDescription("Four letters, seven attempts").assertIsOff().performClick()
        compose.onNodeWithTag(SettingsTags.letters(5)).performClick()
        compose.onNodeWithTag(SettingsTags.letters(7)).assertIsOff().performClick()
        assertThat(chosen).containsExactly("letters 4", "letters 7").inOrder()
        compose.onNodeWithTag(SettingsTags.LETTERS_LINE).assertTextEquals("Words of five letters. 407 at this level.")
        compose.assertAccessible()
        compose.writeScreenshot("settings-letters")
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `the letters, in Italian - the game language's own, a stretch said as one`() {
        val chosen = settings.copy(
            gameLanguage = Language.ENGLISH,
            letters = mapOf(Language.ENGLISH to setOf(5, 6, 7), Language.ITALIAN to setOf(4)),
        )
        val state = SettingsUiState(chosen, Language.ITALIAN, freeWords = 2_548)
        assertThat(state.letters).containsExactly(5, 6, 7).inOrder()
        draw(state)
        compose.onNodeWithText("Lettere del gioco libero").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("In inglese. La parola di oggi ne ha sempre cinque.").performScrollTo()
            .assertIsDisplayed()
        compose.onNodeWithContentDescription("Quattro lettere, sette tentativi").performScrollTo().assertIsOff()
        compose.onNodeWithContentDescription("Sette lettere, sei tentativi").assertIsOn().assertIsEnabled()
        compose.onNodeWithTag(SettingsTags.LETTERS_LINE)
            .assertTextEquals("Parole da cinque a sette lettere. 2.548 a questo livello.")
        compose.onNodeWithTag(SettingsTags.HARD).performScrollTo()
        compose.assertAccessible()
        compose.writeScreenshot("settings-letters-it")
    }

    @Test
    @Config(qualifiers = "es-rES-w320dp-h640dp-xhdpi", fontScale = 2f)
    fun `the letters, in Spanish on the narrowest phone at twice the text size - nothing is cut`() {
        val chosen = settings.copy(gameLanguage = Language.SPANISH, letters = mapOf(Language.SPANISH to setOf(4, 5)))
        draw(SettingsUiState(chosen, Language.SPANISH, freeWords = 297))
        compose.onNodeWithText("Letras del juego libre").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("En español. La palabra de hoy siempre tiene cinco.").assertExists()
        compose.onNodeWithContentDescription("Cuatro letras, siete intentos").performScrollTo().assertIsOn()
        compose.onNodeWithTag(SettingsTags.LETTERS_LINE).performScrollTo()
            .assertTextEquals("Palabras de cuatro y cinco letras. 297 en este nivel.")
        compose.assertAccessible()
        compose.writeScreenshot("settings-letters-large-text-es")
    }

    @Test
    fun `the reminder on says its hour, and says when it cannot come`() {
        draw(
            SettingsUiState(settings.copy(reminder = true, reminderTime = LocalTime.of(19, 30)), Language.ENGLISH),
            block = ReminderBlock.APP,
        )
        compose.onNodeWithTag(SettingsTags.REMINDER).performScrollTo().assertIsOn()
        compose.onNodeWithText("Every day at 19:30").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Notifications are off for That’s The Word, so the reminder cannot come.")
            .performScrollTo()
            .assertIsDisplayed()
        compose.onNodeWithText("Open notification settings").performScrollTo().assertIsDisplayed()
        compose.assertAccessible()
        compose.writeScreenshot("settings-reminder-blocked")
    }

    @Test
    fun `the home-screen card is added in a touch`() {
        draw(SettingsUiState(settings, Language.ENGLISH))
        compose.onNodeWithTag(SettingsTags.HOME_CARD).performScrollTo().performClick()
        assertThat(chosen).contains("card")
        compose.onNodeWithText("Add the card").assertIsDisplayed()
        compose.assertAccessible()
        compose.writeScreenshot("settings-card-add")
    }

    @Test
    fun `the home-screen card, once on the home screen, is said`() {
        draw(SettingsUiState(settings, Language.ENGLISH), homeCard = HomeCard.PLACED)
        compose.onNodeWithText("The card is on your home screen").performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `the home-screen card, where the launcher cannot be asked, is explained`() {
        draw(SettingsUiState(settings, Language.ITALIAN), homeCard = HomeCard.BY_HAND)
        compose.onNodeWithText("La parola di oggi, nella schermata Home").performScrollTo().assertIsDisplayed()
        compose.assertAccessible()
        compose.writeScreenshot("settings-card-by-hand-it")
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `in Italian, dark`() {
        draw(
            SettingsUiState(settings.copy(themeMode = ThemeMode.DARK, palette = AppPalette.PAPER), Language.ITALIAN),
            dark = true,
        )
        compose.onNodeWithText("Rigioca la prima partita").assertExists()
        compose.onNodeWithText(
            "In italiano. Ogni lingua ha il suo; la parola di oggi è uguale per tutti.",
        ).assertExists()
        compose.walkPage(hasTestTag(SettingsTags.PAGE), "settings-it-dark")
    }

    @Test
    @Config(qualifiers = "es-rES-w411dp-h891dp-xxhdpi")
    fun `in Spanish, with the wallpaper's colours`() {
        draw(SettingsUiState(settings.copy(wallpaperColors = true, reminder = true), Language.SPANISH))
        compose.onNodeWithContentDescription("Cómo se juega").assertExists()
        compose.onNodeWithText(
            "Ahora se usan los colores del fondo. El vestido vuelve cuando los apagas.",
        ).assertExists()
        compose.walkPage(hasTestTag(SettingsTags.PAGE), "settings-es")
    }

    @Test
    @Config(qualifiers = "en-rGB-w411dp-h891dp-xxhdpi", fontScale = 2f)
    fun `at twice the text size`() {
        draw(SettingsUiState(settings.copy(reminder = true), Language.ENGLISH))
        compose.walkPage(hasTestTag(SettingsTags.PAGE), "settings-large-text")
    }

    @Test
    @Config(qualifiers = "en-rGB-w841dp-h701dp-xxhdpi")
    fun `on an open foldable`() {
        draw(SettingsUiState(settings, Language.ENGLISH))
        compose.walkPage(hasTestTag(SettingsTags.PAGE), "settings-foldable")
    }

    @Test
    fun `about says the version, who makes the game and under which licence, and opens both pages`() {
        draw(SettingsUiState(settings, Language.ENGLISH))
        compose.onNodeWithTag(SettingsTags.PRIVACY).performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag(SettingsTags.VERSION).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("0.7.0").assertExists()
        compose.onNodeWithText("Callback Dev").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("© 2026 Fiorenzo Brioni").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag(SettingsTags.LICENCE).performScrollTo().performClick()
        compose.onNodeWithTag(SettingsTags.SOURCE).performScrollTo().performClick()
        assertThat(chosen).containsExactly(LICENCE_URL, SOURCE_URL).inOrder()
        compose.assertAccessible()
    }

    @Test
    fun `the credits name the typefaces and the words, and lead to every source`() {
        draw(SettingsUiState(settings, Language.ENGLISH))
        compose.onNodeWithTag(SettingsTags.CREDIT_TYPEFACES).performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag(SettingsTags.CREDIT_WORDS).performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag(SettingsTags.LICENCES).performScrollTo().performClick()
        assertThat(chosen).containsExactly("licences")
        compose.assertAccessible()
        compose.writeScreenshot("settings-about")
    }

    @Test
    fun `the licences credit every source`() {
        compose.setContent { ThatsTheWordTheme { LicencesScreen(onBack = {}) } }
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText("GNU General Public License v3.0 or later").assertExists()
        compose.onNodeWithText("Wiktionary, through wiktextract and kaikki.org").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("SCOWL, by Kevin Atkinson (2020.12.07)").performScrollTo().assertIsDisplayed()
        compose.walkPage(hasTestTag(SettingsTags.LICENCES_PAGE), "licences")
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `one o'clock is said in the singular, in Italian`() {
        draw(SettingsUiState(settings.copy(reminder = true, reminderTime = LocalTime.of(1, 0)), Language.ITALIAN))
        compose.onNodeWithTag(
            SettingsTags.REMINDER_TIME,
        ).performScrollTo().assertTextContains("Ogni giorno all’", substring = true)
    }

    @Test
    @Config(qualifiers = "es-rES-w411dp-h891dp-xxhdpi")
    fun `one o'clock is said in the singular, in Spanish`() {
        draw(SettingsUiState(settings.copy(reminder = true, reminderTime = LocalTime.of(1, 0)), Language.SPANISH))
        compose.onNodeWithTag(
            SettingsTags.REMINDER_TIME,
        ).performScrollTo().assertTextContains("Cada día a la ", substring = true)
    }
}
