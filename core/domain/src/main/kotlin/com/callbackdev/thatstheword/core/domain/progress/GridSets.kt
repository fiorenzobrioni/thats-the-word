package com.callbackdev.thatstheword.core.domain.progress

import com.callbackdev.thatstheword.core.model.GameState

/**
 * The sets of Several grids among the games (PLANNING.md §4.14), counted whole: a set is played once
 * every grid is over, won when every grid was found, and its distribution is the attempts the set
 * took, the word that found its last grid.
 */
object GridSets {
    /** One set from its grids' records, in their order. */
    data class Played(val id: Long, val grids: List<GameRecord>) {
        val found: Int get() = grids.count { it.state == GameState.WON }

        val won: Boolean get() = found == grids.size

        val over: Boolean get() = grids.all { it.state.finished }

        /** The words typed: the grid that took them all. */
        val attemptsUsed: Int get() = grids.maxOf { it.attemptsUsed }
    }

    /** The sets in [records], each with its grids, in the order they were started. */
    fun of(records: List<GameRecord>): List<Played> = records
        .filter { it.grids != null && !it.practice }
        .groupBy { checkNotNull(it.grids) }
        .map { (id, grids) -> Played(id, grids) }

    /** The ids of the sets whose every grid was found. */
    fun won(records: List<GameRecord>): Set<Long> = of(records).filter { it.over && it.won }.mapTo(HashSet()) { it.id }

    /** A language's sets of one kind as the progress page counts them: those over, by the attempts they took. */
    fun progress(records: List<GameRecord>): ModeProgress {
        val over = of(records).filter { it.over }
        val won = over.filter { it.won }
        val latest = over.lastOrNull()
        return ModeProgress(
            statistics = Statistics(
                played = over.size,
                won = won.size,
                distribution = won.groupingBy { it.attemptsUsed }.eachCount().toSortedMap(),
                withHints = 0,
                withHard = 0,
            ),
            latestWon = latest?.won,
            latestAttempts = latest?.attemptsUsed,
        )
    }
}
