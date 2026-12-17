package com.callbackdev.thatstheword.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.callbackdev.thatstheword.core.data.NotebookDoor
import com.callbackdev.thatstheword.core.domain.widget.CardFit
import com.callbackdev.thatstheword.core.domain.widget.CardForm
import com.callbackdev.thatstheword.core.domain.widget.MeasuredPart
import com.callbackdev.thatstheword.core.domain.widget.NotebookFit
import com.callbackdev.thatstheword.core.domain.widget.NotebookMessage
import com.callbackdev.thatstheword.core.domain.widget.NotebookPart
import com.callbackdev.thatstheword.core.domain.widget.WidgetType
import com.callbackdev.thatstheword.core.model.Language

/**
 * «A word from your notebook» (PLANNING.md §7.9; the owner, §15, Open 34): each day one word met in
 * a language, the game language's unless the card names another, and what it means in the
 * player's own, as the notebook says it. On the family's card: the same grounds, finishes, inks and
 * type steps as «Today's word».
 *
 * | rank | what | size | weight | ink |
 * |---|---|---|---|---|
 * | 1 | the word | [WidgetType.TITLE], or a step down where the card is short | Bold | strong |
 * | 2 | its translations | [WidgetType.BODY] | Medium | strong |
 * | 3 | its meaning | [WidgetType.LABEL] | Regular | quiet |
 * | 4 | the eyebrow, the words to review | [WidgetType.CAPTION], [WidgetType.LABEL] | Medium | quiet; strong |
 *
 * A touch on the card opens the word in the notebook; on the words to review, the review.
 */
class NotebookCard : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override val previewSizeMode = SizeMode.Responsive(setOf(WidgetSamples.FourByTwo, WidgetSamples.TwoByTwo))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val appWidgetId = runCatching { GlanceAppWidgetManager(context).getAppWidgetId(id) }.getOrDefault(0)
        val models = CardModels(context, appWidgetId, CardKind.NOTEBOOK)
        val loadedAt = WidgetRefresh.revision.value
        val initial = models.load()
        provideContent {
            NotebookCardContent(rememberWidgetModel(appWidgetId, initial, loadedAt) { models.load() })
        }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        provideContent { NotebookCardContent(WidgetSamples.notebookModel(context)) }
    }

    override fun onCompositionError(context: Context, glanceId: GlanceId, appWidgetId: Int, throwable: Throwable) {
        WidgetFailure.show(context, appWidgetId, throwable)
    }
}

class NotebookCardReceiver : ThatsTheWordCardReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NotebookCard()
}

/** Either card for [model], as its kind says: what the settings page's preview draws. */
@Composable
fun CardContent(model: WidgetModel) = when (model.kind) {
    CardKind.TODAY -> TodayCardContent(model)
    CardKind.NOTEBOOK -> NotebookCardContent(model)
}

/** The notebook card for [model] at [LocalSize], split off the widget for the preview and the tests. */
@Composable
fun NotebookCardContent(model: WidgetModel) {
    val context = LocalContext.current
    val size = LocalSize.current
    val (horizontal, vertical) = when (CardFit.form(size.width.value, size.height.value)) {
        CardForm.CELL -> CardFit.CELL_PADDING to CardFit.CARD_PADDING_SNUG
        CardForm.ROW -> CardFit.CARD_PADDING to CardFit.CARD_PADDING_SNUG
        CardForm.TALL -> CardFit.CARD_PADDING to CardFit.CARD_PADDING
    }
    WidgetCard(model, horizontal.dp, vertical.dp) { palette ->
        val day = model.notebook
        val texts = NotebookTexts(context)
        when {
            day == null -> {
                val title = context.getString(R.string.widget_notebook_unavailable_title)
                val hint = context.getString(R.string.widget_unavailable_hint)
                val width = size.width.value - horizontal * 2
                val height = size.height.value - vertical * 2
                val plan = remember(title, hint, width, height) { texts.message(title, hint, width, height) }
                MessageParts(title, hint, plan, palette, WidgetIntents.openApp(context))
            }

            day.written == null -> {
                val message = NotebookMessage.of(day.held, day.due, day.heldBack)
                val (title, hint) = when (message) {
                    NotebookMessage.EMPTY -> context.getString(R.string.widget_notebook_empty_title) to
                        context.getString(R.string.widget_notebook_empty_hint, texts.inSentence(day.language))

                    NotebookMessage.ALL_DUE -> context.getString(R.string.widget_notebook_due_title) to
                        texts.review(day.due)

                    NotebookMessage.REVIEWED -> context.getString(R.string.widget_notebook_reviewed_title) to
                        texts.tomorrow(day.heldBack)

                    NotebookMessage.NOTHING -> context.getString(R.string.widget_notebook_nothing_title) to null
                }
                // Only a review to play opens the review; the rest open the game.
                val door = if (message == NotebookMessage.ALL_DUE) {
                    NotebookDoor.review(context, day.language)
                } else {
                    WidgetIntents.openApp(context)
                }
                val width = size.width.value - horizontal * 2
                val height = size.height.value - vertical * 2
                val plan = remember(title, hint, width, height) { texts.message(title, hint, width, height) }
                MessageParts(title, hint, plan, palette, door)
            }

            else -> {
                val width = size.width.value - horizontal * 2
                val height = size.height.value - vertical * 2
                val plan = remember(day, width, height) { texts.plan(day, width, height) }
                WordContent(day, plan, texts, palette)
            }
        }
    }
}

