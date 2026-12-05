package com.example.utils

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.LruCache
import com.google.android.gms.tasks.Task
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.Translator
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.BufferedWriter
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class StepBibleTranslator(context: Context) {

    private val appContext = context.applicationContext
    private val ramCache = LruCache<String, String>(600)
    private val cacheDb = TranslationCacheDb(appContext)
    private val downloadMutex = Mutex()
    private val requestSemaphore = Semaphore(4)

    private val mlKitTranslator: Translator by lazy {
        val options = TranslatorOptions.Builder()
            .setSourceLanguage(TranslateLanguage.ENGLISH)
            .setTargetLanguage(TranslateLanguage.SPANISH)
            .build()
        Translation.getClient(options)
    }

    @Volatile
    private var mlKitReady: Boolean = false

    @Volatile
    private var lastDownloadAttemptMs: Long = 0L

    suspend fun warmUpModel() {
        withContext(Dispatchers.IO) {
            if (mlKitReady) return@withContext
            val downloaded = runCatching {
                val model = TranslateRemoteModel.Builder(TranslateLanguage.SPANISH).build()
                RemoteModelManager.getInstance().isModelDownloaded(model).awaitResult()
            }.getOrDefault(false)

            if (downloaded) {
                mlKitReady = true
                return@withContext
            }

            val now = System.currentTimeMillis()
            if (now - lastDownloadAttemptMs >= 30_000L) {
                downloadMutex.withLock {
                    val innerNow = System.currentTimeMillis()
                    if (!mlKitReady && innerNow - lastDownloadAttemptMs >= 30_000L) {
                        lastDownloadAttemptMs = innerNow
                        val ok = runCatching {
                            val conditions = DownloadConditions.Builder().build()
                            mlKitTranslator.downloadModelIfNeeded(conditions).awaitResult()
                            true
                        }.getOrDefault(false)
                        if (ok) mlKitReady = true
                    }
                }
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

        // 1. Prefer Google ML Kit on-device translator once the EN->ES model is ready
        if (!mlKitReady) {
            val isDownloadedNow = runCatching {
                val model = TranslateRemoteModel.Builder(TranslateLanguage.SPANISH).build()
                RemoteModelManager.getInstance().isModelDownloaded(model).awaitResult()
            }.getOrDefault(false)
            if (isDownloadedNow) mlKitReady = true
        }

        var translated: String? = null
        if (mlKitReady) {
            translated = runCatching { translateWithMlKit(inputForTranslate) }.getOrNull()
        }

        // 2. While ML Kit downloads or on devices without Play Services, use Google Translate HTTP endpoint
        if (translated.isNullOrBlank()) {
            translated = runCatching { translateViaGoogleHttp(inputForTranslate) }.getOrNull()
        }

        // 3. Final attempt: wait for ML Kit download if HTTP was unavailable (e.g. offline first run)
        if (translated.isNullOrBlank() && !mlKitReady) {
            warmUpModel()
            if (mlKitReady) {
                translated = runCatching { translateWithMlKit(inputForTranslate) }.getOrNull()
            }
        }

        val finalResult = translated?.trim()?.takeIf { it.isNotEmpty() } ?: return@withContext null
        synchronized(ramCache) { ramCache.put(key, finalResult) }
        cacheDb.put(key, finalResult)
        finalResult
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

    private suspend fun translateWithMlKit(text: String): String? {
        val chunks = splitIntoChunks(text, maxChars = 1100, maxChunks = 6)
        val out = StringBuilder()
        for ((idx, chunk) in chunks.translatedParts.withIndex()) {
            val res = mlKitTranslator.translate(chunk).awaitResult()
            if (idx > 0) out.append('\n')
            out.append(res)
        }
        if (chunks.remainder != null) {
            out.append("\n\n").append(chunks.remainder)
        }
        return out.toString().takeIf { it.isNotBlank() }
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

    private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener { e ->
            if (cont.isActive) cont.resumeWithException(e)
        }
    }

    private class TranslationCacheDb(context: Context) :
        SQLiteOpenHelper(context, "stepbible_es_cache.db", null, 1) {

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
