package com.callbackdev.thatstheword.core.data

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ResolveInfo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.thatstheword.core.model.Language
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf

/** The notebook card's doors (PLANNING.md §7.9): what each asks for is read back, once. */
@RunWith(AndroidJUnit4::class)
class NotebookDoorTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    init {
        // The launcher's own intent is the door's base: the test's package has to have one.
        val launcher = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setPackage(context.packageName)
        shadowOf(context.packageManager).addResolveInfoForIntent(
            launcher,
            ResolveInfo().apply {
                activityInfo = ActivityInfo().apply {
                    packageName = context.packageName
                    name = "Main"
                }
            },
        )
    }

    @Test
    fun `a word and a review, each read back, then forgotten`() {
        val word = checkNotNull(NotebookDoor.word(context, Language.ITALIAN, "città"))
        assertThat(NotebookDoor.requestOf(word)).isEqualTo(NotebookDoor.Request.Word(Language.ITALIAN, "città"))
        val review = checkNotNull(NotebookDoor.review(context, Language.SPANISH))
        assertThat(NotebookDoor.requestOf(review)).isEqualTo(NotebookDoor.Request.Review(Language.SPANISH))
        // Two doors, two pending intents: their data differ.
        assertThat(word.data).isNotEqualTo(review.data)
        NotebookDoor.forget(word)
        assertThat(NotebookDoor.requestOf(word)).isNull()
        assertThat(NotebookDoor.requestOf(null)).isNull()
    }
}
