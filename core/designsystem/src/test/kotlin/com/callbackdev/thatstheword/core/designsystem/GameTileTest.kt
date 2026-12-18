package com.callbackdev.thatstheword.core.designsystem

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.callbackdev.thatstheword.core.designsystem.components.GameTile
import com.callbackdev.thatstheword.core.designsystem.theme.FeedbackColors
import com.callbackdev.thatstheword.core.designsystem.theme.ThatsTheWordTheme
import com.callbackdev.thatstheword.core.designsystem.theme.dressScheme
import com.callbackdev.thatstheword.core.model.AppPalette
import com.callbackdev.thatstheword.core.model.Mark
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.abs

/**
 * A tile says its mark by colour and by shape (PLANNING.md §7.2), and these read both off the
 * drawing itself: square and raised for the right place, round and raised for elsewhere, sunk and
 * flat for absent, the same square and the same circle at every size and on every screen. The
 * pictures go to `build/screenshots` for a person to look at.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "en-rGB-w411dp-h891dp-xxhdpi")
class GameTileTest {
    @get:Rule val compose = createComposeRule()

    private fun draw(dark: Boolean, reducedMotion: Boolean = false, typedMark: () -> Mark? = { null }) {
        compose.setContent {
            ThatsTheWordTheme(darkTheme = dark, palette = AppPalette.VIVID, reducedMotion = reducedMotion) {
                Row(
                    Modifier.background(MaterialTheme.colorScheme.surface).padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    GameTile('P', Mark.RIGHT_PLACE, Modifier.testTag(RIGHT))
                    GameTile('L', Mark.ELSEWHERE, Modifier.testTag(ELSEWHERE))
                    GameTile('T', Mark.ABSENT, Modifier.testTag(ABSENT))
                    GameTile('N', typedMark(), Modifier.testTag(TYPED), revealDelayMillis = REVEAL_DELAY)
                    GameTile(null, null, Modifier.testTag(EMPTY), active = true)
                }
            }
        }
    }

    @Test
    fun `the right place is square, in its ink, on its edge`() {
        draw(dark = false)
        val tile = tile(RIGHT)
        tile.expect("the face", FACE, FeedbackColors.RightPlace)
        tile.expect("inside the corner, which a round tile cuts", CORNER, FeedbackColors.RightPlace)
        tile.expect("the edge at its foot", FOOT, FeedbackColors.RightPlaceLip)
        // No rim on a light page: the ink blue stands out by itself.
        tile.expect("its top edge", TOP, FeedbackColors.RightPlace)
        compose.onNodeWithText("P").assertIsDisplayed()
        save("tiles")
    }

    @Test
    fun `elsewhere is round, in amber, on its edge`() {
        draw(dark = false)
        val tile = tile(ELSEWHERE)
        tile.expect("the face", FACE, FeedbackColors.Elsewhere)
        tile.expect("the corner, cut away", CORNER, page(dark = false).surface)
        tile.expect("the edge at its foot", FOOT, FeedbackColors.ElsewhereLip)
    }

    @Test
    fun `absent is sunk, on the quietest ground, without an edge`() {
        draw(dark = false)
        val scheme = page(dark = false)
        val tile = tile(ABSENT)
        tile.expect("the face", FACE, scheme.surfaceContainerHighest)
        tile.expect("the foot, with no edge under it", FOOT_INSIDE, scheme.surfaceContainerHighest)
        tile.expect("its top edge, which the smaller tile leaves to the page", TOP_EDGE, scheme.surface)
    }

    @Test
    fun `a letter typed stands raised, and an empty tile is flat`() {
        draw(dark = false)
        val scheme = page(dark = false)
        tile(TYPED).expect("the face", FACE, scheme.surfaceContainerHigh)
        tile(TYPED).expect("the edge at its foot", FOOT, scheme.outline)
        tile(EMPTY).expect("the ground", CENTRE, scheme.surfaceContainerLow)
        // The next empty tile takes the typed tile's frame, so the eye finds its place.
        tile(EMPTY).expect("the frame", TOP, scheme.outline)
    }

    @Test
    fun `on a dark page the right place carries its rim`() {
        draw(dark = true)
        val tile = tile(RIGHT)
        tile.expect("the face", FACE, FeedbackColors.RightPlace)
        tile.expect("its top edge", TOP, FeedbackColors.RightPlaceRim)
        tile(ABSENT).expect("an absent tile's face", FACE, page(dark = true).surfaceContainerHighest)
        save("tiles-dark")
    }

    @Test
    fun `a mark arrives after its delay, and the tile waits for it as it was typed`() {
        var mark by mutableStateOf<Mark?>(null)
        draw(dark = false, typedMark = { mark })
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        mark = Mark.RIGHT_PLACE
        compose.mainClock.advanceTimeBy(REVEAL_DELAY / 2)
        tile(TYPED).expect("the face, before its turn", FACE, page(dark = false).surfaceContainerHigh)
        compose.mainClock.advanceTimeBy(SETTLED)
        tile(TYPED).expect("the face, revealed", FACE, FeedbackColors.RightPlace)
        tile(TYPED).expect("the edge at its foot", FOOT, FeedbackColors.RightPlaceLip)
    }

    @Test
    fun `under reduced motion the mark is the same, a moment later`() {
        var mark by mutableStateOf<Mark?>(null)
        draw(dark = false, reducedMotion = true, typedMark = { mark })
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        mark = Mark.ELSEWHERE
        compose.mainClock.advanceTimeBy(REVEAL_DELAY / 2)
        tile(TYPED).expect("the face, before its turn", FACE, page(dark = false).surfaceContainerHigh)
        compose.mainClock.advanceTimeBy(SETTLED)
        tile(TYPED).expect("the face", FACE, FeedbackColors.Elsewhere)
        tile(TYPED).expect("the corner, cut away", CORNER, page(dark = false).surface)
    }

    @Test
    fun `a tile is the same square and the same circle at every size and on every screen`() {
        // The corner is a share of the side (22% and 50%), never a length: a length is right at
        // one size on one screen, and a rounder square or a squarer circle everywhere else.
        compose.setContent {
            ThatsTheWordTheme(darkTheme = false, palette = AppPalette.VIVID) {
                Column(
                    Modifier.background(MaterialTheme.colorScheme.surface).padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // A size a row: three tiles of the largest fit the screen at the densest.
                    DENSITIES.forEach { density ->
                        CompositionLocalProvider(LocalDensity provides Density(density)) {
                            SIZES.forEach { size ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    GameTile(
                                        'A',
                                        Mark.RIGHT_PLACE,
                                        Modifier.testTag(tag(RIGHT, density, size)),
                                        size.dp,
                                    )
                                    GameTile(
                                        'B',
                                        Mark.ELSEWHERE,
                                        Modifier.testTag(tag(ELSEWHERE, density, size)),
                                        size.dp,
                                    )
                                    GameTile('C', null, Modifier.testTag(tag(TYPED, density, size)), size.dp)
                                }
                            }
                        }
                    }
                }
            }
        }
        val surface = page(dark = false).surface
        for (density in DENSITIES) {
            for (size in SIZES) {
                val where = "$size dp at density $density"
                val round = tile(tag(ELSEWHERE, density, size))
                round.expect("a circle's inside, $where", onDiagonal(ROUND, inside = true), FeedbackColors.Elsewhere)
                round.expect("a circle's outside, $where", onDiagonal(ROUND, inside = false), surface)
                val square = tile(tag(RIGHT, density, size))
                square.expect(
                    "a square's corner, inside, $where",
                    onDiagonal(SQUARE, inside = true),
                    FeedbackColors.RightPlace,
                )
                square.expect("a square's corner, outside, $where", onDiagonal(SQUARE, inside = false), surface)
                // A letter typed is the same square as the mark it waits for: its frame's colour
                // inside the corner, the page outside it.
                val typed = tile(tag(TYPED, density, size))
                typed.expect("a typed tile's corner, outside, $where", onDiagonal(SQUARE, inside = false), surface)
            }
        }
        save("tiles-sizes")
    }

    private fun page(dark: Boolean): ColorScheme = dressScheme(AppPalette.VIVID, dark)

    private fun tile(tag: String): Bitmap = compose.onNodeWithTag(tag).captureToImage().asAndroidBitmap()

    /** The pixel at [at], a share of the tile's side across and down, is [colour], give or take the rounding. */
    private fun Bitmap.expect(what: String, at: Pair<Float, Float>, colour: Color) {
        val pixel = getPixel((width * at.first).toInt(), (height * at.second).toInt())
        val wanted = colour.toArgb()
        val far = listOf(16, 8, 0).maxOf { abs((pixel shr it and 0xFF) - (wanted shr it and 0xFF)) }
        assertWithMessage("$what is #%06X, and #%06X was drawn".format(wanted and 0xFFFFFF, pixel and 0xFFFFFF))
            .that(far)
            .isAtMost(2)
    }

    /**
     * A place on the tile's diagonal, near its top left corner: a little inside the arc a corner
     * of [percent] of the side draws there, or a little outside it.
     */
    private fun onDiagonal(percent: Float, inside: Boolean): Pair<Float, Float> {
        val radius = percent / 100f
        val fromCentre = radius + if (inside) -ARC_MARGIN else ARC_MARGIN
        val at = radius - fromCentre * DIAGONAL
        return at to at
    }

    private fun save(name: String) {
        runCatching {
            val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
            val dir = File("build/screenshots").apply { mkdirs() }
            File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    private companion object {
        const val RIGHT = "right"
        const val ELSEWHERE = "elsewhere"
        const val ABSENT = "absent"
        const val TYPED = "typed"
        const val EMPTY = "empty"

        const val REVEAL_DELAY = 400L
        const val SETTLED = 5_000L

        // Places on a tile, as shares of its side: above the letter, inside the square's corner
        // and outside the circle's, on the edge under the face, and on the outline.
        val FACE = 0.5f to 0.14f
        val CENTRE = 0.5f to 0.5f
        val CORNER = 0.12f to 0.12f
        val FOOT = 0.5f to 0.975f
        val FOOT_INSIDE = 0.5f to 0.95f
        val TOP = 0.5f to 0.012f
        val TOP_EDGE = 0.5f to 0.006f

        // The corners the plan gives a tile (PLANNING.md §7.2), as shares of its side; how far
        // from an arc a pixel is read, clear of its soft edge; and a diagonal's cosine.
        const val SQUARE = 22f
        const val ROUND = 50f
        const val ARC_MARGIN = 0.035f
        const val DIAGONAL = 0.7071f

        // A small phone's screen, a common one's and a dense one's; a small tile, the grid's
        // usual one and its largest.
        val DENSITIES = listOf(1.5f, 2.625f, 3.5f)
        val SIZES = listOf(44, 56, 72)

        fun tag(what: String, density: Float, size: Int) = "$what-$density-$size"
    }
}
