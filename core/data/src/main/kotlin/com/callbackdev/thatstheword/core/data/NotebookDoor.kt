package com.callbackdev.thatstheword.core.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.callbackdev.thatstheword.core.model.Language

/**
 * The doors the notebook card opens (PLANNING.md §7.9): a word, in the notebook, and a language's
 * review. Named here, beside [TodayDoor], where the card and the game both see them.
 */
object NotebookDoor {
    /** The language of the word to show in the notebook, its tag ("it"). */
    const val EXTRA_NOTEBOOK_LANGUAGE: String = "com.callbackdev.thatstheword.extra.NOTEBOOK_LANGUAGE"

    /** The word to show, as it is written (*città*): what the notebook's search reads. */
    const val EXTRA_NOTEBOOK_WORD: String = "com.callbackdev.thatstheword.extra.NOTEBOOK_WORD"

    /** The language whose review to open, its tag. */
    const val EXTRA_REVIEW_LANGUAGE: String = "com.callbackdev.thatstheword.extra.REVIEW_LANGUAGE"

    /** What a door asks for. */
    sealed interface Request {
        data class Word(val language: Language, val written: String) : Request

        data class Review(val language: Language) : Request
    }

    /**
     * The notebook, opened on [written], a word of [language], by the launcher's own intent (a
     * touch brings back the game's task). Each intent carries its own data, so two doors of one
     * card are two pending intents.
     */
    fun word(context: Context, language: Language, written: String): Intent? = launch(context)
        ?.setData(
            Uri.Builder().scheme(
                "thatstheword",
            ).authority("notebook").appendPath(language.tag).appendPath(written).build(),
        )
        ?.putExtra(EXTRA_NOTEBOOK_LANGUAGE, language.tag)
        ?.putExtra(EXTRA_NOTEBOOK_WORD, written)

    /** [language]'s review of today. */
    fun review(context: Context, language: Language): Intent? = launch(context)
        ?.setData(Uri.Builder().scheme("thatstheword").authority("review").appendPath(language.tag).build())
        ?.putExtra(EXTRA_REVIEW_LANGUAGE, language.tag)

    /** What an intent asks for, if it is one of these. */
    fun requestOf(intent: Intent?): Request? {
        intent ?: return null
        intent.getStringExtra(EXTRA_REVIEW_LANGUAGE)?.let(Language::ofTag)?.let { return Request.Review(it) }
        val language = intent.getStringExtra(EXTRA_NOTEBOOK_LANGUAGE)?.let(Language::ofTag) ?: return null
        val written = intent.getStringExtra(EXTRA_NOTEBOOK_WORD) ?: return null
        return Request.Word(language, written)
    }

    /** Taken once: a page restored, or the same intent seen again, does not open it twice. */
    fun forget(intent: Intent?) {
        intent?.removeExtra(EXTRA_NOTEBOOK_LANGUAGE)
        intent?.removeExtra(EXTRA_NOTEBOOK_WORD)
        intent?.removeExtra(EXTRA_REVIEW_LANGUAGE)
    }

    private fun launch(context: Context): Intent? =
        context.packageManager.getLaunchIntentForPackage(context.packageName)?.setAction(Intent.ACTION_VIEW)
}
