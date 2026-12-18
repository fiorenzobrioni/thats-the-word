package com.callbackdev.thatstheword.feature.guide

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.callbackdev.thatstheword.core.designsystem.components.DENSE_TARGETS_TAG
import com.callbackdev.thatstheword.core.designsystem.components.GameKey
import com.callbackdev.thatstheword.core.designsystem.components.GameTile
import com.callbackdev.thatstheword.core.designsystem.components.GridsKey
import com.callbackdev.thatstheword.core.designsystem.components.PageGroup
import com.callbackdev.thatstheword.core.designsystem.components.PageTopBar
import com.callbackdev.thatstheword.core.designsystem.components.arrive
import com.callbackdev.thatstheword.core.designsystem.icons.GameIcons
import com.callbackdev.thatstheword.core.designsystem.theme.ScreenMargin
import com.callbackdev.thatstheword.core.designsystem.theme.balanced
import com.callbackdev.thatstheword.core.designsystem.theme.padding
import com.callbackdev.thatstheword.core.designsystem.theme.pageGutter
import com.callbackdev.thatstheword.core.model.Mark

/** Tags for the tests. */
object GuideTags {
    const val PAGE = "guide_page"
    const val RULES_ROW = "guide_rules_row"
    const val TWICE_ROW = "guide_twice_row"
    const val KEYS = "guide_keys"
    const val SHORT = "guide_short"
    const val LADDER = "guide_ladder"
    const val GRIDS_KEY = "guide_grids_key"
    const val SHARE = "guide_share"

    fun key(letter: Char) = "guide_key_$letter"
}

/**
 * The guide (PLANNING.md §7.10; the owner, §15, 16 Dec 2026): every part of the game, in the order
 * a player meets it, what each part is for and what a page cannot say by itself (a word belongs to
 * the day it was begun on, a letter twice is counted, a hint costs an attempt, what a streak
 * counts), closing on where the games are kept. Re-opened from Settings whenever the question comes.
 *
 * Two rules hold it, the family's: it **never teaches a control** (it says what a page is for,
 * never which button to press: a control that needs explaining is a bug) and it **never justifies
 * an absence** (it says what the game does). It teaches by showing the game's own tiles, keys and
 * marks, each marked by the game's engine against real words of the player's own language
 * ([GuideSamples]) and captioned as an example, so no sample reads as the player's game.
 */
@Composable
fun GuideScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val samples = rememberGuideSamples()
    val arrived = rememberSaveable { mutableStateOf(false) }
    Surface(modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical))) {
            PageTopBar(
                title = stringResource(R.string.guide_title),
                backLabel = stringResource(R.string.guide_back),
                onBack = onBack,
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag(GuideTags.PAGE)
                    .verticalScroll(rememberScrollState())
                    .padding(pageGutter())
                    .padding(horizontal = ScreenMargin)
                    .padding(top = 8.dp, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Paragraph(stringResource(R.string.guide_intro), Modifier.arrive(0, arrived))
                Rules(samples)
                Today()
                FreePlay(samples)
                Foreign()
                Notebook()
                Modes(samples)
                Progress()
                Share(samples)
                Chapter(R.string.guide_cards_title)
                Paragraph(stringResource(R.string.guide_cards_p1))
                Chapter(R.string.guide_data_title)
                Paragraph(stringResource(R.string.guide_data_p1))
                Paragraph(stringResource(R.string.guide_data_p2))
            }
        }
    }
}

@Composable
private fun Rules(samples: GuideSamples) {
    Chapter(R.string.guide_rules_title)
    Paragraph(stringResource(R.string.guide_rules_p1))
    Sample(stringResource(R.string.guide_rules_caption, samples.solutionShown, samples.tryShown)) {
        TileRow(samples.tryRow, GuideTags.RULES_ROW)
    }
    // Each mark beside a letter of the example that took it, in the order a row is read.
    listOf(
        Triple(Mark.RIGHT_PLACE, R.string.guide_rules_right_title, R.string.guide_rules_right_body),
        Triple(Mark.ELSEWHERE, R.string.guide_rules_elsewhere_title, R.string.guide_rules_elsewhere_body),
        Triple(Mark.ABSENT, R.string.guide_rules_absent_title, R.string.guide_rules_absent_body),
    ).forEach { (mark, title, body) ->
        val letter = samples.tryRow.firstOrNull { it.mark == mark }?.letter
        MarkFeature(letter, mark, title, body)
    }
    Feature(R.string.guide_rules_twice_title, R.string.guide_rules_twice_body)
    Sample(stringResource(R.string.guide_rules_twice_caption, samples.solutionShown, samples.twiceShown)) {
        TileRow(samples.twiceRow, GuideTags.TWICE_ROW)
    }
    Feature(R.string.guide_rules_words_title, R.string.guide_rules_words_body)
    Feature(R.string.guide_rules_keys_title, R.string.guide_rules_keys_body)
    Sample(stringResource(R.string.guide_rules_keys_caption)) { KeysSample(samples) }
    Feature(R.string.guide_rules_hard_title, R.string.guide_rules_hard_body)
}

