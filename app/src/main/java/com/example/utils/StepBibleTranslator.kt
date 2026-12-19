package com.example.utils

import android.content.ComponentCallbacks2
import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.BufferedWriter
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest

class StepBibleTranslator(context: Context) {

    private val appContext = context.applicationContext
    private val ramCache = LruCache<String, String>(300)
    private val cacheDb = TranslationCacheDb(appContext)
    private val requestSemaphore = Semaphore(3)

    @Suppress("DEPRECATION")
    fun trimMemory(level: Int) {
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL ||
                level >= ComponentCallbacks2.TRIM_MEMORY_MODERATE -> {
                synchronized(ramCache) { ramCache.evictAll() }
            }
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW ||
                level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> {
                synchronized(ramCache) { ramCache.trimToSize(100) }
            }
        }
    }

    suspend fun translateEnToEs(raw: String): String? = withContext(Dispatchers.IO) {
        val trimmed = raw.trim()
        if (shouldSkipTranslation(trimmed)) return@withContext null

        val key = sha256(trimmed)
        synchronized(ramCache) {
            ramCache.get(key)?.let { return@withContext it }
        }
        cacheDb.get(key)?.let { cached ->
            synchronized(ramCache) { ramCache.put(key, cached) }
            return@withContext cached
        }

        val inputForTranslate = if (trimmed.length <= 120 && '/' in trimmed && !trimmed.contains(" / ")) {
            trimmed.replace("/", " / ")
        } else {
            trimmed
        }

        // Check GrammarTranslationStore first if sourced, else translate with token protection
        val protected = GrammaticalGlossary.protectTechnicalTokens(inputForTranslate)
        val maskedInput = protected.maskedText

        val translated = runCatching { translateViaGoogleHttp(maskedInput) }.getOrNull()

        val restored = translated?.trim()?.takeIf { it.isNotEmpty() }?.let { rawOut ->
            val withTokens = GrammaticalGlossary.restoreTechnicalTokens(rawOut, protected.placeholders)
            GrammaticalGlossary.applyGlossaryNormalization(withTokens)
        } ?: return@withContext null

        synchronized(ramCache) { ramCache.put(key, restored) }
        cacheDb.put(key, restored)
        restored
    }

    suspend fun translateSourcedEntry(
        store: com.example.data.GrammarTranslationStore,
        sourceId: String,
        entryId: String,
        sourceVersion: String,
        originalText: String
    ): com.example.data.GrammarTranslationRecord? {
        if (shouldSkipTranslation(originalText.trim())) return null
        val cached = store.getTranslation(sourceId, entryId, originalText, sourceVersion)
        if (cached != null &&
            cached.translationStatus != com.example.data.TranslationStatus.STALE &&
            cached.translationStatus != com.example.data.TranslationStatus.FAILED
        ) {
            return cached
        }
        val translated = translateEnToEs(originalText)
        return if (!translated.isNullOrBlank()) {
            store.upsertAutoTranslation(
                sourceId = sourceId,
                entryId = entryId,
                sourceVersion = sourceVersion,
                originalText = originalText,
                translatedText = translated,
                provider = "Google Translate + Glosario",
                status = com.example.data.TranslationStatus.AUTO_TRANSLATED
            )
        } else {
            cached
        }
    }

    suspend fun translateBatchGlosses(englishGlosses: List<String>): Map<String, String> = coroutineScope {
        val unique = englishGlosses
            .map { it.trim() }
            .filter { !shouldSkipTranslation(it) }
            .distinct()
        if (unique.isEmpty()) return@coroutineScope emptyMap()

        val deferred = unique.map { gl ->
            async(Dispatchers.IO) {
                requestSemaphore.withPermit {
                    val es = translateEnToEs(gl)
                    if (es != null) gl to es else null
                }
            }
        }
        deferred.awaitAll().filterNotNull().toMap()
    }

    private fun translateViaGoogleHttp(text: String): String? {
        val chunks = splitIntoChunks(text, maxChars = 1100, maxChunks = 6)
        val out = StringBuilder()
        for ((idx, chunk) in chunks.translatedParts.withIndex()) {
            val translatedChunk = requestGoogleTranslateSingle(chunk) ?: return null
            if (idx > 0) out.append('\n')
            out.append(translatedChunk)
        }
        if (chunks.remainder != null) {
            out.append("\n\n").append(chunks.remainder)
        }
        return out.toString().takeIf { it.isNotBlank() }
    }

    private fun requestGoogleTranslateSingle(chunk: String): String? {
        val encoded = URLEncoder.encode(chunk, "UTF-8")
        val endpoint = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=en&tl=es&dt=t"
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            instanceFollowRedirects = true
            connectTimeout = 8000
            readTimeout = 12000
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8")
            setRequestProperty("User-Agent", "Mozilla/5.0 (Android)")
        }
        return try {
            BufferedWriter(OutputStreamWriter(conn.outputStream, Charsets.UTF_8)).use { writer ->
                writer.write("q=$encoded")
            }
            if (conn.responseCode !in 200..299) return null
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val outer = JSONArray(body)
            val segments = outer.optJSONArray(0) ?: return null
            val sb = StringBuilder()
            for (i in 0 until segments.length()) {
                val seg = segments.optJSONArray(i) ?: continue
                val piece = seg.optString(0)
                if (piece.isNotEmpty() && piece != "null") {
                    sb.append(piece)
                }
            }
            sb.toString().takeIf { it.isNotBlank() }
        } finally {
            conn.disconnect()
        }
    }

    private data class ChunkSplit(
        val translatedParts: List<String>,
        val remainder: String?
    )

    private fun splitIntoChunks(text: String, maxChars: Int, maxChunks: Int): ChunkSplit {
        if (text.length <= maxChars) return ChunkSplit(listOf(text), null)
        val lines = text.split('\n')
        val parts = mutableListOf<String>()
        val current = StringBuilder()
        var cutoffIndex = lines.size

        for (i in lines.indices) {
            val line = lines[i]
            val additionLen = if (current.isEmpty()) line.length else line.length + 1
            if (current.isNotEmpty() && current.length + additionLen > maxChars) {
                parts.add(current.toString())
                current.clear()
                if (parts.size >= maxChunks) {
                    cutoffIndex = i
                    break
                }
            }
            if (line.length > maxChars) {
                // Split very long single line safely on sentence/space boundary
                var start = 0
                while (start < line.length) {
                    if (parts.size >= maxChunks) {
                        cutoffIndex = i
                        break
                    }
                    val end = minOf(line.length, start + maxChars)
                    parts.add(line.substring(start, end))
                    start = end
                }
                if (parts.size >= maxChunks) break
            } else {
                if (current.isNotEmpty()) current.append('\n')
                current.append(line)
            }
        }
        if (current.isNotEmpty() && parts.size < maxChunks) {
            parts.add(current.toString())
        }
        val remainder = if (cutoffIndex < lines.size) {
            lines.subList(cutoffIndex, lines.size).joinToString("\n").takeIf { it.isNotBlank() }
        } else null
        return ChunkSplit(parts, remainder)
    }

    private fun shouldSkipTranslation(text: String): Boolean {
        if (text.length < 2) return true
        val lower = text.lowercase()
        if (lower == "sin dato" || lower.startsWith("cargando") || lower.startsWith("sin dato en tflsj")) {
            return true
        }
        return !text.any { it in 'a'..'z' || it in 'A'..'Z' }
    }

    private fun sha256(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private class TranslationCacheDb(context: Context) :
        SQLiteOpenHelper(context, "stepbible_es_cache.db", null, 1) {

        override fun onConfigure(db: SQLiteDatabase) {
            super.onConfigure(db)
            db.enableWriteAheadLogging()
        }

        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS translations (" +
                    "hash_key TEXT PRIMARY KEY, " +
                    "es_text TEXT NOT NULL" +
                    ")"
            )
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            db.execSQL("DROP TABLE IF EXISTS translations")
            onCreate(db)
        }

        fun get(key: String): String? {
            return runCatching {
                readableDatabase.rawQuery(
                    "SELECT es_text FROM translations WHERE hash_key = ? LIMIT 1",
                    arrayOf(key)
                ).use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                }
            }.getOrNull()
        }

        fun put(key: String, esText: String) {
            runCatching {
                val cv = ContentValues().apply {
                    put("hash_key", key)
                    put("es_text", esText)
                }
                writableDatabase.insertWithOnConflict(
                    "translations",
                    null,
                    cv,
                    SQLiteDatabase.CONFLICT_REPLACE
                )
            }
        }
    }
}
