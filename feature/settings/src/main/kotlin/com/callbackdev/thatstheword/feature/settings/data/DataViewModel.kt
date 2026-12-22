package com.callbackdev.thatstheword.feature.settings.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.text.format.DateFormat
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.callbackdev.thatstheword.core.data.BackupRepository
import com.callbackdev.thatstheword.core.data.DataContents
import com.callbackdev.thatstheword.core.data.InterfaceLanguage
import com.callbackdev.thatstheword.core.data.Lexicons
import com.callbackdev.thatstheword.core.data.NotebookRepository
import com.callbackdev.thatstheword.core.domain.backup.Backup
import com.callbackdev.thatstheword.core.domain.backup.BackupCodec
import com.callbackdev.thatstheword.core.domain.backup.BackupRead
import com.callbackdev.thatstheword.core.domain.notebook.NotebookTable
import com.callbackdev.thatstheword.core.domain.words.meaning
import com.callbackdev.thatstheword.core.model.Language
import com.callbackdev.thatstheword.core.model.NotebookEntry
import com.callbackdev.thatstheword.feature.settings.R
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject

/** What Your data is doing now; each holds the buttons until it is done. */
enum class DataTask {
    SAVING,
    READING,
    RESTORING,

    /** The notebook written to a table (PLANNING.md §11 Phase 14). */
    EXPORTING,
}

/** Why a copy could not be saved or brought back. */
enum class DataFailure {
    /** The file could not be written: the place refused it, or ran out of room. */
    WRITE,

    /** The file could not be opened or read, or is far too large to be a copy. */
    READ,

    /** Not a file the game wrote. */
    NOT_A_BACKUP,

    /** A copy from a newer version: this one needs an update to read it. */
    TOO_NEW,

    /** A copy cut short, or changed by hand into something the game never writes. */
    DAMAGED,

    /** The copy was read and checked, and writing it failed: nothing of it was kept. */
    RESTORE,
}

/** What the last copy saved or brought back came to, said on a card until the player puts it away. */
sealed interface DataOutcome {
    data class Saved(val file: String?, val contents: DataContents) : DataOutcome

    data class Restored(val contents: DataContents) : DataOutcome

    /** The notebook written to [file] as a table, its [words] words. */
    data class NotebookSaved(val file: String?, val words: Int) : DataOutcome

    data class Failed(val reason: DataFailure) : DataOutcome
}

/** A copy read and checked, waiting for the player's yes: what it holds, and when it was saved. */
@Immutable
data class RestorePreview(val backup: Backup, val contents: DataContents, val savedOn: LocalDate)

@Immutable
data class DataUiState(
    val contents: DataContents = DataContents(0, 0, 0),
    val task: DataTask? = null,
    val outcome: DataOutcome? = null,
    val preview: RestorePreview? = null,
)

/** What a backup holds, as the page says it. */
internal fun Backup.contents() = DataContents(countedGames, notebook.size, milestones.size)

/**
 * Your data (PLANNING.md §5, §11 Phase 6): a copy saved to a file, a copy brought back. Files come
 * from the Storage Access Framework, so the game needs no storage permission and sends nothing:
 * the player picks where a copy goes and which to open. A copy is read whole and checked first,
 * then shown, and nothing is written before the player says yes.
 */