@Composable
private fun Today() {
    Chapter(R.string.guide_today_title)
    Paragraph(stringResource(R.string.guide_today_p1))
    Feature(R.string.guide_today_date_title, R.string.guide_today_date_body)
    Feature(R.string.guide_today_calendar_title, R.string.guide_today_calendar_body)
    Feature(R.string.guide_today_practice_title, R.string.guide_today_practice_body)
    Feature(R.string.guide_today_streak_title, R.string.guide_today_streak_body)
}

@Composable
private fun FreePlay(samples: GuideSamples) {
    Chapter(R.string.guide_free_title)
    Paragraph(stringResource(R.string.guide_free_p1))
    Feature(R.string.guide_free_levels_title, R.string.guide_free_levels_body)
    Feature(R.string.guide_free_letters_title, R.string.guide_free_letters_body)
    Feature(R.string.guide_free_short_title, R.string.guide_free_short_body)
    val (first, second) = samples.neighboursShown
    Sample(stringResource(R.string.guide_free_short_caption, samples.shortShown, first, second)) {
        // One grid's rows, as near as the game sets them.
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.testTag(GuideTags.SHORT),
        ) {
            samples.neighbourRows.forEach { TileRow(it, tag = null) }
        }
    }
    Feature(R.string.guide_free_left_title, R.string.guide_free_left_body)
}

@Composable
private fun Foreign() {
    Chapter(R.string.guide_foreign_title)
    Paragraph(stringResource(R.string.guide_foreign_p1))
    // The hints with the drawings they carry in the game.
    IconFeature(
        GameIcons.Translation,
        R.string.guide_foreign_translation_title,
        R.string.guide_foreign_translation_body,
    )
    IconFeature(GameIcons.Definition, R.string.guide_foreign_definition_title, R.string.guide_foreign_definition_body)
    IconFeature(GameIcons.Letter, R.string.guide_foreign_letter_title, R.string.guide_foreign_letter_body)
    Feature(R.string.guide_foreign_cost_title, R.string.guide_foreign_cost_body)
    Feature(R.string.guide_foreign_end_title, R.string.guide_foreign_end_body)
}

@Composable
private fun Notebook() {
    Chapter(R.string.guide_notebook_title)
    Paragraph(stringResource(R.string.guide_notebook_p1))
    Feature(R.string.guide_notebook_review_title, R.string.guide_notebook_review_body)
}

@Composable
private fun Modes(samples: GuideSamples) {
    Chapter(R.string.guide_modes_title)
    Paragraph(stringResource(R.string.guide_modes_p1))
    Feature(R.string.guide_modes_translate_title, R.string.guide_modes_translate_body)
    Feature(R.string.guide_modes_bridge_title, R.string.guide_modes_bridge_body)
    Feature(R.string.guide_modes_ladder_title, R.string.guide_modes_ladder_body)
    Sample(stringResource(R.string.guide_modes_ladder_caption, samples.solutionShown)) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.testTag(GuideTags.LADDER),
        ) {
            TileRow(samples.foundRow, tag = null)
            TileRow(samples.givenRow, tag = null)
        }
    }
    Feature(R.string.guide_modes_grids_title, R.string.guide_modes_grids_body)
    Sample(stringResource(R.string.guide_modes_grids_caption)) {
        GridsKey(
            letter = 'A',
            marks = listOf(Mark.RIGHT_PLACE, Mark.ELSEWHERE, null, Mark.ELSEWHERE),
            sunk = false,
            label = stringResource(R.string.guide_modes_grids_key),
            onClick = {},
            modifier = Modifier.size(56.dp, 60.dp).testTag(GuideTags.GRIDS_KEY),
        )
    }
}

@Composable
private fun Progress() {
    Chapter(R.string.guide_progress_title)
    Paragraph(stringResource(R.string.guide_progress_p1))
    Feature(R.string.guide_progress_letters_title, R.string.guide_progress_letters_body)
    Feature(R.string.guide_progress_milestones_title, R.string.guide_progress_milestones_body)
}

@Composable
private fun Share(samples: GuideSamples) {
    Chapter(R.string.guide_share_title)
    Paragraph(stringResource(R.string.guide_share_p1))
    val app = stringResource(R.string.guide_share_app)
    val language = stringResource(R.string.guide_share_language)
    val text = remember(samples, app, language) { samples.shareText(app, language) }
    Sample(stringResource(R.string.guide_share_caption)) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.fillMaxWidth().testTag(GuideTags.SHARE),
        )
    }
}

