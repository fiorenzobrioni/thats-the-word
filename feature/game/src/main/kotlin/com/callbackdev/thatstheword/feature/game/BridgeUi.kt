package com.callbackdev.thatstheword.feature.game

import androidx.compose.runtime.Immutable
import com.callbackdev.thatstheword.core.domain.game.Game
import com.callbackdev.thatstheword.core.model.GameState
import com.callbackdev.thatstheword.core.model.Language

/** One grid of a Bridge, as the switcher above the grid shows it. */
@Immutable
data class BridgeGridUi(val id: Long, val language: Language, val state: GameState)

/** A word of another grid, once that grid is over: shown above this one, in its language (PLANNING.md §4.12). */
@Immutable
data class BridgeWordUi(val language: Language, val written: String, val found: Boolean)

/**
 * A Bridge around the grid on screen (PLANNING.md §4.12): its grids, the one shown, the other grids'
 * words already over, and how many are found. Its meanings are said once every grid is over.
 */
@Immutable
data class BridgeUi(val shown: Long, val grids: List<BridgeGridUi>, val words: List<BridgeWordUi>) {
    val found: Int get() = grids.count { it.state == GameState.WON }

    val allOver: Boolean get() = grids.all { it.state.finished }

    /** The next grid still to play after the one shown, in the grids' order, coming round; null when none. */
    val nextGrid: Long?
        get() {
            val at = grids.indexOfFirst { it.id == shown }
            return (1 until grids.size).map { grids[(at + it) % grids.size] }
                .firstOrNull { !it.state.finished }?.id
        }

    companion object {
        /**
         * The Bridge of [shown], from its [grids], each a grid's id and its game in the order played
         * left to right; [written] gives a finished grid's word as written (*tío*).
         */
        fun of(shown: Long, grids: List<Pair<Long, Game>>, written: (Game) -> String): BridgeUi = BridgeUi(
            shown = shown,
            grids = grids.map { (id, game) -> BridgeGridUi(id, game.setup.language, game.state) },
            words = grids.filter { (id, game) -> id != shown && game.state.finished }
                .map { (_, game) -> BridgeWordUi(game.setup.language, written(game), game.state == GameState.WON) },
        )
    }
}
