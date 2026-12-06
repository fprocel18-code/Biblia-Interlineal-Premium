package com.example.data

enum class TranslationStatus(val labelEs: String) {
    ORIGINAL("Original sin traducir"),
    AUTO_TRANSLATED("Traducción automática"),
    HUMAN_REVIEWED("Traducción revisada"),
    STALE("Requiere revisión (fuente actualizada)"),
    FAILED("Error al traducir")
}

enum class ReviewStatus(val labelEs: String) {
    UNREVIEWED("Sin revisar"),
    NEEDS_CORRECTION("Marcada para corregir"),
    APPROVED("Aprobada")
}

enum class DataProvenance(val labelEs: String) {
    ORIGINAL_LINGUISTIC_DATA("Dato lingüístico original"),
    DIDACTIC_ELABORATION("Explicación didáctica elaborada"),
    AUTO_TRANSLATION("Traducción automática"),
    REVIEWED_TRANSLATION("Traducción revisada")
}

data class GrammarTranslationRecord(
    val sourceId: String,
    val entryId: String,
    val sourceVersion: String,
    val sourceLanguage: String = "en",
    val targetLanguage: String = "es",
    val originalText: String,
    val translatedText: String,
    val originalTextHash: String,
    val translationProvider: String,
    val translationDate: Long,
    val translationStatus: TranslationStatus,
    val reviewStatus: ReviewStatus
)

data class GrammarTranslationRevision(
    val revisionId: Long,
    val sourceId: String,
    val entryId: String,
    val previousTranslatedText: String,
    val previousProvider: String,
    val previousReviewStatus: ReviewStatus,
    val revisedAt: Long,
    val note: String
)

data class TranslationQaReport(
    val totalRecords: Int,
    val autoTranslatedCount: Int,
    val reviewedCount: Int,
    val staleCount: Int,
    val failedCount: Int,
    val duplicateEntryCount: Int,
    val pendingReviewEntries: List<GrammarTranslationRecord>
)
