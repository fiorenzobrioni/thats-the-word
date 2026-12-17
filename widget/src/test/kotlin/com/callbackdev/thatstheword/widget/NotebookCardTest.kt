package com.callbackdev.thatstheword.widget

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.WidgetCardColor
import com.callbackdev.thatstheword.core.model.WidgetFinish
import com.callbackdev.thatstheword.core.model.WidgetGround
import com.callbackdev.thatstheword.core.model.WidgetLook
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * «A word from your notebook» (PLANNING.md §7.9): nothing it says is cut, at every grant the
 * launcher can give it (two cells wide and up), in the three languages and at larger text sizes,
 * every line 5% wider than measured; and every form drawn to `build/screenshots`.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rGB-w411dp-h891dp-xhdpi")
class NotebookCardTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val out = File("build/screenshots")

    /** The card's grants: never under two cells wide (`minResizeWidth`). */
    private val grants = Grants.all.filter { it.width.value >= 110f }

    /** A word with a lemma, many translations and a meaning of two lines and more. */
    private fun long() = WidgetSamples.notebookModel(context).let { model ->
        model.copy(
            notebook = model.notebook?.copy(
                language = Language.ITALIAN,
                written = "cantavano",
                lemma = "cantare",
                translations = "to sing, to chant, to crow, to chirp",
                meaning = "To make musical sounds with the voice, especially words with a set tune, " +
                    "alone or with others.",
                due = 12,
            ),
        )
    }

    private fun empty(held: Int, due: Int, heldBack: Int = 0) = WidgetSamples.notebookModel(context).let { model ->
        model.copy(notebook = model.notebook?.copy(written = null, held = held, due = due, heldBack = heldBack))
    }

    /** Every message the card may say in place of a word: empty, all due, the day's review done, nothing. */
    private fun messages() = listOf(empty(0, 0), empty(5, 5), empty(30, 0, heldBack = 10), empty(3, 0))

    private fun assertNothingCut() {
        for (model in listOf(WidgetSamples.notebookModel(context), long())) {
            for (size in grants) {
                val cut = cutTexts(context, size, stretch = 1.05f) { NotebookCardContent(model) }
                assertWithMessage("cut at ${size.width} × ${size.height}").that(cut).isEmpty()
            }
        }
        for (model in messages() + WidgetModel.unavailable(CardKind.NOTEBOOK)) {
            for (size in grants) {
                val cut =
                    cutTexts(context, size, stretch = 1.05f, mayEllipsize = { true }) { NotebookCardContent(model) }
                assertWithMessage("cut at ${size.width} × ${size.height}").that(cut).isEmpty()
            }
        }
    }

    @Test
    fun `in English`() = assertNothingCut()

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xhdpi")
    fun `in Italian`() = assertNothingCut()

    @Test
    @Config(qualifiers = "es-rES-w411dp-h891dp-xhdpi")
    fun `in Spanish`() = assertNothingCut()

    @Test
    @Config(qualifiers = "en-rGB-w411dp-h891dp-xhdpi", fontScale = 2f)
    fun `in English at twice the text size`() = assertNothingCut()

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xhdpi", fontScale = 1.3f)
    fun `in Italian at a larger text size`() = assertNothingCut()

    private fun gallery(name: String) {
        val board = HomeBoard(context)
        listOf(
            Grants.TwoByOne,
            Grants.FourByOne,
            Grants.TwoByTwo,
            Grants.FourByTwo,
            Grants.FourByThree,
        ).forEach { size ->
            board.row(size to renderCard(context, size) { NotebookCardContent(WidgetSamples.notebookModel(context)) })
        }
        listOf(Grants.FourByOne, Grants.FourByTwo).forEach { size ->
            board.row(size to renderCard(context, size) { NotebookCardContent(long()) })
        }
        messages().forEach { model ->
            board.row(Grants.FourByOne to renderCard(context, Grants.FourByOne) { NotebookCardContent(model) })
        }
        board.draw().saveTo(out, name)
    }

    @Test
    fun `every form`() = gallery("widget-notebook")

    @Test
    @Config(qualifiers = "it-rIT-w411dp-h891dp-xhdpi")
    fun `every form, in Italian`() = gallery("widget-notebook-it")

    @Test
    @Config(qualifiers = "es-rES-w411dp-h891dp-xhdpi", fontScale = 2f)
    fun `every form, in Spanish at twice the text size`() = gallery("widget-notebook-es-large-text")

    @Test
    fun `its grounds and finishes`() {
        val board = HomeBoard(context)
        listOf(
            WidgetLook(cardColor = WidgetCardColor.PLUM, finish = WidgetFinish.GLOW),
            WidgetLook(ground = WidgetGround.LIGHT),
            WidgetLook(cardColor = WidgetCardColor.TEAL, finish = WidgetFinish.AURORA),
            WidgetLook(ground = WidgetGround.DARK, finish = WidgetFinish.GLASS),
        ).forEach { look ->
            board.row(
                Grants.FourByTwo to
                    renderCard(context, Grants.FourByTwo) {
                        NotebookCardContent(WidgetSamples.notebookModel(context, look))
                    },
            )
        }
        board.draw().saveTo(out, "widget-notebook-grounds")
    }
}
