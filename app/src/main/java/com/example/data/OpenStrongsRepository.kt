package com.example.data

import android.content.ComponentCallbacks2
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.LruCache
import com.google.gson.stream.JsonReader
import com.google.gson.stream.JsonToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.Reader

data class StrongDictionaryEntry(
    val code: String,
    val lemma: String,
    val translit: String,
    val pronunciation: String,
    val derivation: String,
    val strongsDef: String,
    val kjvDef: String,
    val partOfSpeech: String = ""
) {
    fun toFormattedSpanishText(): String = buildString {
        if (partOfSpeech.isNotBlank() && partOfSpeech != "-") {
            append("Categoría: ").append(partOfSpeech.trim())
        }
        if (pronunciation.isNotBlank() && pronunciation != "-") {
            if (isNotEmpty()) append(" · ")
            append("Pronunciación: ").append(pronunciation.trim())
        }
        if (strongsDef.isNotBlank() && strongsDef != "-") {
            if (isNotEmpty()) append("\n\n")
            append("Definición: ").append(strongsDef.trim())
        }
        if (kjvDef.isNotBlank() && kjvDef != "-") {
            if (isNotEmpty()) append("\n\n")
            append("Uso / traducción: ").append(kjvDef.trim())
        }
        if (derivation.isNotBlank() && derivation != "-") {
            if (isNotEmpty()) append("\n\n")
            append("Origen: ").append(derivation.trim())
        }
    }

    fun toFormattedEnglishText(): String = toFormattedSpanishText()

    fun toConciseSpanishGloss(): String =
        OpenStrongsRepository.extractConciseSpanishGloss(strongsDef, kjvDef)
}

data class OpenStrongsStatus(
    val isReady: Boolean = false,
    val isDownloading: Boolean = false,
    val greekCount: Int = 0,
    val hebrewCount: Int = 0,
    val error: String? = null
)

class OpenStrongsRepository(context: Context) {

    private val appContext = context.applicationContext
    private val dbHelper = StrongsDbHelper(appContext)
    private val entryCache = LruCache<String, StrongDictionaryEntry>(256)
    private val searchCache = LruCache<String, List<StrongDictionaryEntry>>(32)
    private val syncMutex = Mutex()

