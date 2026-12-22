package com.callbackdev.thatstheword.feature.notebook

import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.callbackdev.thatstheword.core.designsystem.components.Announcer
import com.callbackdev.thatstheword.core.designsystem.components.Eyebrow
import com.callbackdev.thatstheword.core.designsystem.components.inkButtonColors
import com.callbackdev.thatstheword.core.designsystem.components.rememberVoice
import com.callbackdev.thatstheword.core.designsystem.icons.GameIcons
import com.callbackdev.thatstheword.core.designsystem.theme.ScreenMargin
import com.callbackdev.thatstheword.core.designsystem.theme.ThatsTheWordTheme
import com.callbackdev.thatstheword.core.designsystem.theme.balanced
import com.callbackdev.thatstheword.core.designsystem.theme.markGround
import com.callbackdev.thatstheword.core.designsystem.theme.markStyle
import com.callbackdev.thatstheword.core.designsystem.theme.padding
import com.callbackdev.thatstheword.core.designsystem.theme.pageGutter
import com.callbackdev.thatstheword.core.designsystem.words.onDate
import com.callbackdev.thatstheword.core.designsystem.words.sinceDate
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Mark
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/**
 * The notebook (VISION §9): the words met, the latest first, each with what it means in the
 * interface's language and how it was met, searched like a small dictionary and filtered by
 * language. A word is touched to read the rest: its meaning in full, the lemma it is a form of,
 * how many times it was met. Drawn from its state alone.
 */
