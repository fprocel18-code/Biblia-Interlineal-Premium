package com.example

import com.example.data.BibleBookMeta
import com.example.data.BookCorpus
import com.example.data.GrammarBibleRef
import com.example.data.GrammarRuleEntry
import com.example.data.HebrewConcordanceEntry
import com.example.data.TegmcCodeEntry
import com.example.utils.CcatParser
import com.example.utils.GrammaticalGlossary
import com.example.utils.GreekSyntaxAnalyzer
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.InputStreamReader
import java.util.zip.GZIPInputStream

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
    fun grammarRules54HavePlainExplanationsAndResolveAllBibleRefs() {
        val dataDir = resolveAssetsDataDir()
        assertFalse(
            "El archivo del curso de 6 módulos debe haberse eliminado",
            File(dataDir, "greek_course_lessons.json").exists()
        )

        val rulesType = object : TypeToken<List<GrammarRuleEntry>>() {}.type
        val rules: List<GrammarRuleEntry> = gson.fromJson(
            File(dataDir, "greek_grammar_rules.json").readText(Charsets.UTF_8),
            rulesType
        )
        assertEquals(54, rules.size)

        val bookCache = mutableMapOf<String, BookCorpus>()
        val hebCache = mutableMapOf<String, BookCorpus>()
        val hebrewRegex = Regex("[\\u0590-\\u05FF]")
        rules.forEach { rule ->
            assertTrue("Regla sin simpleSummary: ${rule.id}", rule.simpleSummary.isNotBlank())
            assertTrue("Regla sin plainExplanation (con peras y manzanas): ${rule.id}", rule.plainExplanation.isNotBlank())
            assertTrue("Regla sin detailedExplanation: ${rule.id}", rule.detailedExplanation.isNotBlank())
            assertTrue("Regla sin ejemplos bíblicos: ${rule.id}", rule.bibleRefs.isNotEmpty())
            rule.bibleRefs.forEach { ref ->
                verifyBibleRef(dataDir, bookCache, ref)
                if (ref.bookId.startsWith("lxx_") && hebrewRegex.containsMatchIn(ref.greekSnippet)) {
                    val hebBook = hebCache.getOrPut(ref.bookId) {
                        readGzipBookCorpus(File(dataDir, "hebrew_books/${ref.bookId}.json.gz"))
                    }
                    val hebCh = hebBook.chapters.firstOrNull { it.c == ref.chapterKey }
                    assertNotNull("Capítulo hebreo no encontrado: ${ref.bookId} ${ref.chapterKey}", hebCh)
                    val hebVs = hebCh!!.vs.firstOrNull { it.v == ref.verseKey }
                    assertNotNull("Versículo hebreo no encontrado: ${ref.bookId} ${ref.chapterKey}:${ref.verseKey}", hebVs)
                    assertTrue("Versículo hebreo vacío: ${ref.bookId} ${ref.chapterKey}:${ref.verseKey}", hebVs!!.w.isNotEmpty())
                }
            }
        }
    }

    @Test
    fun glossaryHasAtLeast80TermsWithPlainExplanations() {
        val terms = GrammaticalGlossary.TERMINOLOGY_ENTRIES
        assertTrue("El glosario debe tener al menos 80 términos (actual: ${terms.size})", terms.size >= 80)
        terms.forEach { term ->
            assertTrue("Término sin nombre en español", term.spanishTerm.isNotBlank())
            assertTrue("Término sin equivalencia técnica: ${term.spanishTerm}", term.englishTerm.isNotBlank())
            assertTrue("Término sin categoría: ${term.spanishTerm}", term.category.isNotBlank())
            assertTrue("Término sin nota técnica: ${term.spanishTerm}", term.note.isNotBlank())
            assertTrue("Término sin explicación 'con peras y manzanas': ${term.spanishTerm}", term.plainExplanation.isNotBlank())
        }
    }

    @Test
    fun deterministicVerseAndWordAnalyzersProduceCompleteSpanishExplanations() {
        val dataDir = resolveAssetsDataDir()

        // 1. Greek NT: John 1:1 (Colwell / anarthrous predicate noun / imperfect / prepositions)
        val jhn = readBookCorpus(dataDir, "nt_jhn")
        val jhnCh1 = jhn.chapters.first { it.c == "1" }
        val jhn1_1 = jhnCh1.vs.first { it.v == "1" }
        val jhnWords = CcatParser.buildVerseWordDataList(
            book = jhn,
            chapterKey = "1",
            verse = jhn1_1,
            tbesgAll = null,
            occurrenceIndex = emptyMap(),
            ntGlossMap = null
        )
        val jhnReport = GreekSyntaxAnalyzer.analyzeVerseSyntax(jhnWords)
        assertFalse(jhnReport.isHebrew)
        assertTrue(jhnReport.sentenceSkeleton.isNotBlank())
        assertTrue(jhnReport.plainOverview.isNotBlank())
        assertEquals(jhnWords.size, jhnReport.wordMap.size)
        assertTrue(jhnReport.items.isNotEmpty())
        assertTrue(jhnReport.detectedRuleIds.isNotEmpty())

        val firstGreekDetail = GreekSyntaxAnalyzer.buildWordSyntaxDetail(jhnWords.first(), jhnWords, null)
        assertTrue(firstGreekDetail.plainHereExplanation.isNotBlank())

        // 2. Hebrew OT: Genesis 1:1 (VSO, Qatal/binyan, construct, direct object marker את, inseparable prefixes)
        val hebGen = readGzipBookCorpus(File(dataDir, "hebrew_books/lxx_gen.json.gz"))
        val hebCh1 = hebGen.chapters.first { it.c == "1" }
        val heb1_1 = hebCh1.vs.first { it.v == "1" }
        val hebWords = CcatParser.buildVerseWordDataList(
            book = hebGen,
            chapterKey = "1",
            verse = heb1_1,
            tbesgAll = null,
            occurrenceIndex = emptyMap(),
            ntGlossMap = null
        )
        val hebReport = GreekSyntaxAnalyzer.analyzeVerseSyntax(hebWords)
        assertTrue(hebReport.isHebrew)
        assertTrue(hebReport.sentenceSkeleton.isNotBlank())
        assertTrue(hebReport.plainOverview.isNotBlank())
        assertEquals(hebWords.size, hebReport.wordMap.size)
        assertTrue(hebReport.items.isNotEmpty())
        assertTrue(hebReport.detectedRuleIds.any { it.startsWith("hebreo_") })

        val firstHebDetail = GreekSyntaxAnalyzer.buildWordSyntaxDetail(hebWords.first(), hebWords, null)
        assertTrue(firstHebDetail.plainHereExplanation.isNotBlank())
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

    private fun readGzipBookCorpus(file: File): BookCorpus {
        assertTrue("Falta ${file.path}", file.exists())
        return file.inputStream().use { raw ->
            GZIPInputStream(raw).use { gz ->
                InputStreamReader(gz, Charsets.UTF_8).use { reader ->
                    gson.fromJson(reader, BookCorpus::class.java)
                }
            }
        }
    }

    @Test
    fun hebrewOtBooksHgibNtBooksAndHebrewIndexAreValid() {
        val dataDir = resolveAssetsDataDir()
        val catalogType = object : TypeToken<List<BibleBookMeta>>() {}.type
        val catalog: List<BibleBookMeta> = gson.fromJson(
            File(dataDir, "bible_catalog.json").readText(Charsets.UTF_8),
            catalogType
        )
        val otBooks = catalog.filter { it.testament == "LXX" }
        val ntBooks = catalog.filter { it.testament == "NT" }
        assertEquals(39, otBooks.size)
        assertEquals(27, ntBooks.size)

        otBooks.forEach { book ->
            val f = File(dataDir, "hebrew_books/${book.id}.json.gz")
            assertTrue("Falta archivo hebreo AT para ${book.id}", f.exists())
        }
        ntBooks.forEach { book ->
            val f = File(dataDir, "nt_hgib_books/${book.id}.json.gz")
            assertTrue("Falta archivo HGIB NT para ${book.id}", f.exists())
        }

        val hebGen = readGzipBookCorpus(File(dataDir, "hebrew_books/lxx_gen.json.gz"))
        assertEquals("HEB", hebGen.testament)
        val gen1_1 = hebGen.chapters.first { it.c == "1" }.vs.first { it.v == "1" }
        assertTrue("Génesis 1:1 hebreo debe tener palabras", gen1_1.w.isNotEmpty())
        assertTrue(gen1_1.w.any { !it.g.isNullOrBlank() && it.s?.startsWith("H") == true })

        val hgibMat = readGzipBookCorpus(File(dataDir, "nt_hgib_books/nt_mat.json.gz"))
        assertEquals("NT", hgibMat.testament)
        val mat1_1 = hgibMat.chapters.first { it.c == "1" }.vs.first { it.v == "1" }
        assertTrue("Mateo 1:1 HGIB debe tener palabras", mat1_1.w.isNotEmpty())
        assertTrue(mat1_1.w.any { !it.g.isNullOrBlank() && it.s?.startsWith("G") == true })

        val indexFile = File(dataDir, "hebrew_lemma_index.json.gz")
        assertTrue("Falta hebrew_lemma_index.json.gz", indexFile.exists())
        val hebIdx: List<HebrewConcordanceEntry> = indexFile.inputStream().use { raw ->
            GZIPInputStream(raw).use { gz ->
                InputStreamReader(gz, Charsets.UTF_8).use { reader ->
                    val type = object : TypeToken<List<HebrewConcordanceEntry>>() {}.type
                    gson.fromJson(reader, type)
                }
            }
        }
        assertTrue("Índice hebreo debe tener > 5000 entradas", hebIdx.size > 5000)
        assertTrue(hebIdx.any { it.s == "H430" && it.books.contains("lxx_gen") })

        // Verify AAPT2-compatible dual reader (handles both GZIPped and plain decompressed JSON streams)
        val hebGenBytes = File(dataDir, "hebrew_books/lxx_gen.json.gz").readBytes()
        val decompressedBytes = java.io.ByteArrayInputStream(hebGenBytes).let { GZIPInputStream(it).readBytes() }
        for (payload in listOf(hebGenBytes, decompressedBytes)) {
            val buffered = java.io.BufferedInputStream(java.io.ByteArrayInputStream(payload), 8192)
            buffered.mark(2)
            val b0 = buffered.read()
            val b1 = buffered.read()
            buffered.reset()
            val stream = if (b0 == 0x1f && b1 == 0x8b) GZIPInputStream(buffered) else buffered
            val parsed = InputStreamReader(stream, Charsets.UTF_8).use { gson.fromJson(it, BookCorpus::class.java) }
            assertEquals("HEB", parsed.testament)
            assertEquals(50, parsed.chapters.size)
            assertEquals(31, parsed.chapters.first { it.c == "1" }.vs.size)
        }
    }

    @Test
    fun embeddedSpanishStrongDictionariesAreValid() {
        val dataDir = resolveAssetsDataDir()
        val grFile = File(dataDir, "diccionario_griego_strong.json")
        val hebFile = File(dataDir, "diccionario_hebreo_strong.json")
        assertTrue("Falta diccionario_griego_strong.json", grFile.exists())
        assertTrue("Falta diccionario_hebreo_strong.json", hebFile.exists())

        val grEntries = mutableMapOf<String, com.example.data.StrongDictionaryEntry>()
        grFile.bufferedReader(Charsets.UTF_8).use { reader ->
            com.example.data.OpenStrongsRepository.streamEntriesFromReader(reader, "G") {
                grEntries[it.code] = it
            }
        }
        assertEquals(5624, grEntries.size)
        val g2316 = grEntries["G2316"]
        assertNotNull(g2316)
        assertTrue(g2316!!.strongsDef.contains("Dios"))

        val hebEntries = mutableMapOf<String, com.example.data.StrongDictionaryEntry>()
        hebFile.bufferedReader(Charsets.UTF_8).use { reader ->
            com.example.data.OpenStrongsRepository.streamEntriesFromReader(reader, "H") {
                hebEntries[it.code] = it
            }
        }
        assertEquals(8680, hebEntries.size)
        val h430 = hebEntries["H430"]
        assertNotNull(h430)
        assertTrue(h430!!.strongsDef.contains("Dios"))
        assertNotNull(hebEntries["H9001"])
    }

    @Test
    fun wholeBibleVerseConcordanceShardsAreValidAndCoverOtAndNt() {
        val dataDir = resolveAssetsDataDir()
        val catalogType = object : TypeToken<List<BibleBookMeta>>() {}.type
        val catalog: List<BibleBookMeta> = gson.fromJson(
            File(dataDir, "bible_catalog.json").readText(Charsets.UTF_8),
            catalogType
        )
        assertEquals(66, catalog.size)

        val greekDir = File(dataDir, "concordance_greek")
        val hebrewDir = File(dataDir, "concordance_hebrew")
        assertTrue("Falta concordance_greek", greekDir.isDirectory)
        assertTrue("Falta concordance_hebrew", hebrewDir.isDirectory)
        assertTrue("Falta concordance_greek/uncoded.json", File(greekDir, "uncoded.json").exists())
        assertTrue("Falta concordance_hebrew/uncoded.json", File(hebrewDir, "uncoded.json").exists())
        for (i in 0 until 20) {
            assertTrue("Falta shard greek $i", File(greekDir, "shard_$i.json").exists())
            assertTrue("Falta shard hebrew $i", File(hebrewDir, "shard_$i.json").exists())
        }

        val mapType = object : TypeToken<Map<String, List<String>>>() {}.type
        assertEquals("G2316", com.example.data.CorpusRepository.normalizeConcordanceCode("G2316"))
        assertEquals("G976", com.example.data.CorpusRepository.normalizeConcordanceCode("G0976"))
        assertEquals("G2424", com.example.data.CorpusRepository.normalizeConcordanceCode("G2424G"))
        assertEquals("H430", com.example.data.CorpusRepository.normalizeConcordanceCode("H0430"))

        val shard16: Map<String, List<String>> = gson.fromJson(
            File(greekDir, "shard_${2316 % 20}.json").readText(Charsets.UTF_8),
            mapType
        )
        val g2316Refs = shard16["G2316"] ?: emptyList()
        assertTrue("G2316 debe tener > 1000 apariciones", g2316Refs.size > 1000)
        val parsedGreek = g2316Refs.mapNotNull {
            com.example.data.CorpusRepository.parseCompactConcordanceRef(it, catalog, isHebrew = false)
        }
        assertEquals(g2316Refs.size, parsedGreek.size)
        assertTrue("G2316 debe tener citas en AT LXX", parsedGreek.any { it.testament == "LXX" && it.bookId == "lxx_gen" })
        assertTrue("G2316 debe tener citas en NT", parsedGreek.any { it.testament == "NT" && it.bookId == "nt_mat" })
        assertTrue("G2316 debe tener citas en Apocalipsis", parsedGreek.any { it.testament == "NT" && it.bookId == "nt_rev" })

        val shard10: Map<String, List<String>> = gson.fromJson(
            File(hebrewDir, "shard_${430 % 20}.json").readText(Charsets.UTF_8),
            mapType
        )
        val h430Refs = shard10["H430"] ?: emptyList()
        assertTrue("H430 debe tener > 1000 apariciones en AT", h430Refs.size > 1000)
        val parsedHeb = h430Refs.mapNotNull {
            com.example.data.CorpusRepository.parseCompactConcordanceRef(it, catalog, isHebrew = true)
        }
        assertEquals(h430Refs.size, parsedHeb.size)
        assertTrue("H430 debe citar solo AT hebreo", parsedHeb.all { it.testament == "HEB" })
        assertTrue("H430 debe incluir Génesis 1:1", parsedHeb.any { it.bookId == "lxx_gen" && it.chapterKey == "1" && it.verseKey == "1" })
        assertTrue("H430 debe incluir Malaquías", parsedHeb.any { it.bookId == "lxx_mal" })
    }
}
