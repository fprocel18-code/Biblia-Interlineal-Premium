package com.example.data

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
import java.io.PushbackReader
import java.net.HttpURLConnection
import java.net.URL

data class StrongDictionaryEntry(
    val code: String,
    val lemma: String,
    val translit: String,
    val pronunciation: String,
    val derivation: String,
    val strongsDef: String,
    val kjvDef: String
) {
    fun toFormattedEnglishText(): String = buildString {
        if (strongsDef.isNotBlank()) {
            append("Definition: ").append(strongsDef.trim())
        }
        if (kjvDef.isNotBlank()) {
            if (isNotEmpty()) append("\n\n")
            append("KJV usage: ").append(kjvDef.trim())
        }
        if (derivation.isNotBlank()) {
            if (isNotEmpty()) append("\n\n")
            append("Derivation: ").append(derivation.trim())
        }
    }
}

data class OpenStrongsStatus(
    val isReady: Boolean = false,
    val isDownloading: Boolean = false,
    val greekCount: Int = 0,
    val hebrewCount: Int = 0,
    val error: String? = null
)

class OpenStrongsRepository(context: Context) {

    private val dbHelper = StrongsDbHelper(context.applicationContext)
    private val entryCache = LruCache<String, StrongDictionaryEntry>(256)
    private val syncMutex = Mutex()

    fun getStatus(): OpenStrongsStatus {
        val (gr, heb) = dbHelper.getCounts()
        return OpenStrongsStatus(
            isReady = gr > 0,
            isDownloading = false,
            greekCount = gr,
            hebrewCount = heb,
            error = null
        )
    }

    suspend fun ensureDownloaded(): Result<OpenStrongsStatus> = withContext(Dispatchers.IO) {
        syncMutex.withLock {
            runCatching {
                val (existingGr, existingHeb) = dbHelper.getCounts()
                if (existingGr > 1000 && existingHeb > 1000) {
                    return@runCatching OpenStrongsStatus(
                        isReady = true,
                        isDownloading = false,
                        greekCount = existingGr,
                        hebrewCount = existingHeb
                    )
                }

                if (existingGr < 1000) {
                    downloadAndIndexDictionary(GREEK_URL, testament = "G")
                }

                if (existingHeb < 1000) {
                    downloadAndIndexDictionary(HEBREW_URL, testament = "H")
                }

                val (gr, heb) = dbHelper.getCounts()
                if (gr == 0) {
                    error("No se pudieron indexar entradas del diccionario Strong.")
                }
                synchronized(entryCache) { entryCache.evictAll() }
                OpenStrongsStatus(
                    isReady = true,
                    isDownloading = false,
                    greekCount = gr,
                    hebrewCount = heb
                )
            }
        }
    }

    suspend fun lookup(strongCode: String): StrongDictionaryEntry? = withContext(Dispatchers.IO) {
        val normalized = normalizeCode(strongCode) ?: return@withContext null
        synchronized(entryCache) {
            entryCache.get(normalized)?.let { return@withContext it }
        }
        val candidates = buildLookupCandidates(strongCode)
        val hit = dbHelper.findByCodes(candidates) ?: return@withContext null
        synchronized(entryCache) {
            entryCache.put(normalized, hit)
        }
        hit
    }

