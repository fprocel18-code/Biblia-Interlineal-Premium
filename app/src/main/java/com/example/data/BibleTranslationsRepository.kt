package com.example.data

import android.content.ComponentCallbacks2
import android.content.Context
import android.util.LruCache
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader

enum class BibleAssetFormat {
    USFM_SPAN,
    TNM_2019,
    TNM_1987
}

data class BibleVersionMeta(
    val id: String,
    val abbreviation: String,
    val title: String,
    val assetPath: String,
    val format: BibleAssetFormat = BibleAssetFormat.USFM_SPAN
)

data class BibleVerseTranslation(
    val version: BibleVersionMeta,
    val text: String?,
    val verseRangeNote: String? = null
)

internal data class ParsedVerseSpan(
    val text: String,
    val rangeNote: String?
)

class BibleTranslationsRepository(private val context: Context) {

    val versions: List<BibleVersionMeta> = DEFAULT_VERSIONS

    // Cache by USFM book code (e.g. "GEN") -> versionId -> chapterKey -> verseKey -> ParsedVerseSpan
    // Kept at 2 books to reduce heap footprint on 4 GB ARMv7 devices.
    private val bookTranslationsCache =
        LruCache<String, Map<String, Map<String, Map<String, ParsedVerseSpan>>>>(2)
    private val loadMutex = Mutex()
    // Bound parallel streaming of 7 multi-MB JSON assets to reduce GC spikes & I/O contention.
    private val streamSemaphore = Semaphore(2)

