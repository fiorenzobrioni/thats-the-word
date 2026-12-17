package com.callbackdev.thatstheword.widget

import android.app.LocaleManager
import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.Context
import android.content.res.Configuration
import android.graphics.Paint
import android.graphics.text.LineBreaker
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.text.style.TextAppearanceSpan
import android.util.TypedValue
import android.view.View
import androidx.annotation.StyleRes
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.callbackdev.thatstheword.core.designsystem.theme.FeedbackColors
import com.callbackdev.thatstheword.core.designsystem.theme.FinishedGround
import com.callbackdev.thatstheword.core.designsystem.theme.WidgetDress
import com.callbackdev.thatstheword.core.designsystem.theme.finishedGround
import com.callbackdev.thatstheword.core.designsystem.theme.oklchHue
import com.callbackdev.thatstheword.core.designsystem.theme.widgetCardContainer
import com.callbackdev.thatstheword.core.designsystem.theme.widgetDress
import com.callbackdev.thatstheword.core.domain.widget.WidgetType
import com.callbackdev.thatstheword.core.model.AppPalette
import com.callbackdev.thatstheword.core.model.WidgetGround
import com.callbackdev.thatstheword.core.model.WidgetLook
import java.util.Locale
import kotlin.math.roundToInt

/*
 * The card's side of the design system (`docs/adr/0004-home-screen-card.md`): the family's card,
 * its launcher's corner, insets, grounds and their finishes, inks and type scale; the system face, because a launcher
 * draws `RemoteViews` in it whatever the game's own setting is.
 */

/** The dress a card writes in: the player's, or the wallpaper's schemes when they asked. */
fun widgetDressFor(context: Context, palette: AppPalette, wallpaperColors: Boolean): WidgetDress =
    if (wallpaperColors) {
        widgetDress(palette, dynamicLightColorScheme(context), dynamicDarkColorScheme(context))
    } else {
        widgetDress(palette)
    }

/**
 * The inks and marks a card draws with, resolved once for the ground it really has.
 *
 * @property primary a language's name, the eyebrow's words; [secondary] the quieter lines.
 * @property frame an empty tile's outline: the ink, thinned, so it reads on any ground.
 * @property sunk a word missed's tiles: the ink, faint, sunk into whatever ground is under it.
 * @property found a word found's tiles: the right place's ink blue on a light ground; on a dark
 *   one its light tone, as the ink blue is the cards' own darkness (1.05:1 from the blue). The
 *   ink blue is there to carry a white letter, and the card's tiles carry none.
 */
data class CardPalette(
    val primary: Color,
    val secondary: Color,
    val frame: Color,
    val sunk: Color,
    val found: Color,
    val darkGround: Boolean,
) {
    val primaryInk: ColorProvider get() = ColorProvider(primary)
    val secondaryInk: ColorProvider get() = ColorProvider(secondary)
}

/** [widgetInk]'s answer, dressed in the colours it names. */
fun cardPalette(context: Context, look: WidgetLook, dress: WidgetDress): CardPalette {
    val night = isNight(context)
    val delegates = look.ground == WidgetGround.SYSTEM || look.ground == WidgetGround.COLOR
    val bright = look.opacityPct < INK_TRUST_FLOOR_PCT && delegates && wallpaperWantsDarkInk(context)
    return cardPaletteFor(widgetInk(look.ground, look.opacityPct, night, bright), dress)
}

/** The palette for an [ink] already decided: pure, so a test pins every ground's inks. */
fun cardPaletteFor(ink: WidgetInk, dress: WidgetDress): CardPalette {
    val (primary, secondary) = cardInks(ink, dress)
    return CardPalette(
        primary = primary,
        secondary = secondary,
        frame = primary.copy(alpha = FRAME_ALPHA),
        sunk = primary.copy(alpha = SUNK_ALPHA),
        found = if (ink.darkGround) FeedbackColors.RightPlaceRim else FeedbackColors.RightPlace,
        darkGround = ink.darkGround,
    )
}

/** The two inks [ink] names, in the order a card reads them: the names and the eyebrow, the quiet lines. */
private fun cardInks(ink: WidgetInk, dress: WidgetDress): List<Color> = when (ink) {
    WidgetInk.OVER_COLOR -> listOf(Color.White, Color.White.copy(alpha = QUIET_ALPHA))

    WidgetInk.ON_LIGHT, WidgetInk.ON_DARK -> dress.scheme(ink.darkGround).let {
        listOf(it.onSurface, it.onSurfaceVariant)
    }
}

