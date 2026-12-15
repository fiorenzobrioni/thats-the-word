package com.callbackdev.thatstheword.core.data

import com.callbackdev.thatstheword.core.data.GameRepository.Companion.MODE_BRIDGE
import com.callbackdev.thatstheword.core.data.GameRepository.Companion.MODE_DAILY
import com.callbackdev.thatstheword.core.data.GameRepository.Companion.MODE_FOUR_GRIDS
import com.callbackdev.thatstheword.core.data.GameRepository.Companion.MODE_FREE
import com.callbackdev.thatstheword.core.data.GameRepository.Companion.MODE_GUIDED
import com.callbackdev.thatstheword.core.data.GameRepository.Companion.MODE_LADDER
import com.callbackdev.thatstheword.core.data.GameRepository.Companion.MODE_REVIEW
import com.callbackdev.thatstheword.core.data.GameRepository.Companion.MODE_TRANSLATE
import com.callbackdev.thatstheword.core.data.GameRepository.Companion.MODE_TWO_GRIDS
import com.callbackdev.thatstheword.core.data.GameRepository.Companion.languageOf
import com.callbackdev.thatstheword.core.data.GameRepository.Companion.parseStored
import com.callbackdev.thatstheword.core.data.GameRepository.Companion.stateOf
import com.callbackdev.thatstheword.core.data.db.GameEntity
import com.callbackdev.thatstheword.core.data.db.GameSummary
import com.callbackdev.thatstheword.core.domain.daily.DailyCalendar
import com.callbackdev.thatstheword.core.domain.progress.GameRecord
import com.callbackdev.thatstheword.core.domain.words.Alphabet
import com.callbackdev.thatstheword.core.model.GameMode
import com.callbackdev.thatstheword.core.model.Level
import java.time.Clock
import java.time.LocalDate

/** A row of the games table as the progress reads it (PLANNING.md §4.8), without its moves. */
internal fun recordOf(summary: GameSummary, clock: Clock): GameRecord {
    val entity = summary.game
    val language = languageOf(entity.language)
    return GameRecord(
        language = language,
        interfaceLanguage = languageOf(entity.uiLanguage),
        mode = modeOf(entity, clock),
        solution = Alphabet.of(language).parseStored(entity.solution),
        state = stateOf(entity.status),
        attemptsUsed = summary.guessCount + summary.hintCount,
        attempts = entity.attempts,
        hints = summary.hintCount,
        hard = entity.hard,
        startedOn = LocalDate.ofEpochDay(entity.startedOn),
        practice = entity.practice > 0,
        bridge = entity.bridge,
        ladder = entity.ladder,
        grids = entity.grids,
    )
}

internal fun modeOf(entity: GameEntity, clock: Clock): GameMode = when (entity.mode) {
    MODE_DAILY -> {
        val date = LocalDate.ofEpochDay(checkNotNull(entity.dailyDate) { "a daily without its date" })
        GameMode.Daily(date, DailyCalendar(clock).number(date))
    }

    MODE_FREE -> GameMode.Free(Level.ofCode(checkNotNull(entity.level) { "free play without its level" }))

    MODE_GUIDED -> GameMode.Guided

    MODE_REVIEW -> GameMode.Review

    MODE_BRIDGE -> GameMode.Bridge

    MODE_TRANSLATE -> GameMode.Translate(Level.ofCode(checkNotNull(entity.level) { "Translate without its level" }))

    MODE_LADDER -> GameMode.Ladder(Level.ofCode(checkNotNull(entity.level) { "A ladder without its level" }))

    MODE_TWO_GRIDS, MODE_FOUR_GRIDS -> GameMode.Grids(
        if (entity.mode == MODE_TWO_GRIDS) GameMode.Grids.TWO else GameMode.Grids.FOUR,
        Level.ofCode(checkNotNull(entity.level) { "A set of grids without its level" }),
    )

    else -> error("no mode is called ${entity.mode}")
}

/** The level a game was drawn at: free play's, Translate's, a ladder's and a set of grids'; none for the others. */
internal fun levelOf(mode: GameMode): Level? = when (mode) {
    is GameMode.Free -> mode.level
    is GameMode.Translate -> mode.level
    is GameMode.Ladder -> mode.level
    is GameMode.Grids -> mode.level
    else -> null
}

/**
 * A ladder's rung's row given (PLANNING.md §4.13), as the games table keeps it: the solution of the
 * rung before it in its ladder, among [games]; null for a first rung and for any other game.
 */
internal fun givenOf(entity: GameEntity, games: List<GameEntity>): String? {
    val ladder = entity.ladder ?: return null
    if (ladder == entity.id) return null
    return games.filter { it.ladder == ladder && it.id < entity.id }.maxByOrNull { it.id }?.solution
}

/** The games table's name of [mode]: each kind of game its own, a set of two grids and one of four apart. */
internal fun modeNameOf(mode: GameMode): String = when (mode) {
    is GameMode.Daily -> MODE_DAILY
    is GameMode.Free -> MODE_FREE
    GameMode.Guided -> MODE_GUIDED
    is GameMode.Translate -> MODE_TRANSLATE
    GameMode.Review -> MODE_REVIEW
    GameMode.Bridge -> MODE_BRIDGE
    is GameMode.Ladder -> MODE_LADDER
    is GameMode.Grids -> if (mode.count == GameMode.Grids.TWO) MODE_TWO_GRIDS else MODE_FOUR_GRIDS
}