    @Suppress("DEPRECATION")
    fun trimMemory(level: Int) {
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL ||
                level >= ComponentCallbacks2.TRIM_MEMORY_MODERATE -> {
                synchronized(bookTranslationsCache) { bookTranslationsCache.evictAll() }
            }
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
                level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> {
                synchronized(bookTranslationsCache) { bookTranslationsCache.trimToSize(1) }
            }
        }
    }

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
                            streamSemaphore.withPermit {
                                version.id to streamExtractBook(version, usfmBook)
                            }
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
        version: BibleVersionMeta,
        targetUsfm: String
    ): Map<String, Map<String, ParsedVerseSpan>> {
        return context.assets.open(version.assetPath).use { stream ->
            streamExtractBookFromStream(BufferedInputStream(stream, 32768), version.format, targetUsfm)
        }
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
        private val LEADING_NUMBER_REGEX = Regex("^(\\d+)\\s+(.*)$", RegexOption.DOT_MATCHES_ALL)

        val DEFAULT_VERSIONS: List<BibleVersionMeta> = listOf(
            BibleVersionMeta(
                id = "TNM2019",
                abbreviation = "TNM 2019",
                title = "Traducción del Nuevo Mundo (2019)",
                assetPath = "data/TNM 2019.json",
                format = BibleAssetFormat.TNM_2019
            ),
            BibleVersionMeta(
                id = "TNM1987",
                abbreviation = "TNM 1987",
                title = "Traducción del Nuevo Mundo (1987)",
                assetPath = "data/TNM 1987.json",
                format = BibleAssetFormat.TNM_1987
            ),
            BibleVersionMeta(
                id = "RVR1960",
                abbreviation = "RVR1960",
                title = "Biblia Reina Valera 1960",
                assetPath = "data/RVR1960_vid_149.json",
                format = BibleAssetFormat.USFM_SPAN
            ),
            BibleVersionMeta(
                id = "NVI",
                abbreviation = "NVI",
                title = "Nueva Versión Internacional",
                assetPath = "data/NVI_vid_1637.json",
                format = BibleAssetFormat.USFM_SPAN
            ),
            BibleVersionMeta(
                id = "RVA2015",
                abbreviation = "RVA2015",
                title = "Reina Valera Actualizada",
                assetPath = "data/RVA2015_vid_1782.json",
                format = BibleAssetFormat.USFM_SPAN
            ),
            BibleVersionMeta(
                id = "DHHS94",
                abbreviation = "DHHS94",
                title = "Dios Habla Hoy Estándar",
                assetPath = "data/DHHS94_vid_1846.json",
                format = BibleAssetFormat.USFM_SPAN
            ),
            BibleVersionMeta(
                id = "TLA",
                abbreviation = "TLA",
                title = "Traducción en Lenguaje Actual",
                assetPath = "data/TLA_vid_176.json",
                format = BibleAssetFormat.USFM_SPAN
            )
        )

        internal fun streamExtractBookFromStream(
            stream: InputStream,
            format: BibleAssetFormat,
            targetUsfm: String
        ): Map<String, Map<String, ParsedVerseSpan>> {
            val chaptersOut = HashMap<String, MutableMap<String, ParsedVerseSpan>>()
            val fallbackRevOut = if (format == BibleAssetFormat.TNM_1987 && targetUsfm.equals("REV", ignoreCase = true)) {
                HashMap<String, MutableMap<String, ParsedVerseSpan>>()
            } else {
                null
            }
            JsonReader(BufferedReader(InputStreamReader(stream, Charsets.UTF_8), 16384)).use { reader ->
                reader.beginObject()
                while (reader.hasNext()) {
                    val key = reader.nextName()
                    if (key == "books") {
                        reader.beginArray()
                        while (reader.hasNext()) {
                            val found = readBookIfMatchesStatic(
                                reader = reader,
                                format = format,
                                targetUsfm = targetUsfm,
                                chaptersOut = chaptersOut,
                                fallbackRevOut = fallbackRevOut
                            )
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
            return if (chaptersOut.isNotEmpty()) chaptersOut else (fallbackRevOut ?: chaptersOut)
        }

        private fun readBookIfMatchesStatic(
            reader: JsonReader,
            format: BibleAssetFormat,
            targetUsfm: String,
            chaptersOut: MutableMap<String, MutableMap<String, ParsedVerseSpan>>,
            fallbackRevOut: MutableMap<String, MutableMap<String, ParsedVerseSpan>>? = null
        ): Boolean {
            var matched = false
            var isTnm1987JohnForRevFallback = false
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
                    field == "name" -> {
                        val bookName = if (reader.peek() == JsonToken.STRING) reader.nextString() else {
                            reader.skipValue()
                            ""
                        }
                        val normalizedName = bookName.trim().lowercase()
                        val mappedUsfm = BOOK_NAME_TO_USFM[normalizedName]
                        matched = mappedUsfm != null && mappedUsfm.equals(targetUsfm, ignoreCase = true)
                        if (!matched && fallbackRevOut != null && mappedUsfm == "JHN") {
                            isTnm1987JohnForRevFallback = true
                        }
                    }
                    field == "abbreviation" && !matched -> {
                        val abbr = if (reader.peek() == JsonToken.STRING) reader.nextString() else {
                            reader.skipValue()
                            ""
                        }
                        val normalizedAbbr = abbr.trim().lowercase().trimEnd('.')
                        val mappedUsfm = BOOK_ABBR_TO_USFM[normalizedAbbr]
                        if (mappedUsfm != null && mappedUsfm.equals(targetUsfm, ignoreCase = true)) {
                            matched = true
                        }
                    }
                    field == "chapters" && matched -> {
                        when (format) {
                            BibleAssetFormat.USFM_SPAN -> {
                                reader.beginArray()
                                while (reader.hasNext()) {
                                    readChapterStatic(reader, chaptersOut)
                                }
                                reader.endArray()
                            }
                            BibleAssetFormat.TNM_2019,
                            BibleAssetFormat.TNM_1987 -> {
                                readTnmChapters(reader, format, chaptersOut)
                            }
                        }
                    }
                    field == "chapters" && isTnm1987JohnForRevFallback && fallbackRevOut != null -> {
                        readTnm1987TrailingRevChapters(reader, fallbackRevOut)
                    }
                    else -> reader.skipValue()
                }
            }
            reader.endObject()
            return matched
        }

        private fun readTnm1987TrailingRevChapters(
            reader: JsonReader,
            revOut: MutableMap<String, MutableMap<String, ParsedVerseSpan>>
        ) {
            var seenFirstChapter1 = false
            var capturingTrailingRev = false
            var activeChapterNum = 1

            reader.beginArray()
            while (reader.hasNext()) {
                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "verses" -> {
                            reader.beginArray()
                            while (reader.hasNext()) {
                                var verseNum = 0
                                var rawText = ""
                                reader.beginObject()
                                while (reader.hasNext()) {
                                    when (reader.nextName()) {
                                        "verse" -> {
                                            verseNum = when (reader.peek()) {
                                                JsonToken.NUMBER -> reader.nextInt()
                                                JsonToken.STRING -> reader.nextString().toIntOrNull() ?: 0
                                                else -> {
                                                    reader.skipValue()
                                                    0
                                                }
                                            }
                                        }
                                        "text" -> {
                                            rawText = if (reader.peek() == JsonToken.STRING) reader.nextString() else {
                                                reader.skipValue()
                                                ""
                                            }
                                        }
                                        else -> reader.skipValue()
                                    }
                                }
                                reader.endObject()

                                if (verseNum <= 0) continue
                                var cleanedText = rawText.replace(MULTI_SPACE_REGEX, " ").trim()
                                if (cleanedText.isEmpty()) continue

                                if (verseNum == 1) {
                                    val match = LEADING_NUMBER_REGEX.matchEntire(cleanedText)
                                    val chFromText = match?.groupValues?.get(1)?.toIntOrNull()
                                    if (chFromText == 1) {
                                        if (!seenFirstChapter1) {
                                            seenFirstChapter1 = true
                                        } else {
                                            capturingTrailingRev = true
                                            activeChapterNum = 1
                                            cleanedText = match.groupValues[2].trim()
                                        }
                                    } else if (capturingTrailingRev && chFromText != null && chFromText > 1) {
                                        activeChapterNum = chFromText
                                        cleanedText = match.groupValues[2].trim()
                                    }
                                } else if (capturingTrailingRev) {
                                    val match = LEADING_NUMBER_REGEX.matchEntire(cleanedText)
                                    if (match != null && match.groupValues[1].toIntOrNull() == verseNum) {
                                        cleanedText = match.groupValues[2].trim()
                                    }
                                }

                                if (capturingTrailingRev && cleanedText.isNotEmpty()) {
                                    val verseMap = revOut.getOrPut(activeChapterNum.toString()) { HashMap() }
                                    val vKey = verseNum.toString()
                                    val existing = verseMap[vKey]
                                    verseMap[vKey] = if (existing == null) {
                                        ParsedVerseSpan(text = cleanedText, rangeNote = null)
                                    } else {
                                        ParsedVerseSpan(text = "${existing.text} $cleanedText", rangeNote = existing.rangeNote)
                                    }
                                }
                            }
                            reader.endArray()
                        }
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()
            }
            reader.endArray()
        }

        private fun readTnmChapters(
            reader: JsonReader,
            format: BibleAssetFormat,
            chaptersOut: MutableMap<String, MutableMap<String, ParsedVerseSpan>>
        ) {
            reader.beginArray()
            while (reader.hasNext()) {
                var jsonChapterNum = 0
                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "chapter" -> {
                            jsonChapterNum = when (reader.peek()) {
                                JsonToken.NUMBER -> reader.nextInt()
                                JsonToken.STRING -> reader.nextString().toIntOrNull() ?: 0
                                else -> {
                                    reader.skipValue()
                                    0
                                }
                            }
                        }
                        "verses" -> {
                            readTnmVerses(reader, format, jsonChapterNum, chaptersOut)
                        }
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()
            }
            reader.endArray()
        }

        private fun readTnmVerses(
            reader: JsonReader,
            format: BibleAssetFormat,
            jsonChapterNum: Int,
            chaptersOut: MutableMap<String, MutableMap<String, ParsedVerseSpan>>
        ) {
            var activeChapterNum = if (jsonChapterNum > 0) jsonChapterNum else 1
            var activeVerseMap: MutableMap<String, ParsedVerseSpan>? = null
            var skipActiveChapter = false

            reader.beginArray()
            while (reader.hasNext()) {
                var verseNum = 0
                var rawText = ""
                reader.beginObject()
                while (reader.hasNext()) {
                    when (reader.nextName()) {
                        "verse" -> {
                            verseNum = when (reader.peek()) {
                                JsonToken.NUMBER -> reader.nextInt()
                                JsonToken.STRING -> reader.nextString().toIntOrNull() ?: 0
                                else -> {
                                    reader.skipValue()
                                    0
                                }
                            }
                        }
                        "text" -> {
                            rawText = if (reader.peek() == JsonToken.STRING) reader.nextString() else {
                                reader.skipValue()
                                ""
                            }
                        }
                        else -> reader.skipValue()
                    }
                }
                reader.endObject()

                if (verseNum <= 0) continue
                var cleanedText = rawText.replace(MULTI_SPACE_REGEX, " ").trim()
                if (cleanedText.isEmpty()) continue

                if (format == BibleAssetFormat.TNM_1987) {
                    if (verseNum == 1) {
                        val match = LEADING_NUMBER_REGEX.matchEntire(cleanedText)
                        val chapterFromText = match?.groupValues?.get(1)?.toIntOrNull()
                        if (chapterFromText != null && chapterFromText > 0) {
                            activeChapterNum = chapterFromText
                            cleanedText = match.groupValues[2].trim()
                        }
                        val chKey = activeChapterNum.toString()
                        if (chaptersOut.containsKey(chKey)) {
                            skipActiveChapter = true
                            activeVerseMap = null
                        } else {
                            skipActiveChapter = false
                            activeVerseMap = chaptersOut.getOrPut(chKey) { HashMap() }
                        }
                    } else {
                        val match = LEADING_NUMBER_REGEX.matchEntire(cleanedText)
                        if (match != null && match.groupValues[1].toIntOrNull() == verseNum) {
                            cleanedText = match.groupValues[2].trim()
                        }
                        if (activeVerseMap == null && !skipActiveChapter) {
                            val chKey = activeChapterNum.toString()
                            if (chaptersOut.containsKey(chKey)) {
                                skipActiveChapter = true
                            } else {
                                activeVerseMap = chaptersOut.getOrPut(chKey) { HashMap() }
                            }
                        }
                    }
                    if (skipActiveChapter || cleanedText.isEmpty()) continue
                    val vKey = verseNum.toString()
                    val map = activeVerseMap ?: continue
                    val existing = map[vKey]
                    map[vKey] = if (existing == null) {
                        ParsedVerseSpan(text = cleanedText, rangeNote = null)
                    } else {
                        ParsedVerseSpan(text = "${existing.text} $cleanedText", rangeNote = existing.rangeNote)
                    }
                } else {
                    // TNM_2019
                    if (jsonChapterNum <= 0) continue
                    if (verseNum == 1) {
                        val match = LEADING_NUMBER_REGEX.matchEntire(cleanedText)
                        if (match != null && match.groupValues[1].toIntOrNull() == jsonChapterNum) {
                            cleanedText = match.groupValues[2].trim()
                        }
                    } else if (cleanedText.startsWith("$jsonChapterNum $verseNum ")) {
                        cleanedText = cleanedText.removePrefix("$jsonChapterNum $verseNum ").trim()
                    }
                    if (cleanedText.isEmpty()) continue
                    val map = activeVerseMap ?: chaptersOut.getOrPut(jsonChapterNum.toString()) { HashMap() }.also {
                        activeVerseMap = it
                    }
                    val vKey = verseNum.toString()
                    val existing = map[vKey]
                    map[vKey] = if (existing == null) {
                        ParsedVerseSpan(text = cleanedText, rangeNote = null)
                    } else {
                        ParsedVerseSpan(text = "${existing.text} $cleanedText", rangeNote = existing.rangeNote)
                    }
                }
            }
            reader.endArray()
        }

        private fun readChapterStatic(
            reader: JsonReader,
            chaptersOut: MutableMap<String, MutableMap<String, ParsedVerseSpan>>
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
                            readChapterItemStatic(reader, seenFirstVerse, verseMap)?.let { isVerse ->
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
        private fun readChapterItemStatic(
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

        val BOOK_NAME_TO_USFM: Map<String, String> = mapOf(
            "génesis" to "GEN",
            "éxodo" to "EXO",
            "levítico" to "LEV",
            "números" to "NUM",
            "deuteronomio" to "DEU",
            "josué" to "JOS",
            "jueces" to "JDG",
            "rut" to "RUT",
            "1 samuel" to "1SA",
            "2 samuel" to "2SA",
            "1 reyes" to "1KI",
            "2 reyes" to "2KI",
            "1 crónicas" to "1CH",
            "2 crónicas" to "2CH",
            "esdras" to "EZR",
            "nehemías" to "NEH",
            "ester" to "EST",
            "job" to "JOB",
            "salmos" to "PSA",
            "proverbios" to "PRO",
            "eclesiastés" to "ECC",
            "cantares" to "SNG",
            "cantar de los cantares" to "SNG",
            "el cantar de los cantares" to "SNG",
            "isaías" to "ISA",
            "jeremías" to "JER",
            "lamentaciones" to "LAM",
            "ezequiel" to "EZK",
            "daniel" to "DAN",
            "oseas" to "HOS",
            "joel" to "JOL",
            "amós" to "AMO",
            "abdías" to "OBA",
            "jonás" to "JON",
            "miqueas" to "MIC",
            "nahúm" to "NAM",
            "habacuc" to "HAB",
            "sofonías" to "ZEP",
            "ageo" to "HAG",
            "hageo" to "HAG",
            "zacarías" to "ZEC",
            "malaquías" to "MAL",
            "mateo" to "MAT",
            "marcos" to "MRK",
            "lucas" to "LUK",
            "juan" to "JHN",
            "hechos" to "ACT",
            "romanos" to "ROM",
            "1 corintios" to "1CO",
            "2 corintios" to "2CO",
            "gálatas" to "GAL",
            "efesios" to "EPH",
            "filipenses" to "PHP",
            "colosenses" to "COL",
            "1 tesalonicenses" to "1TH",
            "2 tesalonicenses" to "2TH",
            "1 timoteo" to "1TI",
            "2 timoteo" to "2TI",
            "tito" to "TIT",
            "filemón" to "PHM",
            "hebreos" to "HEB",
            "santiago" to "JAS",
            "1 pedro" to "1PE",
            "2 pedro" to "2PE",
            "1 juan" to "1JN",
            "2 juan" to "2JN",
            "3 juan" to "3JN",
            "judas" to "JUD",
            "apocalipsis" to "REV",
            "revelación" to "REV",
            "revelacion" to "REV",
            "revelación (apocalipsis)" to "REV",
            "apocalipsis (revelación)" to "REV",
            "revelación o apocalipsis" to "REV"
        )

        val BOOK_ABBR_TO_USFM: Map<String, String> = mapOf(
            "ap" to "REV",
            "apo" to "REV",
            "apoc" to "REV",
            "rev" to "REV"
        )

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
