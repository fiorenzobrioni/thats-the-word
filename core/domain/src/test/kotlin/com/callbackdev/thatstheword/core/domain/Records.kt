package com.callbackdev.thatstheword.core.domain

import com.callbackdev.thatstheword.core.domain.progress.GameRecord
import com.callbackdev.thatstheword.core.model.GameMode
import com.callbackdev.thatstheword.core.model.GameState
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.Level
import java.time.LocalDate

/** A daily's record for a test: started on its own date unless [startedOn] says otherwise. */
fun daily(
    date: LocalDate,
    state: GameState = GameState.WON,
    language: Language = Language.ITALIAN,
    interfaceLanguage: Language = Language.ITALIAN,
    startedOn: LocalDate = date,
    attemptsUsed: Int = 4,
    hints: Int = 0,
    hard: Boolean = false,
    practice: Boolean = false,
) = GameRecord(
    language = language,
    interfaceLanguage = interfaceLanguage,
    mode = GameMode.Daily(date, 1),
    solution = word("cuore", Language.ITALIAN),
    state = state,
    attemptsUsed = if (state == GameState.LOST) 6 else attemptsUsed,
    attempts = 6,
    hints = hints,
    hard = hard,
    startedOn = startedOn,
    practice = practice,
)

fun free(
    state: GameState = GameState.WON,
    language: Language = Language.ITALIAN,
    interfaceLanguage: Language = Language.ITALIAN,
    attemptsUsed: Int = 3,
    solution: String = "cuore",
    attempts: Int = 6,
) = GameRecord(
    language = language,
    interfaceLanguage = interfaceLanguage,
    mode = GameMode.Free(Level.BASE),
    solution = word(solution, Language.ITALIAN),
    state = state,
    attemptsUsed = attemptsUsed,
    attempts = attempts,
    hints = 0,
    hard = false,
    startedOn = LocalDate.of(2026, 12, 1),
)

val DAY: LocalDate = LocalDate.of(2026, 12, 10)

/** A Translate word's record (PLANNING.md §4.10): four attempts, an Italian word for an English player. */
fun translate(state: GameState = GameState.WON, language: Language = Language.ITALIAN, attemptsUsed: Int = 2) =
    GameRecord(
        language = language,
        interfaceLanguage = Language.ENGLISH,
        mode = GameMode.Translate(Level.BASE),
        solution = word("cuore", Language.ITALIAN),
        state = state,
        attemptsUsed = if (state == GameState.LOST) 4 else attemptsUsed,
        attempts = 4,
        hints = 0,
        hard = false,
        startedOn = LocalDate.of(2026, 12, 2),
    )

/**
 * A ladder's rungs' records (PLANNING.md §4.13), one per entry of [used]: the attempts each took,
 * a null for a rung lost (on all it had); the first rung's id is [id], each on what the last left.
 */
fun ladder(
    id: Long,
    vararg used: Int?,
    language: Language = Language.ITALIAN,
    interfaceLanguage: Language = Language.ITALIAN,
    hints: Int = 0,
    playing: Boolean = false,
): List<GameRecord> {
    var pool = 18
    return used.mapIndexed { i, attempts ->
        val last = i == used.lastIndex
        val state = when {
            last && playing -> GameState.PLAYING
            attempts == null -> GameState.LOST
            else -> GameState.WON
        }
        val spent = attempts ?: if (state == GameState.LOST) pool else 0
        GameRecord(
            language = language,
            interfaceLanguage = interfaceLanguage,
            mode = GameMode.Ladder(Level.BASE),
            solution = word("cuore", Language.ITALIAN),
            state = state,
            attemptsUsed = spent,
            attempts = pool,
            hints = if (i == 0) hints else 0,
            hard = false,
            startedOn = LocalDate.of(2026, 12, 3),
            ladder = id,
        ).also { pool -= spent }
    }
}

/**
 * A set of grids' records (PLANNING.md §4.14), one per entry of [foundOn]: the attempt each grid
 * was found on, a null for one not found; the set's id is [id], on seven attempts for two grids and
 * nine for four. Under way when [typed] says fewer words than the set took.
 */
fun grids(
    id: Long,
    vararg foundOn: Int?,
    language: Language = Language.ITALIAN,
    interfaceLanguage: Language = Language.ITALIAN,
    typed: Int? = null,
): List<GameRecord> {
    val attempts = if (foundOn.size == 2) 7 else 9
    val words = typed ?: if (foundOn.all { it != null }) foundOn.maxOf { checkNotNull(it) } else attempts
    return foundOn.map { found ->
        val state = when {
            found != null && found <= words -> GameState.WON
            typed != null && words < attempts -> GameState.PLAYING
            else -> GameState.LOST
        }
        GameRecord(
            language = language,
            interfaceLanguage = interfaceLanguage,
            mode = GameMode.Grids(foundOn.size, Level.BASE),
            solution = word("cuore", Language.ITALIAN),
            state = state,
            attemptsUsed = if (state == GameState.WON) checkNotNull(found) else words,
            attempts = attempts,
            hints = 0,
            hard = false,
            startedOn = LocalDate.of(2026, 12, 4),
            grids = id,
        )
    }
}
