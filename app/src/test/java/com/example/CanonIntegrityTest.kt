package com.example

import com.example.data.BibleBookMeta
import com.example.data.BookCorpus
import com.example.data.CourseModule
import com.example.data.GrammarBibleRef
import com.example.data.GrammarRuleEntry
import com.example.data.TegmcCodeEntry
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CanonIntegrityTest {

    private val gson = Gson()

    private fun resolveAssetsDataDir(): File {
        val candidates = listOf(
            File("app/src/main/assets/data"),
            File("src/main/assets/data"),
            File("../app/src/main/assets/data")
        )
        return candidates.firstOrNull { it.isDirectory && File(it, "bible_catalog.json").exists() }
            ?: error("No se encontró assets/data desde ${File(".").absolutePath}")
    }

    private fun readBookCorpus(dataDir: File, bookId: String): BookCorpus {
        val bookFile = File(dataDir, "books/$bookId.json")
        assertTrue("Falta el corpus books/$bookId.json", bookFile.exists())
        return bookFile.bufferedReader(Charsets.UTF_8).use {
            gson.fromJson(it, BookCorpus::class.java)
        }
    }

    private fun verifyBibleRef(dataDir: File, cache: MutableMap<String, BookCorpus>, ref: GrammarBibleRef) {
        val book = cache.getOrPut(ref.bookId) { readBookCorpus(dataDir, ref.bookId) }
        val chapter = book.chapters.firstOrNull { it.c == ref.chapterKey }
        assertNotNull("Capítulo no encontrado para ref ${ref.label} (${ref.bookId} ${ref.chapterKey}:${ref.verseKey})", chapter)
        val verse = chapter!!.vs.firstOrNull { it.v == ref.verseKey }
        assertNotNull("Versículo no encontrado para ref ${ref.label} (${ref.bookId} ${ref.chapterKey}:${ref.verseKey})", verse)
        assertTrue("Versículo vacío en ${ref.bookId} ${ref.chapterKey}:${ref.verseKey}", verse!!.w.isNotEmpty())
    }

    @Test
    fun canonHasExactly66BooksAndNoDeuterocanonicals() {
        val dataDir = resolveAssetsDataDir()
        val catalogType = object : TypeToken<List<BibleBookMeta>>() {}.type
        val catalog: List<BibleBookMeta> = gson.fromJson(
            File(dataDir, "bible_catalog.json").readText(Charsets.UTF_8),
            catalogType
        )
        assertEquals(66, catalog.size)
        assertEquals(39, catalog.count { it.testament == "LXX" })
        assertEquals(27, catalog.count { it.testament == "NT" })

        val forbiddenFragments = listOf(
            "tob", "jdt", "jth", "mac", "wis", "sir", "bar", "epjer",
            "sus", "bel", "addest", "1esd", "2esd", "prman", "ps151", "odes"
        )
        for (book in catalog) {
            val idLower = book.id.lowercase()
            assertFalse("Libro apócrifo/deuterocanónico prohibido detectado: ${book.id}", forbiddenFragments.any { it in idLower })
            assertTrue("Falta books/${book.id}.json", File(dataDir, "books/${book.id}.json").exists())
        }
    }

    @Test
    fun estherDanielAndPsalm83RespectProtestantCanonBoundaries() {
        val dataDir = resolveAssetsDataDir()
        val esther = readBookCorpus(dataDir, "lxx_esth")
        assertEquals(10, esther.chapters.size)
        val esther10 = esther.chapters.firstOrNull { it.c == "10" }
        assertNotNull(esther10)
        assertEquals("3", esther10!!.vs.last().v)

        val daniel = readBookCorpus(dataDir, "lxx_dan_th")
        assertEquals(12, daniel.chapters.size)
        val daniel3 = daniel.chapters.firstOrNull { it.c == "3" }
        assertNotNull(daniel3)
        assertEquals(30, daniel3!!.vs.size)

        val psalms = readBookCorpus(dataDir, "lxx_ps")
        val ps83 = psalms.chapters.firstOrNull { it.c == "83" }
        assertNotNull(ps83)
        assertTrue("Salmo 83:18 debe existir", ps83!!.vs.any { it.v == "18" })
    }

    @Test
    fun grammarRulesAndCourseLessonsResolveAllBibleRefs() {
        val dataDir = resolveAssetsDataDir()
        val rulesType = object : TypeToken<List<GrammarRuleEntry>>() {}.type
        val rules: List<GrammarRuleEntry> = gson.fromJson(
            File(dataDir, "greek_grammar_rules.json").readText(Charsets.UTF_8),
            rulesType
        )
        assertEquals(40, rules.size)

        val modulesType = object : TypeToken<List<CourseModule>>() {}.type
        val modules: List<CourseModule> = gson.fromJson(
            File(dataDir, "greek_course_lessons.json").readText(Charsets.UTF_8),
            modulesType
        )
        assertEquals(6, modules.size)

        val bookCache = mutableMapOf<String, BookCorpus>()
        rules.forEach { rule ->
            assertTrue("Regla sin ejemplos bíblicos: ${rule.id}", rule.bibleRefs.isNotEmpty())
            rule.bibleRefs.forEach { ref -> verifyBibleRef(dataDir, bookCache, ref) }
        }
        modules.forEach { module ->
            assertTrue("Módulo sin lecciones: ${module.moduleNumber}", module.lessons.isNotEmpty())
            module.lessons.forEach { lesson ->
                lesson.bibleRef?.let { ref -> verifyBibleRef(dataDir, bookCache, ref) }
            }
        }
    }

    @Test
    fun maculaNtAndTegmcAssetsArePresentAndValid() {
        val dataDir = resolveAssetsDataDir()
        val catalogType = object : TypeToken<List<BibleBookMeta>>() {}.type
        val catalog: List<BibleBookMeta> = gson.fromJson(
            File(dataDir, "bible_catalog.json").readText(Charsets.UTF_8),
            catalogType
        )
        val ntBooks = catalog.filter { it.testament == "NT" }
        val maculaDir = File(dataDir, "macula_nt")
        assertTrue(maculaDir.isDirectory)
        ntBooks.forEach { book ->
            val f = File(maculaDir, "${book.id}.json.gz")
            assertTrue("Falta archivo MACULA para ${book.id}", f.exists())
        }

        val tegmcType = object : TypeToken<Map<String, TegmcCodeEntry>>() {}.type
        val tegmc: Map<String, TegmcCodeEntry> = gson.fromJson(
            File(dataDir, "stepbible_tegmc.json").readText(Charsets.UTF_8),
            tegmcType
        )
        assertTrue("stepbible_tegmc.json debe contener entradas", tegmc.size > 50)
        assertNotNull(tegmc["V-AAI-3S"])
    }
}