/** The card's ground at full strength: what [widgetCardFill] thins by the player's opacity. */
fun cardGround(look: WidgetLook, dress: WidgetDress, night: Boolean): Color = when (look.ground) {
    WidgetGround.LIGHT -> dress.lightScheme.surface
    WidgetGround.DARK -> dress.darkScheme.surface
    WidgetGround.SYSTEM -> dress.scheme(night).surface
    WidgetGround.COLOR -> widgetCardContainer(look.cardColor)
}

/** The card's fill at the player's opacity: the ground thins, the ink never does. */
fun widgetCardFill(look: WidgetLook, dress: WidgetDress, night: Boolean): Color =
    cardGround(look, dress, night).copy(alpha = look.opacityPct.coerceIn(0, 100) / 100f)

/**
 * The card's ground with the player's finish (`docs/adr/0004-home-screen-card.md`, decision 8), at
 * full strength, every colour it paints legible under the inks this ground carries when it is
 * solid. Those inks at any opacity: a see-through card may write in others (the wallpaper's say),
 * which no ground can answer for, and a finish computed for them would change its colours as the
 * opacity crosses [INK_TRUST_FLOOR_PCT], under the player's finger and unlike its tile in the
 * settings. So a finish is one picture, and the opacity only thins it. The light and dark surfaces
 * take the dress's own hue for their tints.
 *
 * Null for a flat card, and for one with no ground left to finish: at no opacity a finish would be
 * bitmaps of nothing, sent at every redraw.
 */
fun widgetFinishedGround(look: WidgetLook, dress: WidgetDress, night: Boolean): FinishedGround? {
    if (look.opacityPct <= 0) return null
    val ink = widgetInk(look.ground, FULL_OPACITY_PCT, night, wallpaperCarriesDarkInk = false)
    val appHue = oklchHue(dress.scheme(ink.darkGround).primary)
    return finishedGround(look.finish, cardGround(look, dress, night), cardInks(ink, dress), appHue)
}

/**
 * The phone's night mode at render time. Glance's day/night providers are resolved by the
 * launcher, and a host that flips the card without the words leaves dark ink on a dark card:
 * every colour here is resolved against one answer.
 */
fun isNight(context: Context): Boolean =
    (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

/**
 * Whether the wallpaper behind a see-through card can carry dark text, by the system's own
 * account ([WallpaperColors.HINT_SUPPORTS_DARK_TEXT]). Read as the affirmative signal it is:
 * dark ink only when the system says the ground is bright, light ink whenever it says nothing.
 */
fun wallpaperWantsDarkInk(context: Context): Boolean {
    val manager = runCatching { WallpaperManager.getInstance(context) }.getOrNull() ?: return false
    val colors = runCatching { manager.getWallpaperColors(WallpaperManager.FLAG_SYSTEM) }.getOrNull()
        ?: runCatching { manager.getWallpaperColors(WallpaperManager.FLAG_LOCK) }.getOrNull()
        ?: return false
    return colors.colorHints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT != 0
}

/**
 * The card every form lives in: the launcher's corner, the ground at the player's opacity, the
 * insets for what sits against each edge, and one door into the game for the whole card (a
 * language's row, inside it, opens that language's word instead).
 */
@Composable
internal fun WidgetCard(
    model: WidgetModel,
    paddingHorizontal: Dp,
    paddingVertical: Dp,
    content: @Composable (CardPalette) -> Unit,
) {
    val context = LocalContext.current
    val dress = remember(model.palette, model.wallpaperColors) {
        widgetDressFor(context, model.palette, model.wallpaperColors)
    }
    val palette = remember(model.look, dress) { cardPalette(context, model.look, dress) }
    val tap = WidgetIntents.openApp(context)
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .cornerRadius(WidgetCornerRes)
            .then(if (tap != null) GlanceModifier.clickable(actionStartActivity(tap)) else GlanceModifier),
    ) {
        // The ground in a box of its own, under the content: the corner clips it on every launcher.
        val night = isNight(context)
        val ground = remember(model.look, dress, night) { widgetFinishedGround(model.look, dress, night) }
        if (ground == null) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(ColorProvider(widgetCardFill(model.look, dress, night))),
            ) {}
        } else {
            PaintedGround(ground, model.look.opacityPct.coerceIn(0, 100) / 100f)
        }
        Box(
            modifier = GlanceModifier.fillMaxSize().padding(horizontal = paddingHorizontal, vertical = paddingVertical),
        ) {
            content(palette)
        }
    }
}

