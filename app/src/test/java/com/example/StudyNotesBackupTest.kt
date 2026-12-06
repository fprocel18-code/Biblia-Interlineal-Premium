package com.example

import com.example.data.StudyNote
import com.example.data.StudyNotesRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyNotesBackupTest {

    @Test
    fun backupRoundTripPreservesNotesTagsAndReferences() {
        val sampleNotes = listOf(
            StudyNote(
                id = "note-1",
                title = "Juan 1:1 y predicado anartro",
                content = "θεὸς precede a ἦν y señala cualidad sin confundir sujeto y predicado.",
                bookId = "nt_jhn",
                verseRef = "Juan 1:1",
                tags = listOf("Anartro", "Sintaxis", "Juan"),
                createdAtMillis = 1700000000000L,
                updatedAtMillis = 1700000500000L
            ),
            StudyNote(
                id = "note-2",
                title = "Salmo 83:18 en LXX",
                content = "Verificación de versificación entre Texto Masorético y Septuaginta.",
                bookId = "lxx_ps",
                verseRef = "Salmos 83:18",
                tags = listOf("LXX", "Canon"),
                createdAtMillis = 1700001000000L,
                updatedAtMillis = 1700001000000L
            )
        )

        val json = StudyNotesRepository.formatBackupJson(sampleNotes, exportedAtMillis = 1700002000000L)
        assertTrue(json.contains("\"formatVersion\": 1"))
        assertTrue(json.contains("\"notesCount\": 2"))

        val restored = StudyNotesRepository.parseBackupNotes(json)
        assertEquals(2, restored.size)
        assertEquals("note-1", restored[0].id)
        assertEquals("nt_jhn", restored[0].bookId)
        assertEquals("Juan 1:1", restored[0].verseRef)
        assertEquals(listOf("Anartro", "Sintaxis", "Juan"), restored[0].tags)
        assertEquals("Salmo 83:18 en LXX", restored[1].title)
    }

    @Test
    fun parseBackupAlsoSupportsPlainJsonArrayAndGeneratesMissingIds() {
        val rawArray = """
            [
              {
                "title": "  Génesis 1:1  ",
                "content": "Ἐν ἀρχῇ ἐποίησεν ὁ θεός",
                "bookId": "lxx_gen",
                "verseRef": "Génesis 1:1",
                "tags": ["LXX", "LXX", " Inicio "]
              }
            ]
        """.trimIndent()

        val parsed = StudyNotesRepository.parseBackupNotes(rawArray)
        assertEquals(1, parsed.size)
        assertTrue(parsed[0].id.isNotBlank())
        assertEquals("Génesis 1:1", parsed[0].title)
        assertEquals(listOf("LXX", "Inicio"), parsed[0].tags)
    }

    @Test(expected = IllegalArgumentException::class)
    fun parseBackupRejectsInvalidJson() {
        StudyNotesRepository.parseBackupNotes("{not valid json")
    }
}
