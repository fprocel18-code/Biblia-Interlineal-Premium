package com.example.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonParser
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.UUID

enum class BackupImportMode {
    MERGE,
    REPLACE
}

data class BackupImportSummary(
    val importedCount: Int,
    val totalAfterImport: Int
)

class StudyNotesRepository(context: Context) {

    private val dbHelper = StudyNotesDbHelper(context.applicationContext)
    private val writeMutex = Mutex()
    private val notesFlow = MutableStateFlow<List<StudyNote>>(emptyList())

    @Volatile
    private var initialized = false

    fun observeNotes(): Flow<List<StudyNote>> = notesFlow.asStateFlow()

    suspend fun ensureLoaded() {
        if (initialized) return
        withContext(Dispatchers.IO) {
            writeMutex.withLock {
                if (!initialized) {
                    notesFlow.value = dbHelper.getAllNotes()
                    initialized = true
                }
            }
        }
    }

    suspend fun addNote(
        title: String,
        content: String,
        bookId: String,
        verseRef: String,
        tags: List<String>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanTitle = title.trim().take(200)
            val cleanContent = content.trim().take(10000)
            require(cleanTitle.isNotEmpty() && cleanContent.isNotEmpty()) {
                "El título y el contenido de la nota no pueden estar vacíos."
            }
            val now = System.currentTimeMillis()
            val note = StudyNote(
                id = UUID.randomUUID().toString(),
                title = cleanTitle,
                content = cleanContent,
                bookId = bookId.trim().take(64),
                verseRef = verseRef.trim().take(64),
                tags = normalizeTags(tags),
                createdAtMillis = now,
                updatedAtMillis = now
            )
            writeMutex.withLock {
                dbHelper.upsertNote(note)
                if (initialized) {
                    notesFlow.value = sortNotesDesc(listOf(note) + notesFlow.value)
                } else {
                    notesFlow.value = dbHelper.getAllNotes()
                    initialized = true
                }
            }
        }
    }

    suspend fun updateNote(
        noteId: String,
        title: String,
        content: String,
        bookId: String,
        verseRef: String,
        tags: List<String>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(noteId.isNotBlank()) { "ID de nota no válido." }
            val cleanTitle = title.trim().take(200)
            val cleanContent = content.trim().take(10000)
            require(cleanTitle.isNotEmpty() && cleanContent.isNotEmpty()) {
                "El título y el contenido de la nota no pueden estar vacíos."
            }
            val now = System.currentTimeMillis()
            writeMutex.withLock {
                val existing = if (initialized) {
                    notesFlow.value.firstOrNull { it.id == noteId } ?: dbHelper.getNoteById(noteId)
                } else {
                    dbHelper.getNoteById(noteId)
                }
                val updated = StudyNote(
                    id = noteId,
                    title = cleanTitle,
                    content = cleanContent,
                    bookId = bookId.trim().take(64),
                    verseRef = verseRef.trim().take(64),
                    tags = normalizeTags(tags),
                    createdAtMillis = existing?.createdAtMillis?.takeIf { it > 0L } ?: now,
                    updatedAtMillis = now
                )
                dbHelper.upsertNote(updated)
                if (initialized) {
                    val replaced = notesFlow.value.filterNot { it.id == noteId } + updated
                    notesFlow.value = sortNotesDesc(replaced)
                } else {
                    notesFlow.value = dbHelper.getAllNotes()
                    initialized = true
                }
            }
        }
    }

    suspend fun deleteNote(noteId: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(noteId.isNotBlank()) { "ID de nota no válido." }
            writeMutex.withLock {
                dbHelper.deleteById(noteId)
                if (initialized) {
                    notesFlow.value = notesFlow.value.filterNot { it.id == noteId }
                } else {
                    notesFlow.value = dbHelper.getAllNotes()
                    initialized = true
                }
            }
        }
    }

    suspend fun exportBackupJson(): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            writeMutex.withLock {
                val notes = dbHelper.getAllNotes()
                notesFlow.value = notes
                initialized = true
                formatBackupJson(notes)
            }
        }
    }

    suspend fun importBackupJson(
        rawJson: String,
        mode: BackupImportMode
    ): Result<BackupImportSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val parsed = parseBackupNotes(rawJson)
            require(parsed.isNotEmpty()) {
                "El archivo no contiene notas válidas para restaurar."
            }
            writeMutex.withLock {
                if (mode == BackupImportMode.REPLACE) {
                    dbHelper.replaceAllNotes(parsed)
                } else {
                    dbHelper.mergeNotes(parsed)
                }
                val current = dbHelper.getAllNotes()
                notesFlow.value = current
                initialized = true
                BackupImportSummary(
                    importedCount = parsed.size,
                    totalAfterImport = current.size
                )
            }
        }
    }

    companion object {
        private val gson = Gson()
        private val prettyGson: Gson = GsonBuilder().setPrettyPrinting().create()
        private val tagListType = object : TypeToken<List<String>>() {}.type
        private val noteListType = object : TypeToken<List<StudyNote>>() {}.type

        private fun sortNotesDesc(notes: List<StudyNote>): List<StudyNote> {
            return notes.sortedWith(
                compareByDescending<StudyNote> { it.updatedAtMillis }
                    .thenByDescending { it.createdAtMillis }
            )
        }

        fun normalizeTags(tags: List<String>): List<String> {
            return tags.map { it.trim().take(40) }
                .filter { it.isNotBlank() }
                .distinct()
                .take(20)
        }

        fun formatBackupJson(
            notes: List<StudyNote>,
            exportedAtMillis: Long = System.currentTimeMillis()
        ): String {
            val payload = StudyNotesBackupPayload(
                app = "Biblia Interlineal Premium",
                formatVersion = 1,
                exportedAtMillis = exportedAtMillis,
                notesCount = notes.size,
                notes = notes
            )
            return prettyGson.toJson(payload)
        }

        fun parseBackupNotes(rawJson: String): List<StudyNote> {
            val trimmed = rawJson.trim()
            require(trimmed.isNotEmpty()) { "El archivo JSON está vacío." }
            val root = runCatching { JsonParser.parseString(trimmed) }.getOrElse {
                throw IllegalArgumentException("El archivo seleccionado no es un JSON válido.")
            }

            val rawList: List<StudyNote> = when {
                root.isJsonObject -> {
                    val obj = root.asJsonObject
                    if (obj.has("notes") && obj.get("notes").isJsonArray) {
                        gson.fromJson(obj.get("notes"), noteListType) ?: emptyList()
                    } else {
                        throw IllegalArgumentException("Formato de respaldo no reconocido (falta la lista 'notes').")
                    }
                }
                root.isJsonArray -> {
                    gson.fromJson(root, noteListType) ?: emptyList()
                }
                else -> throw IllegalArgumentException("Formato de respaldo JSON no válido.")
            }

            val now = System.currentTimeMillis()
            return rawList.mapNotNull { item ->
                val cleanTitle = item.title.trim().take(200)
                val cleanContent = item.content.trim().take(10000)
                if (cleanTitle.isEmpty() && cleanContent.isEmpty()) {
                    null
                } else {
                    val created = item.createdAtMillis.takeIf { it > 0L } ?: now
                    val updated = item.updatedAtMillis.takeIf { it > 0L } ?: created
                    StudyNote(
                        id = item.id.trim().takeIf { it.isNotEmpty() } ?: UUID.randomUUID().toString(),
                        title = cleanTitle.ifEmpty { "Nota sin título" },
                        content = cleanContent.ifEmpty { cleanTitle },
                        bookId = item.bookId.trim().take(64),
                        verseRef = item.verseRef.trim().take(64),
                        tags = normalizeTags(item.tags),
                        createdAtMillis = created,
                        updatedAtMillis = updated
                    )
                }
            }
        }
    }

    private class StudyNotesDbHelper(context: Context) :
        SQLiteOpenHelper(context, "study_notes.db", null, 1) {

        override fun onConfigure(db: SQLiteDatabase) {
            super.onConfigure(db)
            db.enableWriteAheadLogging()
        }

        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS study_notes (" +
                    "id TEXT PRIMARY KEY, " +
                    "title TEXT NOT NULL, " +
                    "content TEXT NOT NULL, " +
                    "book_id TEXT NOT NULL, " +
                    "verse_ref TEXT NOT NULL, " +
                    "tags_json TEXT NOT NULL, " +
                    "created_at INTEGER NOT NULL, " +
                    "updated_at INTEGER NOT NULL" +
                    ")"
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS idx_study_notes_updated ON study_notes(updated_at DESC)"
            )
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            // Preserve local user notes on future upgrades
        }

        fun getAllNotes(): List<StudyNote> {
            val out = mutableListOf<StudyNote>()
            readableDatabase.rawQuery(
                "SELECT id, title, content, book_id, verse_ref, tags_json, created_at, updated_at " +
                    "FROM study_notes ORDER BY updated_at DESC, created_at DESC",
                null
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    out.add(cursorToNote(cursor))
                }
            }
            return out
        }

        fun getNoteById(id: String): StudyNote? {
            readableDatabase.rawQuery(
                "SELECT id, title, content, book_id, verse_ref, tags_json, created_at, updated_at " +
                    "FROM study_notes WHERE id = ? LIMIT 1",
                arrayOf(id)
            ).use { cursor ->
                return if (cursor.moveToFirst()) cursorToNote(cursor) else null
            }
        }

        fun upsertNote(note: StudyNote) {
            writableDatabase.insertWithOnConflict(
                "study_notes",
                null,
                noteToContentValues(note),
                SQLiteDatabase.CONFLICT_REPLACE
            )
        }

        fun deleteById(id: String) {
            writableDatabase.delete("study_notes", "id = ?", arrayOf(id))
        }

        fun mergeNotes(notes: List<StudyNote>) {
            val db = writableDatabase
            db.beginTransaction()
            try {
                for (note in notes) {
                    db.insertWithOnConflict(
                        "study_notes",
                        null,
                        noteToContentValues(note),
                        SQLiteDatabase.CONFLICT_REPLACE
                    )
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }

        fun replaceAllNotes(notes: List<StudyNote>) {
            val db = writableDatabase
            db.beginTransaction()
            try {
                db.delete("study_notes", null, null)
                for (note in notes) {
                    db.insertWithOnConflict(
                        "study_notes",
                        null,
                        noteToContentValues(note),
                        SQLiteDatabase.CONFLICT_REPLACE
                    )
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }

        private fun noteToContentValues(note: StudyNote): ContentValues {
            return ContentValues().apply {
                put("id", note.id)
                put("title", note.title)
                put("content", note.content)
                put("book_id", note.bookId)
                put("verse_ref", note.verseRef)
                put("tags_json", gson.toJson(note.tags))
                put("created_at", note.createdAtMillis)
                put("updated_at", note.updatedAtMillis)
            }
        }

        private fun cursorToNote(cursor: android.database.Cursor): StudyNote {
            val tagsRaw = cursor.getString(5) ?: "[]"
            val tags: List<String> = runCatching {
                gson.fromJson<List<String>>(tagsRaw, tagListType) ?: emptyList()
            }.getOrDefault(emptyList())
            return StudyNote(
                id = cursor.getString(0) ?: "",
                title = cursor.getString(1) ?: "",
                content = cursor.getString(2) ?: "",
                bookId = cursor.getString(3) ?: "",
                verseRef = cursor.getString(4) ?: "",
                tags = tags,
                createdAtMillis = cursor.getLong(6),
                updatedAtMillis = cursor.getLong(7)
            )
        }
    }
}