/**
 * A finished ground under the card's content: the ground painted for the size the launcher granted
 * ([GroundPainter]), and the glass's thread on its edge, its two ends as painted and the run between
 * them stretched across the card. The card's corner clips both, as it clips a flat card's colour.
 */
@Composable
private fun PaintedGround(ground: FinishedGround, alpha: Float) {
    val context = LocalContext.current
    val size = LocalSize.current
    val density = context.resources.displayMetrics.density
    val widthPx = (size.width.value * density).roundToInt()
    val heightPx = (size.height.value * density).roundToInt()
    val bitmap =
        remember(ground, widthPx, heightPx, alpha) { GroundPainter.paintGround(ground, widthPx, heightPx, alpha) }
    Image(
        provider = ImageProvider(bitmap),
        contentDescription = null,
        modifier = GlanceModifier.fillMaxSize(),
        contentScale = ContentScale.FillBounds,
    )
    val edge = ground.edge ?: return
    val radiusPx = context.resources.getDimension(WidgetCornerRes)
    val strokePx = WidgetEdgeStroke.value * density
    val corner = if (edge.top) Alignment.TopStart else Alignment.BottomStart
    if (cardReadsRightToLeft(context)) {
        // A row runs from the right there and would set each end of the thread in the other's
        // corner, turned the wrong way: the whole strip, which reads the same from either side.
        val strip = remember(edge, widthPx, radiusPx, strokePx, alpha) {
            GroundPainter.paintEdge(edge, widthPx, radiusPx, strokePx, alpha)
        }
        Box(modifier = GlanceModifier.fillMaxSize(), contentAlignment = corner) {
            Image(
                provider = ImageProvider(strip),
                contentDescription = null,
                modifier = GlanceModifier.fillMaxWidth().height((strip.height / density).dp),
                contentScale = ContentScale.FillBounds,
            )
        }
        return
    }
    val thread = remember(edge, widthPx, radiusPx, strokePx, alpha) {
        GroundPainter.paintThread(edge, widthPx, radiusPx, strokePx, alpha)
    }
    Box(modifier = GlanceModifier.fillMaxSize(), contentAlignment = corner) {
        // Each end at its own pixels, so the thread stays as sharp as it was painted.
        val end = GlanceModifier.width((thread.start.width / density).dp).fillMaxHeight()
        Row(modifier = GlanceModifier.fillMaxWidth().height((thread.start.height / density).dp)) {
            Image(
                ImageProvider(thread.start),
                contentDescription = null,
                modifier = end,
                contentScale = ContentScale.FillBounds,
            )
            Image(
                provider = ImageProvider(thread.run),
                contentDescription = null,
                modifier = GlanceModifier.defaultWeight().fillMaxHeight(),
                contentScale = ContentScale.FillBounds,
            )
            Image(
                ImageProvider(thread.end),
                contentDescription = null,
                modifier = end,
                contentScale = ContentScale.FillBounds,
            )
        }
    }
}

/**
 * Whether a card may be laid out from the right. Glance composes it in the direction of the game's
 * own language and the launcher inflates it under the phone's: either one reading right to left is
 * enough to carry what reads the same from both sides.
 */
internal fun cardReadsRightToLeft(context: Context): Boolean {
    val phone = runCatching { context.getSystemService(LocaleManager::class.java)?.systemLocales }.getOrNull()
    val rightToLeft = phone?.takeIf { !it.isEmpty }?.get(0)?.let(TextUtils::getLayoutDirectionFromLocale)
    return context.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL ||
        rightToLeft == View.LAYOUT_DIRECTION_RTL
}

/**
 * The model this card draws, read again inside the composition whenever [WidgetRefresh] ticks.
 * [initial] is what `provideGlance` loaded at revision [loadedAt], so the first frame costs
 * nothing more and only a real change reloads. Each frame reports what it drew, so whatever asked
 * for the redraw can stay until it is drawn ([WidgetRefresh.awaitDrawn]).
 */
@Composable
internal fun rememberWidgetModel(
    appWidgetId: Int,
    initial: WidgetModel,
    loadedAt: Long,
    reload: suspend () -> WidgetModel,
): WidgetModel {
    val revision by WidgetRefresh.revision.collectAsState()
    val model by produceState(initial, revision) {
        val read = if (revision != loadedAt) reload() else initial
        value = read
        WidgetRefresh.drawn(appWidgetId, revision)
    }
    return model
}

