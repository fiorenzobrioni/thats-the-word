package com.callbackdev.thatstheword.core.designsystem

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.callbackdev.thatstheword.core.designsystem.components.smallGrid
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test

/**
 * The small grids of free play's letters (PLANNING.md §7.14): one square for the four, in whole
 * pixels, so a grid is as wide as its word and the widest fits its cell on the narrowest phone.
 */
class LettersChoiceTest {
    private val densities = listOf(1f, 1.5f, 2f, 2.625f, 3f, 3.5f, 4f)

    @Test
    fun `the widest grid fits its room, at every density and on every phone`() {
        for (density in densities) {
            with(Density(density)) {
                // The room a cell leaves its grid, from the narrowest phone to an open foldable.
                for (room in 40..160) {
                    val small = smallGrid(room.dp.roundToPx(), widest = 7)
                    assertWithMessage(
                        "density $density, room $room dp",
                    ).that(small.side(7)).isAtMost(room.dp.roundToPx())
                    assertThat(small.square).isAtLeast(3.dp.roundToPx())
                    assertThat(small.square).isAtMost(6.dp.roundToPx())
                    assertThat(small.gap).isAtLeast(1)
                    // The gap is the lesser thing: a grid reads as squares, not as a mesh.
                    assertThat(small.gap).isLessThan(small.square)
                }
            }
        }
    }

    @Test
    fun `a grid is as wide as its word, and the shortest word's is a row taller`() {
        with(Density(3f)) {
            val small = smallGrid(44.dp.roundToPx(), widest = 7)
            val widths = (4..7).map { small.side(it) }
            assertThat(widths).isInStrictOrder()
            // The same step from each length to the next: one square and one gap.
            assertThat(widths.zipWithNext { a, b -> b - a }.distinct()).containsExactly(small.square + small.gap)
            assertThat(small.side(7) - small.side(6)).isEqualTo(small.square + small.gap)
        }
    }

    @Test
    fun `on the narrowest phone the squares are still squares, and never larger than they need be`() {
        // 320 dp, the page's margins and the row's, four cells and their gaps: 44 dp for seven squares.
        with(Density(2f)) {
            val small = smallGrid(44.dp.roundToPx(), widest = 7)
            assertThat(small.square).isAtLeast(4.dp.roundToPx())
        }
        // Where there is room to spare, the square stops at its largest: the grids stay small.
        with(Density(3f)) {
            assertThat(smallGrid(400.dp.roundToPx(), widest = 7).square).isEqualTo(6.dp.roundToPx())
        }
        // And where there is none, at its smallest: drawn, if cut, never nothing.
        with(Density(1f)) {
            assertThat(smallGrid(4, widest = 7).square).isEqualTo(3)
        }
    }
}
