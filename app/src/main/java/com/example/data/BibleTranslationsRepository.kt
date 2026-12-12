package com.example.data

import android.content.Context
import android.util.LruCache
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

data class BibleVersionMeta(
    val id: String,
    val abbreviation: String,
    val title: String,
    val assetPath: String
)

data class BibleVerseTranslation(
    val version: BibleVersionMeta,
    val text: String?,
    val verseRangeNote: String? = null
)

private data class ParsedVerseSpan(
    val text: String,
    val rangeNote: String?
)

class BibleTranslationsRepository(private val context: Context) {

    val versions: List<BibleVersionMeta> = listOf(
        BibleVersionMeta(
            id = "RVR1960",
            abbreviation = "RVR1960",
            title = "Biblia Reina Valera 1960",
            assetPath = "data/RVR1960_vid_149.json"
        ),
        BibleVersionMeta(
            id = "NVI",
            abbreviation = "NVI",
            title = "Nueva Versión Internacional",
            assetPath = "data/NVI_vid_1637.json"
        ),
        BibleVersionMeta(
            id = "RVA2015",
            abbreviation = "RVA2015",
            title = "Reina Valera Actualizada",
            assetPath = "data/RVA2015_vid_1782.json"
        ),
        BibleVersionMeta(
            id = "DHHS94",
            abbreviation = "DHHS94",
            title = "Dios Habla Hoy Estándar",
            assetPath = "data/DHHS94_vid_1846.json"
        ),
        BibleVersionMeta(
            id = "TLA",
            abbreviation = "TLA",
            title = "Traducción en Lenguaje Actual",
            assetPath = "data/TLA_vid_176.json"
        )
    )

    // Cache by USFM book code (e.g. "GEN") -> versionId -> chapterKey -> verseKey -> ParsedVerseSpan
    private val bookTranslationsCache =
        LruCache<String, Map<String, Map<String, Map<String, ParsedVerseSpan>>>>(3)
    private val loadMutex = Mutex()

    suspend fun getVerseTranslations(
        bookId: String,
        chapterKey: String,
        verseKey: String
    ): List<BibleVerseTranslation> {
        val usfmBook = BOOK_ID_TO_USFM[bookId] ?: return emptyList()
        val bookData = loadOrGetBookTranslations(usfmBook)
        val normalizedVerseKey = normalizeVerseKey(verseKey)

        return versions.map { version ->
            val chapterMap = bookData[version.id]?.get(chapterKey)
            val span = chapterMap?.get(verseKey)
                ?: normalizedVerseKey?.let { chapterMap?.get(it) }
            BibleVerseTranslation(
                version = version,
                text = span?.text,
                verseRangeNote = span?.rangeNote
            )
        }
    }

    suspend fun getChapterVersesTranslations(
        bookId: String,
        chapterKey: String,
        verseKeys: List<String>
    ): Map<String, List<BibleVerseTranslation>> {
        val usfmBook = BOOK_ID_TO_USFM[bookId] ?: return emptyMap()
        val bookData = loadOrGetBookTranslations(usfmBook)

        return verseKeys.associateWith { verseKey ->
            val normalizedVerseKey = normalizeVerseKey(verseKey)
            versions.map { version ->
                val chapterMap = bookData[version.id]?.get(chapterKey)
                val span = chapterMap?.get(verseKey)
                    ?: normalizedVerseKey?.let { chapterMap?.get(it) }
                BibleVerseTranslation(
                    version = version,
                    text = span?.text,
                    verseRangeNote = span?.rangeNote
                )
            }
        }
    }

    private suspend fun loadOrGetBookTranslations(
        usfmBook: String
    ): Map<String, Map<String, Map<String, ParsedVerseSpan>>> {
        synchronized(bookTranslationsCache) {
            bookTranslationsCache.get(usfmBook)
        }?.let { return it }

        return loadMutex.withLock {
            synchronized(bookTranslationsCache) {
                bookTranslationsCache.get(usfmBook)
            }?.let { return@withLock it }

            val loaded = withContext(Dispatchers.IO) {
                coroutineScope {
                    versions.map { version ->
                        async {
                            version.id to streamExtractBook(version.assetPath, usfmBook)
                        }
                    }.awaitAll().toMap()
                }
            }

            synchronized(bookTranslationsCache) {
                bookTranslationsCache.put(usfmBook, loaded)
            }
            loaded
        }
    }

