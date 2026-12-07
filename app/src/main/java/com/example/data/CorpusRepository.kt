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
import java.io.BufferedInputStream
import java.io.FileNotFoundException
import java.io.InputStreamReader
import java.util.zip.GZIPInputStream

class CorpusRepository(private val context: Context) {
    private val gson = Gson()

    private fun openJsonAssetReader(basePathWithoutGz: String): InputStreamReader {
        val rawStream = try {
            context.assets.open(basePathWithoutGz)
        } catch (_: FileNotFoundException) {
            context.assets.open("$basePathWithoutGz.gz")
        }
        val buffered = BufferedInputStream(rawStream, 8192)
        buffered.mark(2)
        val b0 = buffered.read()
        val b1 = buffered.read()
        buffered.reset()
        val stream = if (b0 == 0x1f && b1 == 0x8b) GZIPInputStream(buffered) else buffered
        return InputStreamReader(stream, Charsets.UTF_8)
    }

    // Bounded caches to avoid OOM on 32-bit ARMv7-A devices (e.g., Samsung Galaxy A03)
    private val bookCache = LruCache<String, BookCorpus>(6)
    private val bookOccurrenceCache = LruCache<String, Map<String, BookLemmaOccurrence>>(6)
    private val tflsjShardCache = LruCache<Int, Map<String, TflsjEntry>>(4)
    private val concordanceShardCache = LruCache<String, Map<String, List<String>>>(8)

    private val bookMutex = Mutex()
    private val occurrenceMutex = Mutex()
    private val tflsjMutex = Mutex()
    private val concordanceMutex = Mutex()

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

    suspend fun loadHebrewLemmaIndex(): List<HebrewConcordanceEntry> = withContext(Dispatchers.IO) {
        openJsonAssetReader("data/hebrew_lemma_index.json").use { reader ->
            val type = object : TypeToken<List<HebrewConcordanceEntry>>() {}.type
            gson.fromJson(reader, type)
        }
    }

