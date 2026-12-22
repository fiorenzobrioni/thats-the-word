package com.callbackdev.thatstheword.feature.home

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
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
import com.callbackdev.thatstheword.core.domain.daily.DailyCalendar
import com.callbackdev.thatstheword.core.domain.game.FreePlay
import com.callbackdev.thatstheword.core.domain.progress.GameRecord
import com.callbackdev.thatstheword.core.domain.words.Alphabet
import com.callbackdev.thatstheword.core.model.AppFont
import com.callbackdev.thatstheword.core.model.AppPalette
import com.callbackdev.thatstheword.core.model.GameMode
import com.callbackdev.thatstheword.core.model.GameState
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Level
import com.callbackdev.thatstheword.core.model.NotebookEntry
import com.callbackdev.thatstheword.core.model.ThemeMode
import com.callbackdev.thatstheword.core.model.UserSettings
import com.callbackdev.thatstheword.core.testing.assertAccessible
import com.callbackdev.thatstheword.core.testing.walkPage
import com.callbackdev.thatstheword.core.testing.writeScreenshot
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * The start page drawn from its states (PLANNING.md §11 Phase 4, §7.11, §12): today's word in each
 * language with the streak at its card's foot, a month of the calendar with solved, missed,
 * unplayed and archive days, the other ways to play as one group of rows that open in place, free
 * play and Hard; in the three languages, dark, on a small phone, at twice the text size and on an
 * open foldable; each checked for TalkBack's labels and a finger's targets.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rGB-w411dp-h891dp-xxhdpi")
class HomeScreenTest {
    @get:Rule val compose = createComposeRule()

    private val rome = ZoneId.of("Europe/Rome")
    private val today = LocalDate.of(2026, 11, 28)
    private val calendar =
        DailyCalendar(Clock.fixed(ZonedDateTime.of(2026, 11, 28, 9, 0, 0, 0, rome).toInstant(), rome))

    private fun day(n: Int) = LocalDate.of(2026, 11, n)

    private fun daily(
        date: LocalDate,
        state: GameState,
        language: Language = Language.ITALIAN,
        startedOn: LocalDate = date,
        attemptsUsed: Int = 4,
    ) = GameRecord(
        language = language,
        interfaceLanguage = Language.ENGLISH,
        mode = GameMode.Daily(date, calendar.number(date)),
        solution = Alphabet.of(language).parse("cuore")!!,
        state = state,
        attemptsUsed = if (state == GameState.LOST) 6 else attemptsUsed,
        attempts = 6,
        hints = 0,
        hard = false,
        startedOn = startedOn,
    )

    /** A month of Italian dailies with every kind of day, English's found today, Spanish's under way. */
    private val records = listOf(
        daily(day(12), GameState.WON, attemptsUsed = 3),
        daily(day(13), GameState.WON),
        daily(day(14), GameState.LOST),
        daily(day(15), GameState.WON, startedOn = day(22)),
        daily(day(16), GameState.LOST, startedOn = day(22)),
        daily(day(18), GameState.WON),
        daily(day(19), GameState.WON),
        daily(day(24), GameState.PLAYING, attemptsUsed = 2),
        daily(day(25), GameState.WON),
        daily(day(26), GameState.WON),
        daily(day(27), GameState.WON),
        daily(today, GameState.WON, Language.ENGLISH, attemptsUsed = 4),
        daily(today, GameState.PLAYING, Language.SPANISH, attemptsUsed = 2),
    )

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

    private fun state(
        settings: UserSettings = this.settings,
        records: List<GameRecord> = this.records,
        month: YearMonth? = null,
        notebookSize: Int = 12,
        interfaceLanguage: Language? = null,
        review: ReviewStanding? = null,
        freeWords: Int = 0,
    ) = HomeUiState.of(
        settings,
        records,
        calendar,
        month,
        scheduleLength = 3_654,
        notebookSize = notebookSize,
        interfaceLanguage = interfaceLanguage,
        review = review,
        freeWords = freeWords,
    )

    private val opened = mutableListOf<LocalDate>()
    private val languages = mutableListOf<Language>()
    private var free = 0
    private var newFree = 0
    private var translate = 0
    private var reviews = 0
    private var bridges = 0
    private var ladders = 0
    private var newLadders = 0
    private var gridsTakenUp = 0
    private val newGrids = mutableListOf<Int>()
    private val bridgeLanguages = mutableListOf<Language>()
    private val letters = mutableListOf<Int>()
    private var notebook = 0
    private var progress = 0

    private var settingsOpened = 0

    private fun draw(state: HomeUiState = state(), dark: Boolean = false) {
        compose.setContent {
            ThatsTheWordTheme(darkTheme = dark) {
                HomeScreen(
                    state = state,
                    onLanguage = { languages += it },
                    onPlayToday = { opened += state.today },
                    onDay = { opened += it },
                    onMonth = {},
                    onLevel = {},
                    onPlayFree = { free++ },
                    onNewFree = { newFree++ },
                    onTranslate = { translate++ },
                    onReview = { reviews++ },
                    onBridge = { bridges++ },
                    onBridgeLanguage = { bridgeLanguages += it },
                    onLetters = { letters += it },
                    onLadder = { ladders++ },
                    onNewLadder = { newLadders++ },
                    onGrids = { gridsTakenUp++ },
                    onNewGrids = { newGrids += it },
                    onNotebook = { notebook++ },
                    onProgress = { progress++ },
                    onSettings = { settingsOpened++ },
                )
            }
        }
        // Past the sections' arrival and the tiles' reveal: the test clock runs every spring to its end.
        compose.mainClock.advanceTimeBy(3_000)
    }