/** The card's words, in the interface's language, and their measure at the card's width. */
internal class NotebookTexts(private val context: Context) {
    private val locale = context.widgetLocale()

    fun name(language: Language): String = context.getString(
        when (language) {
            Language.ITALIAN -> R.string.widget_language_it
            Language.ENGLISH -> R.string.widget_language_en
            Language.SPANISH -> R.string.widget_language_es
        },
    )

    fun inSentence(language: Language): String = context.getString(
        when (language) {
            Language.ITALIAN -> R.string.widget_language_it_in_sentence
            Language.ENGLISH -> R.string.widget_language_en_in_sentence
            Language.SPANISH -> R.string.widget_language_es_in_sentence
        },
    )

    fun eyebrowWords(language: Language): String = context.getString(R.string.widget_notebook_eyebrow, name(language))

    fun eyebrow(language: Language): String = eyebrowWords(language).uppercase(locale)

    fun review(due: Int): String = context.resources.getQuantityString(R.plurals.widget_notebook_review, due, due)

    fun tomorrow(heldBack: Int): String =
        context.resources.getQuantityString(R.plurals.widget_notebook_tomorrow, heldBack, heldBack)

    /** The meaning, its lemma first where the word is one of its forms. */
    fun meaning(day: NotebookCardDay): String? {
        val meaning = day.meaning ?: return null
        return day.lemma?.let { context.getString(R.string.widget_notebook_lemma, it, meaning) } ?: meaning
    }

    /**
     * What fits [width] by [height]: every part measured at the width, [NotebookFit] keeps what fits.
     * The eyebrow and the review line are never set on two lines: longer, they are not offered.
     */
    fun plan(day: NotebookCardDay, width: Float, height: Float): List<MeasuredPart> {
        val written = day.written.orEmpty()
        val words = WORD_STEPS.map { measured(NotebookPart.WORD, written, it, TextWeight.BOLD, width) }
        val others = buildList {
            add(
                measured(
                    NotebookPart.EYEBROW,
                    eyebrow(day.language),
                    WidgetType.CAPTION,
                    TextWeight.MEDIUM,
                    width,
                    true,
                ),
            )
            day.translations?.let { translations ->
                // A step smaller before the translations are given up for the eyebrow.
                listOf(WidgetType.BODY, WidgetType.LABEL).forEach {
                    add(measured(NotebookPart.TRANSLATIONS, translations, it, TextWeight.MEDIUM, width))
                }
            }
            meaning(day)?.let { add(measured(NotebookPart.MEANING, it, WidgetType.LABEL, TextWeight.REGULAR, width)) }
            if (day.due > 0) {
                add(measured(NotebookPart.REVIEW, review(day.due), WidgetType.LABEL, TextWeight.MEDIUM, width, true))
            }
        }
        return NotebookFit.plan(height, words, others)
    }

