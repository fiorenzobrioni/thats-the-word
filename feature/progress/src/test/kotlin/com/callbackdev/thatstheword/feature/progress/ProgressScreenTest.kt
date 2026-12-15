package com.callbackdev.thatstheword.feature.progress

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.thatstheword.core.designsystem.theme.ThatsTheWordTheme
import com.callbackdev.thatstheword.core.domain.progress.GameRecord
import com.callbackdev.thatstheword.core.domain.progress.ProgressMode
import com.callbackdev.thatstheword.core.domain.words.Alphabet
import com.callbackdev.thatstheword.core.model.GameMode
import com.callbackdev.thatstheword.core.model.GameState
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Level
import com.callbackdev.thatstheword.core.model.Milestone
import com.callbackdev.thatstheword.core.testing.assertAccessible
import com.callbackdev.thatstheword.core.testing.walkPage
import com.callbackdev.thatstheword.core.testing.writeScreenshot
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

/**
 * The progress page drawn from its states (PLANNING.md §12): the statistics of a language and
 * mode, the distribution with its latest game, the streaks, the milestones reached and near, the
 * way to your data, and a phone with nothing played; in the three languages, dark, at twice the
 * text size and on an open foldable.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rGB-w411dp-h891dp-xxhdpi")
class ProgressScreenTest {
    @get:Rule val compose = createComposeRule()

    private val today = LocalDate.of(2026, 11, 20)

    private fun record(
        date: LocalDate?,
        state: GameState = GameState.WON,
        attempts: Int = 4,
        language: Language = Language.ITALIAN,
        hints: Int = 0,
        hard: Boolean = false,
    ) = GameRecord(
        language = language,
        interfaceLanguage = Language.ENGLISH,
        mode = date?.let { GameMode.Daily(it, 1) } ?: GameMode.Free(Level.BASE),
        solution = Alphabet.of(language).parse("carta")!!,
        state = state,
        attemptsUsed = if (state == GameState.LOST) 6 else attempts,
        attempts = 6,
        hints = hints,
        hard = hard,
        startedOn = date ?: today,
    )

    /** Three weeks of an Italian player, with a few English dailies and some free play. */
    private val records: List<GameRecord> = buildList {
        val attempts = listOf(4, 3, 5, 4, 2, 4, 6, 3, 4, 5, 3, 4, 4, 5, 3, 4)
        attempts.forEachIndexed { i, n ->
            add(
                record(
                    today.minusDays(20L - i),
                    attempts = n,
                    hints = if (i % 5 ==
                        0
                    ) {
                        1
                    } else {
                        0
                    },
                ),
            )
        }
        add(record(today.minusDays(4), GameState.LOST))
        add(record(today.minusDays(3), attempts = 3, hard = true))
        add(record(today.minusDays(2), attempts = 4))
        add(record(today.minusDays(1), attempts = 5))
        add(record(today, attempts = 3))
        add(record(null, attempts = 4))
        add(record(null, GameState.LOST))
        repeat(3) { add(record(today.minusDays(it.toLong()), language = Language.ENGLISH, attempts = 3 + it)) }
    }

    private fun state(
        records: List<GameRecord> = this.records,
        language: Language? = null,
        mode: ProgressMode? = null,
        unlocked: Map<Milestone, LocalDate> = mapOf(
            Milestone.FIRST_FOREIGN_WIN to today.minusDays(20),
            Milestone.SEVEN_DAILIES_IN_A_ROW to today.minusDays(14),
        ),
        notebook: Int = 42,
    ) = ProgressUiState.of(records, notebook, unlocked, today, Language.ITALIAN, language, mode)

    private var language: Language? = null
    private var mode: ProgressMode? = null
    private var data = false

    private fun draw(state: ProgressUiState, dark: Boolean = false) {
        compose.setContent {
            ThatsTheWordTheme(darkTheme = dark) {
                ProgressScreen(
                    state = state,
                    onBack = {},
                    onLanguage = { language = it },
                    onMode = { mode = it },
                    onOpenData = { data = true },
                )
            }
        }
        compose.mainClock.advanceTimeBy(2_000)
    }

    @Test
    fun `a language's daily, its share found, its streaks and where its attempts went`() {
        draw(state())
        compose.onNodeWithText("Daily words: 20 found out of 21.").assertIsDisplayed()
        compose.onNodeWithContentDescription("95%, of the daily words found").assertIsDisplayed()
        compose.onNodeWithContentDescription("4, current streak").assertIsDisplayed()
        compose.onNodeWithContentDescription("16, longest streak").assertExists()
        // Today's daily was found in 3: its row is the latest.
        compose.onNodeWithContentDescription("In 3 attempts: 6 games. Your latest game.").assertExists()
        compose.onNodeWithContentDescription("Not found: 1 game.").assertExists()
        compose.onNodeWithContentDescription("4, with hints").assertExists()
        compose.onNodeWithContentDescription("1, in Hard").assertExists()
        compose.onNodeWithTag(ProgressTags.language(Language.ITALIAN)).assertIsSelected()
        compose.onNodeWithTag(ProgressTags.mode(ProgressMode.DAILY)).assertIsSelected()
        compose.assertAccessible()
        compose.walkPage(hasTestTag(ProgressTags.PAGE), "progress")
    }

    @Test
    fun `the language, the mode and your data are a touch away`() {
        draw(state())
        compose.onNodeWithTag(ProgressTags.language(Language.ENGLISH)).performClick()
        assertThat(language).isEqualTo(Language.ENGLISH)
        compose.onNodeWithTag(ProgressTags.mode(ProgressMode.FREE)).performClick()
        assertThat(mode).isEqualTo(ProgressMode.FREE)
        compose.onNodeWithTag(ProgressTags.OPEN_DATA).performScrollTo().performClick()
        assertThat(data).isTrue()
    }

    @Test
    fun `free play has no streak, and its latest game was not found`() {
        draw(state(mode = ProgressMode.FREE))
        compose.onNodeWithText("Free words: 1 found out of 2.").assertIsDisplayed()
        compose.onNodeWithContentDescription("50%, of the free words found").assertIsDisplayed()
        compose.onNodeWithContentDescription("4, current streak").assertDoesNotExist()
        compose.onNodeWithContentDescription("Not found: 1 game. Your latest game.").assertExists()
        compose.writeScreenshot("progress-free")
    }

    private fun translated(state: GameState = GameState.WON, attempts: Int = 2) = GameRecord(
        language = Language.ITALIAN,
        interfaceLanguage = Language.ENGLISH,
        mode = GameMode.Translate(Level.BASE),
        solution = Alphabet.of(Language.ITALIAN).parse("cuore")!!,
        state = state,
        attemptsUsed = if (state == GameState.LOST) 4 else attempts,
        attempts = 4,
        hints = 0,
        hard = false,
        startedOn = today,
    )

    @Test
    fun `Translate is a mode of its own, on its four attempts`() {
        val with = records + translated(attempts = 2) + translated(attempts = 3) + translated(GameState.LOST)
        val shown = state(records = with, mode = ProgressMode.TRANSLATE)
        assertThat(shown.modes).containsExactly(ProgressMode.DAILY, ProgressMode.FREE, ProgressMode.TRANSLATE).inOrder()
        assertThat(shown.attempts).isEqualTo(4)
        draw(shown)
        compose.onNodeWithText("Words translated: 2 found out of 3.").assertIsDisplayed()
        compose.onNodeWithContentDescription("67%, of the words to translate found").assertIsDisplayed()
        compose.onNodeWithContentDescription("4, current streak").assertDoesNotExist()
        compose.onNodeWithContentDescription("In 4 attempts: 0 games.").assertExists()
        compose.onNodeWithContentDescription("In 5 attempts: 0 games.").assertDoesNotExist()
        compose.onNodeWithTag(ProgressTags.mode(ProgressMode.TRANSLATE)).assertIsSelected()
        compose.assertAccessible()
        compose.writeScreenshot("progress-translate")
    }

    @Test
    @Config(qualifiers = "es-rES-w411dp-h891dp-xxhdpi")
    fun `three modes in Spanish`() {
        val with = records + translated(attempts = 2)
        draw(state(records = with, mode = ProgressMode.TRANSLATE))
        compose.onNodeWithTag(ProgressTags.mode(ProgressMode.TRANSLATE)).assertIsSelected()
        compose.assertAccessible()
        compose.writeScreenshot("progress-translate-es")
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `a Bridge's words in the language, on six attempts, four modes in Italian`() {
        val grid = translated(attempts = 3).copy(mode = GameMode.Bridge, attempts = 6, bridge = 9)
        val with = records + translated(attempts = 2) + grid + grid.copy(state = GameState.LOST, attemptsUsed = 6)
        val shown = state(records = with, mode = ProgressMode.BRIDGE)
        assertThat(shown.attempts).isEqualTo(6)
        draw(shown)
        compose.onNodeWithText("Parole dei ponti: 1 trovata su 2.").assertIsDisplayed()
        compose.onNodeWithTag(ProgressTags.mode(ProgressMode.BRIDGE)).assertIsSelected()
        compose.assertAccessible()
        compose.writeScreenshot("progress-bridge-it")
    }

    /** A ladder [id]'s rungs: [climbed] words found, then one missed unless the top is reached. */
    private fun ladder(id: Long, climbed: Int, hints: Int = 0): List<GameRecord> {
        val rung = translated(attempts = 3).copy(mode = GameMode.Ladder(Level.BASE), attempts = 18, ladder = id)
        return List(climbed) { rung.copy(hints = if (it == 0) hints else 0) } +
            if (climbed < 5) listOf(rung.copy(state = GameState.LOST, attemptsUsed = 18)) else emptyList()
    }

    @Test
    fun `the ladders are counted whole, by the rungs each climbed`() {
        val with = records + ladder(30, 5, hints = 1) + ladder(40, 2) + ladder(50, 5)
        val shown = state(records = with, mode = ProgressMode.LADDER)
        assertThat(shown.modes).containsExactly(ProgressMode.DAILY, ProgressMode.FREE, ProgressMode.LADDER).inOrder()
        draw(shown)
        compose.onNodeWithText("Ladders climbed to the top: 2 of 3.").assertIsDisplayed()
        compose.onNodeWithContentDescription("67%, of the ladders climbed to the top").assertIsDisplayed()
        compose.onNodeWithContentDescription("Rungs climbed").assertExists()
        compose.onNodeWithContentDescription("5 rungs climbed: 2 ladders. Your latest ladder.").assertExists()
        compose.onNodeWithContentDescription("2 rungs climbed: 1 ladder.").assertExists()
        compose.onNodeWithContentDescription("0 rungs climbed: 0 ladders.").assertExists()
        compose.onNodeWithContentDescription("1, with hints").assertExists()
        compose.onNodeWithContentDescription("0, in Hard").assertDoesNotExist()
        compose.onNodeWithTag(ProgressTags.mode(ProgressMode.LADDER)).assertIsSelected()
        compose.assertAccessible()
        compose.walkPage(hasTestTag(ProgressTags.PAGE), "progress-ladder")
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `the ladders in Italian, five modes`() {
        val grid = translated(attempts = 3).copy(mode = GameMode.Bridge, attempts = 6, bridge = 9)
        val with = records + translated(attempts = 2) + grid + ladder(30, 5) + ladder(40, 3)
        draw(state(records = with, mode = ProgressMode.LADDER))
        compose.onNodeWithText("Scale salite fino in cima: 1 su 2.").assertIsDisplayed()
        compose.assertAccessible()
        compose.writeScreenshot("progress-ladder-it")
    }

    /** A set [id] of [count] grids, each found on its word in [foundOn] or not (null). */
    private fun gridSet(id: Long, count: Int, vararg foundOn: Int?): List<GameRecord> {
        val attempts = if (count == 2) 7 else 9
        val used = if (foundOn.all { it != null }) foundOn.maxOf { checkNotNull(it) } else attempts
        return foundOn.map { found ->
            translated(attempts = 3).copy(
                mode = GameMode.Grids(count, Level.BASE),
                state = if (found == null) GameState.LOST else GameState.WON,
                attemptsUsed = found ?: used,
                attempts = attempts,
                grids = id,
            )
        }
    }

    @Test
    fun `two grids and four are two modes, each counted by its sets found whole`() {
        val with = records + gridSet(30, 2, 3, 5) + gridSet(40, 2, 4, null) + gridSet(50, 4, 5, 6, 8, 7)
        val shown = state(records = with, mode = ProgressMode.TWO_GRIDS)
        assertThat(shown.modes)
            .containsExactly(ProgressMode.DAILY, ProgressMode.FREE, ProgressMode.TWO_GRIDS, ProgressMode.FOUR_GRIDS)
            .inOrder()
        assertThat(shown.attempts).isEqualTo(7)
        draw(shown)
        compose.onNodeWithText("Games with both grids found: 1 of 2.").assertIsDisplayed()
        compose.onNodeWithContentDescription("50%, of the games with both grids found").assertIsDisplayed()
        compose.onNodeWithContentDescription("In 5 attempts: 1 game.").assertExists()
        compose.onNodeWithContentDescription("In 7 attempts: 0 games.").assertExists()
        compose.onNodeWithContentDescription("Not found: 1 game. Your latest game.").assertExists()
        compose.onNodeWithContentDescription("0, with hints").assertDoesNotExist()
        compose.onNodeWithTag(ProgressTags.mode(ProgressMode.TWO_GRIDS)).assertIsSelected()
        compose.assertAccessible()
        compose.walkPage(hasTestTag(ProgressTags.PAGE), "progress-two-grids")
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `four grids on nine attempts, in Italian`() {
        val with = records + gridSet(50, 4, 5, 6, 8, 7) + gridSet(60, 4, 2, null, 9, 4)
        val shown = state(records = with, mode = ProgressMode.FOUR_GRIDS)
        assertThat(shown.attempts).isEqualTo(9)
        draw(shown)
        compose.onNodeWithText("Partite con le quattro griglie trovate: 1 su 2.").assertIsDisplayed()
        compose.onNodeWithTag(ProgressTags.mode(ProgressMode.FOUR_GRIDS)).assertIsSelected()
        compose.assertAccessible()
        compose.walkPage(hasTestTag(ProgressTags.PAGE), "progress-four-grids-it")
    }

    @Test
    @Config(qualifiers = "es-rES-w411dp-h891dp-xxhdpi", fontScale = 2f)
    fun `the ladders in Spanish, at twice the text size`() {
        draw(state(records = records + ladder(30, 4), mode = ProgressMode.LADDER))
        compose.onNodeWithContentDescription("Peldaños subidos").assertExists()
        compose.walkPage(hasTestTag(ProgressTags.PAGE), "progress-ladder-large-text-es")
    }

    @Test
    fun `a language of dailies alone has no choice of mode`() {
        val shown = state(language = Language.ENGLISH)
        assertThat(shown.modes).containsExactly(ProgressMode.DAILY)
        draw(shown)
        compose.onNodeWithContentDescription("The daily word · English").assertIsDisplayed()
        compose.onNodeWithTag(ProgressTags.mode(ProgressMode.FREE)).assertDoesNotExist()
    }

    @Test
    fun `the milestones, each reached on its date or with how near it is`() {
        draw(state())
        compose.onNodeWithTag(ProgressTags.MILESTONES).performScrollTo()
        compose.onNodeWithText("2 of 4 reached. They stay for good.").assertIsDisplayed()
        compose.onNodeWithText("Reached on 6 November").assertExists()
        compose.onNodeWithText("42 of 100").assertExists()
        // One date with Italian's and English's dailies found: two of three.
        compose.onNodeWithText("2 of 3").assertExists()
        compose.writeScreenshot("progress-milestones")
    }

    @Test
    fun `nothing played yet says so, and keeps the milestones and your data`() {
        val empty = state(records = emptyList(), unlocked = emptyMap(), notebook = 0)
        assertThat(empty.nothingPlayed).isTrue()
        draw(empty)
        compose.onNodeWithText(
            "Nothing played yet. Your statistics gather here, one game after another.",
        ).assertIsDisplayed()
        compose.onNodeWithText("None reached yet. Each one stays, once it is.").assertExists()
        compose.onNodeWithTag(ProgressTags.language(Language.ITALIAN)).assertDoesNotExist()
        compose.assertAccessible()
        compose.walkPage(hasTestTag(ProgressTags.PAGE), "progress-empty")
    }

    @Test
    fun `a language chosen before stays chosen, one never played does not`() {
        assertThat(state(language = Language.ENGLISH).language).isEqualTo(Language.ENGLISH)
        assertThat(state(language = Language.SPANISH).language).isEqualTo(Language.ITALIAN)
        assertThat(state(mode = ProgressMode.FREE, language = Language.ENGLISH).mode).isEqualTo(ProgressMode.DAILY)
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `in Italian`() {
        draw(state())
        compose.onNodeWithText("Parole del giorno: 20 trovate su 21.").assertIsDisplayed()
        compose.walkPage(hasTestTag(ProgressTags.PAGE), "progress-it")
    }

    @Test
    @Config(qualifiers = "es-rES-w411dp-h891dp-xxhdpi")
    fun `in Spanish`() {
        draw(state())
        compose.onNodeWithText("Palabras del día: 20 encontradas de 21.").assertIsDisplayed()
        compose.walkPage(hasTestTag(ProgressTags.PAGE), "progress-es")
    }

    @Test
    fun `dark`() {
        draw(state(), dark = true)
        compose.assertAccessible()
        compose.walkPage(hasTestTag(ProgressTags.PAGE), "progress-dark")
    }

    @Test
    @Config(qualifiers = "en-rGB-w411dp-h891dp-xxhdpi", fontScale = 2f)
    fun `at twice the text size`() {
        draw(state())
        compose.walkPage(hasTestTag(ProgressTags.PAGE), "progress-large-text")
    }

    @Test
    @Config(qualifiers = "en-rGB-w841dp-h701dp-xxhdpi")
    fun `on an open foldable`() {
        draw(state())
        compose.walkPage(hasTestTag(ProgressTags.PAGE), "progress-foldable")
    }
}
