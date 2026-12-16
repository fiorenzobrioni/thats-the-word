package com.callbackdev.thatstheword.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.SystemClock
import android.util.Log
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.callbackdev.thatstheword.core.model.WidgetLook
import com.callbackdev.thatstheword.widget.refresh.MidnightAlarm
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The cards on the home screens, as one household (PLANNING.md §7.8, §7.9: «Today's word» and «A
 * word from your notebook»): whether one is placed, which an id is, and how to redraw them.
 * Redraws go by the system's own mapping of ids to providers, and always through [WidgetRefresh]
 * first, because `update()` alone wakes a live session without reloading it.
 */
object HomeCards {
    /** Each card's receiver and its widget, the first the one Settings asks the launcher to place. */
    private val household: List<Triple<CardKind, Class<out GlanceAppWidgetReceiver>, () -> GlanceAppWidget>> = listOf(
        Triple(CardKind.TODAY, TodayCardReceiver::class.java) { TodayCard() },
        Triple(CardKind.NOTEBOOK, NotebookCardReceiver::class.java) { NotebookCard() },
    )

    /** «Today's word»'s provider, for a pin request. */
    fun provider(context: Context): ComponentName = ComponentName(context, TodayCardReceiver::class.java)

    private fun ids(context: Context, receiver: Class<out GlanceAppWidgetReceiver>): IntArray {
        val manager = runCatching { AppWidgetManager.getInstance(context) }.getOrNull() ?: return IntArray(0)
        return runCatching { manager.getAppWidgetIds(ComponentName(context, receiver)) }.getOrNull() ?: IntArray(0)
    }

    /** Whether a card, of either kind, is on a home screen. */
    fun hasCards(context: Context): Boolean = household.any { (_, receiver, _) -> ids(context, receiver).isNotEmpty() }

    /** Which of the game's cards [appWidgetId] is; null when it is none of them. */
    fun kindOf(context: Context, appWidgetId: Int): CardKind? {
        val name = runCatching {
            AppWidgetManager.getInstance(context).getAppWidgetInfo(appWidgetId)?.provider?.className
        }.getOrNull() ?: return null
        return household.firstOrNull { (_, receiver, _) -> receiver.name == name }?.first
    }

    /** Whether [appWidgetId] is one of the game's cards. */
    fun isCard(context: Context, appWidgetId: Int): Boolean = kindOf(context, appWidgetId) != null

    /** Every placed card, with a fresh model. */
    suspend fun updateAll(context: Context) {
        update(context) { true }
    }

    /** One card, with a fresh model: its settings screen's «apply now». */
    suspend fun updateOne(context: Context, appWidgetId: Int) {
        update(context) { it == appWidgetId }
    }

