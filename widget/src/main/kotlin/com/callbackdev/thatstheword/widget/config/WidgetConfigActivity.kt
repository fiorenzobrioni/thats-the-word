package com.callbackdev.thatstheword.widget.config

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.callbackdev.thatstheword.core.data.SettingsRepository
import com.callbackdev.thatstheword.core.designsystem.theme.ThatsTheWordTheme
import com.callbackdev.thatstheword.core.model.ThemeMode
import com.callbackdev.thatstheword.core.model.WidgetLook
import com.callbackdev.thatstheword.widget.CardKind
import com.callbackdev.thatstheword.widget.HomeCards
import com.callbackdev.thatstheword.widget.WidgetLookStore
import com.callbackdev.thatstheword.widget.WidgetModel
import com.callbackdev.thatstheword.widget.WidgetModelLoader
import com.callbackdev.thatstheword.widget.WidgetSamples
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * The launcher's door into one card's settings (`android:configure`, reconfigurable and optional:
 * a card is placed at once with the defaults, and a long press opens this). It wears the game's
 * own appearance: it is part of the game.
 */
@AndroidEntryPoint
class WidgetConfigActivity : ComponentActivity() {
    @Inject lateinit var settingsRepository: SettingsRepository

    @Inject lateinit var looks: WidgetLookStore

    @Inject lateinit var loader: WidgetModelLoader

    private var appWidgetId: Int? = null

    /** Whether this visit changed the card: one that changed nothing has nothing to settle. */
    private var changed = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        changed = savedInstanceState?.getBoolean(STATE_CHANGED) ?: false
        val appWidgetId = configTarget(applicationContext, intent)
        this.appWidgetId = appWidgetId
        if (appWidgetId == null) {
            finish()
            return
        }
        // The host expects this result whether or not anything changes.
        setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))
        val placed = placedWidgetSize(applicationContext, appWidgetId)
        val kind = HomeCards.kindOf(applicationContext, appWidgetId) ?: CardKind.TODAY

        setContent {
            val settings by settingsRepository.settings.collectAsStateWithLifecycle(initialValue = null)
            var look by remember { mutableStateOf<WidgetLook?>(null) }
            var model by remember { mutableStateOf<WidgetModel?>(null) }
            LaunchedEffect(appWidgetId) { look = looks.lookFor(appWidgetId) }
            // The card's day, read once the look is: the notebook card's word is its language's, so
            // its preview is read again as the language changes, with the look chosen here rather
            // than the one still on its way to the store.
            val lookRead = look != null
            val wordLanguage = look?.wordLanguage.takeIf { kind == CardKind.NOTEBOOK }
            LaunchedEffect(lookRead, wordLanguage) {
                val shown = look ?: return@LaunchedEffect
                // The games could not be read: the sample day still shows what a choice does.
                model = runCatching { loader.load(appWidgetId, kind, shown) }.getOrNull()
                    ?: when (kind) {
                        CardKind.NOTEBOOK -> WidgetSamples.notebookModel(applicationContext)
                        CardKind.TODAY -> WidgetSamples.model()
                    }
            }

            fun save(next: WidgetLook) {
                look = next
                changed = true
                // By the process, not in this page's scope, which ends with the page: a choice made
                // as the player leaves is saved and redrawn all the same.
                HomeCards.applyLook(applicationContext, appWidgetId, next)
            }

            val current = settings ?: return@setContent
            ThatsTheWordTheme(
                darkTheme = when (current.themeMode) {
                    ThemeMode.LIGHT -> false
                    ThemeMode.DARK -> true
                    ThemeMode.SYSTEM -> isSystemInDarkTheme()
                },
                dynamicColor = current.wallpaperColors,
                palette = current.palette,
                font = current.font,
                reducedMotion = current.reducedMotion,
            ) {
                // Until the stored look is read, nothing: a page of defaults about to change would
                // show the player their choices in the wrong place.
                val chosen = look ?: return@ThatsTheWordTheme
                WidgetConfigScreen(
                    kind = kind,
                    gameLanguage = current.gameLanguage,
                    look = chosen,
                    preview = model,
                    placed = placed,
                    onLook = ::save,
                    onOpacityDrag = { look = chosen.copy(opacityPct = it) },
                    onOpacityDone = { look?.let(::save) },
                    onDone = ::finish,
                    palette = current.palette,
                    wallpaperColors = current.wallpaperColors,
                )
            }
        }
    }

    /**
     * The player is leaving, by «Done», back or the home gesture: the card is redrawn once more, so
     * the home screen shows what this page showed last even if a choice's own redraw did not get
     * through. Here and not at `onStop`, which comes after the home screen is already drawn. Not for
     * a rotation, which leaves nothing.
     */
    override fun onPause() {
        super.onPause()
        val id = appWidgetId ?: return
        if (changed && !isChangingConfigurations) {
            changed = false
            HomeCards.settle(applicationContext, id)
        }
    }

    /** A rotation builds the page again: what it changed before is still to settle. */
    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(STATE_CHANGED, changed)
    }

    private companion object {
        const val STATE_CHANGED = "changed"
    }
}

/**
 * The card a configure request names, when it is one of the game's placed cards. The page is
 * exported, because the launcher opens it, so any app could open it with any id: one that is not
 * the game's card on a home screen gets nothing, rather than a page drawn from the player's games
 * that would write a look for a card that does not exist.
 */
internal fun configTarget(context: Context, intent: Intent?): Int? {
    val appWidgetId = intent?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        ?: AppWidgetManager.INVALID_APPWIDGET_ID
    if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return null
    return appWidgetId.takeIf { HomeCards.isCard(context, it) }
}