    private fun streamExtractBook(
        assetPath: String,
        targetUsfm: String
    ): Map<String, Map<String, ParsedVerseSpan>> {
        val chaptersOut = HashMap<String, Map<String, ParsedVerseSpan>>()
        context.assets.open(assetPath).use { stream ->
            JsonReader(BufferedReader(InputStreamReader(stream, Charsets.UTF_8), 16384)).use { reader ->
                reader.beginObject()
                while (reader.hasNext()) {
                    val key = reader.nextName()
                    if (key == "books") {
                        reader.beginArray()
                        while (reader.hasNext()) {
                            val found = readBookIfMatches(reader, targetUsfm, chaptersOut)
                            if (found) {
                                // Drain remaining array entries quickly without parsing
                                while (reader.hasNext()) {
                                    reader.skipValue()
                                }
                                break
                            }
                        }
                        reader.endArray()
                    } else {
                        reader.skipValue()
                    }
                }
                reader.endObject()
            }
        }
        return chaptersOut
    }

    private fun readBookIfMatches(
        reader: JsonReader,
        targetUsfm: String,
        chaptersOut: MutableMap<String, Map<String, ParsedVerseSpan>>
    ): Boolean {
        var matched = false
        reader.beginObject()
        while (reader.hasNext()) {
            val field = reader.nextName()
            when {
                field == "usfm" -> {
                    val usfm = if (reader.peek() == JsonToken.STRING) reader.nextString() else {
                        reader.skipValue()
                        ""
                    }
                    matched = usfm.equals(targetUsfm, ignoreCase = true)
                }
                field == "chapters" && matched -> {
                    reader.beginArray()
                    while (reader.hasNext()) {
                        readChapter(reader, chaptersOut)
                    }
                    reader.endArray()
                }
                else -> reader.skipValue()
            }
        }
        reader.endObject()
        return matched
    }

    private fun readChapter(
        reader: JsonReader,
        chaptersOut: MutableMap<String, Map<String, ParsedVerseSpan>>
    ) {
        var chapterKey = ""
        val verseMap = HashMap<String, ParsedVerseSpan>()
        reader.beginObject()
        while (reader.hasNext()) {
            val field = reader.nextName()
            when (field) {
                "usfm" -> {
                    val chUsfm = if (reader.peek() == JsonToken.STRING) reader.nextString() else {
                        reader.skipValue()
                        ""
                    }
                    chapterKey = chUsfm.substringAfter('.', "")
                }
                "items" -> {
                    var seenFirstVerse = false
                    reader.beginArray()
                    while (reader.hasNext()) {
                        readChapterItem(reader, seenFirstVerse, verseMap)?.let { isVerse ->
                            if (isVerse) seenFirstVerse = true
                        }
                    }
                    reader.endArray()
                }
                else -> reader.skipValue()
            }
        }
        reader.endObject()
        if (chapterKey.isNotEmpty() && verseMap.isNotEmpty()) {
            chaptersOut[chapterKey] = verseMap
        }
    }

    /**
     * Returns true if the item was a "verse" item, false/null otherwise.
     */
    private fun readChapterItem(
        reader: JsonReader,
        seenFirstVerse: Boolean,
        verseMap: MutableMap<String, ParsedVerseSpan>
    ): Boolean? {
        var itemType = ""
        val verseNumbers = ArrayList<Int>(2)
        val lines = ArrayList<String>(4)

        reader.beginObject()
        while (reader.hasNext()) {
            when (reader.nextName()) {
                "type" -> {
                    itemType = if (reader.peek() == JsonToken.STRING) reader.nextString() else {
                        reader.skipValue()
                        ""
                    }
                }
                "verse_numbers" -> {
                    reader.beginArray()
                    while (reader.hasNext()) {
                        if (reader.peek() == JsonToken.NUMBER) {
                            verseNumbers.add(reader.nextInt())
                        } else {
                            reader.skipValue()
                        }
                    }
                    reader.endArray()
                }
                "lines" -> {
                    reader.beginArray()
                    while (reader.hasNext()) {
                        if (reader.peek() == JsonToken.STRING) {
                            val line = reader.nextString().trim()
                            if (line.isNotEmpty()) lines.add(line)
                        } else {
                            reader.skipValue()
                        }
                    }
                    reader.endArray()
                }
                else -> reader.skipValue()
            }
        }
        reader.endObject()

        if (lines.isEmpty()) return itemType == "verse"
        val joined = lines.joinToString(" ").replace(MULTI_SPACE_REGEX, " ").trim()
        if (joined.isEmpty()) return itemType == "verse"

        if (itemType == "label" && !seenFirstVerse) {
            val prev = verseMap["Título"]
            val combined = if (prev == null) joined else "${prev.text} $joined"
            verseMap["Título"] = ParsedVerseSpan(text = combined, rangeNote = null)
            return false
        }

        if (itemType == "verse" && verseNumbers.isNotEmpty()) {
            val rangeNote = if (verseNumbers.size > 1) {
                "vv. ${verseNumbers.first()}–${verseNumbers.last()}"
            } else {
                null
            }
            for (vNum in verseNumbers) {
                val key = vNum.toString()
                val existing = verseMap[key]
                verseMap[key] = if (existing == null) {
                    ParsedVerseSpan(text = joined, rangeNote = rangeNote)
                } else {
                    ParsedVerseSpan(
                        text = "${existing.text} $joined",
                        rangeNote = existing.rangeNote ?: rangeNote
                    )
                }
            }
            return true
        }

        return itemType == "verse"
    }