    private val fromSettings = SettingsWork(CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate))

    /**
     * A look chosen in a card's settings: saved, then the card redrawn with it, whatever becomes of
     * the page that chose it ([SettingsWork]).
     */
    fun applyLook(context: Context, appWidgetId: Int, look: WidgetLook) {
        val app = context.applicationContext
        fromSettings.apply(
            save = { app.widgetEntryPoint().looks().set(appWidgetId, look) },
            repaint = { redrawFromSettings(app, appWidgetId) },
        )
    }

    /**
     * The card redrawn once more as its settings close, after every choice still on its way: each
     * choice redraws by itself, and this is what is left to count on if one of those did not get
     * through. The card on the home screen is then the one the settings showed last.
     */
    fun settle(context: Context, appWidgetId: Int) {
        val app = context.applicationContext
        fromSettings.settle { redrawFromSettings(app, appWidgetId) }
    }

    /**
     * Off the main thread, as every other redraw is: asking which cards are placed is a call to the
     * system, and the settings ask as the player leaves, in the middle of the way out.
     */
    private suspend fun redrawFromSettings(app: Context, appWidgetId: Int) {
        withContext(Dispatchers.Default) { runCatching { updateOne(app, appWidgetId) } }
    }

    /**
     * Every placed card, with a fresh model, and the caller kept until they are drawn (never longer
     * than [timeoutMillis]): a receiver holds the process awake for exactly the redraw it asked for
     * ([WidgetRefresh]). [why] names it in the log.
     */
    suspend fun redrawAll(context: Context, why: String, timeoutMillis: Long) {
        val started = SystemClock.elapsedRealtime()
        val (revision, ids) = update(context) { true }
        val drawn = WidgetRefresh.awaitDrawn(ids, revision, timeoutMillis)
        val took = SystemClock.elapsedRealtime() - started
        val line = if (drawn) {
            "$why: ${ids.size} card(s) drawn in $took ms"
        } else {
            "$why: not every card drawn in $timeoutMillis ms"
        }
        logWidget(line)
    }

    /** The revision the cards will reload at, and the cards asked to. */
    private suspend fun update(context: Context, which: (Int) -> Boolean): Pair<Long, List<Int>> {
        val revision = WidgetRefresh.invalidate()
        val glance = GlanceAppWidgetManager(context)
        val updated = mutableListOf<Int>()
        household.forEach { (_, receiver, widget) ->
            ids(context, receiver).filter(which).forEach { id ->
                runCatching { widget().update(context, glance.getGlanceIdBy(id)) }
                    .onSuccess { updated += id }
                    .onFailure { logWidgetFailure("Updating card $id failed", it) }
            }
        }
        return revision to updated
    }
}

/** What Glance's classes, which Hilt does not build, need from the graph. */
@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface WidgetEntryPoint {
    fun loader(): WidgetModelLoader

    fun looks(): WidgetLookStore

    fun midnight(): MidnightAlarm
}

internal fun Context.widgetEntryPoint(): WidgetEntryPoint =
    EntryPointAccessors.fromApplication(applicationContext, WidgetEntryPoint::class.java)

/**
 * Where one card's model comes from, for its `provideGlance`: the loader when the graph can hand
 * one over, and otherwise a card that says the games could not be read. Either way the card reaches
 * `provideContent`: Glance keeps its loading spinner on screen until it does. After each read, the
 * midnight alarm is armed (PLANNING.md §7.8): the next redraw a card needs by itself.
 */
internal class CardModels(context: Context, private val appWidgetId: Int, private val kind: CardKind = CardKind.TODAY) {
    private val entry: WidgetEntryPoint? = try {
        context.widgetEntryPoint()
    } catch (e: Exception) {
        Log.e(WidgetModelLoader.TAG, "No model loader for card $appWidgetId", e)
        null
    }

    suspend fun load(): WidgetModel {
        val model = entry?.loader()?.loadForCard(appWidgetId, kind) ?: WidgetModel.unavailable(kind)
        runCatching { entry?.midnight()?.arm() }
        return model
    }
}

/**
 * The receivers' own duties: a removed card takes its look with it, and the last card gone takes
 * the midnight alarm with it, so nothing of the game waits on a midnight no card shows.
 */
abstract class ThatsTheWordCardReceiver : GlanceAppWidgetReceiver() {
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        val app = context.applicationContext
        WidgetRefresh.forget(appWidgetIds)
        // Glance's own onDeleted has already held the broadcast open with goAsync, which hands its
        // pending result out once: here it may be null, and finishing a null crashes the process.
        // The look is forgotten in the time Glance's own work keeps the broadcast open; if the
        // process went first, a few bytes stay under an id never reused.
        val pending: PendingResult? = goAsync()
        Cleanup.launch {
            try {
                runCatching { app.widgetEntryPoint().looks().forget(appWidgetIds) }
            } finally {
                pending?.finish()
            }
        }
    }

    /** The last card of this kind gone: the alarm goes only with the last card of either. */
    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        if (!HomeCards.hasCards(context)) runCatching { context.widgetEntryPoint().midnight().disarm() }
    }

    private companion object {
        val Cleanup = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    }
}