    /**
     * A message in place of the word ([title] and [hint]), as the word is fitted: the title a step
     * smaller where the card is short, the hint left out where it does not fit whole.
     */
    fun message(title: String, hint: String?, width: Float, height: Float): List<MeasuredPart> {
        val titles = MESSAGE_STEPS.map { measured(NotebookPart.WORD, title, it, TextWeight.MEDIUM, width) }
        val others =
            listOfNotNull(
                hint?.let {
                    measured(NotebookPart.MEANING, it, WidgetType.CAPTION, TextWeight.REGULAR, width)
                },
            )
        return NotebookFit.plan(height, titles, others)
    }

    private fun measured(
        part: NotebookPart,
        text: String,
        sp: Float,
        weight: TextWeight,
        width: Float,
        oneLine: Boolean = false,
    ): MeasuredPart {
        val block = measureBlock(context, text, sp, width, weight)
        return MeasuredPart(part, sp, if (oneLine && block.lines != 1) Int.MAX_VALUE else block.lines, block.height)
    }

    private companion object {
        val MESSAGE_STEPS = listOf(WidgetType.BODY, WidgetType.LABEL, WidgetType.CAPTION)
        val WORD_STEPS = listOf(WidgetType.TITLE, WidgetType.BODY, WidgetType.LABEL)
    }
}

/** A message in place of the word, as [plan] keeps its [title] and [hint]; the card opens [door]. */
@Composable
private fun MessageParts(title: String, hint: String?, plan: List<MeasuredPart>, palette: CardPalette, door: Intent?) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .then(door?.let { GlanceModifier.clickable(actionStartActivity(it)) } ?: GlanceModifier),
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        plan.forEachIndexed { index, part ->
            val top = GlanceModifier.padding(top = if (index == 0) 0.dp else NotebookFit.GAP.dp)
            val isTitle = part.part == NotebookPart.WORD
            Text(
                text = if (isTitle) title else hint.orEmpty(),
                style = TextStyle(
                    color = if (isTitle) palette.primaryInk else palette.secondaryInk,
                    fontSize = part.sp.sp,
                    fontWeight = if (isTitle) FontWeight.Medium else FontWeight.Normal,
                ),
                maxLines = part.lines,
                modifier = top,
            )
        }
    }
}

/** The word and what it means, as [plan] keeps them; the card opens the word in the notebook. */
@Composable
private fun WordContent(day: NotebookCardDay, plan: List<MeasuredPart>, texts: NotebookTexts, palette: CardPalette) {
    val context = LocalContext.current
    val written = day.written.orEmpty()
    val open = NotebookDoor.word(context, day.language, written)
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .then(open?.let { GlanceModifier.clickable(actionStartActivity(it)) } ?: GlanceModifier),
        verticalAlignment = Alignment.Vertical.CenterVertically,
    ) {
        plan.forEachIndexed { index, part ->
            val top = GlanceModifier.padding(top = if (index == 0) 0.dp else NotebookFit.GAP.dp)
            when (part.part) {
                NotebookPart.EYEBROW -> Text(
                    text = texts.eyebrow(day.language),
                    style = TextStyle(
                        color = palette.secondaryInk,
                        fontSize = part.sp.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                    modifier = top.semantics { contentDescription = texts.eyebrowWords(day.language) },
                )

                NotebookPart.WORD -> Text(
                    text = written,
                    style = TextStyle(color = palette.primaryInk, fontSize = part.sp.sp, fontWeight = FontWeight.Bold),
                    maxLines = part.lines,
                    modifier = top,
                )

                NotebookPart.TRANSLATIONS -> Text(
                    text = day.translations.orEmpty(),
                    style = TextStyle(
                        color = palette.primaryInk,
                        fontSize = part.sp.sp,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = part.lines,
                    modifier = top,
                )

                NotebookPart.MEANING -> Text(
                    text = texts.meaning(day).orEmpty(),
                    style = TextStyle(color = palette.secondaryInk, fontSize = part.sp.sp),
                    maxLines = part.lines,
                    modifier = top,
                )

                NotebookPart.REVIEW -> {
                    val review = NotebookDoor.review(context, day.language)
                    Text(
                        text = texts.review(day.due),
                        style = TextStyle(
                            color = palette.primaryInk,
                            fontSize = part.sp.sp,
                            fontWeight = FontWeight.Medium,
                        ),
                        maxLines = 1,
                        modifier = top.fillMaxWidth()
                            .then(review?.let { GlanceModifier.clickable(actionStartActivity(it)) } ?: GlanceModifier),
                    )
                }
            }
        }
    }
}
