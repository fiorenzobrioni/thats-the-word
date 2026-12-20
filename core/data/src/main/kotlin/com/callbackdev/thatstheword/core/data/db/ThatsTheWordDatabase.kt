package com.callbackdev.thatstheword.core.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * The player's games, their moves, the notebook and the milestones (PLANNING.md §5), in
 * `thatstheword.db`. A contract: the schema is exported to `core/data/schemas/` and committed,
 * every migration has its test, and the database is never dropped to make a migration fit.
 */
@Database(
    entities = [
        GameEntity::class,
        GuessEntity::class,
        HintEntity::class,
        NotebookEntity::class,
        MilestoneEntity::class,
    ],
    version = 6,
    exportSchema = true,
)
abstract class ThatsTheWordDatabase : RoomDatabase() {
    abstract fun games(): GameDao

    abstract fun notebook(): NotebookDao

    companion object {
        const val NAME = "thatstheword.db"

        /** Every migration, in order: the builder takes them all, and the schema test runs each. */
        val MIGRATIONS: Array<Migration> = arrayOf(
            Migration1To2,
            Migration2To3,
            Migration3To4,
            Migration4To5,
            Migration5To6,
        )
    }
}

/**
 * Version 2 (Phase 10b): the notebook's review (PLANNING.md §4.11), its interval and the date each
 * word comes back. A word kept before it comes back the day after it was last met, at the first
 * interval; the day's limit spreads those already overdue over the days that follow.
 */
internal object Migration1To2 : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE notebook ADD COLUMN review_step INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE notebook ADD COLUMN review_due INTEGER NOT NULL DEFAULT 0")
        db.execSQL("UPDATE notebook SET review_due = last_met + 1")
    }
}

/**
 * Version 3 (Phase 10c): a Bridge's grids (PLANNING.md §4.12), each a game of its own, held together
 * by the id of their first; every game kept before is no Bridge's.
 */
internal object Migration2To3 : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE games ADD COLUMN bridge INTEGER")
    }
}

/**
 * Version 4 (Phase 11): a Ladder's rungs (PLANNING.md §4.13), each a game of its own, held together
 * by the id of their first; every game kept before is no ladder's.
 */
internal object Migration3To4 : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE games ADD COLUMN ladder INTEGER")
    }
}

/**
 * Version 5 (Phase 12): a set of Several grids (PLANNING.md §4.14), each grid a game of its own, held
 * together by the id of their first; every game kept before is no set's.
 */
internal object Migration4To5 : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE games ADD COLUMN grids INTEGER")
    }
}

/**
 * Version 6 (Phase 14): a word learned, out of the review (PLANNING.md §4.11, Open 43 (b)); every word
 * kept before is still reviewed, at the interval it was.
 */
internal object Migration5To6 : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE notebook ADD COLUMN learned INTEGER NOT NULL DEFAULT 0")
    }
}