    /** A way to play opened in its group, as a touch on its row does; left alone when it is open. */
    private fun open(way: String) {
        val row = compose.onNodeWithTag(way).performScrollTo()
        if (SemanticsActions.Expand in row.fetchSemanticsNode().config) row.performClick()
        compose.mainClock.advanceTimeBy(1_000)
    }

    @Test
    fun `the state reads the day right`() {
        val state = state()
        assertThat(state.number).isEqualTo(28)
        assertThat(state.streak).isEqualTo(3)
        assertThat(state.month.found).isEqualTo(8)
        assertThat(state.month.missed).isEqualTo(2)
        assertThat(state.month.caughtUp).isEqualTo(2)
        assertThat(state.level).isEqualTo(Level.INTERMEDIATE)
        assertThat(state.languages.map { it.status.name })
            .containsExactly("NOT_PLAYED", "SOLVED", "IN_PROGRESS").inOrder()
    }

    @Test
    fun `today's word in each language, and one touch plays in another`() {
        draw()
        compose.onNodeWithContentDescription("That’s The Word").assertIsDisplayed()
        compose.onNodeWithTag(HomeTags.language(Language.ITALIAN)).assertIsSelected()
        compose.onNodeWithContentDescription("Italian: waiting").assertIsDisplayed()
        compose.onNodeWithContentDescription("English: found in 4 attempts").assertIsDisplayed()
        compose.onNodeWithContentDescription("Spanish: under way").performClick()
        assertThat(languages).containsExactly(Language.SPANISH)
        compose.onNodeWithText("A new word is waiting for you.").assertIsDisplayed()
        compose.onNodeWithText("Play today’s word").performClick()
        assertThat(opened).containsExactly(today)
        compose.assertAccessible()
        compose.writeScreenshot("home")
    }

    @Test
    fun `the streak is the page's one number, with its line, at the foot of today's card`() {
        draw()
        // In sight with today's word, on a phone's first screen: nothing to scroll to.
        compose.onNodeWithTag(HomeTags.OPEN_PROGRESS).assertIsDisplayed()
        compose.onNodeWithTag(HomeTags.OPEN_PROGRESS).performScrollTo().assertTextContains("3")
        compose.onNodeWithText("days in a row, each word found on its own day.").assertIsDisplayed()
        compose.onNodeWithText("Find today’s word to keep it going.").assertIsDisplayed()
    }