// The prose kit.

/** A chapter's title: the page's heading for TalkBack, so its chapters are reached one by one. */
@Composable
private fun Chapter(@StringRes title: Int) {
    Text(
        text = stringResource(title),
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(top = 20.dp).semantics { heading() },
    )
}

/** Prose to be read, not scanned. */
@Composable
private fun Paragraph(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.bodyLarge, modifier = modifier)
}

/** One thing the game does: its name, then what it is for. */
@Composable
private fun Feature(@StringRes title: Int, @StringRes body: Int) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
        Text(
            stringResource(body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** A feature with the drawing the game shows it by: a hint's. */
@Composable
private fun IconFeature(icon: ImageVector, @StringRes title: Int, @StringRes body: Int) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        // Decoration: the words beside it say it.
        Icon(icon, contentDescription = null, modifier = Modifier.size(28.dp))
        Column(Modifier.weight(1f)) { Feature(title, body) }
    }
}

/** A mark: a tile of the example in it, and what it says. */
@Composable
private fun MarkFeature(letter: Char?, mark: Mark, @StringRes title: Int, @StringRes body: Int) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        // Drawing only: the title beside it names the mark.
        GameTile(letter = letter, mark = mark, size = 40.dp, modifier = Modifier.clearAndSetSemantics {})
        Column(Modifier.weight(1f)) { Feature(title, body) }
    }
}

/**
 * An example, on the group's ground, with the line that says it is one: always said, so no sample
 * reads as the player's game.
 */
@Composable
private fun Sample(caption: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PageGroup { content() }
        Text(
            text = caption,
            style = MaterialTheme.typography.bodySmall.balanced(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
}

// The samples, drawn as the game draws them.

/** A row of the example, read by TalkBack as one sentence, as the game reads a row. */
@Composable
private fun TileRow(row: List<SampleLetter>, tag: String?) {
    val description = stringResource(R.string.guide_row_description, rowWords(row))
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .clearAndSetSemantics { contentDescription = description },
    ) {
        row.forEach { GameTile(letter = it.letter, mark = it.mark, size = TILE) }
    }
}

/** "T, elsewhere; R, not in the word; …": the row's letters, each with its mark's words. */
@Composable
private fun rowWords(row: List<SampleLetter>): String =
    row.map { stringResource(R.string.guide_letter_mark, it.letter.toString(), markWords(it.mark)) }.joinToString("; ")

@Composable
private fun markWords(mark: Mark?): String = stringResource(
    when (mark) {
        Mark.RIGHT_PLACE -> R.string.guide_mark_right_place
        Mark.ELSEWHERE -> R.string.guide_mark_elsewhere
        Mark.ABSENT -> R.string.guide_mark_absent
        null -> R.string.guide_mark_untried
    },
)

/**
 * The keyboard's keys the examples' tries touched, each in its letter's best mark: a touch reads a
 * key's mark above them, as TalkBack reads it on the key.
 */
@Composable
private fun KeysSample(samples: GuideSamples) {
    var touched by remember { mutableStateOf<SampleLetter?>(null) }
    val prompt = stringResource(R.string.guide_rules_keys_touch)
    val reading = touched?.let { stringResource(R.string.guide_letter_mark, it.letter.toString(), markWords(it.mark)) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = reading ?: prompt,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp).testTag(GuideTags.KEYS).testTag(DENSE_TARGETS_TAG),
        ) {
            samples.keys.forEach { key ->
                GameKey(
                    letter = key.letter,
                    mark = key.mark,
                    label = stringResource(R.string.guide_letter_mark, key.letter.toString(), markWords(key.mark)),
                    onClick = { touched = key },
                    modifier = Modifier.weight(1f).heightIn(min = 54.dp).testTag(GuideTags.key(key.letter)),
                )
            }
        }
    }
}

/** The examples in the interface's language, from its resources. */
@Composable
private fun rememberGuideSamples(): GuideSamples {
    val locale = LocalConfiguration.current.locales[0]
    val tag = stringResource(R.string.guide_sample_language)
    val solution = stringResource(R.string.guide_sample_solution)
    val attempt = stringResource(R.string.guide_sample_try)
    val twice = stringResource(R.string.guide_sample_twice)
    val next = stringResource(R.string.guide_sample_next)
    val short = stringResource(R.string.guide_sample_short)
    val shortTry = stringResource(R.string.guide_sample_short_try)
    val shortNext = stringResource(R.string.guide_sample_short_next)
    return remember(tag, solution, attempt, twice, next, short, shortTry, shortNext, locale) {
        GuideSamples.of(tag, solution, attempt, twice, next, short, shortTry, shortNext, locale)
    }
}

private val TILE = 44.dp
