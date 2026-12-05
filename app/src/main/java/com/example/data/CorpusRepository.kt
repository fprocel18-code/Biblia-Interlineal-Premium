package com.example.data

import android.content.Context
import android.util.LruCache
import com.example.utils.BookLemmaOccurrence
import com.example.utils.CcatParser
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.InputStreamReader

class CorpusRepository(private val context: Context) {
    private val gson = Gson()

    // Bounded caches to avoid OOM on 32-bit ARMv7-A devices (e.g., Samsung Galaxy A03)
    private val bookCache = LruCache<String, BookCorpus>(6)
    private val bookOccurrenceCache = LruCache<String, Map<String, BookLemmaOccurrence>>(6)
    private val tflsjShardCache = LruCache<Int, Map<String, TflsjEntry>>(4)

    private val bookMutex = Mutex()
    private val occurrenceMutex = Mutex()
    private val tflsjMutex = Mutex()

    suspend fun loadBatch1(): BatchData = withContext(Dispatchers.IO) {
        context.assets.open("data/genesis_1_1_5.json").use { stream ->
            InputStreamReader(stream, Charsets.UTF_8).use { reader ->
                gson.fromJson(reader, BatchData::class.java)
            }
        }
    }

    suspend fun loadBatch1JsonText(): String = withContext(Dispatchers.IO) {
        context.assets.open("data/genesis_1_1_5.json").use { stream ->
            stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        }
    }

    suspend fun loadInitialRandom20(): List<RandomVerseSample> = withContext(Dispatchers.IO) {
        context.assets.open("data/genesis_random_20.json").use { stream ->
            InputStreamReader(stream, Charsets.UTF_8).use { reader ->
                val type = object : TypeToken<List<RandomVerseSample>>() {}.type
                gson.fromJson(reader, type)
            }
        }
    }

    suspend fun loadCatalog(): List<BibleBookMeta> = withContext(Dispatchers.IO) {
        context.assets.open("data/bible_catalog.json").use { stream ->
            InputStreamReader(stream, Charsets.UTF_8).use { reader ->
                val type = object : TypeToken<List<BibleBookMeta>>() {}.type
                gson.fromJson(reader, type)
            }
        }
    }

    suspend fun loadTbesgAll(): TbesgAll = withContext(Dispatchers.IO) {
        context.assets.open("data/tbesg_all.json").use { stream ->
            InputStreamReader(stream, Charsets.UTF_8).use { reader ->
                gson.fromJson(reader, TbesgAll::class.java)
            }
        }
    }

    suspend fun loadNtGlossMap(): NtGlossMap = withContext(Dispatchers.IO) {
        context.assets.open("data/nt_gloss_map.json").use { stream ->
            InputStreamReader(stream, Charsets.UTF_8).use { reader ->
                gson.fromJson(reader, NtGlossMap::class.java)
            }
        }
    }

    suspend fun loadLemmaIndex(): List<LemmaConcordanceEntry> = withContext(Dispatchers.IO) {
        context.assets.open("data/lemma_index.json").use { stream ->
            InputStreamReader(stream, Charsets.UTF_8).use { reader ->
                val type = object : TypeToken<List<LemmaConcordanceEntry>>() {}.type
                gson.fromJson(reader, type)
            }
        }
    }

    suspend fun loadBook(bookId: String, ntFilterMode: NtTextFilterMode = NtTextFilterMode.NA28): BookCorpus = withContext(Dispatchers.IO) {
        val cacheKey = "$bookId-$ntFilterMode"
        synchronized(bookCache) { bookCache.get(cacheKey) }?.let { return@withContext it }
        bookMutex.withLock {
            synchronized(bookCache) { bookCache.get(cacheKey) }?.let { return@withContext it }
            val rawBook = context.assets.open("data/books/$bookId.json").use { stream ->
                InputStreamReader(stream, Charsets.UTF_8).use { reader ->
                    gson.fromJson(reader, BookCorpus::class.java)
                }
            }
            val book = if (rawBook.testament == "NT") {
                when (ntFilterMode) {
                    NtTextFilterMode.NA28 -> applyWitnessFilter(rawBook, witness = "NA28")
                    NtTextFilterMode.TR -> applyWitnessFilter(rawBook, witness = "TR")
                    NtTextFilterMode.TAGNT -> rawBook
                }
            } else {
                rawBook
            }
            synchronized(bookCache) {
                bookCache.put(cacheKey, book)
            }
            book
        }
    }

    private fun applyWitnessFilter(book: BookCorpus, witness: String): BookCorpus {
        val filteredChapters = book.chapters.map { ch ->
            val filteredVerses = ch.vs.map { vs ->
                val filteredWords = vs.w.filter { w -> w.hasWitness(witness) }
                vs.copy(w = filteredWords)
            }.filter { it.w.isNotEmpty() }
            ch.copy(vs = filteredVerses)
        }.filter { it.vs.isNotEmpty() }
        return book.copy(chapters = filteredChapters)
    }

    private fun CompactWord.hasWitness(witness: String): Boolean {
        val raw = wit?.takeIf { it.isNotBlank() } ?: return when (witness) {
            "NA28" -> ed?.contains('N', ignoreCase = true) == true
            "TR" -> ed?.contains('K', ignoreCase = true) == true
            else -> true
        }
        var start = 0
        val len = raw.length
        while (start < len) {
            var end = start
            while (end < len) {
                val c = raw[end]
                if (c == '+' || c == '«' || c == '»' || c == ' ') break
                end++
            }
            if (end - start == witness.length && raw.regionMatches(start, witness, 0, witness.length)) {
                return true
            }
            start = end + 1
        }
        return false
    }

    suspend fun getOrBuildBookOccurrences(book: BookCorpus): Map<String, BookLemmaOccurrence> =
        withContext(Dispatchers.Default) {
            val occCacheKey = "${book.id}-${book.chapters.size}-${book.chapters.sumOf { ch -> ch.vs.sumOf { it.w.size } }}"
            synchronized(bookOccurrenceCache) { bookOccurrenceCache.get(occCacheKey) }
                ?.let { return@withContext it }
            occurrenceMutex.withLock {
                synchronized(bookOccurrenceCache) { bookOccurrenceCache.get(occCacheKey) }
                    ?.let { return@withContext it }
                val built = CcatParser.buildBookOccurrenceIndex(book)
                synchronized(bookOccurrenceCache) {
                    bookOccurrenceCache.put(occCacheKey, built)
                }
                built
            }
        }

    suspend fun loadTflsjShard(shardId: Int): Map<String, TflsjEntry> = withContext(Dispatchers.IO) {
        synchronized(tflsjShardCache) { tflsjShardCache.get(shardId) }?.let { return@withContext it }
        tflsjMutex.withLock {
            synchronized(tflsjShardCache) { tflsjShardCache.get(shardId) }?.let { return@withContext it }
            val shard = context.assets.open("data/tflsj/shard_$shardId.json").use { stream ->
                InputStreamReader(stream, Charsets.UTF_8).use { reader ->
                    val type = object : TypeToken<Map<String, TflsjEntry>>() {}.type
                    gson.fromJson<Map<String, TflsjEntry>>(reader, type)
                }
            }
            synchronized(tflsjShardCache) {
                tflsjShardCache.put(shardId, shard)
            }
            shard
        }
    }
}
