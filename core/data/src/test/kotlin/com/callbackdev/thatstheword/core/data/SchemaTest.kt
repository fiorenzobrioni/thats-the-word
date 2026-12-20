package com.callbackdev.thatstheword.core.data

import androidx.room.testing.MigrationTestHelper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.callbackdev.thatstheword.core.data.db.ThatsTheWordDatabase
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The database is a contract (PLANNING.md §5): the schema committed in `core/data/schemas/` is the
 * one the code opens. Every migration adds its test here, and the upgrade from the first release's
 * schema (version 1) is tested from it.
 */
@RunWith(AndroidJUnit4::class)
class SchemaTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), ThatsTheWordDatabase::class.java)

    @Test
    fun `the last schema is the code's`() {
        helper.createDatabase(NAME, 6).close()
        helper.runMigrationsAndValidate(NAME, 6, true).close()
    }

    @Test
    fun `from the second schema, every game kept is no Bridge's`() {
        helper.createDatabase(NAME, 2).use { db ->
            db.execSQL(
                "INSERT INTO games (language, mode, daily_date, level, solution, length, attempts, hard, " +
                    "ui_language, status, started_at, started_on, finished_at, practice) VALUES ('it', 'free', " +
                    "NULL, 0, 'cuore', 5, 6, 0, 'en', 'won', 0, 20410, 1, 0)",
            )
        }
        helper.runMigrationsAndValidate(NAME, 6, true, *ThatsTheWordDatabase.MIGRATIONS).use { db ->
            db.query("SELECT bridge, solution FROM games").use { row ->
                assertThat(row.moveToFirst()).isTrue()
                assertThat(row.isNull(0)).isTrue()
                assertThat(row.getString(1)).isEqualTo("cuore")
            }
        }
    }

    @Test
    fun `from the third schema, every game kept is no ladder's`() {
        helper.createDatabase(NAME, 3).use { db ->
            db.execSQL(
                "INSERT INTO games (language, mode, daily_date, level, solution, length, attempts, hard, " +
                    "ui_language, status, started_at, started_on, finished_at, practice, bridge) VALUES ('es', " +
                    "'bridge', NULL, NULL, 'gato', 4, 6, 0, 'it', 'playing', 0, 20430, NULL, 0, 1)",
            )
        }
        helper.runMigrationsAndValidate(NAME, 6, true, *ThatsTheWordDatabase.MIGRATIONS).use { db ->
            db.query("SELECT ladder, bridge, solution FROM games").use { row ->
                assertThat(row.moveToFirst()).isTrue()
                assertThat(row.isNull(0)).isTrue()
                assertThat(row.getLong(1)).isEqualTo(1)
                assertThat(row.getString(2)).isEqualTo("gato")
            }
        }
    }

    @Test
    fun `from the fourth schema, every game kept is no set of grids'`() {
        helper.createDatabase(NAME, 4).use { db ->
            db.execSQL(
                "INSERT INTO games (language, mode, daily_date, level, solution, length, attempts, hard, " +
                    "ui_language, status, started_at, started_on, finished_at, practice, bridge, ladder) VALUES " +
                    "('en', 'ladder', NULL, 0, 'crane', 5, 18, 0, 'it', 'playing', 0, 20435, NULL, 0, NULL, 1)",
            )
        }
        helper.runMigrationsAndValidate(NAME, 6, true, *ThatsTheWordDatabase.MIGRATIONS).use { db ->
            db.query("SELECT grids, ladder, solution FROM games").use { row ->
                assertThat(row.moveToFirst()).isTrue()
                assertThat(row.isNull(0)).isTrue()
                assertThat(row.getLong(1)).isEqualTo(1)
                assertThat(row.getString(2)).isEqualTo("crane")
            }
        }
    }

    @Test
    fun `from the fifth schema, every word kept is still reviewed, where it was`() {
        helper.createDatabase(NAME, 5).use { db ->
            db.execSQL(
                "INSERT INTO notebook (language, word, first_met, last_met, times_met, solved, missed, " +
                    "with_hints, saved_by_hand, review_step, review_due) VALUES " +
                    "('es', 'arbol', 20400, 20420, 3, 3, 0, 0, 0, 4, 20450)",
            )
        }
        helper.runMigrationsAndValidate(NAME, 6, true, *ThatsTheWordDatabase.MIGRATIONS).use { db ->
            db.query("SELECT learned, review_step, review_due, times_met FROM notebook").use { row ->
                assertThat(row.moveToFirst()).isTrue()
                assertThat(row.getInt(0)).isEqualTo(0)
                assertThat(row.getInt(1)).isEqualTo(4)
                assertThat(row.getLong(2)).isEqualTo(20450)
                assertThat(row.getInt(3)).isEqualTo(3)
            }
        }
    }

    @Test
    fun `from the first schema, the notebook's words come back the day after they were last met`() {
        helper.createDatabase(NAME, 1).use { db ->
            db.execSQL(
                "INSERT INTO notebook (language, word, first_met, last_met, times_met, solved, missed, " +
                    "with_hints, saved_by_hand) VALUES ('it', 'cuore', 20400, 20410, 2, 1, 1, 0, 0)",
            )
            db.execSQL(
                "INSERT INTO games (language, mode, daily_date, level, solution, length, attempts, hard, " +
                    "ui_language, status, started_at, started_on, finished_at, practice) VALUES ('it', 'daily', " +
                    "20410, NULL, 'cuore', 5, 6, 0, 'en', 'won', 0, 20410, 1, 0)",
            )
        }
        helper.runMigrationsAndValidate(NAME, 6, true, *ThatsTheWordDatabase.MIGRATIONS).use { db ->
            db.query("SELECT review_step, review_due, times_met FROM notebook WHERE word = 'cuore'").use { row ->
                assertThat(row.moveToFirst()).isTrue()
                assertThat(row.getInt(0)).isEqualTo(0)
                assertThat(row.getLong(1)).isEqualTo(20411)
                // Nothing else of the word, nor of the games, changes.
                assertThat(row.getInt(2)).isEqualTo(2)
            }
            db.query("SELECT COUNT(*) FROM games").use { row ->
                row.moveToFirst()
                assertThat(row.getInt(0)).isEqualTo(1)
            }
        }
    }

    private companion object {
        const val NAME = "schema-test.db"
    }
}
