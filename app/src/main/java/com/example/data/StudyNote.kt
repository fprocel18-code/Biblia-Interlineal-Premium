package com.example.data

data class StudyNote(
    val id: String = "",
    val title: String = "",
    val content: String = "",
    val bookId: String = "",
    val verseRef: String = "",
    val tags: List<String> = emptyList(),
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L
)

data class StudyNotesBackupPayload(
    val app: String = "Biblia Interlineal Premium",
    val formatVersion: Int = 1,
    val exportedAtMillis: Long = 0L,
    val notesCount: Int = 0,
    val notes: List<StudyNote> = emptyList()
)