@Composable
fun NotebookScreen(
    state: NotebookUiState,
    onBack: () -> Unit,
    onQuery: (String) -> Unit,
    onLanguage: (Language?) -> Unit,
    modifier: Modifier = Modifier,
    onKind: (WordKind?) -> Unit = {},
    onTakeOut: (String) -> Unit = {},
    onPutBack: (String) -> Unit = {},
    onReview: (Language) -> Unit = {},
    onKnown: (String, Boolean) -> Unit = { _, _ -> },
    onAdd: (String) -> Unit = {},
) {
    // The words opened, by their ids: kept when the page comes back, closed again by a touch.
    val opened = rememberSaveable { mutableStateOf(emptyList<String>()) }
    val gutter = pageGutter()
    Surface(modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical)),
        ) {
            TopBar(state.total, onBack)
            TellTakenOut(state.words.filter { it.takenOut })
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag(NotebookTags.LIST),
                contentPadding = PaddingValues(
                    start = gutter.start + ScreenMargin,
                    end = gutter.end + ScreenMargin,
                    top = 8.dp,
                    bottom = 32.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // A last word taken out keeps its row, to be brought back.
                if (state.total == 0 && state.words.none { it.takenOut }) {
                    item { Note(stringResource(R.string.notebook_empty)) }
                    return@LazyColumn
                }
                item {
                    Text(
                        text = stringResource(R.string.notebook_intro),
                        style = MaterialTheme.typography.bodyLarge.balanced(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp),
                    )
                }
                items(state.reviews, key = { "review_${it.language.tag}" }) { due ->
                    ReviewRow(due, onReview, Modifier.animateItem())
                }
                item { SearchField(state.query, onQuery) }
                if (state.languages.size > 1) {
                    item { LanguageFilter(state, onLanguage) }
                }
                if (state.kinds.isNotEmpty()) {
                    item { KindFilter(state, onKind) }
                }
                if (state.words.isEmpty()) {
                    // Words found beyond the notebook: none of the player's own, not none at all.
                    val none = if (state.dictionary.isEmpty()) {
                        R.string.notebook_no_match
                    } else {
                        R.string.notebook_none_yours
                    }
                    item { Note(stringResource(none)) }
                }
                items(state.words, key = { it.id }) { word ->
                    if (word.takenOut) {
                        TakenOutRow(word, onPutBack = { onPutBack(word.id) }, modifier = Modifier.animateItem())
                    } else {
                        WordRow(
                            word = word,
                            showLanguage = state.filter == null && state.languages.size > 1,
                            open = word.id in opened.value,
                            onToggle = {
                                opened.value =
                                    if (word.id in opened.value) opened.value - word.id else opened.value + word.id
                            },
                            onTakeOut = { onTakeOut(word.id) },
                            onKnown = { onKnown(word.id, it) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
                if (state.dictionary.isNotEmpty()) {
                    item(key = "dictionary") { DictionaryHeading(Modifier.animateItem()) }
                    items(state.dictionary, key = { "dictionary_${it.id}" }) { word ->
                        DictionaryRow(
                            word = word,
                            showLanguage = state.filter == null,
                            onAdd = { onAdd(word.id) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }
}

/** Each word taken out while the page is open, told to TalkBack as its row changes (PLANNING.md §7.7). */
@Composable
private fun TellTakenOut(words: List<NotebookWordUi>) {
    val voice = rememberVoice()
    val told = remember { mutableStateOf(words.map { it.id }.toSet()) }
    val resources = LocalResources.current
    LaunchedEffect(words) {
        words.filter { it.id !in told.value }
            .forEach { voice.tell(resources.getString(R.string.notebook_taken_out, it.written)) }
        // One brought back may be taken out again, and is told again.
        told.value = words.map { it.id }.toSet()
    }
    Announcer(voice)
}

/** Where the notebook's words end and the files' begin: what follows is not the player's yet. */
@Composable
private fun DictionaryHeading(modifier: Modifier) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 4.dp)
            .testTag(NotebookTags.DICTIONARY)
            .semantics(mergeDescendants = true) { heading() },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Eyebrow(stringResource(R.string.notebook_dictionary))
        Text(
            text = stringResource(R.string.notebook_dictionary_line),
            style = MaterialTheme.typography.bodyMedium.balanced(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * A solution the notebook does not hold (PLANNING.md §11 Phase 14, Open 43 (f)): drawn hollow, a
 * rim where a word of the notebook has its ground, with what it means and the button that keeps it.
 */
@Composable
private fun DictionaryRow(word: DictionaryWordUi, showLanguage: Boolean, onAdd: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val locale = LocalConfiguration.current.locales[0]
    val add = stringResource(R.string.notebook_add_word, word.written)
    Column(
        modifier
            .fillMaxWidth()
            .border(1.dp, colors.outlineVariant, RowShape)
            .testTag(NotebookTags.found(word.id))
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 4.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Column(Modifier.semantics(mergeDescendants = true) {}, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(word.written, style = ThatsTheWordTheme.type.entryWord, modifier = Modifier.weight(1f))
                if (showLanguage) {
                    val name = stringResource(languageName(word.language))
                    Text(
                        text = name.uppercase(locale),
                        style = ThatsTheWordTheme.type.eyebrow,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.clearAndSetSemantics { contentDescription = name },
                    )
                }
            }
            (word.translations ?: word.meaning)?.let {
                Text(it, style = ThatsTheWordTheme.type.entryMeaning, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
            if (word.translations != null && word.meaning != null) {
                Text(
                    text = word.meaning,
                    style = ThatsTheWordTheme.type.entryMeaning,
                    color = colors.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        TextButton(
            onClick = onAdd,
            colors = ButtonDefaults.textButtonColors(contentColor = colors.onSurface),
            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 8.dp),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .semantics { contentDescription = add }
                .testTag(NotebookTags.add(word.id)),
        ) {
            Text(stringResource(R.string.notebook_add_button))
        }
    }
}

/** Back, and the page's name over how many words it holds. */
@Composable
private fun TopBar(total: Int, onBack: () -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val count = pluralStringResource(R.plurals.notebook_count, total, total)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(pageGutter())
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(GameIcons.Back, contentDescription = stringResource(R.string.notebook_back))
        }
        Column(
            Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) { heading() },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (total > 0) {
                Text(
                    text = count.uppercase(locale),
                    style = ThatsTheWordTheme.type.eyebrow,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clearAndSetSemantics { contentDescription = count },
                )
            }
            Text(
                text = stringResource(R.string.notebook_title),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.width(48.dp))
    }
}

@Composable
private fun SearchField(query: String, onQuery: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQuery,
        singleLine = true,
        placeholder = { Text(stringResource(R.string.notebook_search)) },
        leadingIcon = { Icon(GameIcons.Search, contentDescription = null) },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(onClick = { onQuery("") }) {
                    Icon(GameIcons.Clear, contentDescription = stringResource(R.string.notebook_clear))
                }
            }
        } else {
            null
        },
        shape = RoundedCornerShape(28.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(NotebookTags.SEARCH),
    )
}

/**
 * A language's words to review today (PLANNING.md §11 Phase 14, Open 43 (c)): how many, and the
 * button that reviews them, in ink (the accent is today's word's, PLANNING.md §7.12).
 */
@Composable
private fun ReviewRow(due: ReviewDue, onReview: (Language) -> Unit, modifier: Modifier) {
    val language = stringResource(languageName(due.language))
    Row(
        modifier
            .fillMaxWidth()
            .clip(RowShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .testTag(NotebookTags.review(due.language))
            .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            Modifier
                .weight(1f)
                .semantics(mergeDescendants = true) {},
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Eyebrow(stringResource(R.string.notebook_review_eyebrow, language), textAlign = TextAlign.Start)
            Text(
                text = pluralStringResource(R.plurals.notebook_review_due, due.count, due.count),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Spacer(Modifier.width(12.dp))
        Button(
            onClick = { onReview(due.language) },
            colors = inkButtonColors(),
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.notebook_review_play), textAlign = TextAlign.Center)
        }
    }
}

/** Every language, or one: only when the notebook holds words of two or more. */
@Composable
private fun LanguageFilter(state: NotebookUiState, onLanguage: (Language?) -> Unit) {
    FlowRow(
        Modifier
            .fillMaxWidth()
            .testTag(NotebookTags.LANGUAGES),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        Chip(stringResource(R.string.notebook_all), selected = state.filter == null) { onLanguage(null) }
        state.languages.forEach { language ->
            Chip(stringResource(languageName(language)), selected = state.filter == language) { onLanguage(language) }
        }
    }
}

/** Every word, or those of one kind: only the kinds that would change what is shown. */
@Composable
private fun KindFilter(state: NotebookUiState, onKind: (WordKind?) -> Unit) {
    FlowRow(
        Modifier
            .fillMaxWidth()
            .testTag(NotebookTags.KINDS),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    ) {
        Chip(stringResource(R.string.notebook_kind_all), selected = state.kind == null) { onKind(null) }
        state.kinds.forEach { kind ->
            Chip(stringResource(kindName(kind)), selected = state.kind == kind) { onKind(kind) }
        }
    }
}

@Composable
private fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        // In the dress's ink, as the app's buttons: its primary would stand beside the marks' colours.
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.inverseSurface,
            selectedLabelColor = MaterialTheme.colorScheme.inverseOnSurface,
        ),
        modifier = Modifier.heightIn(min = 48.dp),
    )
}

/**
 * A word met: its mark (found, missed, kept by hand), as it is written, what it means in a line,
 * how and when it was met. Opened by a touch, it says the rest.
 */
@Composable
private fun WordRow(
    word: NotebookWordUi,
    showLanguage: Boolean,
    open: Boolean,
    onToggle: () -> Unit,
    onTakeOut: () -> Unit,
    onKnown: (Boolean) -> Unit,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val locale = LocalConfiguration.current.locales[0]
    val first = word.translations ?: word.meaning
    val shownState = stringResource(if (open) R.string.notebook_opened else R.string.notebook_closed)
    Column(
        modifier
            .fillMaxWidth()
            .clip(RowShape)
            .background(colors.surfaceContainer)
            .clickable(role = Role.Button, onClick = onToggle)
            .semantics(mergeDescendants = true) { stateDescription = shownState }
            .testTag(NotebookTags.word(word.id))
            .animateContentSize()
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Box(Modifier.padding(top = 6.dp)) { StandingGlyph(word.standing) }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(word.written, style = ThatsTheWordTheme.type.entryWord, modifier = Modifier.weight(1f))
                    if (word.review == WordReview.Learned) {
                        // A word learned has its own small mark, said with the row.
                        Icon(
                            GameIcons.Check,
                            contentDescription = stringResource(R.string.notebook_learned),
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier
                                .padding(horizontal = 6.dp)
                                .size(16.dp),
                        )
                    }
                    if (showLanguage) {
                        val name = stringResource(languageName(word.language))
                        Text(
                            text = name.uppercase(locale),
                            style = ThatsTheWordTheme.type.eyebrow,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.clearAndSetSemantics { contentDescription = name },
                        )
                    }
                }
                first?.let {
                    Text(
                        text = it,
                        style = ThatsTheWordTheme.type.entryMeaning,
                        maxLines = if (open) Int.MAX_VALUE else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = stringResource(R.string.notebook_standing_date, standingText(word), shortDate(word.lastMet)),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
                if (open) {
                    Spacer(Modifier.height(6.dp))
                    word.lemma?.let {
                        Text(
                            text = stringResource(R.string.notebook_form_of, it),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    // As a dictionary writes it: the part of speech in italics, before the definition.
                    word.partOfSpeech?.let {
                        Text(
                            text = it,
                            style = ThatsTheWordTheme.type.entryKind,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    if (word.translations != null && word.meaning != null) {
                        Text(word.meaning, style = ThatsTheWordTheme.type.entryMeaning, color = colors.onSurfaceVariant)
                    }
                    Text(
                        text = pluralStringResource(
                            R.plurals.notebook_times,
                            word.timesMet,
                            word.timesMet,
                            if (word.timesMet == 1) {
                                onDate(word.firstMet, withYear = false)
                            } else {
                                sinceDate(word.firstMet, withYear = false)
                            },
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                    word.review?.let { review ->
                        Text(
                            text = reviewText(review),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        when (word.review) {
                            null -> Unit

                            WordReview.Learned -> RowButton(
                                stringResource(R.string.notebook_review_again),
                                NotebookTags.known(word.id),
                            ) { onKnown(false) }

                            else -> RowButton(stringResource(R.string.notebook_known), NotebookTags.known(word.id)) {
                                onKnown(true)
                            }
                        }
                        RowButton(stringResource(R.string.notebook_take_out), NotebookTags.takeOut(word.id), onTakeOut)
                    }
                }
            }
        }
    }
}

/** Found, missed or kept, drawn as the game draws a letter: the right place's ink square, the absent tile sunk, the notebook's mark. */
@Composable
private fun StandingGlyph(standing: WordStanding) {
    if (standing == WordStanding.KEPT) {
        Icon(
            GameIcons.NotebookKept,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(GLYPH),
        )
        return
    }
    val style = markStyle(if (standing == WordStanding.MISSED) Mark.ABSENT else Mark.RIGHT_PLACE)
    Box(
        Modifier
            .size(GLYPH)
            .graphicsLayer {
                scaleX = style.scale
                scaleY = style.scale
            }
            .markGround(style.ground, RoundedCornerShape(CornerSize(style.cornerPercent.toInt())), style.rim, 1.dp),
    )
}

/**
 * A word's own action, at the foot of its opened row: in the page's ink, as every button but today's
 * (the dress's primary would stand beside the marks' colours).
 */
@Composable
private fun RowButton(label: String, tag: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
        contentPadding = PaddingValues(horizontal = 0.dp, vertical = 8.dp),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(tag),
    ) {
        Text(label)
    }
}

/**
 * A word taken out a moment ago, in its place (PLANNING.md §11 Phase 14, Open 43 (a)): what was done,
 * and «Undo», for as long as the page is there. No timer: a word is brought back at the reader's pace,
 * TalkBack's too, which is told the line by the page's voice as it appears.
 */
@Composable
private fun TakenOutRow(word: NotebookWordUi, onPutBack: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier
            .fillMaxWidth()
            .border(1.dp, colors.outlineVariant, RowShape)
            .testTag(NotebookTags.word(word.id))
            .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.notebook_taken_out, word.written),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 10.dp),
        )
        TextButton(
            onClick = onPutBack,
            colors = ButtonDefaults.textButtonColors(contentColor = colors.onSurface),
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag(NotebookTags.putBack(word.id)),
        ) {
            Text(stringResource(R.string.notebook_undo))
        }
    }
}

@Composable
private fun reviewText(review: WordReview): String = when (review) {
    WordReview.Due -> stringResource(R.string.notebook_review_word_due)
    is WordReview.ComesBack -> stringResource(R.string.notebook_review_word_on, onDate(review.on, withYear = false))
    WordReview.Learned -> stringResource(R.string.notebook_review_word_learned)
}

@Composable
private fun standingText(word: NotebookWordUi): String = stringResource(
    when (word.standing) {
        WordStanding.FOUND -> if (word.withHints) R.string.notebook_found_hints else R.string.notebook_found
        WordStanding.MISSED -> R.string.notebook_missed
        WordStanding.FOUND_AND_MISSED -> R.string.notebook_found_and_missed
        WordStanding.KEPT -> R.string.notebook_kept
    },
)

/** "20 November", "20 novembre", "20 de noviembre": the locale's own order. */
@Composable
private fun shortDate(date: LocalDate): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(date, locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "dMMMM"), locale).format(date)
    }
}

@Composable
private fun Note(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge.balanced(),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp, horizontal = 16.dp),
    )
}

@StringRes
private fun kindName(kind: WordKind): Int = when (kind) {
    WordKind.MISSED -> R.string.notebook_kind_missed
    WordKind.WITH_HINTS -> R.string.notebook_kind_hints
    WordKind.KEPT_BY_HAND -> R.string.notebook_kind_by_hand
}

@StringRes
private fun languageName(language: Language): Int = when (language) {
    Language.ITALIAN -> R.string.notebook_language_it
    Language.ENGLISH -> R.string.notebook_language_en
    Language.SPANISH -> R.string.notebook_language_es
}

/** What the tests find the page's parts by. */
object NotebookTags {
    const val LIST = "notebook_list"
    const val SEARCH = "notebook_search"
    const val LANGUAGES = "notebook_languages"
    const val KINDS = "notebook_kinds"
    const val DICTIONARY = "notebook_dictionary"

    fun word(id: String) = "notebook_word_$id"

    fun takeOut(id: String) = "notebook_take_out_$id"

    fun putBack(id: String) = "notebook_put_back_$id"

    fun known(id: String) = "notebook_known_$id"

    fun found(id: String) = "notebook_found_$id"

    fun add(id: String) = "notebook_add_$id"

    fun review(language: Language) = "notebook_review_${language.tag}"
}

private val RowShape = RoundedCornerShape(20.dp)
private val GLYPH = 12.dp