@HiltViewModel
class DataViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val backups: BackupRepository,
    private val notebook: NotebookRepository,
    private val lexicons: Lexicons,
    private val interfaceLanguage: InterfaceLanguage,
) : ViewModel() {
    private val task = MutableStateFlow<DataTask?>(null)
    private val outcome = MutableStateFlow<DataOutcome?>(null)
    private val preview = MutableStateFlow<RestorePreview?>(null)

    /** Null until what the phone holds is counted: a page drawn before would say it holds nothing. */
    val state: StateFlow<DataUiState?> = combine(backups.contents, task, outcome, preview, ::DataUiState)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_AFTER_MILLIS), null)

    /** The name the system's file picker offers, dated today. */
    fun fileName(): String = BackupCodec.fileName(backups.today())

    /** Writes the whole copy to [uri], a file the player just made. */
    fun save(uri: Uri) = run(DataTask.SAVING) {
        val backup = backups.backup(appVersion())
        if (write(uri, BackupCodec.encode(backup))) {
            DataOutcome.Saved(displayName(uri), backup.contents())
        } else {
            DataOutcome.Failed(DataFailure.WRITE)
        }
    }

    /** The name the system's file picker offers for the notebook's table, dated today. */
    fun notebookFileName(): String = NotebookTable.fileName(backups.today())

    /**
     * Writes the notebook to [uri] as a table (PLANNING.md §11 Phase 14, Open 43 (e)): each word as
     * the notebook's page writes it, what it means in the interface's language, how it was met, its
     * dates; first, what the file is and the credit its meanings ask for.
     */
    fun exportNotebook(uri: Uri) = run(DataTask.EXPORTING) {
        val entries = notebook.entries().first()
        val speaks = interfaceLanguage.current()
        val text = NotebookTable.csv(
            notes = listOf(
                context.getString(R.string.data_csv_title, longDate(backups.today())),
                context.getString(R.string.data_csv_credits),
            ),
            header = listOf(
                R.string.data_csv_word,
                R.string.data_csv_language,
                R.string.data_csv_translations,
                R.string.data_csv_meaning,
                R.string.data_csv_found,
                R.string.data_csv_missed,
                R.string.data_csv_hints,
                R.string.data_csv_by_hand,
                R.string.data_csv_learned,
                R.string.data_csv_first,
                R.string.data_csv_last,
            ).map(context::getString),
            rows = entries.map { row(it, speaks) },
        )
        if (write(uri, text)) {
            DataOutcome.NotebookSaved(displayName(uri), entries.size)
        } else {
            DataOutcome.Failed(DataFailure.WRITE)
        }
    }

    private fun row(entry: NotebookEntry, speaks: Language): List<String> {
        val meaning = lexicons.of(entry.language, entry.word.length).meaning(entry.word, speaks)
        val yes = context.getString(R.string.data_csv_yes)
        return listOf(
            // As the notebook writes it: a game's solution its own form, a word tried every form.
            if (entry.solved + entry.missed > 0) meaning.written.first() else meaning.written.joinToString(", "),
            context.getString(languageName(entry.language)),
            meaning.translations.joinToString(", "),
            meaning.meaning.orEmpty(),
            entry.solved.toString(),
            entry.missed.toString(),
            entry.withHints.toString(),
            if (entry.savedByHand) yes else "",
            if (entry.learned) yes else "",
            entry.firstMet.toString(),
            entry.lastMet.toString(),
        )
    }

    /** "20 December 2026", in the interface's own order. */
    private fun longDate(date: LocalDate): String {
        val locale = context.resources.configuration.locales[0]
        return DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "dMMMMy"), locale).format(date)
    }

    /** Reads [uri] whole and, if it is a copy this version can take, shows what it holds. */
    fun read(uri: Uri) = run(DataTask.READING) {
        val text = readText(uri) ?: return@run DataOutcome.Failed(DataFailure.READ)
        when (val read = BackupCodec.decode(text)) {
            is BackupRead.Ok -> {
                if (!backups.fits(read.backup)) return@run DataOutcome.Failed(DataFailure.DAMAGED)
                val zone = runCatching { ZoneId.of(read.backup.zone) }.getOrNull() ?: ZoneId.systemDefault()
                preview.value = RestorePreview(
                    backup = read.backup,
                    contents = read.backup.contents(),
                    savedOn = LocalDate.ofInstant(read.backup.exportedAt, zone),
                )
                null
            }

            BackupRead.NotABackup -> DataOutcome.Failed(DataFailure.NOT_A_BACKUP)

            is BackupRead.TooNew -> DataOutcome.Failed(DataFailure.TOO_NEW)

            BackupRead.Damaged -> DataOutcome.Failed(DataFailure.DAMAGED)
        }
    }

    /** The player said yes: this phone's games, notebook, milestones and choices are the copy's. */
    fun confirmRestore() {
        val pending = preview.value ?: return
        preview.value = null
        run(DataTask.RESTORING) {
            try {
                backups.restore(pending.backup)
                DataOutcome.Restored(pending.contents)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // The transaction left nothing of it: say so, rather than leave the player guessing.
                DataOutcome.Failed(DataFailure.RESTORE)
            }
        }
    }

    fun cancelRestore() {
        preview.value = null
    }

    fun dismissOutcome() {
        outcome.value = null
    }

    /** One task at a time; its outcome replaces the last one. */
    private fun run(kind: DataTask, work: suspend () -> DataOutcome?) {
        if (task.value != null) return
        task.value = kind
        outcome.value = null
        // Off the main thread, and to its end even if the page is left meanwhile: a file half
        // written, or a restore stopped between its games and its choices, would be worse than one
        // finished.
        viewModelScope.launch(Dispatchers.Default) {
            try {
                outcome.value = withContext(NonCancellable) { work() }
            } finally {
                task.value = null
            }
        }
    }

    private suspend fun write(uri: Uri, text: String): Boolean = withContext(Dispatchers.IO) {
        try {
            // "wt": a file picked again is replaced, not written over its old end.
            context.contentResolver.openOutputStream(uri, "wt")
                ?.use { it.write(text.toByteArray(Charsets.UTF_8)) } != null
        } catch (_: IOException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

    private suspend fun readText(uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                // Far past years of daily games (a year is some hundreds of kilobytes): a bigger file
                // is not a copy, and is not read whole into memory to find that out.
                val bytes = input.readNBytes(MAX_BACKUP_BYTES + 1)
                if (bytes.size > MAX_BACKUP_BYTES) null else bytes.toString(Charsets.UTF_8)
            }
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        }
    }

    /** The file's name as the player's file app shows it, for the card that says where it went. */
    private fun displayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull() ?: uri.lastPathSegment?.takeIf { uri.scheme == "file" }

    private fun appVersion(): String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    }.getOrNull().orEmpty()

    private companion object {
        fun languageName(language: Language): Int = when (language) {
            Language.ITALIAN -> R.string.settings_language_it
            Language.ENGLISH -> R.string.settings_language_en
            Language.SPANISH -> R.string.settings_language_es
        }

        const val STOP_AFTER_MILLIS = 5_000L
        const val MAX_BACKUP_BYTES = 32 * 1024 * 1024
    }
}
