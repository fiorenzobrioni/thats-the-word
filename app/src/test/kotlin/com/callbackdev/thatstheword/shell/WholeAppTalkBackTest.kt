package com.callbackdev.thatstheword.shell

import android.database.sqlite.SQLiteDatabase
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.thatstheword.MainActivity
import com.callbackdev.thatstheword.core.data.db.ThatsTheWordDatabase
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.testing.TalkBack
import com.callbackdev.thatstheword.core.testing.assertAccessible
import com.callbackdev.thatstheword.core.testing.words
import com.callbackdev.thatstheword.feature.game.GameTags
import com.callbackdev.thatstheword.feature.game.GridsTags
import com.callbackdev.thatstheword.feature.guide.GuideTags
import com.callbackdev.thatstheword.feature.home.HomeTags
import com.callbackdev.thatstheword.feature.notebook.NotebookTags
import com.callbackdev.thatstheword.feature.onboarding.OnboardingTags
import com.callbackdev.thatstheword.feature.progress.ProgressTags
import com.callbackdev.thatstheword.feature.settings.SettingsTags
import com.callbackdev.thatstheword.feature.settings.data.DataTags
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * The app itself, from a phone where it is new to the end of every way to play, by what TalkBack reads
 * and hears (PLANNING.md §12; §11, Phase 15): the real activity on the real graph, its database, its
 * settings and its words the phone's. The first run into a language that is not the interface's, the
 * guided game, today's word, a free word, Translate, a Bridge, a Ladder to its top, two grids; then the
 * notebook, the progress page, Settings with the guide and the licences, and Your data. A game's own walk
 * (`GameTalkBackTest`) hears every move of it; this one goes through the doors between them, which no
 * other test opens.
 *
 * It plays today, whatever day it runs on: the words to find are read in the phone's own database, and
 * none is written here. Everything read is written to `build/talkback`, a file a language, to be read
 * through after a change of words.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rGB-w411dp-h891dp-xxhdpi")
class WholeAppTalkBackTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private val talk by lazy { TalkBack(compose) }
    private val written = StringBuilder()
    private lateinit var enter: String

    @Test
    fun `from the first run to the end of every way to play`() =
        walk("en", plays = Language.ITALIAN, enter = "Enter", found = "That’s the word.")

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xxhdpi")
    fun `the same in Italian`() = walk("it", plays = Language.SPANISH, enter = "Invio", found = "Ecco la parola.")

    @Test
    @Config(qualifiers = "es-rES-w360dp-h800dp-xxhdpi")
    fun `the same in Spanish, on a small phone`() =
        walk("es", plays = Language.ENGLISH, enter = "Enviar", found = "Esa es la palabra.")

    private fun walk(interfaceTag: String, plays: Language, enter: String, found: String) = try {
        this.enter = enter
        firstRun(plays)
        assertThat(guidedGame()).contains(found)
        assertThat(single(HomeTags.PLAY_TODAY, "Today's word")).contains(found)
        read("The start page, today's word found")
        assertThat(single(HomeTags.PLAY_FREE, "A free word", way = HomeTags.FREE)).contains(found)
        assertThat(single(HomeTags.PLAY_TRANSLATE, "Translate", way = HomeTags.TRANSLATE)).contains(found)
        assertThat(bridge()).contains(found)
        assertThat(ladder()).contains(found)
        assertThat(grids()).contains(found)
        otherPages()
        // The next row to type in tells where the player stands with its first letter.
        assertWithMessage("said by a node that came with its words")
            .that(talk.appeared.filterNot { ROW_WAITING.matches(it) }).isEmpty()
    } finally {
        File("build/talkback").apply { mkdirs() }.resolve("$interfaceTag.txt").writeText(written.toString())
    }

    private fun firstRun(plays: Language) {
        arrive(OnboardingTags.PRIMARY, "The first run, the welcome")
        touch(OnboardingTags.PRIMARY)
        arrive(OnboardingTags.language(plays), "The first run, the language")
        touch(OnboardingTags.language(plays))
        touch(OnboardingTags.PRIMARY)
        arrive(OnboardingTags.SKIP, "The first run, the level")
        touch(OnboardingTags.PRIMARY)
    }

    private fun guidedGame(): List<String> {
        arrive(GameTags.PAGE, "The guided game")
        val heard = send(playing().last())
        arrive(GameTags.END_CARD, "The guided game, its end")
        touch(GameTags.NEXT)
        arrive(HomeTags.PAGE, "The start page")
        return heard
    }

    /** A game of one word from the start page, its [way] opened first where it has one, to its end and back. */
    private fun single(play: String, name: String, way: String? = null): List<String> {
        openWay(way, play, name)
        touch(play)
        arrive(GameTags.PAGE, name)
        val heard = send(playing().last())
        arrive(GameTags.END_CARD, "$name, its end")
        back(HomeTags.PAGE)
        return heard
    }

    private fun bridge(): List<String> {
        openWay(HomeTags.BRIDGE, HomeTags.PLAY_BRIDGE, "Bridge")
        touch(HomeTags.PLAY_BRIDGE)
        arrive(GameTags.BRIDGE, "Bridge")
        var heard = emptyList<String>()
        while (true) {
            heard = send(playing(shownLanguage()).last())
            arrive(GameTags.END_CARD, "Bridge, a word found")
            if (playing().isEmpty()) break
            touch(GameTags.NEXT)
            nextGame()
        }
        back(HomeTags.PAGE)
        return heard
    }

    /** The language of the Bridge's grid on screen, the one chosen among its segments. */
    private fun shownLanguage(): Language = Language.entries.first { language ->
        compose.onAllNodesWithTag(GameTags.bridgeGrid(language)).fetchSemanticsNodes()
            .any { it.config.getOrNull(SemanticsProperties.Selected) == true }
    }

    private fun ladder(): List<String> {
        openWay(HomeTags.LADDER, HomeTags.PLAY_LADDER, "Ladder")
        touch(HomeTags.PLAY_LADDER)
        arrive(GameTags.LADDER, "Ladder")
        var heard = emptyList<String>()
        for (rung in 1..RUNGS) {
            heard = send(playing().last())
            arrive(GameTags.END_CARD, "Ladder, rung $rung found")
            if (rung == RUNGS) break
            touch(GameTags.NEXT)
            nextGame()
            if (rung == 1) read("Ladder, its second rung")
        }
        back(HomeTags.PAGE)
        return heard
    }

    private fun grids(): List<String> {
        openWay(HomeTags.GRIDS, HomeTags.playGrids(2), "Several grids")
        touch(HomeTags.playGrids(2))
        arrive(GridsTags.PAGE, "Two grids")
        val words = playing()
        assertThat(words).hasSize(2)
        send(words.first())
        val heard = send(words.last())
        arrive(GridsTags.END_CARD, "Two grids, their end")
        back(HomeTags.PAGE)
        read("The start page, everything played")
        return heard
    }

    private fun otherPages() {
        touch(HomeTags.NOTEBOOK)
        arrive(NotebookTags.LIST, "The notebook")
        back(HomeTags.PAGE)
        touch(HomeTags.OPEN_PROGRESS)
        arrive(ProgressTags.PAGE, "The progress page")
        back(HomeTags.PAGE)
        touch(HomeTags.SETTINGS)
        arrive(SettingsTags.PAGE, "Settings")
        touch(SettingsTags.GUIDE)
        arrive(GuideTags.PAGE, "The guide")
        back(SettingsTags.PAGE)
        touch(SettingsTags.LICENCES)
        arrive(SettingsTags.LICENCES_PAGE, "Licences")
        back(SettingsTags.PAGE)
        touch(SettingsTags.DATA)
        arrive(DataTags.PAGE, "Your data")
        // Counted before it is said (PLANNING.md §5): never that a phone full of games holds nothing.
        assertThat(talk.readPage().any { Regex(".*\\b1[0-9]\\b.*").matches(it) }).isTrue()
    }

    // -- The hand and the ear --------------------------------------------------------------------

    /** The words still to find, the last begun last, as the phone's own database holds them. */
    private fun playing(language: Language? = null): List<String> {
        val file = compose.activity.getDatabasePath(ThatsTheWordDatabase.NAME)
        return SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY).use { database ->
            database.rawQuery("SELECT solution, language FROM games WHERE status = 'playing' ORDER BY id", null)
                .use { rows ->
                    buildList {
                        while (rows.moveToNext()) {
                            if (language == null || rows.getString(1) == language.tag) add(rows.getString(0))
                        }
                    }
                }
        }
    }

    /** [word] typed key by key and sent, and what is heard after it. */
    private fun send(word: String): List<String> {
        word.uppercase().forEach { letter -> compose.onNode(key("$letter")).doubleTap() }
        compose.waitForIdle()
        talk.listen(LOOK_MILLIS)
        compose.mainClock.autoAdvance = false
        compose.onNode(key(enter)).doubleTap()
        val heard = mutableListOf<String>()
        repeat(LOOKS) {
            // The move is saved off the test's thread: it is given the time a phone would take.
            Thread.sleep(LOOK_WAIT_MILLIS)
            compose.waitForIdle()
            heard += talk.listen(LOOK_MILLIS)
        }
        compose.mainClock.autoAdvance = true
        written.appendLine("  [a word sent] ${heard.joinToString(" | ")}")
        return heard
    }

    /** The key read as [words], whatever mark it says after its letter. */
    private fun key(words: String) = hasClickAction() and SemanticsMatcher("the key $words") { node ->
        val said = node.words()
        said == words || said.startsWith("$words, ") || said.startsWith("$words: ")
    }

    /** What TalkBack does at a double tap: the node's own action, wherever it stands on the page. */
    private fun SemanticsNodeInteraction.doubleTap() = performSemanticsAction(SemanticsActions.OnClick)

    private fun touch(tag: String) {
        compose.onNodeWithTag(tag).doubleTap()
        compose.waitForIdle()
    }

    /** The start page's [way] opened, unless it stands open already with [play] in it, as one of them does. */
    private fun openWay(way: String?, play: String, name: String) {
        if (way == null) return
        if (compose.onAllNodesWithTag(play).fetchSemanticsNodes().isEmpty()) touch(way)
        await(play)
        read("The start page, $name opened")
    }

    private fun await(tag: String) = compose.waitUntil("a page with $tag", WAIT_MILLIS) {
        compose.onAllNodesWithTag(tag).fetchSemanticsNodes().size == 1
    }

    /** The game over left for the next one, its keyboard there to type on. */
    private fun nextGame() {
        compose.waitUntil("the next game", WAIT_MILLIS) {
            compose.onAllNodesWithTag(GameTags.END_CARD).fetchSemanticsNodes().isEmpty() &&
                compose.onAllNodes(key(enter)).fetchSemanticsNodes().size == 1
        }
        talk.listen(LOOK_MILLIS)
    }

    /** The page with [tag] come, and read. */
    private fun arrive(tag: String, name: String) {
        await(tag)
        read(name)
    }

    private fun back(to: String) {
        compose.activityRule.scenario.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        await(to)
        compose.waitForIdle()
    }

    /** The page as a swipe reads it: written down, with a heading, every control said, nothing covered. */
    private fun read(name: String) {
        compose.waitForIdle()
        // The voice's nodes of a page just come are known before anything is touched on it.
        talk.listen(LOOK_MILLIS)
        written.appendLine("\n== $name")
        talk.readPage().forEach { written.appendLine(it) }
        assertWithMessage("$name has a heading")
            .that(
                compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)).fetchSemanticsNodes(),
            ).isNotEmpty()
        compose.assertAccessible()
    }

    private companion object {
        const val RUNGS = 5
        const val WAIT_MILLIS = 20_000L
        const val LOOKS = 20
        const val LOOK_MILLIS = 200L
        const val LOOK_WAIT_MILLIS = 10L

        /** "Row 2 of 6: type a word", in the three languages. */
        val ROW_WAITING = Regex("(Row|Riga|Fila) \\d+ (of|di|de) \\d+: .+")
    }
}
