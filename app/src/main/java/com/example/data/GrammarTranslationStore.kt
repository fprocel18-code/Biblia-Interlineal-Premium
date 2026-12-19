package com.example.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.security.MessageDigest

class GrammarTranslationStore(context: Context) {

    private val dbHelper = GrammarTranslationDbHelper(context.applicationContext)

    fun computeTextHash(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun getTranslation(
        sourceId: String,
        entryId: String,
        currentOriginalText: String,
        currentSourceVersion: String
    ): GrammarTranslationRecord? {
        val existing = dbHelper.getRecord(sourceId, entryId) ?: return null
        val currentHash = computeTextHash(currentOriginalText)
        if (existing.originalTextHash != currentHash || existing.sourceVersion != currentSourceVersion) {
            if (existing.translationStatus != TranslationStatus.STALE) {
                dbHelper.updateStatus(sourceId, entryId, TranslationStatus.STALE)
            }
            return existing.copy(translationStatus = TranslationStatus.STALE)
        }
        return existing
    }

    fun upsertAutoTranslation(
        sourceId: String,
        entryId: String,
        sourceVersion: String,
        originalText: String,
        translatedText: String,
        provider: String,
        status: TranslationStatus = TranslationStatus.AUTO_TRANSLATED
    ): GrammarTranslationRecord {
        val existing = dbHelper.getRecord(sourceId, entryId)
        val newHash = computeTextHash(originalText)
        // Preserve human-reviewed edits if the original source text has not changed
        if (existing != null &&
            existing.reviewStatus == ReviewStatus.APPROVED &&
            existing.originalTextHash == newHash &&
            existing.sourceVersion == sourceVersion
        ) {
            return existing
        }

        val record = GrammarTranslationRecord(
            sourceId = sourceId,
            entryId = entryId,
            sourceVersion = sourceVersion,
            sourceLanguage = "en",
            targetLanguage = "es",
            originalText = originalText,
            translatedText = translatedText.trim(),
            originalTextHash = newHash,
            translationProvider = provider,
            translationDate = System.currentTimeMillis(),
            translationStatus = status,
            reviewStatus = if (status == TranslationStatus.HUMAN_REVIEWED) {
                ReviewStatus.APPROVED
            } else {
                ReviewStatus.UNREVIEWED
            }
        )
        dbHelper.upsertRecord(record)
        return record
    }

    fun saveManualCorrection(
        sourceId: String,
        entryId: String,
        sourceVersion: String,
        originalText: String,
        correctedSpanishText: String,
        note: String = "Corrección manual del usuario"
    ): GrammarTranslationRecord {
        val existing = dbHelper.getRecord(sourceId, entryId)
        if (existing != null && existing.translatedText != correctedSpanishText.trim()) {
            dbHelper.insertRevision(
                sourceId = sourceId,
                entryId = entryId,
                previousTranslatedText = existing.translatedText,
                previousProvider = existing.translationProvider,
                previousReviewStatus = existing.reviewStatus,
                note = note
            )
        }
        val updated = GrammarTranslationRecord(
            sourceId = sourceId,
            entryId = entryId,
            sourceVersion = sourceVersion,
            sourceLanguage = "en",
            targetLanguage = "es",
            originalText = originalText,
            translatedText = correctedSpanishText.trim(),
            originalTextHash = computeTextHash(originalText),
            translationProvider = "Revisión manual",
            translationDate = System.currentTimeMillis(),
            translationStatus = TranslationStatus.HUMAN_REVIEWED,
            reviewStatus = ReviewStatus.APPROVED
        )
        dbHelper.upsertRecord(updated)
        return updated
    }

    fun restoreRevision(revisionId: Long): GrammarTranslationRecord? {
        val rev = dbHelper.getRevisionById(revisionId) ?: return null
        val current = dbHelper.getRecord(rev.sourceId, rev.entryId) ?: return null
        dbHelper.insertRevision(
            sourceId = current.sourceId,
            entryId = current.entryId,
            previousTranslatedText = current.translatedText,
            previousProvider = current.translationProvider,
            previousReviewStatus = current.reviewStatus,
            note = "Antes de restaurar revisión #${rev.revisionId}"
        )
        val restoredStatus = if (rev.previousReviewStatus == ReviewStatus.APPROVED) {
            TranslationStatus.HUMAN_REVIEWED
        } else {
            TranslationStatus.AUTO_TRANSLATED
        }
        val restored = current.copy(
            translatedText = rev.previousTranslatedText,
            translationProvider = rev.previousProvider,
            translationDate = System.currentTimeMillis(),
            translationStatus = restoredStatus,
            reviewStatus = rev.previousReviewStatus
        )
        dbHelper.upsertRecord(restored)
        return restored
    }

    fun getRevisionHistory(sourceId: String, entryId: String): List<GrammarTranslationRevision> {
        return dbHelper.getRevisions(sourceId, entryId)
    }

    fun getAllRecords(limit: Int = 200): List<GrammarTranslationRecord> {
        return dbHelper.getAllRecords(limit)
    }

    fun runQaAudit(): TranslationQaReport {
        val records = dbHelper.getAllRecords(1000)
        val seenKeys = HashSet<String>(records.size)
        var duplicates = 0
        var autoCount = 0
        var reviewedCount = 0
        var staleCount = 0
        var failedCount = 0
        val pending = mutableListOf<GrammarTranslationRecord>()

        for (rec in records) {
            val key = "${rec.sourceId}::${rec.entryId}"
            if (!seenKeys.add(key)) duplicates++
            when (rec.translationStatus) {
                TranslationStatus.AUTO_TRANSLATED -> autoCount++
                TranslationStatus.HUMAN_REVIEWED -> reviewedCount++
                TranslationStatus.STALE -> staleCount++
                TranslationStatus.FAILED -> failedCount++
                TranslationStatus.ORIGINAL -> {}
            }
            if (rec.reviewStatus != ReviewStatus.APPROVED || rec.translationStatus == TranslationStatus.STALE) {
                if (pending.size < 40) pending.add(rec)
            }
        }

        return TranslationQaReport(
            totalRecords = records.size,
            autoTranslatedCount = autoCount,
            reviewedCount = reviewedCount,
            staleCount = staleCount,
            failedCount = failedCount,
            duplicateEntryCount = duplicates,
            pendingReviewEntries = pending
        )
    }

    private class GrammarTranslationDbHelper(context: Context) :
        SQLiteOpenHelper(context, "grammar_translations.db", null, 1) {

        override fun onConfigure(db: SQLiteDatabase) {
            super.onConfigure(db)
            db.enableWriteAheadLogging()
        }

        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS grammar_translations (" +
                    "source_id TEXT NOT NULL, " +
                    "entry_id TEXT NOT NULL, " +
                    "source_version TEXT NOT NULL, " +
                    "source_language TEXT NOT NULL, " +
                    "target_language TEXT NOT NULL, " +
                    "original_text TEXT NOT NULL, " +
                    "translated_text TEXT NOT NULL, " +
                    "original_text_hash TEXT NOT NULL, " +
                    "translation_provider TEXT NOT NULL, " +
                    "translation_date INTEGER NOT NULL, " +
                    "translation_status TEXT NOT NULL, " +
                    "review_status TEXT NOT NULL, " +
                    "PRIMARY KEY (source_id, entry_id)" +
                    ")"
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS grammar_translation_revisions (" +
                    "revision_id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                    "source_id TEXT NOT NULL, " +
                    "entry_id TEXT NOT NULL, " +
                    "previous_translated_text TEXT NOT NULL, " +
                    "previous_provider TEXT NOT NULL, " +
                    "previous_review_status TEXT NOT NULL, " +
                    "revised_at INTEGER NOT NULL, " +
                    "note TEXT NOT NULL" +
                    ")"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_gt_status ON grammar_translations(translation_status, review_status)")
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_gtr_entry ON grammar_translation_revisions(source_id, entry_id)")
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            db.execSQL("DROP TABLE IF EXISTS grammar_translation_revisions")
            db.execSQL("DROP TABLE IF EXISTS grammar_translations")
            onCreate(db)
        }

        fun getRecord(sourceId: String, entryId: String): GrammarTranslationRecord? {
            return runCatching {
                readableDatabase.rawQuery(
                    "SELECT source_id, entry_id, source_version, source_language, target_language, " +
                        "original_text, translated_text, original_text_hash, translation_provider, " +
                        "translation_date, translation_status, review_status " +
                        "FROM grammar_translations WHERE source_id = ? AND entry_id = ? LIMIT 1",
                    arrayOf(sourceId, entryId)
                ).use { c ->
                    if (c.moveToFirst()) c.toRecord() else null
                }
            }.getOrNull()
        }

        fun getAllRecords(limit: Int): List<GrammarTranslationRecord> {
            val out = mutableListOf<GrammarTranslationRecord>()
            runCatching {
                readableDatabase.rawQuery(
                    "SELECT source_id, entry_id, source_version, source_language, target_language, " +
                        "original_text, translated_text, original_text_hash, translation_provider, " +
                        "translation_date, translation_status, review_status " +
                        "FROM grammar_translations ORDER BY translation_date DESC LIMIT ?",
                    arrayOf(limit.toString())
                ).use { c ->
                    while (c.moveToNext()) out.add(c.toRecord())
                }
            }
            return out
        }

        fun upsertRecord(r: GrammarTranslationRecord) {
            runCatching {
                val cv = ContentValues().apply {
                    put("source_id", r.sourceId)
                    put("entry_id", r.entryId)
                    put("source_version", r.sourceVersion)
                    put("source_language", r.sourceLanguage)
                    put("target_language", r.targetLanguage)
                    put("original_text", r.originalText)
                    put("translated_text", r.translatedText)
                    put("original_text_hash", r.originalTextHash)
                    put("translation_provider", r.translationProvider)
                    put("translation_date", r.translationDate)
                    put("translation_status", r.translationStatus.name)
                    put("review_status", r.reviewStatus.name)
                }
                writableDatabase.insertWithOnConflict(
                    "grammar_translations",
                    null,
                    cv,
                    SQLiteDatabase.CONFLICT_REPLACE
                )
            }
        }

        fun updateStatus(sourceId: String, entryId: String, status: TranslationStatus) {
            runCatching {
                val cv = ContentValues().apply { put("translation_status", status.name) }
                writableDatabase.update(
                    "grammar_translations",
                    cv,
                    "source_id = ? AND entry_id = ?",
                    arrayOf(sourceId, entryId)
                )
            }
        }

        fun insertRevision(
            sourceId: String,
            entryId: String,
            previousTranslatedText: String,
            previousProvider: String,
            previousReviewStatus: ReviewStatus,
            note: String
        ) {
            runCatching {
                val cv = ContentValues().apply {
                    put("source_id", sourceId)
                    put("entry_id", entryId)
                    put("previous_translated_text", previousTranslatedText)
                    put("previous_provider", previousProvider)
                    put("previous_review_status", previousReviewStatus.name)
                    put("revised_at", System.currentTimeMillis())
                    put("note", note)
                }
                writableDatabase.insert("grammar_translation_revisions", null, cv)
            }
        }

        fun getRevisions(sourceId: String, entryId: String): List<GrammarTranslationRevision> {
            val out = mutableListOf<GrammarTranslationRevision>()
            runCatching {
                readableDatabase.rawQuery(
                    "SELECT revision_id, source_id, entry_id, previous_translated_text, previous_provider, " +
                        "previous_review_status, revised_at, note " +
                        "FROM grammar_translation_revisions WHERE source_id = ? AND entry_id = ? " +
                        "ORDER BY revision_id DESC LIMIT 20",
                    arrayOf(sourceId, entryId)
                ).use { c ->
                    while (c.moveToNext()) {
                        out.add(
                            GrammarTranslationRevision(
                                revisionId = c.getLong(0),
                                sourceId = c.getString(1),
                                entryId = c.getString(2),
                                previousTranslatedText = c.getString(3),
                                previousProvider = c.getString(4),
                                previousReviewStatus = enumValueOrDefault(c.getString(5), ReviewStatus.UNREVIEWED),
                                revisedAt = c.getLong(6),
                                note = c.getString(7)
                            )
                        )
                    }
                }
            }
            return out
        }

        fun getRevisionById(revisionId: Long): GrammarTranslationRevision? {
            return runCatching {
                readableDatabase.rawQuery(
                    "SELECT revision_id, source_id, entry_id, previous_translated_text, previous_provider, " +
                        "previous_review_status, revised_at, note " +
                        "FROM grammar_translation_revisions WHERE revision_id = ? LIMIT 1",
                    arrayOf(revisionId.toString())
                ).use { c ->
                    if (c.moveToFirst()) {
                        GrammarTranslationRevision(
                            revisionId = c.getLong(0),
                            sourceId = c.getString(1),
                            entryId = c.getString(2),
                            previousTranslatedText = c.getString(3),
                            previousProvider = c.getString(4),
                            previousReviewStatus = enumValueOrDefault(c.getString(5), ReviewStatus.UNREVIEWED),
                            revisedAt = c.getLong(6),
                            note = c.getString(7)
                        )
                    } else null
                }
            }.getOrNull()
        }

        private fun android.database.Cursor.toRecord(): GrammarTranslationRecord {
            return GrammarTranslationRecord(
                sourceId = getString(0),
                entryId = getString(1),
                sourceVersion = getString(2),
                sourceLanguage = getString(3),
                targetLanguage = getString(4),
                originalText = getString(5),
                translatedText = getString(6),
                originalTextHash = getString(7),
                translationProvider = getString(8),
                translationDate = getLong(9),
                translationStatus = enumValueOrDefault(getString(10), TranslationStatus.AUTO_TRANSLATED),
                reviewStatus = enumValueOrDefault(getString(11), ReviewStatus.UNREVIEWED)
            )
        }

        private inline fun <reified T : Enum<T>> enumValueOrDefault(name: String?, fallback: T): T {
            return enumValues<T>().firstOrNull { it.name == name } ?: fallback
        }
    }
}
