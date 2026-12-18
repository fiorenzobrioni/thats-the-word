package com.callbackdev.thatstheword.feature.progress

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.thatstheword.core.designsystem.theme.ThatsTheWordTheme
import com.callbackdev.thatstheword.core.domain.game.FreePlay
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
        letters: Int? = null,
    ) = ProgressUiState.of(records, notebook, unlocked, today, Language.ITALIAN, language, mode, letters)

    private var language: Language? = null
    private var mode: ProgressMode? = null
    private var letters: Int? = null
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
                    onLetters = { letters = it },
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
        // Five letters alone: the page is as it was, with nothing to set beside anything.
        compose.onNodeWithContentDescription("Found in").assertExists()
        compose.onNodeWithContentDescription("Found, by letters").assertDoesNotExist()
        compose.onNodeWithTag(ProgressTags.row("7")).assertDoesNotExist()
        compose.writeScreenshot("progress-free")
    }

    /** A free word of [solution]'s letters, found in [found] attempts or missed (null), on its length's attempts. */
    private fun freeWord(solution: String, found: Int?, language: Language = Language.ITALIAN) = GameRecord(
        language = language,
        interfaceLanguage = Language.ENGLISH,
        mode = GameMode.Free(Level.BASE),
        solution = Alphabet.of(language).parse(solution)!!,
        state = if (found == null) GameState.LOST else GameState.WON,
        attemptsUsed = found ?: FreePlay.attempts(solution.length),
        attempts = FreePlay.attempts(solution.length),
        hints = 0,
        hard = false,
        startedOn = today,
    )

    /**
     * An Italian player of every length, the short words the hard ones: three of five found at
     * four letters, five of six at five, every word at six and at seven. The latest has seven.
     */
    private val everyLength: List<GameRecord> = listOf(
        freeWord("naso", 4),
        freeWord("vaso", null),
        freeWord("caso", 7),
        freeWord("mano", 6),
        freeWord("nave", null),
        freeWord("carta", 3),
        freeWord("cuore", 4),
        freeWord("mondo", 4),
        freeWord("porta", null),
        freeWord("tempo", 5),
        freeWord("fiore", 2),
        freeWord("strada", 3),
        freeWord("giorno", 4),
        freeWord("lavoro", 3),
        freeWord("numero", 5),
        freeWord("mattone", 4),
        freeWord("giovane", 3),
        freeWord("lettera", 2),
        freeWord("storico", 3),
        freeWord("mattina", 3),
    )

    /** What a player of every length has reached: the milestone is unlocked by the game that finds the fourth. */
    private val withEveryLength = mapOf(
        Milestone.FIRST_FOREIGN_WIN to today.minusDays(20),
        Milestone.EVERY_LENGTH to today,
    )

    @Test
    fun `free play's words by their letters, and the latest game's length shown`() {
        val shown = state(records = records.take(3) + everyLength, mode = ProgressMode.FREE, unlocked = withEveryLength)
        assertThat(shown.letters).isEqualTo(7)
        draw(shown)
        // The mode's numbers are over every length.
        compose.onNodeWithText("Free words: 17 found out of 20.").assertIsDisplayed()
        compose.onNodeWithContentDescription("85%, of the free words found").assertIsDisplayed()
        // A row a length played, the shortest first: where the short words are the hard ones, it is seen.
        compose.onNodeWithContentDescription("Found, by letters").assertExists()
        compose.onNodeWithContentDescription("4 letters: 3 found out of 5, 60%.").assertExists()
        compose.onNodeWithContentDescription("5 letters: 5 found out of 6, 83%.").assertExists()
        compose.onNodeWithContentDescription("6 letters: 4 found out of 4, 100%.").assertExists()
        compose.onNodeWithContentDescription("7 letters: 5 found out of 5, 100%.").assertExists()
        compose.onNodeWithTag(ProgressTags.letters(7)).assertIsSelected()
        compose.onNodeWithTag(ProgressTags.letters(4)).assertIsNotSelected()
        // The distribution is the seven-letter words': on six rows, the latest game's lit.
        compose.onNodeWithContentDescription("7 letters · Found in").assertExists()
        compose.onNodeWithContentDescription("In 3 attempts: 3 games. Your latest game.").assertExists()
        compose.onNodeWithContentDescription("In 4 attempts: 1 game.").assertExists()
        compose.onNodeWithContentDescription("Not found: 0 games.").assertExists()
        compose.onNodeWithTag(ProgressTags.row("7")).assertDoesNotExist()
        // A touch on a length asks for its distribution.
        compose.onNodeWithTag(ProgressTags.letters(4)).performScrollTo().performClick()
        assertThat(letters).isEqualTo(4)
        compose.assertAccessible()
        compose.walkPage(hasTestTag(ProgressTags.PAGE), "progress-letters")
    }

    @Test
    fun `a four-letter word's distribution has its seventh row, and lights no game that is not the latest`() {
        val shown = state(records = everyLength, mode = ProgressMode.FREE, letters = 4, unlocked = withEveryLength)
        assertThat(shown.attempts).isEqualTo(7)
        draw(shown)
        compose.onNodeWithTag(ProgressTags.letters(4)).assertIsSelected()
        compose.onNodeWithTag(ProgressTags.letters(7)).assertIsNotSelected()
        compose.onNodeWithContentDescription("4 letters · Found in").assertExists()
        compose.onNodeWithContentDescription("In 7 attempts: 1 game.").assertExists()
        compose.onNodeWithContentDescription("In 6 attempts: 1 game.").assertExists()
        compose.onNodeWithContentDescription("Not found: 2 games.").assertExists()
        // The latest game was a seven-letter word: no row of these is the latest's.
        compose.onAllNodes(hasContentDescription("Your latest game", substring = true)).assertCountEquals(0)
        compose.assertAccessible()
        compose.writeScreenshot("progress-letters-four")
    }

    @Test
    fun `the length shown is the one chosen while it is played, else the latest game's, and free play's alone`() {
        val every = records.take(3) + everyLength
        assertThat(state(records = every, mode = ProgressMode.FREE, letters = 6).letters).isEqualTo(6)
        // A length never played, or none that free play has: the latest game's.
        val fourAndFive = everyLength.filter { it.solution.length < 6 }
        assertThat(state(records = fourAndFive, mode = ProgressMode.FREE, letters = 7).letters).isEqualTo(5)
        assertThat(state(records = every, mode = ProgressMode.FREE, letters = 9).letters).isEqualTo(7)
        // The daily has no letters to choose: its distribution is its own, on six rows.
        val daily = state(records = every, mode = ProgressMode.DAILY, letters = 4)
        assertThat(daily.letters).isNull()
        assertThat(daily.byLetters.several).isFalse()
        assertThat(daily.attempts).isEqualTo(6)
        assertThat(daily.lettersSaid).isFalse()
        assertThat(daily.distribution).isEqualTo(daily.shown.statistics)
        // Free play's whole numbers stay the mode's; the distribution alone is the length's.
        val four = state(records = every, mode = ProgressMode.FREE, letters = 4)
        assertThat(four.shown.statistics.played).isEqualTo(20)
        assertThat(four.distribution.played).isEqualTo(5)
        assertThat(four.latestWon).isNull()
        val seven = state(records = every, mode = ProgressMode.FREE)
        assertThat(seven.latestWon).isTrue()
        assertThat(seven.latestAttempts).isEqualTo(3)
    }

    @Test
    fun `one length alone that is not five says whose distribution it is, with nothing beside it`() {
        val four = everyLength.filter { it.solution.length == 4 }
        val shown = state(records = four, mode = ProgressMode.FREE)
        assertThat(shown.byLetters.several).isFalse()
        draw(shown)
        compose.onNodeWithContentDescription("Found, by letters").assertDoesNotExist()
        compose.onNodeWithContentDescription("4 letters · Found in").assertExists()
        compose.onNodeWithContentDescription("In 7 attempts: 1 game.").assertExists()
        // The latest four-letter word was missed, and it is the latest game.
        compose.onNodeWithContentDescription("Not found: 2 games. Your latest game.").assertExists()
        compose.writeScreenshot("progress-letters-four-alone")
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `by letters in Italian, dark`() {
        val every = records.take(3) + everyLength
        draw(state(records = every, mode = ProgressMode.FREE, letters = 5, unlocked = withEveryLength), dark = true)
        compose.onNodeWithContentDescription("Trovate, per lettere").assertExists()
        compose.onNodeWithContentDescription("4 lettere: 3 trovate su 5, 60%.").assertExists()
        compose.onNodeWithContentDescription("5 lettere · Trovate in").assertExists()
        compose.onNodeWithTag(ProgressTags.letters(5)).assertIsSelected()
        compose.assertAccessible()
        compose.walkPage(hasTestTag(ProgressTags.PAGE), "progress-letters-it")
    }

    @Test
    @Config(qualifiers = "en-rGB-w841dp-h701dp-xxhdpi")
    fun `by letters on an open foldable`() {
        draw(state(records = records.take(3) + everyLength, mode = ProgressMode.FREE, unlocked = withEveryLength))
        compose.onNodeWithTag(ProgressTags.letters(7)).assertIsSelected()
        compose.assertAccessible()
        compose.walkPage(hasTestTag(ProgressTags.PAGE), "progress-letters-foldable")
    }

    @Test
    @Config(qualifiers = "es-rES-w320dp-h640dp-xhdpi", fontScale = 2f)
    fun `by letters in Spanish, on the narrowest phone at twice the text size`() {
        draw(state(records = everyLength, mode = ProgressMode.FREE, letters = 4, unlocked = withEveryLength))
        compose.onNodeWithContentDescription("Encontradas, por letras").assertExists()
        compose.onNode(hasContentDescription("4 letras: 3 encontradas de 5", substring = true)).assertExists()
        compose.onNodeWithContentDescription("4 letras · Encontradas en").assertExists()
        compose.assertAccessible()
        compose.walkPage(hasTestTag(ProgressTags.PAGE), "progress-letters-large-text-es")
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
        compose.onNodeWithText("2 of 5 reached. They stay for good.").assertIsDisplayed()
        compose.onNodeWithText("Reached on 6 November").assertExists()
        compose.onNodeWithText("42 of 100").assertExists()
        // One date with Italian's and English's dailies found: two of three.
        compose.onNodeWithText("2 of 3").assertExists()
        // Every length: the dailies and the free words are five letters, one length of the four.
        compose.onNodeWithText("Every length").assertExists()
        compose.onNodeWithText("A word found at every length, from four letters to seven.").assertExists()
        compose.onNodeWithText("1 of 4").assertExists()
        compose.writeScreenshot("progress-milestones")
    }

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `every length reached, in Italian`() {
        val reached = state(
            records = records + everyLength,
            unlocked = mapOf(
                Milestone.FIRST_FOREIGN_WIN to today.minusDays(20),
                Milestone.SEVEN_DAILIES_IN_A_ROW to today.minusDays(14),
                Milestone.EVERY_LENGTH to today,
            ),
        )
        assertThat(reached.milestones.single { it.milestone == Milestone.EVERY_LENGTH }.reached).isEqualTo(4)
        draw(reached)
        compose.onNodeWithTag(ProgressTags.milestone("every_length")).performScrollTo()
        compose.onNodeWithText("Ogni lunghezza").assertIsDisplayed()
        compose.onNodeWithText("Una parola trovata per ogni lunghezza, da quattro lettere a sette.").assertIsDisplayed()
        compose.onNodeWithText("Raggiunto il 20 novembre").assertExists()
        compose.assertAccessible()
        compose.writeScreenshot("progress-milestone-lengths-it")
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