    private fun normalizeVerseKey(verseKey: String): String? {
        if (verseKey == "Título") return null
        if (verseKey.all { it.isDigit() }) return null
        // For rare sub-verse markers like "4b", map only single letter a/b if <=1 letter?
        // Note: LXX-only additions (e.g. 1 Kings 12:24a..z) should NOT alias to verse 24.
        return null
    }

    companion object {
        private val MULTI_SPACE_REGEX = Regex("\\s+")

        val BOOK_ID_TO_USFM: Map<String, String> = mapOf(
            "lxx_gen" to "GEN",
            "lxx_exod" to "EXO",
            "lxx_lev" to "LEV",
            "lxx_num" to "NUM",
            "lxx_deut" to "DEU",
            "lxx_josh_b" to "JOS",
            "lxx_judg_b" to "JDG",
            "lxx_ruth" to "RUT",
            "lxx_1sam" to "1SA",
            "lxx_2sam" to "2SA",
            "lxx_1kgs" to "1KI",
            "lxx_2kgs" to "2KI",
            "lxx_1chr" to "1CH",
            "lxx_2chr" to "2CH",
            "lxx_ezra" to "EZR",
            "lxx_neh" to "NEH",
            "lxx_esth" to "EST",
            "lxx_job" to "JOB",
            "lxx_ps" to "PSA",
            "lxx_prov" to "PRO",
            "lxx_qoh" to "ECC",
            "lxx_cant" to "SNG",
            "lxx_isa" to "ISA",
            "lxx_jer" to "JER",
            "lxx_lam" to "LAM",
            "lxx_ezek" to "EZK",
            "lxx_dan_th" to "DAN",
            "lxx_hos" to "HOS",
            "lxx_joel" to "JOL",
            "lxx_amos" to "AMO",
            "lxx_obad" to "OBA",
            "lxx_jonah" to "JON",
            "lxx_mic" to "MIC",
            "lxx_nah" to "NAM",
            "lxx_hab" to "HAB",
            "lxx_zeph" to "ZEP",
            "lxx_hag" to "HAG",
            "lxx_zech" to "ZEC",
            "lxx_mal" to "MAL",
            "nt_mat" to "MAT",
            "nt_mrk" to "MRK",
            "nt_luk" to "LUK",
            "nt_jhn" to "JHN",
            "nt_act" to "ACT",
            "nt_rom" to "ROM",
            "nt_1co" to "1CO",
            "nt_2co" to "2CO",
            "nt_gal" to "GAL",
            "nt_eph" to "EPH",
            "nt_php" to "PHP",
            "nt_col" to "COL",
            "nt_1th" to "1TH",
            "nt_2th" to "2TH",
            "nt_1ti" to "1TI",
            "nt_2ti" to "2TI",
            "nt_tit" to "TIT",
            "nt_phm" to "PHM",
            "nt_heb" to "HEB",
            "nt_jas" to "JAS",
            "nt_1pe" to "1PE",
            "nt_2pe" to "2PE",
            "nt_1jn" to "1JN",
            "nt_2jn" to "2JN",
            "nt_3jn" to "3JN",
            "nt_jud" to "JUD",
            "nt_rev" to "REV"
        )
    }
}
