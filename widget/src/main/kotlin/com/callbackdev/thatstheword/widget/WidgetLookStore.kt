package com.callbackdev.thatstheword.widget

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.WidgetCardColor
import com.callbackdev.thatstheword.core.model.WidgetFinish
import com.callbackdev.thatstheword.core.model.WidgetGround
import com.callbackdev.thatstheword.core.model.WidgetLook
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The file the cards' looks live in (PLANNING.md §5, `widgets`): outside the backup's allowlist
 * on purpose, because a restore renews the cards' ids and a look kept under an old id would dress
 * nothing, or the wrong card.
 */
internal val Context.widgetLookDataStore by preferencesDataStore(name = WidgetLookStore.FILE_NAME)

/**
 * The looks, keyed by appWidgetId. Presentation only, so it lives with the card and not in
 * `:core:data`; a removed card takes its look with it ([forget]).
 */
@Singleton
class WidgetLookStore internal constructor(private val dataStore: DataStore<Preferences>) {
    @Inject
    constructor(@ApplicationContext context: Context) : this(context.widgetLookDataStore)

    suspend fun lookFor(appWidgetId: Int): WidgetLook {
        val prefs = dataStore.data.first()
        val default = WidgetLook()
        return WidgetLook(
            ground = prefs[groundKey(appWidgetId)]
                ?.let { name -> WidgetGround.entries.firstOrNull { it.name == name } }
                ?: default.ground,
            opacityPct = (prefs[opacityKey(appWidgetId)] ?: default.opacityPct).coerceIn(0, 100),
            cardColor = prefs[colorKey(appWidgetId)]
                ?.let { name -> WidgetCardColor.entries.firstOrNull { it.name == name } }
                ?: default.cardColor,
            finish = prefs[finishKey(appWidgetId)]
                ?.let { name -> WidgetFinish.entries.firstOrNull { it.name == name } }
                ?: default.finish,
            showStreak = prefs[streakKey(appWidgetId)] ?: default.showStreak,
            showDate = prefs[dateKey(appWidgetId)] ?: default.showDate,
            languages = prefs[languagesKey(appWidgetId)]
                ?.split(',')
                ?.mapNotNull { name -> Language.entries.firstOrNull { it.name == name } }
                ?.toSet()
                ?.takeIf { it.isNotEmpty() }
                ?: default.languages,
            wordLanguage = prefs[wordLanguageKey(appWidgetId)]?.let(Language::ofTag),
        )
    }

    suspend fun set(appWidgetId: Int, look: WidgetLook) {
        dataStore.edit { prefs ->
            prefs[groundKey(appWidgetId)] = look.ground.name
            prefs[opacityKey(appWidgetId)] = look.opacityPct.coerceIn(0, 100)
            prefs[colorKey(appWidgetId)] = look.cardColor.name
            prefs[finishKey(appWidgetId)] = look.finish.name
            prefs[streakKey(appWidgetId)] = look.showStreak
            prefs[dateKey(appWidgetId)] = look.showDate
            // In the game's order, and never none: a card always says something.
            prefs[languagesKey(appWidgetId)] = Language.entries
                .filter { it in look.languages }
                .ifEmpty { Language.entries }
                .joinToString(",") { it.name }
            // The game language's, followed: no key at all, so a card reads null.
            val language = look.wordLanguage
            if (language ==
                null
            ) {
                prefs.remove(wordLanguageKey(appWidgetId))
            } else {
                prefs[wordLanguageKey(appWidgetId)] = language.tag
            }
        }
    }

    /** From the receiver's `onDeleted`: a removed card leaves nothing behind. */
    suspend fun forget(appWidgetIds: IntArray) {
        dataStore.edit { prefs ->
            appWidgetIds.forEach { id ->
                prefs.remove(groundKey(id))
                prefs.remove(opacityKey(id))
                prefs.remove(colorKey(id))
                prefs.remove(finishKey(id))
                prefs.remove(streakKey(id))
                prefs.remove(dateKey(id))
                prefs.remove(languagesKey(id))
                prefs.remove(wordLanguageKey(id))
            }
        }
    }

    private fun groundKey(id: Int) = stringPreferencesKey("ground_$id")
    private fun opacityKey(id: Int) = intPreferencesKey("opacity_$id")
    private fun colorKey(id: Int) = stringPreferencesKey("card_color_$id")
    private fun finishKey(id: Int) = stringPreferencesKey("finish_$id")
    private fun streakKey(id: Int) = booleanPreferencesKey("streak_$id")
    private fun dateKey(id: Int) = booleanPreferencesKey("date_$id")
    private fun languagesKey(id: Int) = stringPreferencesKey("languages_$id")
    private fun wordLanguageKey(id: Int) = stringPreferencesKey("word_language_$id")

    companion object {
        const val FILE_NAME: String = "widgets"
    }
}