    @Suppress("DEPRECATION")
    fun trimMemory(level: Int) {
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL ||
                level >= ComponentCallbacks2.TRIM_MEMORY_MODERATE -> {
                synchronized(entryCache) { entryCache.evictAll() }
                synchronized(searchCache) { searchCache.evictAll() }
            }
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
                level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> {
                synchronized(entryCache) { entryCache.trimToSize(64) }
                synchronized(searchCache) { searchCache.evictAll() }
            }
        }
    }

    fun getStatus(): OpenStrongsStatus {
        val (gr, heb) = dbHelper.getCounts()
        return OpenStrongsStatus(
            isReady = gr >= EXPECTED_MIN_GREEK && heb >= EXPECTED_MIN_HEBREW,
            isDownloading = false,
            greekCount = gr,
            hebrewCount = heb,
            error = null
        )
    }

    suspend fun ensureDownloaded(): Result<OpenStrongsStatus> = ensureLoaded()

    suspend fun ensureLoaded(): Result<OpenStrongsStatus> = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            runCatching {
                val (existingGr, existingHeb) = dbHelper.getCounts()
                if (existingGr >= EXPECTED_MIN_GREEK && existingHeb >= EXPECTED_MIN_HEBREW) {
                    return@runCatching OpenStrongsStatus(
                        isReady = true,
                        isDownloading = false,
                        greekCount = existingGr,
                        hebrewCount = existingHeb
                    )
                }

                if (existingGr < EXPECTED_MIN_GREEK) {
                    indexBundledDictionaryAsset(GREEK_ASSET_PATH, testament = "G")
                }

                if (existingHeb < EXPECTED_MIN_HEBREW) {
                    indexBundledDictionaryAsset(HEBREW_ASSET_PATH, testament = "H")
                }

                val (gr, heb) = dbHelper.getCounts()
                if (gr == 0 || heb == 0) {
                    error("No se pudieron indexar los diccionarios Strong integrados.")
                }
                synchronized(entryCache) { entryCache.evictAll() }
                synchronized(searchCache) { searchCache.evictAll() }
                OpenStrongsStatus(
                    isReady = true,
                    isDownloading = false,
                    greekCount = gr,
                    hebrewCount = heb
                )
            }
        }
    }

    suspend fun loadGreekGlossAndLemmaMaps(): Pair<Map<String, String>, Map<String, String>> =
        withContext(Dispatchers.IO) {
            val status = getStatus()
            if (!status.isReady) {
                ensureLoaded()
            }
            dbHelper.loadGreekGlossAndLemmaMaps()
        }

    suspend fun lookup(
        strongCode: String,
        fallbackLemma: String = "",
        isHebrew: Boolean = false
    ): StrongDictionaryEntry? = withContext(Dispatchers.IO) {
        val normalized = normalizeCode(strongCode)
        if (normalized != null) {
            synchronized(entryCache) {
                entryCache.get(normalized)?.let { return@withContext it }
            }
            val candidates = buildLookupCandidates(strongCode)
            val hit = dbHelper.findByCodes(candidates)
            if (hit != null) {
                synchronized(entryCache) {
                    entryCache.put(normalized, hit)
                }
                return@withContext hit
            }
        }
        val cleanLemma = fallbackLemma.trim()
        if (cleanLemma.isNotEmpty()) {
            val testament = if (isHebrew) "H" else "G"
            val lemmaCacheKey = "$testament:$cleanLemma"
            synchronized(entryCache) {
                entryCache.get(lemmaCacheKey)?.let { return@withContext it }
            }
            val lemmaHit = dbHelper.findByLemma(cleanLemma, testament)
            if (lemmaHit != null) {
                synchronized(entryCache) {
                    entryCache.put(lemmaCacheKey, lemmaHit)
                }
                return@withContext lemmaHit
            }
        }
        null
    }

    suspend fun search(query: String, limit: Int = 40): List<StrongDictionaryEntry> =
        withContext(Dispatchers.IO) {
            val q = query.trim()
            if (q.length < 2) return@withContext emptyList()
            val cacheKey = "${q.lowercase()}|$limit"
            synchronized(searchCache) { searchCache.get(cacheKey) }?.let { return@withContext it }
            val exactCandidates = if (EXACT_CANDIDATE_REGEX.matches(q)) {
                buildLookupCandidates(q)
            } else {
                emptyList()
            }
            val result = dbHelper.search(q, exactCandidates, limit)
            synchronized(searchCache) { searchCache.put(cacheKey, result) }
            result
        }

    private fun indexBundledDictionaryAsset(assetPath: String, testament: String) {
        appContext.assets.open(assetPath).use { rawStream ->
            BufferedReader(
                InputStreamReader(BufferedInputStream(rawStream, 32768), Charsets.UTF_8),
                32768
            ).use { reader ->
                val batch = ArrayList<StrongDictionaryEntry>(500)
                streamEntriesFromReader(reader, testament) { entry ->
                    batch.add(entry)
                    if (batch.size >= 500) {
                        dbHelper.insertBatch(batch, testament)
                        batch.clear()
                    }
                }
                if (batch.isNotEmpty()) {
                    dbHelper.insertBatch(batch, testament)
                    batch.clear()
                }
            }
        }
    }

    private fun buildLookupCandidates(raw: String): List<String> {
        val upper = raw.trim().uppercase()
        val m = CANDIDATE_PARSE_REGEX.find(upper) ?: return listOf(upper)
        val prefix = m.groupValues[1]
        val num = m.groupValues[2].toIntOrNull() ?: return listOf(upper)
        val suffix = m.groupValues[3]
        val list = linkedSetOf<String>()
        if (prefix.isNotEmpty()) {
            if (suffix.isNotEmpty()) list.add("$prefix$num$suffix")
            list.add("$prefix$num")
            list.add(upper)
        } else {
            list.add("G$num$suffix")
            list.add("H$num$suffix")
            list.add("G$num")
            list.add("H$num")
        }
        return list.toList()
    }

    private class StrongsDbHelper(context: Context) :
        SQLiteOpenHelper(context, "openscriptures_strongs.db", null, DATABASE_VERSION) {

        override fun onConfigure(db: SQLiteDatabase) {
            super.onConfigure(db)
            db.enableWriteAheadLogging()
        }

        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS strongs (" +
                    "code TEXT PRIMARY KEY, " +
                    "testament TEXT NOT NULL, " +
                    "lemma TEXT NOT NULL, " +
                    "translit TEXT NOT NULL, " +
                    "pronunciation TEXT NOT NULL, " +
                    "part_of_speech TEXT NOT NULL, " +
                    "derivation TEXT NOT NULL, " +
                    "strongs_def TEXT NOT NULL, " +
                    "kjv_def TEXT NOT NULL" +
                    ")"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_strongs_testament ON strongs(testament)")
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_strongs_lemma ON strongs(testament, lemma)")
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            db.execSQL("DROP TABLE IF EXISTS strongs")
            onCreate(db)
        }

        fun getCounts(): Pair<Int, Int> {
            return runCatching {
                var gr = 0
                var heb = 0
                readableDatabase.rawQuery(
                    "SELECT testament, COUNT(*) FROM strongs GROUP BY testament",
                    null
                ).use { c ->
                    while (c.moveToNext()) {
                        when (c.getString(0)) {
                            "G" -> gr = c.getInt(1)
                            "H" -> heb = c.getInt(1)
                        }
                    }
                }
                gr to heb
            }.getOrDefault(0 to 0)
        }

        fun insertBatch(entries: List<StrongDictionaryEntry>, testament: String) {
            if (entries.isEmpty()) return
            val db = writableDatabase
            db.beginTransaction()
            val stmt = db.compileStatement(
                "INSERT OR REPLACE INTO strongs " +
                    "(code, testament, lemma, translit, pronunciation, part_of_speech, derivation, strongs_def, kjv_def) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)"
            )
            try {
                for (e in entries) {
                    stmt.clearBindings()
                    stmt.bindString(1, e.code)
                    stmt.bindString(2, testament)
                    stmt.bindString(3, e.lemma)
                    stmt.bindString(4, e.translit)
                    stmt.bindString(5, e.pronunciation)
                    stmt.bindString(6, e.partOfSpeech)
                    stmt.bindString(7, e.derivation)
                    stmt.bindString(8, e.strongsDef)
                    stmt.bindString(9, e.kjvDef)
                    stmt.executeInsert()
                }
                db.setTransactionSuccessful()
            } finally {
                stmt.close()
                db.endTransaction()
            }
        }

        fun findByCodes(candidates: List<String>): StrongDictionaryEntry? {
            if (candidates.isEmpty()) return null
            val placeholders = candidates.joinToString(",") { "?" }
            val sql = "SELECT code, lemma, translit, pronunciation, part_of_speech, derivation, strongs_def, kjv_def " +
                "FROM strongs WHERE code IN ($placeholders) LIMIT 1"
            return runCatching {
                readableDatabase.rawQuery(sql, candidates.toTypedArray()).use { c ->
                    if (c.moveToFirst()) c.toEntry() else null
                }
            }.getOrNull()
        }

        fun findByLemma(lemma: String, testament: String): StrongDictionaryEntry? {
            val sql = "SELECT code, lemma, translit, pronunciation, part_of_speech, derivation, strongs_def, kjv_def " +
                "FROM strongs WHERE testament = ? AND lemma = ? LIMIT 1"
            return runCatching {
                readableDatabase.rawQuery(sql, arrayOf(testament, lemma)).use { c ->
                    if (c.moveToFirst()) c.toEntry() else null
                }
            }.getOrNull()
        }

        fun loadGreekGlossAndLemmaMaps(): Pair<Map<String, String>, Map<String, String>> {
            val glossMap = HashMap<String, String>(6000)
            val lemmaMap = HashMap<String, String>(6000)
            runCatching {
                readableDatabase.rawQuery(
                    "SELECT code, lemma, strongs_def, kjv_def FROM strongs WHERE testament = 'G'",
                    null
                ).use { c ->
                    while (c.moveToNext()) {
                        val code = c.getString(0)
                        val lemma = c.getString(1)
                        val def = c.getString(2)
                        val usage = c.getString(3)
                        val concise = extractConciseSpanishGloss(def, usage)
                        if (concise.isNotBlank()) {
                            glossMap[code] = concise
                        }
                        if (lemma.isNotBlank() && !lemmaMap.containsKey(lemma)) {
                            lemmaMap[lemma] = code
                        }
                    }
                }
            }
            return glossMap to lemmaMap
        }

        fun search(query: String, exactCandidates: List<String>, limit: Int): List<StrongDictionaryEntry> {
            val out = mutableListOf<StrongDictionaryEntry>()
            val seen = mutableSetOf<String>()
            runCatching {
                if (exactCandidates.isNotEmpty()) {
                    val placeholders = exactCandidates.joinToString(",") { "?" }
                    val exactSql = "SELECT code, lemma, translit, pronunciation, part_of_speech, derivation, strongs_def, kjv_def " +
                        "FROM strongs WHERE code IN ($placeholders) LIMIT $limit"
                    readableDatabase.rawQuery(exactSql, exactCandidates.toTypedArray()).use { c ->
                        while (c.moveToNext()) {
                            val e = c.toEntry()
                            if (seen.add(e.code)) out.add(e)
                        }
                    }
                }
                if (out.size < limit) {
                    val rem = limit - out.size
                    val like = "%$query%"
                    val sql = "SELECT code, lemma, translit, pronunciation, part_of_speech, derivation, strongs_def, kjv_def " +
                        "FROM strongs WHERE code LIKE ? OR lemma LIKE ? OR translit LIKE ? OR strongs_def LIKE ? OR kjv_def LIKE ? " +
                        "LIMIT $rem"
                    readableDatabase.rawQuery(sql, arrayOf(like, like, like, like, like)).use { c ->
                        while (c.moveToNext()) {
                            val e = c.toEntry()
                            if (seen.add(e.code)) out.add(e)
                        }
                    }
                }
            }
            return out
        }

        private fun android.database.Cursor.toEntry(): StrongDictionaryEntry {
            return StrongDictionaryEntry(
                code = getString(0),
                lemma = getString(1),
                translit = getString(2),
                pronunciation = getString(3),
                partOfSpeech = getString(4),
                derivation = getString(5),
                strongsDef = getString(6),
                kjvDef = getString(7)
            )
        }
    }

    companion object {
        private const val DATABASE_VERSION = 2
        private const val EXPECTED_MIN_GREEK = 5000
        private const val EXPECTED_MIN_HEBREW = 8000
        private const val GREEK_ASSET_PATH = "data/diccionario_griego_strong.json"
        private const val HEBREW_ASSET_PATH = "data/diccionario_hebreo_strong.json"

        private val EXACT_CANDIDATE_REGEX = Regex("^[GHgh]?\\d+[A-Za-z]?$")
        private val CANDIDATE_PARSE_REGEX = Regex("^([GH])?0*(\\d+)([A-Z])?$")
        private val NORMALIZE_CODE_REGEX = Regex("^([GHgh])?0*(\\d+)([A-Za-z])?$")
        private val MULTI_SPACE_REGEX = Regex("\\s+")

        fun normalizeCode(raw: String, defaultPrefix: String = "G"): String? {
            val m = NORMALIZE_CODE_REGEX.find(raw.trim()) ?: return null
            val prefix = m.groupValues[1].uppercase().ifEmpty { defaultPrefix }
            val num = m.groupValues[2].toIntOrNull() ?: return null
            val suffix = m.groupValues[3].uppercase()
            return "$prefix$num$suffix"
        }

        fun extractConciseSpanishGloss(definition: String, usage: String = ""): String {
            val raw = definition.trim().ifBlank { usage.trim() }
            if (raw.isBlank() || raw == "-") return ""
            var head = raw
                .substringBefore("--")
                .substringBefore(';')
                .trim()
            if (',' in head) {
                head = head.substringBefore(',').trim()
            }
            if (head.length > 36) {
                head = head.take(33).trimEnd() + "…"
            }
            return head.trimEnd('.')
        }

        fun streamEntriesFromReader(
            reader: Reader,
            defaultPrefix: String = "G",
            onEntry: (StrongDictionaryEntry) -> Unit
        ) {
            JsonReader(reader).use { jsonReader ->
                jsonReader.isLenient = true
                jsonReader.beginArray()
                while (jsonReader.hasNext()) {
                    if (jsonReader.peek() != JsonToken.BEGIN_OBJECT) {
                        jsonReader.skipValue()
                        continue
                    }
                    var rawId = ""
                    var lemma = ""
                    var translit = ""
                    var partOfSpeech = ""
                    var phonetic = ""
                    var definition = ""
                    var origin = ""
                    var usage = ""

                    jsonReader.beginObject()
                    while (jsonReader.hasNext()) {
                        when (jsonReader.nextName()) {
                            "id" -> rawId = jsonReader.nextStringOrEmpty()
                            "lexical_form" -> lemma = jsonReader.nextStringOrEmpty()
                            "transliterated_lexical_form" -> translit = jsonReader.nextStringOrEmpty()
                            "part_of_speech" -> partOfSpeech = jsonReader.nextStringOrEmpty()
                            "phonetic_spelling" -> phonetic = jsonReader.nextStringOrEmpty()
                            "definition" -> definition = jsonReader.nextStringOrEmpty()
                            "origin" -> origin = jsonReader.nextStringOrEmpty()
                            "usage" -> usage = jsonReader.nextStringOrEmpty()
                            else -> jsonReader.skipValue()
                        }
                    }
                    jsonReader.endObject()

                    val code = normalizeCode(rawId, defaultPrefix) ?: rawId.trim().uppercase()
                    if (code.isNotEmpty()) {
                        onEntry(
                            StrongDictionaryEntry(
                                code = code,
                                lemma = lemma.trim(),
                                translit = translit.trim(),
                                pronunciation = phonetic.trim(),
                                derivation = cleanField(origin),
                                strongsDef = cleanField(definition),
                                kjvDef = cleanField(usage),
                                partOfSpeech = cleanField(partOfSpeech)
                            )
                        )
                    }
                }
                jsonReader.endArray()
            }
        }

        private fun cleanField(text: String): String {
            return MULTI_SPACE_REGEX.replace(text, " ").trim()
        }

        private fun JsonReader.nextStringOrEmpty(): String {
            return when (peek()) {
                JsonToken.NULL -> {
                    nextNull()
                    ""
                }
                JsonToken.STRING -> nextString()
                else -> {
                    skipValue()
                    ""
                }
            }
        }
    }
}