    suspend fun search(query: String, limit: Int = 30): List<StrongDictionaryEntry> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.length < 2) return@withContext emptyList()
        val exactCandidates = if (Regex("^[GHgh]?\\d+[A-Za-z]?$").matches(q)) {
            buildLookupCandidates(q)
        } else {
            emptyList()
        }
        dbHelper.search(q, exactCandidates, limit)
    }

    private fun downloadAndIndexDictionary(urlStr: String, testament: String) {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            instanceFollowRedirects = true
            connectTimeout = 15000
            readTimeout = 30000
            setRequestProperty("User-Agent", "SeptuagintaLXX-Android/1.0")
        }
        try {
            if (conn.responseCode !in 200..299) {
                error("Error HTTP ${conn.responseCode} al descargar el diccionario Strong.")
            }
            val pushback = PushbackReader(
                BufferedReader(InputStreamReader(BufferedInputStream(conn.inputStream, 16384), Charsets.UTF_8), 16384),
                1
            )
            pushback.use { reader ->
                // Advance safely to the JSON object assignment (`= {`) skipping any header comments
                var seenEquals = false
                var foundStart = false
                while (true) {
                    val chInt = reader.read()
                    if (chInt == -1) break
                    val ch = chInt.toChar()
                    if (ch == '=') {
                        seenEquals = true
                    } else if (seenEquals && ch == '{') {
                        reader.unread(chInt)
                        foundStart = true
                        break
                    } else if (seenEquals && !ch.isWhitespace()) {
                        seenEquals = false
                    }
                }
                if (!foundStart) {
                    error("Formato inválido en el archivo Strong de OpenScriptures.")
                }

                val batch = ArrayList<StrongDictionaryEntry>(500)
                JsonReader(reader).use { jsonReader ->
                    jsonReader.isLenient = true
                    jsonReader.beginObject()
                    while (jsonReader.hasNext()) {
                        val rawKey = jsonReader.nextName().trim().uppercase()
                        if (jsonReader.peek() != JsonToken.BEGIN_OBJECT) {
                            jsonReader.skipValue()
                            continue
                        }
                        var lemma = ""
                        var translit = ""
                        var pron = ""
                        var derivation = ""
                        var strongsDef = ""
                        var kjvDef = ""

                        jsonReader.beginObject()
                        while (jsonReader.hasNext()) {
                            when (jsonReader.nextName()) {
                                "lemma" -> lemma = jsonReader.nextStringOrEmpty()
                                "translit", "xlit" -> {
                                    val v = jsonReader.nextStringOrEmpty()
                                    if (translit.isEmpty()) translit = v
                                }
                                "pron" -> pron = jsonReader.nextStringOrEmpty()
                                "derivation" -> derivation = jsonReader.nextStringOrEmpty()
                                "strongs_def" -> strongsDef = jsonReader.nextStringOrEmpty()
                                "kjv_def" -> kjvDef = jsonReader.nextStringOrEmpty()
                                else -> jsonReader.skipValue()
                            }
                        }
                        jsonReader.endObject()

                        if (rawKey.isNotEmpty()) {
                            batch.add(
                                StrongDictionaryEntry(
                                    code = rawKey,
                                    lemma = lemma.trim(),
                                    translit = translit.trim(),
                                    pronunciation = pron.trim(),
                                    derivation = cleanStrongMarkup(derivation),
                                    strongsDef = cleanStrongMarkup(strongsDef),
                                    kjvDef = cleanStrongMarkup(kjvDef, stripKjvPrefix = true)
                                )
                            )
                            if (batch.size >= 500) {
                                dbHelper.insertBatch(batch, testament)
                                batch.clear()
                            }
                        }
                    }
                    jsonReader.endObject()
                }
                if (batch.isNotEmpty()) {
                    dbHelper.insertBatch(batch, testament)
                    batch.clear()
                }
            }
        } finally {
            conn.disconnect()
        }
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

    private fun cleanStrongMarkup(text: String, stripKjvPrefix: Boolean = false): String {
        var out = text.replace(BRACED_STRONG_REGEX, "$1")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (stripKjvPrefix) {
            out = out.removePrefix(":--").removePrefix("--").trim()
        }
        return out
    }

    private fun normalizeCode(raw: String): String? {
        val m = Regex("^([GHgh])?0*(\\d+)([A-Za-z])?$").find(raw.trim()) ?: return null
        val prefix = m.groupValues[1].uppercase().ifEmpty { "G" }
        val num = m.groupValues[2].toIntOrNull() ?: return null
        val suffix = m.groupValues[3].uppercase()
        return "$prefix$num$suffix"
    }

    private fun buildLookupCandidates(raw: String): List<String> {
        val upper = raw.trim().uppercase()
        val m = Regex("^([GH])?0*(\\d+)([A-Z])?$").find(upper) ?: return listOf(upper)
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
        SQLiteOpenHelper(context, "openscriptures_strongs.db", null, 1) {

        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS strongs (" +
                    "code TEXT PRIMARY KEY, " +
                    "testament TEXT NOT NULL, " +
                    "lemma TEXT NOT NULL, " +
                    "translit TEXT NOT NULL, " +
                    "pronunciation TEXT NOT NULL, " +
                    "derivation TEXT NOT NULL, " +
                    "strongs_def TEXT NOT NULL, " +
                    "kjv_def TEXT NOT NULL" +
                    ")"
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_strongs_testament ON strongs(testament)")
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
            try {
                val stmt = db.compileStatement(
                    "INSERT OR REPLACE INTO strongs " +
                        "(code, testament, lemma, translit, pronunciation, derivation, strongs_def, kjv_def) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?)"
                )
                for (e in entries) {
                    stmt.clearBindings()
                    stmt.bindString(1, e.code)
                    stmt.bindString(2, testament)
                    stmt.bindString(3, e.lemma)
                    stmt.bindString(4, e.translit)
                    stmt.bindString(5, e.pronunciation)
                    stmt.bindString(6, e.derivation)
                    stmt.bindString(7, e.strongsDef)
                    stmt.bindString(8, e.kjvDef)
                    stmt.executeInsert()
                }
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        }

        fun findByCodes(candidates: List<String>): StrongDictionaryEntry? {
            if (candidates.isEmpty()) return null
            val placeholders = candidates.joinToString(",") { "?" }
            val sql = "SELECT code, lemma, translit, pronunciation, derivation, strongs_def, kjv_def " +
                "FROM strongs WHERE code IN ($placeholders) LIMIT 1"
            return runCatching {
                readableDatabase.rawQuery(sql, candidates.toTypedArray()).use { c ->
                    if (c.moveToFirst()) c.toEntry() else null
                }
            }.getOrNull()
        }

        fun search(query: String, exactCandidates: List<String>, limit: Int): List<StrongDictionaryEntry> {
            val out = mutableListOf<StrongDictionaryEntry>()
            val seen = mutableSetOf<String>()
            runCatching {
                if (exactCandidates.isNotEmpty()) {
                    val placeholders = exactCandidates.joinToString(",") { "?" }
                    val exactSql = "SELECT code, lemma, translit, pronunciation, derivation, strongs_def, kjv_def " +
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
                    val sql = "SELECT code, lemma, translit, pronunciation, derivation, strongs_def, kjv_def " +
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
                derivation = getString(4),
                strongsDef = getString(5),
                kjvDef = getString(6)
            )
        }
    }

    companion object {
        private val BRACED_STRONG_REGEX = Regex("\\{([GH]\\d+[A-Za-z]?)\\}")
        private const val GREEK_URL =
            "https://raw.githubusercontent.com/openscriptures/strongs/master/greek/strongs-greek-dictionary.js"
        private const val HEBREW_URL =
            "https://raw.githubusercontent.com/openscriptures/strongs/master/hebrew/strongs-hebrew-dictionary.js"
    }
}