    suspend fun loadBook(
        bookId: String,
        ntFilterMode: NtTextFilterMode = NtTextFilterMode.NA28,
        otEdition: OtTextEdition = OtTextEdition.LXX
    ): BookCorpus = withContext(Dispatchers.IO) {
        val isOt = bookId.startsWith("lxx_")
        val editionKey = if (isOt) otEdition.name else ntFilterMode.name
        val cacheKey = "$bookId-$editionKey"
        synchronized(bookCache) { bookCache.get(cacheKey) }?.let { return@withContext it }
        bookMutex.withLock {
            synchronized(bookCache) { bookCache.get(cacheKey) }?.let { return@withContext it }
            val book: BookCorpus = when {
                isOt && otEdition == OtTextEdition.HEBREW -> {
                    openJsonAssetReader("data/hebrew_books/$bookId.json").use { reader ->
                        gson.fromJson(reader, BookCorpus::class.java)
                    }
                }
                !isOt && ntFilterMode == NtTextFilterMode.HGIB -> {
                    openJsonAssetReader("data/nt_hgib_books/$bookId.json").use { reader ->
                        gson.fromJson(reader, BookCorpus::class.java)
                    }
                }
                else -> {
                    val rawBook = context.assets.open("data/books/$bookId.json").use { stream ->
                        InputStreamReader(stream, Charsets.UTF_8).use { reader ->
                            gson.fromJson(reader, BookCorpus::class.java)
                        }
                    }
                    if (rawBook.testament == "NT") {
                        when (ntFilterMode) {
                            NtTextFilterMode.NA28 -> applyWitnessFilter(rawBook, witness = "NA28")
                            NtTextFilterMode.TR -> applyWitnessFilter(rawBook, witness = "TR")
                            NtTextFilterMode.TAGNT, NtTextFilterMode.HGIB -> rawBook
                        }
                    } else {
                        rawBook
                    }
                }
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

    private suspend fun loadConcordanceShard(assetPath: String): Map<String, List<String>> =
        withContext(Dispatchers.IO) {
            synchronized(concordanceShardCache) { concordanceShardCache.get(assetPath) }
                ?.let { return@withContext it }
            concordanceMutex.withLock {
                synchronized(concordanceShardCache) { concordanceShardCache.get(assetPath) }
                    ?.let { return@withContext it }
                val shard = openJsonAssetReader(assetPath).use { reader ->
                    val type = object : TypeToken<Map<String, List<String>>>() {}.type
                    gson.fromJson<Map<String, List<String>>>(reader, type) ?: emptyMap()
                }
                synchronized(concordanceShardCache) {
                    concordanceShardCache.put(assetPath, shard)
                }
                shard
            }
        }

    suspend fun loadWordConcordance(
        word: WordData,
        catalog: List<BibleBookMeta>
    ): WordConcordanceReport? = withContext(Dispatchers.IO) {
        if (catalog.isEmpty()) return@withContext null
        val isHebrew = word.corpusSource == "HEB"
        val dir = if (isHebrew) "data/concordance_hebrew" else "data/concordance_greek"
        val canonicalCode = normalizeConcordanceCode(word.strongsId)

        val rawRefs: List<String> = (
            if (canonicalCode != null) {
                val num = canonicalCode.substring(1).toIntOrNull()
                val shardRefs = if (num != null) {
                    val shard = loadConcordanceShard("$dir/shard_${num % 20}.json")
                    shard[canonicalCode]
                } else {
                    null
                }
                shardRefs ?: if (word.lemma.isNotBlank()) {
                    loadConcordanceShard("$dir/uncoded.json")[word.lemma.trim()]
                } else {
                    null
                }
            } else if (word.lemma.isNotBlank()) {
                loadConcordanceShard("$dir/uncoded.json")[word.lemma.trim()]
            } else {
                null
            }
        ) ?: emptyList()

        if (rawRefs.isEmpty()) {
            return@withContext WordConcordanceReport(
                wordId = word.id,
                queryLabel = buildQueryLabel(word, canonicalCode),
                isHebrew = isHebrew,
                otVerseCount = 0,
                ntVerseCount = 0,
                bookCounts = emptyList(),
                references = emptyList()
            )
        }

        val refs = ArrayList<ConcordanceVerseRef>(rawRefs.size)
        val countsByBookIndex = LinkedHashMap<Int, Int>()
        var otCount = 0
        var ntCount = 0

        for (raw in rawRefs) {
            val parsed = parseCompactConcordanceRef(raw, catalog, isHebrew) ?: continue
            val bIdx = raw.substringBefore('|').toIntOrNull() ?: continue
            refs.add(parsed)
            countsByBookIndex[bIdx] = (countsByBookIndex[bIdx] ?: 0) + 1
            if (parsed.testament == "NT") ntCount++ else otCount++
        }

        val bookCounts = countsByBookIndex.entries
            .sortedBy { it.key }
            .mapNotNull { (idx, count) -> catalog.getOrNull(idx)?.let { it to count } }

        WordConcordanceReport(
            wordId = word.id,
            queryLabel = buildQueryLabel(word, canonicalCode),
            isHebrew = isHebrew,
            otVerseCount = otCount,
            ntVerseCount = ntCount,
            bookCounts = bookCounts,
            references = refs
        )
    }

    private fun buildQueryLabel(word: WordData, canonicalCode: String?): String {
        val codeSuffix = canonicalCode?.let { " · $it" }
            ?: word.strongsId.takeIf { it.isNotBlank() && it != "sin dato" }?.let { " · $it" }
            ?: ""
        val head = word.lemma.ifBlank { word.greekForm }
        return "$head$codeSuffix"
    }

    companion object {
        private val CODE_NUM_REGEX = Regex("^([GH])0*(\\d+)", RegexOption.IGNORE_CASE)

        fun normalizeConcordanceCode(raw: String?): String? {
            if (raw.isNullOrBlank()) return null
            val m = CODE_NUM_REGEX.find(raw.trim().uppercase()) ?: return null
            val num = m.groupValues[2].toIntOrNull() ?: return null
            return "${m.groupValues[1]}$num"
        }

        fun parseCompactConcordanceRef(
            compact: String,
            catalog: List<BibleBookMeta>,
            isHebrew: Boolean
        ): ConcordanceVerseRef? {
            val parts = compact.split('|')
            if (parts.size < 3) return null
            val bookIdx = parts[0].toIntOrNull() ?: return null
            val meta = catalog.getOrNull(bookIdx) ?: return null
            val ch = parts[1]
            val vs = parts[2]
            val sp = parts.getOrNull(3)
            val baseRef = "$ch:$vs"
            val refDisplay = if (!sp.isNullOrBlank() && sp != baseRef) {
                "$sp (${if (isHebrew) "TM" else "LXX"} $baseRef)"
            } else {
                baseRef
            }
            val testament = when {
                meta.testament == "NT" -> "NT"
                isHebrew -> "HEB"
                else -> "LXX"
            }
            return ConcordanceVerseRef(
                bookId = meta.id,
                bookNameEs = meta.nameEs,
                testament = testament,
                chapterKey = ch,
                verseKey = vs,
                refDisplay = refDisplay
            )
        }
    }
}
