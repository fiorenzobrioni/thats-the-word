package com.callbackdev.thatstheword.core.domain.progress

import com.callbackdev.thatstheword.core.domain.game.LadderPlay
import com.callbackdev.thatstheword.core.model.GameState

/**
 * The ladders among the games (PLANNING.md §4.13), counted whole: a ladder is played once it is
 * over, won when it reached the top, and its distribution is the rungs it climbed (0 to
 * [LadderPlay.RUNGS]), where a word's is the attempts it took.
 */
object Ladders {
    /** One ladder from its rungs' records, in the order they were started. */
    data class Ladder(val id: Long, val rungs: List<GameRecord>) {
        val climbed: Int get() = rungs.count { it.state == GameState.WON }

        val top: Boolean get() = climbed == LadderPlay.RUNGS

        val hints: Int get() = rungs.sumOf { it.hints }

        /** Over: the top reached, a rung lost or left, or the pool emptied on a word found. */
        val over: Boolean
            get() {
                val last = rungs.last()
                val poolLeft = last.attempts - last.attemptsUsed
                return when (last.state) {
                    GameState.PLAYING -> false
                    GameState.LOST -> true
                    GameState.WON -> rungs.size >= LadderPlay.RUNGS || poolLeft < 1
                }
            }
    }

    /** The ladders in [records], each with its rungs, in the order they were started. */
    fun of(records: List<GameRecord>): List<Ladder> = records
        .filter { it.ladder != null && !it.practice }
        .groupBy { checkNotNull(it.ladder) }
        .map { (id, rungs) -> Ladder(id, rungs) }

    /** The ids of the ladders that reached the top. */
    fun top(records: List<GameRecord>): Set<Long> = of(records).filter { it.top }.mapTo(HashSet()) { it.id }

    /** A language's ladders as the progress page counts them: those over, by the rungs they climbed. */
    fun progress(records: List<GameRecord>): ModeProgress {
        val over = of(records).filter { it.over }
        val latest = over.lastOrNull()
        return ModeProgress(
            statistics = Statistics(
                played = over.size,
                won = over.count { it.top },
                distribution = over.groupingBy { it.climbed }.eachCount().toSortedMap(),
                withHints = over.count { it.hints > 0 },
                withHard = 0,
            ),
            latestWon = latest?.top,
            latestAttempts = latest?.climbed,
        )
    }
}
