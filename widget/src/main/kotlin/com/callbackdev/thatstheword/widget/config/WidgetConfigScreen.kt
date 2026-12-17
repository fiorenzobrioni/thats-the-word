package com.callbackdev.thatstheword.widget.config

import android.graphics.Paint
import android.graphics.Rect
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import com.callbackdev.thatstheword.core.designsystem.components.Eyebrow
import com.callbackdev.thatstheword.core.designsystem.components.PageTopBar
import com.callbackdev.thatstheword.core.designsystem.components.inkButtonColors
import com.callbackdev.thatstheword.core.designsystem.icons.GameIcons
import com.callbackdev.thatstheword.core.designsystem.theme.FinishedGround
import com.callbackdev.thatstheword.core.designsystem.theme.GroupShape
import com.callbackdev.thatstheword.core.designsystem.theme.ScreenMargin
import com.callbackdev.thatstheword.core.designsystem.theme.balanced
import com.callbackdev.thatstheword.core.designsystem.theme.padding
import com.callbackdev.thatstheword.core.designsystem.theme.pageGutter
import com.callbackdev.thatstheword.core.designsystem.theme.widgetCardContainer
import com.callbackdev.thatstheword.core.model.AppPalette
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.WidgetCardColor
import com.callbackdev.thatstheword.core.model.WidgetFinish
import com.callbackdev.thatstheword.core.model.WidgetGround
import com.callbackdev.thatstheword.core.model.WidgetLook
import com.callbackdev.thatstheword.widget.CardKind
import com.callbackdev.thatstheword.widget.GroundPainter
import com.callbackdev.thatstheword.widget.R
import com.callbackdev.thatstheword.widget.WidgetEdgeStroke
import com.callbackdev.thatstheword.widget.WidgetModel
import com.callbackdev.thatstheword.widget.isNight
import com.callbackdev.thatstheword.widget.widgetCardFill
import com.callbackdev.thatstheword.widget.widgetDressFor
import com.callbackdev.thatstheword.widget.widgetFinishedGround
import kotlin.math.roundToInt

/** Tags for the tests. */
object WidgetConfigTags {
    const val PAGE = "widget_config_page"
    const val SIZES = "widget_config_sizes"
    const val OPACITY = "widget_config_opacity"
    const val RESET = "widget_config_reset"
    const val DONE = "widget_config_done"

    fun ground(ground: WidgetGround) = "widget_config_ground_${ground.name.lowercase()}"

    fun color(color: WidgetCardColor) = "widget_config_color_${color.name.lowercase()}"

    fun finish(finish: WidgetFinish) = "widget_config_finish_${finish.name.lowercase()}"

    const val SHOW_STREAK = "widget_config_show_streak"

    fun language(language: Language) = "widget_config_language_${language.name.lowercase()}"

    /** The notebook card's language; null, the game language's. */
    fun wordLanguage(language: Language?) = "widget_config_word_language_${language?.name?.lowercase() ?: "game"}"
    const val SHOW_DATE = "widget_config_show_date"
}

/**
 * One card's settings (PLANNING.md §7.8), reached when it is placed and from the launcher's long
 * press: the card at the top, at the sizes it can be given, then what it stands on (light, dark,
 * as the phone, one of seven colours) and how solid it is, then its finish, its languages (one at
 * least), then what it says (the
 * streak, the date: only what the grant has room for, so a switch can take a part away and never
 * force one in). Every choice is saved
 * as it is made and redraws this one card; «Reset this card» puts it back as it was placed, «Done»
 * only closes the page. The notebook card ([kind]) asks for its language in place of the
 * languages and the switches: it has one word to say, in one language.
 *
 * [preview] is the card's own day, or the sample day before the first game.
 */