    @Test
    fun `the calendar of a month with solved, missed, unplayed and archive days reads right`() {
        draw()
        compose.onNodeWithText("November 2026").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(
            "8 words found, 2 missed. 2 of them caught up later.",
        ).performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Thursday 12 November, found").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Saturday 14 November, missed").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription(
            "Sunday 15 November, found later, from the archive",
        ).performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription(
            "Monday 16 November, missed later, from the archive",
        ).performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Tuesday 17 November, not played").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Tuesday 24 November, under way").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription(
            "Saturday 28 November, today, not played",
        ).performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Sunday 29 November, not yet").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription(
            "Wednesday 11 November, not played",
        ).performScrollTo().assertIsDisplayed()
        // A past day is played from the archive; a day ahead is not a door.
        compose.onNodeWithTag(HomeTags.day(day(17))).performClick()
        compose.onNodeWithTag(HomeTags.day(day(29))).performClick()
        assertThat(opened).containsExactly(day(17))
        compose.assertAccessible()
        compose.writeScreenshot("home-calendar")
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `the calendar in Italian`() {
        draw()
        compose.onNodeWithText("Novembre 2026").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("8 parole trovate, 2 sfuggite. 2 recuperate dopo.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("giovedì 12 novembre, trovata").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription(
            "domenica 15 novembre, trovata dopo, dall’archivio",
        ).performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("martedì 17 novembre, non giocata").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription(
            "sabato 28 novembre, oggi, non giocata",
        ).performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Inglese: trovata in 4 tentativi").performScrollTo().assertIsDisplayed()
        compose.writeScreenshot("home-calendar-it")
    }

    @Test
    @Config(qualifiers = "es-rES-w411dp-h891dp-xxhdpi")
    fun `the calendar in Spanish`() {
        draw()
        compose.onNodeWithText("Noviembre de 2026").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText(
            "8 palabras encontradas, 2 se escaparon. 2 recuperadas después.",
        ).performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription(
            "jueves, 12 de noviembre, encontrada",
        ).performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription(
            "lunes, 16 de noviembre, se escapó después, desde el archivo",
        ).performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription(
            "sábado, 28 de noviembre, hoy, sin jugar",
        ).performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("Español: en curso").performScrollTo().assertIsDisplayed()
        compose.writeScreenshot("home-calendar-es")
    }

    @Test
    fun `free play, open with the page, at a level, and no switch for Hard on the page`() {
        draw()
        compose.onNodeWithText("Intermediate").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Play a word").performScrollTo().performClick()
        assertThat(free).isEqualTo(1)
        // Hard is Settings' (the owner, PLANNING §15, 14 Dec 2026).
        compose.onNodeWithText("Hard").assertDoesNotExist()
        compose.assertAccessible()
        compose.writeScreenshot("home-free")
    }

    /** The page with the game language's letters chosen, and the words the level holds of them. */
    private fun lettersState(vararg lengths: Int, words: Int = 0) =
        state(settings = settings.copy(letters = mapOf(Language.ITALIAN to lengths.toSet())), freeWords = words)

    @Test
    fun `free play's letters - five alone until chosen, a touch turns a length on, the last one on stays`() {
        val state = state(freeWords = 407)
        assertThat(state.letters).containsExactly(5)
        draw(state)
        // The row says its second choice before it is opened.
        compose.onNodeWithText("As many words as you like, at the level you choose, short or long.").performScrollTo()
            .assertIsDisplayed()
        // Each grid is a box ticked or not, read with its letters and its attempts.
        compose.onNodeWithContentDescription("Five letters, six attempts").performScrollTo().assertIsOn()
            .assertIsNotEnabled()
        compose.onNodeWithContentDescription(
            "Four letters, seven attempts",
        ).assertIsOff().assertIsEnabled().performClick()
        compose.onNodeWithContentDescription("Six letters, six attempts").assertIsOff()
        compose.onNodeWithTag(HomeTags.letters(7)).assertIsOff().performClick()
        // The only one on is not turned off: a word has to have a length.
        compose.onNodeWithTag(HomeTags.letters(5)).performClick()
        assertThat(letters).containsExactly(4, 7).inOrder()
        compose.onNodeWithTag(HomeTags.LETTERS_LINE).assertTextEquals("Words of five letters. 407 at this level.")
        compose.assertAccessible()
        compose.writeScreenshot("home-letters")
    }

    @Test
    fun `the four lengths chosen are said as a stretch, each one to turn off, the words counted as the locale does`() {
        val state = lettersState(4, 5, 6, 7, words = 1_848)
        assertThat(state.letters).containsExactly(4, 5, 6, 7).inOrder()
        draw(state)
        FreePlay.LENGTHS.forEach {
            compose.onNodeWithTag(HomeTags.letters(it)).performScrollTo().assertIsOn().assertIsEnabled()
        }
        compose.onNodeWithTag(HomeTags.letters(6)).performClick()
        assertThat(letters).containsExactly(6)
        compose.onNodeWithTag(
            HomeTags.LETTERS_LINE,
        ).assertTextEquals("Words of four to seven letters. 1,848 at this level.")
        compose.assertAccessible()
        compose.writeScreenshot("home-letters-all")
    }

    @Test
    fun `the letters are the game language's own, and say themselves alone where the words were not counted`() {
        // English's letters are not Italian's.
        assertThat(state(settings = settings.copy(letters = mapOf(Language.ENGLISH to setOf(7)))).letters)
            .containsExactly(5)
        draw(lettersState(5, 6))
        compose.onNodeWithTag(
            HomeTags.LETTERS_LINE,
        ).performScrollTo().assertTextEquals("Words of five and six letters.")
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `the letters, in Italian - lengths not in a row are listed`() {
        draw(lettersState(4, 6, 7, words = 1_441), dark = true)
        compose.onNodeWithContentDescription("Quattro lettere, sette tentativi").performScrollTo().assertIsOn()
        compose.onNodeWithContentDescription("Cinque lettere, sei tentativi").assertIsOff()
        compose.onNodeWithTag(HomeTags.LETTERS_LINE)
            .assertTextEquals("Parole di quattro, sei e sette lettere. 1.441 a questo livello.")
        compose.onNodeWithText("Tutte le parole che vuoi, al livello che scegli, corte o lunghe.").assertExists()
        compose.onNodeWithTag(HomeTags.PLAY_FREE).performScrollTo()
        compose.assertAccessible()
        compose.writeScreenshot("home-letters-it")
    }

    @Test
    @Config(qualifiers = "es-rES-w411dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the letters, in Spanish at twice the text size - the grids keep their size, nothing is cut`() {
        draw(lettersState(5, 6, 7, words = 562))
        compose.onNodeWithContentDescription("Siete letras, seis intentos").performScrollTo().assertIsOn()
        compose.onNodeWithContentDescription("Cuatro letras, siete intentos").assertIsOff()
        compose.onNodeWithTag(
            HomeTags.LETTERS_LINE,
        ).assertTextEquals("Palabras de cinco a siete letras. 562 en este nivel.")
        compose.onNodeWithText("Todas las palabras que quieras, al nivel que elijas, cortas o largas.").assertExists()
        compose.onNodeWithTag(HomeTags.PLAY_FREE).performScrollTo()
        compose.assertAccessible()
        compose.writeScreenshot("home-letters-large-text-es")
    }

    @Test
    @Config(qualifiers = "es-rES-w320dp-h640dp-xhdpi")
    fun `the letters on the narrowest phone - four grids side by side, each a finger wide`() {
        draw(lettersState(4, 7, words = 266))
        compose.onNodeWithTag(HomeTags.LETTERS_LINE).performScrollTo()
            .assertTextEquals("Palabras de cuatro y siete letras. 266 en este nivel.")
        val cells = FreePlay.LENGTHS.map {
            compose.onNodeWithTag(HomeTags.letters(it)).fetchSemanticsNode().boundsInRoot
        }
        // One row, left to right, none under another.
        assertThat(cells.map { it.top }.distinct()).hasSize(1)
        assertThat(cells.map { it.left }).isInStrictOrder()
        compose.onNodeWithTag(HomeTags.PLAY_FREE).performScrollTo()
        compose.assertAccessible()
        compose.writeScreenshot("home-letters-narrow-es")
    }

    private fun freeUnderWay(attemptsUsed: Int, hard: Boolean = false) = GameRecord(
        language = Language.ITALIAN,
        interfaceLanguage = Language.ENGLISH,
        mode = GameMode.Free(Level.ADVANCED),
        solution = Alphabet.of(Language.ITALIAN).parse("cuore")!!,
        state = GameState.PLAYING,
        attemptsUsed = attemptsUsed,
        attempts = 6,
        hints = 0,
        hard = hard,
        startedOn = today,
    )

    @Test
    fun `a free word under way is taken up, or left for a new one at the level chosen`() {
        draw(state(records = records + freeUnderWay(attemptsUsed = 1)))
        compose.onNodeWithText("A word is under way, at Advanced: 1 attempt of 6 used.").performScrollTo()
            .assertIsDisplayed()
        compose.onNodeWithText("Take up your word").performScrollTo().performClick()
        assertThat(free).isEqualTo(1)
        compose.writeScreenshot("home-free-under-way")
        // The question, for a word tried, is asked over the word, on its own page.
        compose.onNodeWithText("A new word, at Intermediate").performScrollTo().performClick()
        assertThat(newFree).isEqualTo(1)
        compose.assertAccessible()
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `a free word under way, in Italian`() {
        draw(state(records = records + freeUnderWay(attemptsUsed = 2)))
        compose.onNodeWithText("Una nuova parola, livello Intermedio").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag(HomeTags.FREE_UNDER_WAY, useUnmergedTree = true).performScrollTo()
        compose.writeScreenshot("home-free-under-way-it")
    }

    @Test
    @Config(qualifiers = "es-rES-w411dp-h891dp-xxhdpi")
    fun `a free word under way, in Spanish`() {
        draw(state(records = records + freeUnderWay(attemptsUsed = 2)))
        compose.onNodeWithText("Una palabra nueva, nivel Intermedio").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag(HomeTags.FREE_UNDER_WAY, useUnmergedTree = true).performScrollTo()
        compose.writeScreenshot("home-free-under-way-es")
    }

    @Test
    fun `Hard on says which words it holds for, and a word begun keeps its own`() {
        // Today's Italian word not played, and a free word tried without Hard: the switch turned on.
        val noToday = records.filterNot { it.language == Language.ITALIAN && it.daily?.date == today }
        draw(state(settings = settings.copy(hard = true), records = noToday + freeUnderWay(attemptsUsed = 2)))
        compose.onNodeWithContentDescription("Today’s word · #28 · Hard").assertIsDisplayed()
        compose.onNodeWithTag(HomeTags.FREE).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Free play").assertIsDisplayed()
        compose.writeScreenshot("home-hard-kept")
    }

    @Test
    fun `Hard on, nothing begun - it holds for every word`() {
        draw(state(settings = settings.copy(hard = true)))
        compose.onNodeWithText("Free play · Hard").performScrollTo().assertIsDisplayed()
        compose.writeScreenshot("home-hard")
    }

    @Test
    fun `today found, the streak with it`() {
        val found = listOf(daily(today, GameState.WON, attemptsUsed = 3), daily(day(26), GameState.WON))
        draw(state(records = found))
        compose.onNodeWithText("Found in 3 attempts of 6.").assertIsDisplayed()
        compose.onNodeWithText("See how it went").assertIsDisplayed()
        compose.onNodeWithTag(HomeTags.OPEN_PROGRESS).performScrollTo().assertTextContains("1")
        compose.writeScreenshot("home-found")
    }

    @Test
    fun `today missed ends the streak`() {
        val missed = listOf(daily(today, GameState.LOST), daily(day(27), GameState.WON))
        draw(state(records = missed))
        compose.onNodeWithText("Not this time. Tomorrow brings another.").assertIsDisplayed()
        compose.onNodeWithText(
            "No streak running. Find a word on its own day, and one begins.",
        ).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `dark`() {
        draw(dark = true)
        compose.writeScreenshot("home-dark")
        compose.onNodeWithTag(HomeTags.MONTH).performScrollTo()
        compose.writeScreenshot("home-dark-calendar")
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `in Italian`() {
        draw()
        compose.walkPage(hasTestTag(HomeTags.PAGE), "home-it")
    }

    @Test
    @Config(qualifiers = "es-rES-w411dp-h891dp-xxhdpi")
    fun `in Spanish`() {
        draw()
        compose.walkPage(hasTestTag(HomeTags.PAGE), "home-es")
    }

    @Test
    @Config(qualifiers = "en-rGB-w360dp-h640dp-xhdpi")
    fun `on a small phone`() {
        draw()
        compose.walkPage(hasTestTag(HomeTags.PAGE), "home-small")
    }

    @Test
    @Config(qualifiers = "en-rGB-w320dp-h640dp-xhdpi")
    fun `on the narrowest phone, today's five tiles are still five squares`() {
        draw()
        compose.walkPage(hasTestTag(HomeTags.PAGE), "home-narrow")
    }

    @Test
    @Config(qualifiers = "en-rGB-w411dp-h891dp-xxhdpi", fontScale = 2f)
    fun `at twice the text size`() {
        draw()
        compose.walkPage(hasTestTag(HomeTags.PAGE), "home-large-text")
    }

    @Test
    @Config(qualifiers = "en-rGB-w841dp-h701dp-xxhdpi")
    fun `on an open foldable`() {
        draw()
        compose.walkPage(hasTestTag(HomeTags.PAGE), "home-foldable")
    }

    @Test
    fun `the notebook's row says how many words it holds, and opens it`() {
        draw()
        compose.onNodeWithText("12 words met, with what they mean.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag(HomeTags.NOTEBOOK).performScrollTo().performClick()
        assertThat(notebook).isEqualTo(1)
        compose.assertAccessible()
        compose.writeScreenshot("home-notebook")
    }

    @Test
    fun `the streak's row opens the progress`() {
        draw()
        compose.onNodeWithTag(HomeTags.OPEN_PROGRESS).performScrollTo().assertIsDisplayed().performClick()
        assertThat(progress).isEqualTo(1)
        compose.writeScreenshot("home-streak")
    }

    private fun translateUnderWay(attemptsUsed: Int) = GameRecord(
        language = Language.ITALIAN,
        interfaceLanguage = Language.ENGLISH,
        mode = GameMode.Translate(Level.BASE),
        solution = Alphabet.of(Language.ITALIAN).parse("cuore")!!,
        state = GameState.PLAYING,
        attemptsUsed = attemptsUsed,
        attempts = 4,
        hints = 0,
        hard = false,
        startedOn = today,
    )

    @Test
    fun `the other ways to play are one group, a row each, one open at a time`() {
        draw(state(interfaceLanguage = Language.ENGLISH))
        compose.onNodeWithContentDescription("Other ways to play").performScrollTo().assertIsDisplayed()
        // Free play opens with the page; the others wait, their buttons not drawn.
        compose.onNodeWithTag(HomeTags.PLAY_FREE).assertExists()
        compose.onNodeWithTag(HomeTags.PLAY_LADDER).assertDoesNotExist()
        compose.onNodeWithTag(HomeTags.PLAY_BRIDGE).assertDoesNotExist()
        open(HomeTags.LADDER)
        compose.onNodeWithTag(HomeTags.PLAY_LADDER).assertExists()
        compose.onNodeWithTag(HomeTags.PLAY_FREE).assertDoesNotExist()
        // The row open closes at a touch, and the group is its rows alone.
        compose.onNodeWithTag(HomeTags.LADDER).performScrollTo().performClick()
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithTag(HomeTags.PLAY_LADDER).assertDoesNotExist()
        compose.onNodeWithTag(HomeTags.NOTEBOOK).performScrollTo()
        compose.assertAccessible()
        compose.writeScreenshot("home-ways")
    }

    @Test
    fun `Translate's row, where the game language is not the interface's, plays a word`() {
        draw(state(interfaceLanguage = Language.ENGLISH))
        compose.onNodeWithText("A word in English, to find in Italian at your level. Four attempts.").performScrollTo()
            .assertIsDisplayed()
        open(HomeTags.TRANSLATE)
        compose.onNodeWithTag(HomeTags.PLAY_TRANSLATE).performScrollTo().assertTextEquals("Translate a word")
            .performClick()
        assertThat(translate).isEqualTo(1)
        compose.assertAccessible()
        compose.writeScreenshot("home-translate")
    }

    @Test
    fun `no Translate in the interface's own language`() {
        draw(state(interfaceLanguage = Language.ITALIAN))
        compose.onNodeWithTag(HomeTags.TRANSLATE).assertDoesNotExist()
        // Nor when the page was not told: a page that cannot say has nothing to offer.
        assertThat(state().translate).isNull()
    }

    @Test
    fun `a Translate word under way is taken up, its attempts said`() {
        draw(state(records = records + translateUnderWay(attemptsUsed = 1), interfaceLanguage = Language.ENGLISH))
        compose.onNodeWithText("A word is under way: 1 attempt of 4 used.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag(HomeTags.PLAY_TRANSLATE).performScrollTo().assertTextEquals("Take up your word")
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `Translate's row in Italian`() {
        val english = settings.copy(gameLanguage = Language.ENGLISH)
        draw(state(settings = english, interfaceLanguage = Language.ITALIAN))
        open(HomeTags.TRANSLATE)
        compose.onNodeWithText("Traduci una parola").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag(HomeTags.TRANSLATE).performScrollTo()
        compose.writeScreenshot("home-translate-it")
    }

    @Test
    @Config(qualifiers = "es-rES-w411dp-h891dp-xxhdpi", fontScale = 2f)
    fun `Translate's row in Spanish, at twice the text size`() {
        draw(state(interfaceLanguage = Language.SPANISH))
        open(HomeTags.TRANSLATE)
        compose.onNodeWithText("Traduce una palabra").performScrollTo().assertIsDisplayed()
        compose.walkPage(hasTestTag(HomeTags.PAGE), "home-translate-large-text-es")
    }

    private fun entry(key: String, due: LocalDate, language: Language = Language.ITALIAN) = NotebookEntry(
        language = language,
        word = Alphabet.of(language).parse(key)!!,
        firstMet = today.minusDays(10),
        lastMet = today.minusDays(10),
        timesMet = 1,
        solved = 1,
        missed = 0,
        withHints = 0,
        savedByHand = false,
        reviewDue = due,
    )

    @Test
    fun `Review's row says how many words come back today, and opens the first`() {
        val entries = listOf(entry("cuore", today), entry("gatto", today.minusDays(2)), entry("verde", today))
        val words = entries.map { it.word }
        val review = ReviewStanding.of(Language.ITALIAN, Language.ENGLISH, entries, records, words, today, all)
        assertThat(review).isEqualTo(ReviewStanding(due = 3, underWay = false, next = null))
        draw(state(interfaceLanguage = Language.ENGLISH, review = review))
        compose.onNodeWithText("3 words from your notebook come back today.").performScrollTo().assertIsDisplayed()
        open(HomeTags.REVIEW)
        compose.onNodeWithTag(HomeTags.PLAY_REVIEW).performScrollTo().assertTextEquals("Review a word").performClick()
        assertThat(reviews).isEqualTo(1)
        compose.assertAccessible()
        compose.writeScreenshot("home-review")
    }

    @Test
    fun `Review's row is there only for a language the notebook holds, not the interface's`() {
        val entries = listOf(entry("cuore", today))
        val words = entries.map { it.word }
        assertThat(ReviewStanding.of(Language.ITALIAN, Language.ITALIAN, entries, records, words, today, all)).isNull()
        assertThat(
            ReviewStanding.of(Language.SPANISH, Language.ENGLISH, entries, records, emptyList(), today, all),
        ).isNull()
        draw(state(interfaceLanguage = Language.ENGLISH))
        compose.onNodeWithTag(HomeTags.REVIEW).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `nothing due says when the next word comes back, and draws no button, in Italian`() {
        val entries = listOf(entry("cuore", LocalDate.of(2026, 12, 4)), entry("gatto", LocalDate.of(2026, 12, 9)))
        val review = ReviewStanding.of(Language.ITALIAN, Language.ENGLISH, entries, records, emptyList(), today, all)
        assertThat(review?.next).isEqualTo(LocalDate.of(2026, 12, 4))
        // The row alone: the page's Translate row would want its interface to be Italian's.
        draw(state(review = review))
        compose.onNodeWithText("Niente da ripassare oggi. La prossima parola torna venerdì 4 dicembre.")
            .performScrollTo().assertIsDisplayed()
        // Its words alone: nothing opens, at a touch or for TalkBack.
        open(HomeTags.REVIEW)
        compose.onNodeWithTag(HomeTags.REVIEW).performClick()
        compose.onNodeWithTag(HomeTags.PLAY_REVIEW).assertDoesNotExist()
        compose.writeScreenshot("home-review-none-it")
    }

    private val all: (com.callbackdev.thatstheword.core.model.Word) -> Boolean = { true }

    @Test
    fun `a word with nothing to show is never waited for`() {
        val entries = listOf(entry("cuore", today), entry("gatto", LocalDate.of(2026, 12, 9)))
        val cuore = entries.first().word
        val review =
            ReviewStanding.of(Language.ITALIAN, Language.ENGLISH, entries, records, emptyList(), today) { it != cuore }
        // Not tomorrow, again and again: the next word that can come back.
        assertThat(review?.next).isEqualTo(LocalDate.of(2026, 12, 9))
    }

    @Test
    fun `a review under way is always a touch away, even with nothing due`() {
        val underWay = GameRecord(
            language = Language.ITALIAN,
            interfaceLanguage = Language.ENGLISH,
            mode = GameMode.Review,
            solution = Alphabet.of(Language.ITALIAN).parse("cuore")!!,
            state = GameState.PLAYING,
            attemptsUsed = 1,
            attempts = 4,
            hints = 0,
            hard = false,
            startedOn = today,
        )
        // Its word taken out of the notebook, and the interface now Italian too.
        val review =
            ReviewStanding.of(
                Language.ITALIAN,
                Language.ITALIAN,
                emptyList(),
                records + underWay,
                emptyList(),
                today,
                all,
            )
        assertThat(review).isEqualTo(ReviewStanding(due = 1, underWay = true, next = null))
        draw(state(review = review))
        compose.onNodeWithTag(HomeTags.PLAY_REVIEW).performScrollTo().assertTextEquals("Take up your word")
    }

    @Test
    fun `words held back by the day's limit come back tomorrow`() {
        val entries = listOf(entry("cuore", today))
        val review = ReviewStanding.of(Language.ITALIAN, Language.ENGLISH, entries, records, emptyList(), today, all)
        assertThat(review).isEqualTo(ReviewStanding(due = 0, underWay = false, next = today.plusDays(1)))
    }

    @Test
    @Config(qualifiers = "es-rES-w411dp-h891dp-xxhdpi", fontScale = 2f)
    fun `Review's row in Spanish, at twice the text size`() {
        val review = ReviewStanding(due = 1, underWay = true, next = null)
        draw(state(interfaceLanguage = Language.ENGLISH, review = review))
        compose.onNodeWithText("1 palabra de tu cuaderno vuelve hoy.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Sigue con tu palabra").performScrollTo().assertIsDisplayed()
        compose.walkPage(hasTestTag(HomeTags.PAGE), "home-review-large-text-es")
    }

    @Test
    fun `Bridge's row - the game language and the interface's at first, a third a touch away`() {
        val state = state(interfaceLanguage = Language.ENGLISH)
        assertThat(state.bridge.languages).containsExactly(Language.ITALIAN, Language.ENGLISH).inOrder()
        draw(state)
        open(HomeTags.BRIDGE)
        compose.onNodeWithTag(HomeTags.bridgeLanguage(Language.SPANISH)).performScrollTo().assertIsNotSelected()
            .performClick()
        // The last two stay: a Bridge needs two languages.
        compose.onNodeWithTag(HomeTags.bridgeLanguage(Language.ITALIAN)).assertIsSelected().assertIsNotEnabled()
        assertThat(bridgeLanguages).containsExactly(Language.SPANISH)
        compose.onNodeWithTag(HomeTags.PLAY_BRIDGE).performScrollTo().assertTextEquals("Cross a Bridge").performClick()
        assertThat(bridges).isEqualTo(1)
        compose.assertAccessible()
        compose.writeScreenshot("home-bridge")
    }

    @Test
    fun `in one language, a Bridge is in all three until the player chooses`() {
        assertThat(state(interfaceLanguage = Language.ITALIAN).bridge.languages)
            .containsExactly(Language.ITALIAN, Language.ENGLISH, Language.SPANISH).inOrder()
        val chosen = settings.copy(bridgeLanguages = setOf(Language.SPANISH, Language.ENGLISH))
        assertThat(state(settings = chosen, interfaceLanguage = Language.ITALIAN).bridge.languages)
            .containsExactly(Language.ENGLISH, Language.SPANISH).inOrder()
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `a Bridge under way says its words found, in Italian`() {
        val grid = { language: Language, state: GameState ->
            GameRecord(
                language = language,
                interfaceLanguage = Language.ITALIAN,
                mode = GameMode.Bridge,
                solution = Alphabet.of(language).parse("gatto")!!,
                state = state,
                attemptsUsed = 1,
                attempts = 6,
                hints = 0,
                hard = false,
                startedOn = today,
                bridge = 40,
            )
        }
        val with = records + grid(Language.ITALIAN, GameState.WON) + grid(Language.ENGLISH, GameState.PLAYING)
        draw(state(records = with, interfaceLanguage = Language.ITALIAN))
        compose.onNodeWithText("Un ponte è in corso: 1 parola trovata su 2.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Riprendi il tuo ponte").performScrollTo().assertIsDisplayed()
        compose.writeScreenshot("home-bridge-it")
    }

    @Test
    @Config(qualifiers = "es-rES-w411dp-h891dp-xxhdpi", fontScale = 2f)
    fun `Bridge's row in Spanish, at twice the text size`() {
        draw(state(interfaceLanguage = Language.ITALIAN))
        open(HomeTags.BRIDGE)
        compose.onNodeWithText("Cruza un puente").performScrollTo().assertIsDisplayed()
        compose.walkPage(hasTestTag(HomeTags.PAGE), "home-bridge-large-text-es")
    }

    /** A rung of the game language's ladder [id]: found, or [state], with [attemptsUsed] of [attempts]. */
    private fun rung(id: Long, state: GameState, attemptsUsed: Int, attempts: Int) = GameRecord(
        language = settings.gameLanguage,
        interfaceLanguage = settings.gameLanguage,
        mode = GameMode.Ladder(Level.INTERMEDIATE),
        solution = Alphabet.of(settings.gameLanguage).parse("gatto")!!,
        state = state,
        attemptsUsed = attemptsUsed,
        attempts = attempts,
        hints = 0,
        hard = false,
        startedOn = today,
        ladder = id,
    )

    @Test
    fun `the Ladder's row offers a ladder under free play's, in every language`() {
        val state = state()
        assertThat(state.ladder.underWay).isFalse()
        draw(state)
        open(HomeTags.LADDER)
        compose.onNodeWithTag(HomeTags.LADDER_UNDER_WAY, useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag(HomeTags.NEW_LADDER).assertDoesNotExist()
        compose.onNodeWithTag(HomeTags.PLAY_LADDER).performScrollTo().assertTextEquals("Climb a ladder").performClick()
        assertThat(ladders).isEqualTo(1)
        compose.assertAccessible()
        compose.writeScreenshot("home-ladder")
    }

    @Test
    fun `a ladder opened and never tried is taken up, and no question is asked`() {
        val state = state(records = records + rung(50, GameState.PLAYING, 0, 18))
        assertThat(state.ladder.underWay).isTrue()
        assertThat(state.ladder.begun).isFalse()
        draw(state)
        compose.onNodeWithTag(HomeTags.PLAY_LADDER).performScrollTo().assertTextEquals("Take up your ladder")
        compose.onNodeWithTag(HomeTags.NEW_LADDER).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `a ladder under way says its rung and its pool, and a new one is a touch away, in Italian`() {
        val with = records + rung(50, GameState.WON, 4, 18) + rung(50, GameState.PLAYING, 1, 14)
        val state = state(records = with, interfaceLanguage = Language.ITALIAN)
        assertThat(
            state.ladder,
        ).isEqualTo(LadderStanding(underWay = true, rung = 2, climbed = 1, poolLeft = 13, begun = true))
        draw(state)
        compose.onNodeWithText("Gradino 2 di 5, restano 13 tentativi.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag(HomeTags.LADDER_UNDER_WAY, useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Riprendi la tua scala").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag(HomeTags.NEW_LADDER).performScrollTo().performClick()
        assertThat(newLadders).isEqualTo(1)
        compose.writeScreenshot("home-ladder-it")
    }

    @Test
    @Config(qualifiers = "es-rES-w411dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the Ladder's row in Spanish, at twice the text size`() {
        val with = records + rung(50, GameState.WON, 4, 18) + rung(50, GameState.PLAYING, 1, 14)
        draw(state(records = with, interfaceLanguage = Language.SPANISH))
        compose.onNodeWithText("Sigue con tu escalera").performScrollTo().assertIsDisplayed()
        compose.walkPage(hasTestTag(HomeTags.PAGE), "home-ladder-large-text-es")
    }

    /** A grid of the game language's set [id]: [state], [attemptsUsed] of [attempts], on [word]. */
    private fun grid(id: Long, word: String, state: GameState, attemptsUsed: Int, count: Int = 4) = GameRecord(
        language = settings.gameLanguage,
        interfaceLanguage = settings.gameLanguage,
        mode = GameMode.Grids(count, Level.INTERMEDIATE),
        solution = Alphabet.of(settings.gameLanguage).parse(word)!!,
        state = state,
        attemptsUsed = attemptsUsed,
        attempts = if (count == 2) 7 else 9,
        hints = 0,
        hard = false,
        startedOn = today,
        grids = id,
    )

    @Test
    fun `Several grids' row offers two grids or four, under the Ladder's`() {
        val state = state()
        assertThat(state.grids.underWay).isFalse()
        draw(state)
        open(HomeTags.GRIDS)
        compose.onNodeWithTag(HomeTags.GRIDS_UNDER_WAY, useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag(HomeTags.TAKE_UP_GRIDS).assertDoesNotExist()
        compose.onNodeWithTag(HomeTags.playGrids(2)).performScrollTo().assertTextEquals("Two grids").performClick()
        compose.onNodeWithTag(HomeTags.playGrids(4)).performScrollTo().assertTextEquals("Four grids").performClick()
        assertThat(newGrids).containsExactly(2, 4).inOrder()
        compose.assertAccessible()
        compose.writeScreenshot("home-grids")
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `a set under way says its grids found and its attempts, and new ones are a touch away, in Italian`() {
        val with = records + grid(60, "gatto", GameState.WON, 2) + grid(60, "pasta", GameState.PLAYING, 3) +
            grid(60, "porta", GameState.PLAYING, 3) + grid(60, "salto", GameState.PLAYING, 3)
        val state = state(records = with, interfaceLanguage = Language.ITALIAN)
        assertThat(
            state.grids,
        ).isEqualTo(GridsStanding(underWay = true, count = 4, found = 1, attemptsLeft = 6, begun = true))
        draw(state)
        compose.onNodeWithText("Griglie trovate: 1 di 4. Restano 6 tentativi.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag(HomeTags.GRIDS_UNDER_WAY, useUnmergedTree = true).assertExists()
        compose.onNodeWithTag(
            HomeTags.TAKE_UP_GRIDS,
        ).performScrollTo().assertTextEquals("Riprendi le tue griglie").performClick()
        assertThat(gridsTakenUp).isEqualTo(1)
        compose.onNodeWithTag(
            HomeTags.playGrids(2),
        ).performScrollTo().assertTextEquals("Due griglie nuove").performClick()
        assertThat(newGrids).containsExactly(2)
        compose.writeScreenshot("home-grids-it")
    }

    @Test
    fun `a set opened and never tried asks nothing, its counts offered as at first`() {
        val with =
            records + grid(60, "gatto", GameState.PLAYING, 0, count = 2) +
                grid(60, "pasta", GameState.PLAYING, 0, count = 2)
        val state = state(records = with)
        assertThat(state.grids.underWay).isTrue()
        assertThat(state.grids.begun).isFalse()
        draw(state)
        compose.onNodeWithTag(HomeTags.TAKE_UP_GRIDS).assertDoesNotExist()
        compose.onNodeWithTag(HomeTags.playGrids(2)).performScrollTo().assertTextEquals("Two grids")
    }

    @Test
    @Config(qualifiers = "es-rES-w411dp-h891dp-xxhdpi", fontScale = 2f)
    fun `Several grids' row in Spanish, at twice the text size`() {
        val with = records + grid(60, "gatto", GameState.WON, 2) + grid(60, "pasta", GameState.PLAYING, 3) +
            grid(60, "porta", GameState.PLAYING, 3) + grid(60, "salto", GameState.PLAYING, 3)
        draw(state(records = with, interfaceLanguage = Language.SPANISH))
        compose.onNodeWithText("Cuatro cuadrículas nuevas").performScrollTo().assertIsDisplayed()
        compose.walkPage(hasTestTag(HomeTags.PAGE), "home-grids-large-text-es")
    }

    @Test
    fun `an empty notebook has no row`() {
        draw(state(notebookSize = 0))
        compose.onNodeWithTag(HomeTags.NOTEBOOK).assertDoesNotExist()
    }

    @Test
    fun `settings open from the page's corner`() {
        draw()
        compose.onNodeWithContentDescription("Settings").performClick()
        assertThat(settingsOpened).isEqualTo(1)
    }
}
