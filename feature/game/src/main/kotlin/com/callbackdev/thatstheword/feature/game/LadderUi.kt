package com.callbackdev.thatstheword.feature.game

import androidx.compose.runtime.Immutable
import com.callbackdev.thatstheword.core.domain.game.Game
import com.callbackdev.thatstheword.core.domain.game.LadderClimb
import com.callbackdev.thatstheword.core.domain.game.LadderPlay
import com.callbackdev.thatstheword.core.model.GameState

/**
 * A Ladder around the rung on screen (PLANNING.md §4.13): which rung it is, how each rung stands
 * (null for one not reached), the attempts the pool still holds, and where the ladder goes once
 * this rung is over.
 *
 * @property climbsOn this rung found, below the top, with an attempt left: the next rung follows.
 * @property over the ladder ends with this rung: the top reached, a rung lost or left, the pool empty.
 */
@Immutable
data class LadderUi(
    val number: Int,
    val steps: List<GameState?>,
    val poolLeft: Int,
    val pool: Int,
    val climbed: Int,
    val climbsOn: Boolean,
    val over: Boolean,
) {
    val top: Boolean get() = climbed == LadderPlay.RUNGS

    companion object {
        /**
         * The ladder of [shown], from its [rungs] in order (each an id and its game, as saved) and
         * [current], the shown rung's game as it stands on screen, a move ahead of the saved one.
         */
        fun of(shown: Long, rungs: List<Pair<Long, Game>>, current: Game): LadderUi? {
            val climb = climbOf(shown, rungs, current) ?: return null
            val number = climb.rungs.size
            return LadderUi(
                number = number,
                steps = List(LadderPlay.RUNGS) { i -> climb.rungs.getOrNull(i)?.state },
                poolLeft = current.attemptsLeft,
                pool = climb.rungs.first().setup.attempts,
                climbed = climb.climbed,
                climbsOn = LadderPlay.climbsOn(current, number),
                over = climb.over,
            )
        }

        /** The rungs up to [shown], its own as [current]: what the end card and the shared result tell. */
        fun climbOf(shown: Long, rungs: List<Pair<Long, Game>>, current: Game): LadderClimb? {
            val at = rungs.indexOfFirst { it.first == shown }
            if (at < 0) return null
            return LadderClimb(rungs.take(at).map { it.second } + current)
        }
    }
}