@Composable
fun WidgetConfigScreen(
    look: WidgetLook,
    kind: CardKind = CardKind.TODAY,
    gameLanguage: Language = Language.ITALIAN,
    preview: WidgetModel?,
    placed: DpSize?,
    onLook: (WidgetLook) -> Unit,
    onOpacityDrag: (Int) -> Unit,
    onOpacityDone: () -> Unit,
    onDone: () -> Unit,
    palette: AppPalette = AppPalette.DEFAULT,
    wallpaperColors: Boolean = false,
) {
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical))) {
            PageTopBar(
                title = stringResource(R.string.widget_config_title),
                backLabel = stringResource(R.string.widget_config_back),
                onBack = onDone,
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag(WidgetConfigTags.PAGE)
                    .verticalScroll(rememberScrollState())
                    .padding(pageGutter())
                    .padding(horizontal = ScreenMargin)
                    .padding(top = 8.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                PreviewSection(preview?.copy(look = look), placed)
                Section(stringResource(R.string.widget_config_background)) {
                    GroundChoices(look, palette, wallpaperColors, onLook)
                    HorizontalDivider(
                        Modifier.padding(horizontal = 20.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    OpacityRow(look.opacityPct, onOpacityDrag, onOpacityDone)
                }
                Section(stringResource(R.string.widget_config_finish)) {
                    FinishChoices(look, palette, wallpaperColors, onLook)
                }
                if (kind == CardKind.NOTEBOOK) {
                    Section(stringResource(R.string.widget_config_word_language)) {
                        WordLanguageChoices(look.wordLanguage, gameLanguage) { onLook(look.copy(wordLanguage = it)) }
                    }
                }
                if (kind == CardKind.TODAY) {
                    Section(stringResource(R.string.widget_config_languages)) {
                        LanguageChoices(look.languages) { onLook(look.copy(languages = it)) }
                    }
                    Section(stringResource(R.string.widget_config_content)) {
                        SwitchRow(
                            title = stringResource(R.string.widget_config_show_streak),
                            note = stringResource(R.string.widget_config_show_streak_note),
                            checked = look.showStreak,
                            tag = WidgetConfigTags.SHOW_STREAK,
                        ) { onLook(look.copy(showStreak = it)) }
                        HorizontalDivider(
                            Modifier.padding(horizontal = 20.dp),
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                        SwitchRow(
                            title = stringResource(R.string.widget_config_show_date),
                            note = stringResource(R.string.widget_config_show_date_note),
                            checked = look.showDate,
                            tag = WidgetConfigTags.SHOW_DATE,
                        ) { onLook(look.copy(showDate = it)) }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // The one control that undoes the others: outlined, in the error colour, over
                    // «Done», as on every card's settings in the family.
                    OutlinedButton(
                        onClick = { onLook(WidgetLook()) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag(WidgetConfigTags.RESET),
                    ) {
                        Text(stringResource(R.string.widget_config_reset))
                    }
                    // Every choice is saved as it is made: this only closes the page.
                    Button(
                        onClick = onDone,
                        colors = inkButtonColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .testTag(WidgetConfigTags.DONE),
                    ) {
                        Text(stringResource(R.string.widget_config_done), style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Eyebrow(
            title,
            textAlign = TextAlign.Start,
            modifier = Modifier
                .padding(start = 20.dp, bottom = 8.dp)
                .semantics { heading() },
        )
        Column(
            Modifier
                .fillMaxWidth()
                .clip(GroupShape)
                .background(MaterialTheme.colorScheme.surfaceContainer),
        ) { content() }
    }
}

/**
 * The languages the card shows, each a row with its box, in the game's order; the last one ticked
 * cannot be taken away (a card always says something), and says so by being disabled.
 */
@Composable
private fun LanguageChoices(chosen: Set<Language>, onChange: (Set<Language>) -> Unit) {
    Column(Modifier.padding(vertical = 6.dp)) {
        Language.entries.forEach { language ->
            val on = language in chosen
            val last = on && chosen.size == 1
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .toggleable(
                        value = on,
                        enabled = !last,
                        role = Role.Checkbox,
                        onValueChange = { onChange(if (it) chosen + language else chosen - language) },
                    )
                    .testTag(WidgetConfigTags.language(language))
                    .padding(start = 4.dp, end = 20.dp),
            ) {
                Checkbox(
                    checked = on,
                    onCheckedChange = null,
                    enabled = !last,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
                Text(
                    text = stringResource(
                        when (language) {
                            Language.ITALIAN -> R.string.widget_language_it
                            Language.ENGLISH -> R.string.widget_language_en
                            Language.SPANISH -> R.string.widget_language_es
                        },
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
        Text(
            text = stringResource(R.string.widget_config_languages_note),
            style = MaterialTheme.typography.bodyMedium.balanced(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 10.dp),
        )
    }
}

/**
 * The notebook card's language: the game language's, followed as it changes (its line says which it
 * is now), or one named.
 */
@Composable
private fun WordLanguageChoices(chosen: Language?, gameLanguage: Language, onPick: (Language?) -> Unit) {
    Column(Modifier.selectableGroup().padding(vertical = 6.dp)) {
        (listOf<Language?>(null) + Language.entries).forEach { language ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .selectable(selected = chosen == language, onClick = { onPick(language) }, role = Role.RadioButton)
                    .testTag(WidgetConfigTags.wordLanguage(language))
                    .padding(start = 4.dp, end = 20.dp),
            ) {
                RadioButton(
                    selected = chosen == language,
                    onClick = null,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (language == null) {
                            stringResource(R.string.widget_config_word_language_game)
                        } else {
                            stringResource(languageName(language))
                        },
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    if (language == null) {
                        Text(
                            text = stringResource(
                                R.string.widget_config_word_language_game_now,
                                stringResource(languageInSentence(gameLanguage)),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

private fun languageName(language: Language): Int = when (language) {
    Language.ITALIAN -> R.string.widget_language_it
    Language.ENGLISH -> R.string.widget_language_en
    Language.SPANISH -> R.string.widget_language_es
}

private fun languageInSentence(language: Language): Int = when (language) {
    Language.ITALIAN -> R.string.widget_language_it_in_sentence
    Language.ENGLISH -> R.string.widget_language_en_in_sentence
    Language.SPANISH -> R.string.widget_language_es_in_sentence
}

/** A part of the card on or off: the whole row toggles it, its note says where it shows. */
@Composable
private fun SwitchRow(title: String, note: String, checked: Boolean, tag: String, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .toggleable(value = checked, onValueChange = onChange, role = Role.Switch)
            .testTag(tag)
            .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        Column(Modifier.weight(1f).padding(end = 16.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = note,
                style = MaterialTheme.typography.bodyMedium.balanced(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** What the ground question offers, in order. Every [WidgetGround] has its row. */
internal val WidgetGroundChoices: List<Pair<WidgetGround, Int>> = listOf(
    WidgetGround.LIGHT to R.string.widget_bg_light,
    WidgetGround.DARK to R.string.widget_bg_dark,
    WidgetGround.SYSTEM to R.string.widget_bg_system,
    WidgetGround.COLOR to R.string.widget_bg_color,
)

/** The seven, in their order. Every [WidgetCardColor] has its swatch. */
internal val WidgetCardColorChoices: List<Pair<WidgetCardColor, Int>> = listOf(
    WidgetCardColor.BLUE to R.string.widget_color_blue,
    WidgetCardColor.AZURE to R.string.widget_color_azure,
    WidgetCardColor.GREEN to R.string.widget_color_green,
    WidgetCardColor.TEAL to R.string.widget_color_teal,
    WidgetCardColor.PLUM to R.string.widget_color_plum,
    WidgetCardColor.CLAY to R.string.widget_color_clay,
    WidgetCardColor.OCHRE to R.string.widget_color_ochre,
)

/** The finishes, from the quietest to the liveliest. Every [WidgetFinish] has its tile. */
internal val WidgetFinishChoices: List<Pair<WidgetFinish, Int>> = listOf(
    WidgetFinish.FLAT to R.string.widget_finish_flat,
    WidgetFinish.GLOW to R.string.widget_finish_glow,
    WidgetFinish.GLASS to R.string.widget_finish_glass,
    WidgetFinish.AURORA to R.string.widget_finish_aurora,
)

/**
 * What kind of card, each row with a swatch of the ground it paints; and, once «A colour» is
 * picked, which colour, as a strip of swatches with the chosen one's name under it (a swatch is
 * never the only label).
 */
@Composable
private fun GroundChoices(
    look: WidgetLook,
    palette: AppPalette,
    wallpaperColors: Boolean,
    onLook: (WidgetLook) -> Unit,
) {
    val context = LocalContext.current
    val dress = widgetDressFor(context, palette, wallpaperColors)
    val night = isNight(context)
    Column(Modifier.selectableGroup().padding(vertical = 6.dp)) {
        WidgetGroundChoices.forEach { (ground, label) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .selectable(selected = look.ground == ground, onClick = {
                        onLook(look.copy(ground = ground))
                    }, role = Role.RadioButton)
                    .testTag(WidgetConfigTags.ground(ground))
                    .padding(start = 4.dp, end = 20.dp),
            ) {
                RadioButton(
                    selected = look.ground == ground,
                    onClick = null,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
                Text(
                    text = stringResource(label),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                )
                val swatch = Modifier
                    .size(width = 44.dp, height = 30.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                val full = look.copy(ground = ground, opacityPct = 100)
                if (ground == WidgetGround.SYSTEM) {
                    // The phone's choice, drawn as both of its answers on a diagonal.
                    Canvas(swatch) {
                        drawRect(dress.lightScheme.surface)
                        drawPath(
                            Path().apply {
                                moveTo(size.width, 0f)
                                lineTo(size.width, size.height)
                                lineTo(0f, size.height)
                                close()
                            },
                            dress.darkScheme.surface,
                        )
                    }
                } else {
                    Box(swatch.background(widgetCardFill(full, dress, night)))
                }
            }
        }
    }
    if (look.ground == WidgetGround.COLOR) {
        ColorSwatches(look.cardColor) { onLook(look.copy(cardColor = it)) }
    }
}

@Composable
private fun ColorSwatches(selected: WidgetCardColor, onPick: (WidgetCardColor) -> Unit) {
    Column(modifier = Modifier.padding(start = 12.dp, bottom = 14.dp)) {
        // Each colour is a 48dp target around its 36dp disc, side by side: the gaps between the
        // discs are the targets' own. The strip starts under the radio buttons, so the first disc
        // lines up with their circles, and runs to the group's edge, where the last target's own
        // air is the margin: seven fit one row from a 380dp phone. Where they do not (a 360dp
        // phone, a larger display size), the rows are balanced, four over three, never one alone.
        BoxWithConstraints {
            FlowRow(
                maxItemsInEachRow = swatchesPerRow(WidgetCardColorChoices.size, maxWidth),
                modifier = Modifier.selectableGroup(),
            ) {
                WidgetCardColorChoices.forEach { (color, label) ->
                    val chosen = color == selected
                    val name = stringResource(label)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .selectable(selected = chosen, onClick = { onPick(color) }, role = Role.RadioButton)
                            .testTag(WidgetConfigTags.color(color))
                            .semantics { contentDescription = name },
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (chosen) 2.dp else 0.dp,
                                    color = if (chosen) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape,
                                )
                                .padding(if (chosen) 4.dp else 0.dp)
                                .clip(CircleShape)
                                .background(widgetCardContainer(color)),
                        ) {
                            if (chosen) {
                                // Every card colour is a dark ground under white ink.
                                Icon(
                                    GameIcons.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
        Text(
            text = stringResource(WidgetCardColorChoices.first { it.first == selected }.second),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp, top = 4.dp),
        )
    }
}

/**
 * Flat, or one of the three lights over whichever ground was picked
 * (`docs/adr/0004-home-screen-card.md`, decision 8), as four tiles side by side, each this card's
 * own ground so finished and large enough to show it (at a swatch's size the four can hardly be
 * told apart), the name under each. Four to a row where a tile keeps its width at the player's
 * text size, else two over two.
 */
@Composable
private fun FinishChoices(
    look: WidgetLook,
    palette: AppPalette,
    wallpaperColors: Boolean,
    onLook: (WidgetLook) -> Unit,
) {
    val context = LocalContext.current
    val dress = widgetDressFor(context, palette, wallpaperColors)
    val night = isNight(context)
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.padding(FinishGroupInset)) {
        val perRow = finishTilesPerRow(WidgetFinishChoices.size, maxWidth, density.fontScale)
        val tileWidth = (maxWidth - FinishTileGap * (perRow - 1)) / perRow
        val pictureSize = DpSize(tileWidth - FinishTileRing * 2, FinishTileHeight)
        // Rows of equal weights, so rounding can never push the last tile onto a line of its own.
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(FinishTileGap)) {
            WidgetFinishChoices.chunked(perRow).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(FinishTileGap)) {
                    row.forEach { (finish, label) ->
                        val chosen = look.finish == finish
                        // The finish itself, whole: a tile does not thin with the card's opacity.
                        val shown = look.copy(finish = finish, opacityPct = 100)
                        // Keyed by what is painted, not by the dress: the wallpaper's schemes are
                        // new objects at every composition, and would repaint all four each time.
                        val ground = widgetFinishedGround(shown, dress, night)
                        val fill = widgetCardFill(shown, dress, night)
                        val picture = remember(ground, fill, density.density, pictureSize) {
                            finishSwatch(ground, fill, density.density, pictureSize)
                        }
                        FinishTile(
                            picture = picture,
                            label = stringResource(label),
                            chosen = chosen,
                            modifier = Modifier.weight(1f).testTag(WidgetConfigTags.finish(finish)),
                        ) { onLook(look.copy(finish = finish)) }
                    }
                }
            }
        }
    }
}

/** One finish: its picture in a ring (the chosen one's in the ink) and its name under it. */
@Composable
private fun FinishTile(picture: ImageBitmap, label: String, chosen: Boolean, modifier: Modifier, onPick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(FinishTileCorner + FinishTileRing))
            .selectable(selected = chosen, onClick = onPick, role = Role.RadioButton)
            .padding(bottom = 4.dp),
    ) {
        Image(
            bitmap = picture,
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = if (chosen) 2.dp else 1.dp,
                    color = if (chosen) scheme.onSurface else scheme.outlineVariant,
                    shape = RoundedCornerShape(FinishTileCorner + FinishTileRing),
                )
                .padding(FinishTileRing)
                .height(FinishTileHeight)
                .clip(RoundedCornerShape(FinishTileCorner)),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (chosen) FontWeight.Medium else FontWeight.Normal,
            color = if (chosen) scheme.onSurface else scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

/**
 * A tile's picture at [size]: [ground], painted by the same painter as the card's, thread
 * included; or [fill] alone, the flat card.
 */
private fun finishSwatch(ground: FinishedGround?, fill: Color, density: Float, size: DpSize): ImageBitmap {
    val w = (size.width.value * density).roundToInt().coerceAtLeast(1)
    val h = (size.height.value * density).roundToInt().coerceAtLeast(1)
    val bitmap = createBitmap(w, h)
    val canvas = android.graphics.Canvas(bitmap)
    if (ground == null) {
        canvas.drawColor(fill.toArgb())
    } else {
        val painted = GroundPainter.paintGround(ground, w, h, 1f)
        canvas.drawBitmap(painted, null, Rect(0, 0, w, h), Paint(Paint.FILTER_BITMAP_FLAG))
        ground.edge?.let { edge ->
            val strip = GroundPainter.paintEdge(
                edge,
                w,
                FinishTileCorner.value * density,
                WidgetEdgeStroke.value * density,
                1f,
            )
            canvas.drawBitmap(strip, 0f, if (edge.top) 0f else (h - strip.height).toFloat(), null)
        }
    }
    return bitmap.asImageBitmap()
}

private val FinishTileHeight = 52.dp
private val FinishTileCorner = 12.dp

/** The ring a tile wears: the chosen one's border, and the air between it and the picture. */
private val FinishTileRing = 3.dp
private val FinishTileGap = 8.dp

/** The air between the group's edge and its tiles, on every side. */
private val FinishGroupInset = 12.dp

/**
 * The narrowest a tile may be at the default text size before the four go two over two: room for
 * the longest name with air on both sides, and the 70 dp a 360 dp phone, the narrowest in use,
 * leaves each of four.
 */
private val FinishTileMinWidth = 64.dp

/**
 * How many of [count] finishes stand in a row [width] wide: all of them where each keeps
 * [FinishTileMinWidth] at the player's text size ([fontScale]), else two, so that four are two over
 * two and never three and one.
 */
internal fun finishTilesPerRow(count: Int, width: Dp, fontScale: Float): Int {
    val each = (width - FinishTileGap * (count - 1)) / count
    return if (each >= FinishTileMinWidth * fontScale) count else 2
}

/** A swatch's touch target: the 48dp a finger needs, never less to fit one more. */
private val SwatchTarget = 48.dp

/**
 * How many swatches a row of the colour strip holds: all of them where they fit, and where they do
 * not, as few rows as they need, balanced, so the strip never leaves one colour alone under the
 * rest.
 */
internal fun swatchesPerRow(count: Int, width: Dp): Int {
    val fits = (width / SwatchTarget).toInt().coerceIn(1, count.coerceAtLeast(1))
    val rows = (count + fits - 1) / fits
    return (count + rows - 1) / rows
}

/** How solid the card is: the name and the value on one line, the slider under them, in steps of 5%. */
@Composable
private fun OpacityRow(pct: Int, onChange: (Int) -> Unit, onDone: () -> Unit) {
    val value = when (pct) {
        100 -> stringResource(R.string.widget_opacity_full)
        0 -> stringResource(R.string.widget_opacity_transparent)
        else -> stringResource(R.string.widget_opacity_percent, pct)
    }
    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.widget_config_opacity),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(
            value = pct.toFloat(),
            onValueChange = { raw -> onChange((raw / 5f).roundToInt() * 5) },
            onValueChangeFinished = onDone,
            valueRange = 0f..100f,
            steps = 19,
            modifier = Modifier
                .testTag(WidgetConfigTags.OPACITY)
                .semantics { stateDescription = value },
        )
        Text(
            text = stringResource(R.string.widget_config_opacity_note),
            style = MaterialTheme.typography.bodySmall.balanced(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