/** The card that could not read the games: one message, the whole card opening the game. */
@Composable
internal fun MessageContent(title: String, hint: String?, palette: CardPalette) {
    Column(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.Vertical.CenterVertically,
        horizontalAlignment = Alignment.Horizontal.Start,
    ) {
        Text(
            text = title,
            style = TextStyle(
                color = palette.primaryInk,
                fontSize = WidgetType.LABEL.sp,
                fontWeight = FontWeight.Medium,
            ),
            maxLines = 3,
        )
        if (hint != null) {
            Text(
                text = hint,
                style = TextStyle(color = palette.secondaryInk, fontSize = WidgetType.CAPTION.sp),
                maxLines = 2,
            )
        }
    }
}

/** The locale a card formats in, off the context Glance composes with. */
internal fun Context.widgetLocale(): Locale = resources.configuration.locales[0]

/**
 * How much larger than its sp the player's text size sets a card's words, for the arithmetic:
 * Android 14 scales text non-linearly (small sizes more than large ones), so the scale is read off
 * the platform's own conversion at each of the card's steps, and the largest is taken: a line
 * budgeted at it is never set wider.
 */
internal fun fontScale(context: Context): Float {
    val metrics = context.resources.displayMetrics
    return WidgetType.steps.maxOf { sp ->
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, metrics) / metrics.density / sp
    }
}

/**
 * The three weights a card sets text in, each with the appearance Glance sets it in
 * (`text_faces.xml`): its weight, in the theme's device-default family.
 */
internal enum class TextWeight(@StyleRes val appearance: Int) {
    REGULAR(R.style.WidgetTextFace_Regular),
    MEDIUM(R.style.WidgetTextFace_Medium),
    BOLD(R.style.WidgetTextFace_Bold),
}

/**
 * A paint in the face the launcher will draw [weight] in, at [sizePx]: the very span Glance puts
 * on a weighted `Text`, applied here. Measured in plain sans-serif instead, a maker's own face can
 * come out a tenth wider than budgeted, and a word is cut.
 */
internal fun widgetPaint(context: Context, weight: TextWeight, sizePx: Float): TextPaint =
    TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        TextAppearanceSpan(context, weight.appearance).updateMeasureState(this)
        textSize = sizePx
    }

/**
 * The width of [text] in ems of the system face at [weight]: independent of the density and of
 * the player's font scale, which the arithmetic applies itself; with the margin a launcher's face
 * may want more of.
 */
internal fun textEm(context: Context, text: String, weight: TextWeight): Float =
    widgetPaint(context, weight, EM_PROBE_PX).measureText(text) * FACE_MARGIN / EM_PROBE_PX

/** How [text] is laid out at a width: its [lines], and the [height] in dp they stand in. */
internal data class TextBlock(val lines: Int, val height: Float)

/**
 * [text] in [widthDp] at [sp] and [weight], laid out as a `TextView` lays it out (the high-quality
 * breaking, no hyphens, the font's padding included), in the launcher's face, budgeted
 * [FACE_MARGIN] wider: measured, where a budget would reserve the most a sentence could take and
 * leave the rest as air.
 */
internal fun measureBlock(context: Context, text: String, sp: Float, widthDp: Float, weight: TextWeight): TextBlock {
    if (text.isEmpty()) return TextBlock(0, 0f)
    val metrics = context.resources.displayMetrics
    val widthPx = (widthDp * metrics.density / FACE_MARGIN).toInt()
    if (widthPx <= 0) return TextBlock(Int.MAX_VALUE, Float.MAX_VALUE)
    val paint = widgetPaint(context, weight, TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, metrics))
    val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, widthPx)
        .setIncludePad(true)
        .setBreakStrategy(LineBreaker.BREAK_STRATEGY_HIGH_QUALITY)
        .setHyphenationFrequency(Layout.HYPHENATION_FREQUENCY_NONE)
        .build()
    return TextBlock(layout.lineCount, layout.height / metrics.density)
}

/**
 * How much wider than measured a card budgets every line: a launcher may set a line a little wider
 * (its hinting, a face substituted for a letter), and a word cut by a few dp is a word lost.
 */
internal const val FACE_MARGIN = 1.06f
private const val EM_PROBE_PX = 100f

/**
 * The card's corner: the launcher's own. The platform names the radius the home screen gives its
 * widgets, and every card of the family takes it.
 */
internal val WidgetCornerRes = android.R.dimen.system_app_widget_background_radius

/** The glass's thread: one dp, the finest line a launcher draws the same on every density. */
internal val WidgetEdgeStroke = 1.dp

private const val QUIET_ALPHA = 0.75f
private const val FRAME_ALPHA = 0.42f
private const val SUNK_ALPHA = 0.16f

/** A card at full solidity: the inks a finish is computed for, whatever the player's opacity. */
private const val FULL_OPACITY_PCT = 100
