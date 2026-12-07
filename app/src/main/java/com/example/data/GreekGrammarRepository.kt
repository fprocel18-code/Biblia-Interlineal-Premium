package com.example.data

import android.content.Context
import android.util.LruCache
import com.example.utils.CcatParser
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.FileNotFoundException
import java.io.InputStreamReader
import java.util.zip.GZIPInputStream

class GreekGrammarRepository(private val context: Context) {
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
    private val gson = Gson()

    @Volatile
    private var cachedRules: List<GrammarRuleEntry>? = null
    @Volatile
    private var cachedCourseModules: List<CourseModule>? = null
    @Volatile
    private var cachedTegmcMap: Map<String, TegmcCodeEntry>? = null

    private val maculaBookCache = LruCache<String, Map<String, List<MaculaWordAnnotation>>>(4)
    private val loadMutex = Mutex()

    suspend fun loadRules(): List<GrammarRuleEntry> = withContext(Dispatchers.IO) {
        cachedRules?.let { return@withContext it }
        loadMutex.withLock {
            cachedRules?.let { return@withContext it }
            runCatching {
                context.assets.open("data/greek_grammar_rules.json").use { stream ->
                    InputStreamReader(stream, Charsets.UTF_8).use { reader ->
                        val type = object : TypeToken<List<GrammarRuleEntry>>() {}.type
                        val list = gson.fromJson<List<GrammarRuleEntry>>(reader, type) ?: emptyList()
                        cachedRules = list
                        list
                    }
                }
            }.getOrDefault(emptyList())
        }
    }

    suspend fun loadCourseModules(): List<CourseModule> = withContext(Dispatchers.IO) {
        cachedCourseModules?.let { return@withContext it }
        loadMutex.withLock {
            cachedCourseModules?.let { return@withContext it }
            runCatching {
                context.assets.open("data/greek_course_lessons.json").use { stream ->
                    InputStreamReader(stream, Charsets.UTF_8).use { reader ->
                        val type = object : TypeToken<List<CourseModule>>() {}.type
                        val list = gson.fromJson<List<CourseModule>>(reader, type) ?: emptyList()
                        cachedCourseModules = list
                        list
                    }
                }
            }.getOrDefault(emptyList())
        }
    }

    suspend fun loadTegmcMap(): Map<String, TegmcCodeEntry> = withContext(Dispatchers.IO) {
        cachedTegmcMap?.let { return@withContext it }
        loadMutex.withLock {
            cachedTegmcMap?.let { return@withContext it }
            runCatching {
                context.assets.open("data/stepbible_tegmc.json").use { stream ->
                    InputStreamReader(stream, Charsets.UTF_8).use { reader ->
                        val type = object : TypeToken<Map<String, TegmcCodeEntry>>() {}.type
                        val map = gson.fromJson<Map<String, TegmcCodeEntry>>(reader, type) ?: emptyMap()
                        cachedTegmcMap = map
                        map
                    }
                }
            }.getOrDefault(emptyMap())
        }
    }

    suspend fun lookupTegmc(morphCode: String): TegmcCodeEntry? {
        val code = morphCode.trim()
        if (code.isEmpty()) return null
        val map = loadTegmcMap()
        map[code]?.let { return it }
        if ("=" in code) {
            val rightPart = code.substringAfterLast("=").trim()
            map[rightPart]?.let { return it }
        }
        return null
    }

    suspend fun loadMaculaBookAnnotations(bookId: String): Map<String, List<MaculaWordAnnotation>> =
        withContext(Dispatchers.IO) {
            if (!bookId.startsWith("nt_")) return@withContext emptyMap()
            synchronized(maculaBookCache) {
                maculaBookCache.get(bookId)?.let { return@withContext it }
            }
            val parsed = runCatching {
                openJsonAssetReader("data/macula_nt/$bookId.json").use { reader ->
                    val json = JSONObject(reader.readText())
                        val out = HashMap<String, List<MaculaWordAnnotation>>(json.length())
                        val keys = json.keys()
                        while (keys.hasNext()) {
                            val cv = keys.next()
                            val arr = json.optJSONArray(cv) ?: continue
                            val list = ArrayList<MaculaWordAnnotation>(arr.length())
                            for (i in 0 until arr.length()) {
                                val tuple = arr.optJSONArray(i) ?: continue
                                list.add(
                                    MaculaWordAnnotation(
                                        normalizedWord = tuple.optString(0),
                                        role = tuple.optString(1),
                                        frame = tuple.optString(2),
                                        louwNida = tuple.optString(3),
                                        subjRef = tuple.optString(4)
                                    )
                                )
                            }
                            out[cv] = list
                        }
                        out
                    }
                }.getOrDefault(emptyMap())

            if (parsed.isNotEmpty()) {
                synchronized(maculaBookCache) {
                    maculaBookCache.put(bookId, parsed)
                }
            }
            parsed
        }

    fun matchMaculaForVerse(
        bookAnnotations: Map<String, List<MaculaWordAnnotation>>,
        chapterKey: String,
        verseKey: String,
        words: List<WordData>
    ): Map<String, MaculaWordAnnotation> {
        val verseItems = bookAnnotations["$chapterKey:$verseKey"] ?: return emptyMap()
        if (verseItems.isEmpty() || words.isEmpty()) return emptyMap()

        val result = HashMap<String, MaculaWordAnnotation>(words.size)
        var maculaCursor = 0
        for (word in words) {
            val wNorm = CcatParser.stripGreekDiacritics(word.greekForm)
                .replace('ς', 'σ')
                .trim('·', '.', ',', ';', '¶', '[', ']', '(', ')', 'ʼ', '\'', '"', ' ')
            var matchedIdx = -1
            val lookAheadLimit = minOf(verseItems.size, maculaCursor + 4)
            for (i in maculaCursor until lookAheadLimit) {
                val mNorm = verseItems[i].normalizedWord.replace('ς', 'σ')
                if (mNorm == wNorm) {
                    matchedIdx = i
                    break
                }
            }
            if (matchedIdx >= 0) {
                result[word.id] = verseItems[matchedIdx]
                maculaCursor = matchedIdx + 1
            }
        }
        return result
    }

    fun recommendRulesForWord(word: WordData, verseWords: List<WordData>): List<String> {
        val analysis = word.morphAnalysisEs.lowercase()
        val code = word.morphCode.uppercase()
        val recommended = linkedSetOf<String>()

        when {
            "artículo" in analysis -> recommended.add("articulo_determinado")
            "sustantivo" in analysis -> {
                val hasArtBefore = verseWords.any {
                    it.position < word.position &&
                        word.position - it.position <= 3 &&
                        it.morphAnalysisEs.contains("artículo", ignoreCase = true)
                }
                if (!hasArtBefore) recommended.add("sustantivo_anartro")
                when {
                    "nominativo" in analysis -> recommended.add("caso_nominativo")
                    "genitivo" in analysis -> recommended.add("caso_genitivo")
                    "dativo" in analysis -> recommended.add("caso_dativo")
                    "acusativo" in analysis -> recommended.add("caso_acusativo")
                    "vocativo" in analysis -> recommended.add("caso_vocativo")
                }
                when {
                    code.startsWith("N1") -> recommended.add("primera_declinacion")
                    code.startsWith("N2") -> recommended.add("segunda_declinacion")
                    code.startsWith("N3") -> recommended.add("tercera_declinacion")
                    code == "N" || code.endsWith("-PRI") -> recommended.add("sustantivos_indeclinables")
                }
            }
            "participio" in analysis -> recommended.add("participio_usos")
            "infinitivo" in analysis -> recommended.add("infinitivo_usos")
            "verbo" in analysis -> {
                recommended.add("aspecto_verbal_intro")
                when {
                    "aoristo" in analysis -> recommended.add("tiempo_aoristo")
                    "imperfecto" in analysis -> recommended.add("tiempo_imperfecto")
                    "presente" in analysis -> recommended.add("tiempo_presente")
                    "perfecto" in analysis -> recommended.add("tiempo_perfecto_pluscuam")
                    "futuro" in analysis -> recommended.add("tiempo_futuro")
                }
                if ("subjuntivo" in analysis || "imperativo" in analysis || "optativo" in analysis) {
                    recommended.add("modos_verbales")
                }
                if ("media" in analysis || "pasiva" in analysis || "deponente" in analysis) {
                    recommended.add("voces_verbales")
                }
                if (code.startsWith("V2") || code.startsWith("V3") || code.startsWith("V4")) {
                    recommended.add("verbos_contractos")
                }
                if (code.startsWith("V5") || code.startsWith("V6") || code.startsWith("V7") || code.startsWith("V8") || code.startsWith("V9") || word.lemma in setOf("εἰμί", "δίδωμι", "τίθημι", "ἵστημι")) {
                    recommended.add("verbos_en_mi_irregulares")
                }
            }
            "adjetivo" in analysis -> {
                recommended.add("adjetivos_funciones")
                if ("comparativo" in analysis || "superlativo" in analysis || code.startsWith("A1B")) {
                    recommended.add("adjetivos_comparacion_2term")
                }
            }
            "pronombre" in analysis -> {
                if ("relativo" in analysis || "demostrativo" in analysis || "interrogativo" in analysis || "indefinido" in analysis) {
                    recommended.add("pronombres_demostrativos_relativos")
                } else {
                    recommended.add("pronombres_personales_reflexivos")
                }
            }
            "preposición" in analysis || code == "PREP" -> recommended.add("preposiciones_regimen")
            "partícula" in analysis || word.lemma in setOf("δέ", "γάρ", "οὖν", "μέν") -> recommended.add("particulas_pospositivas")
            "conjunción" in analysis || code == "CONJ" -> recommended.add("conjunciones_subordinacion")
            "adverbio" in analysis || code == "ADV" -> recommended.add("adverbios_negaciones")
        }

        if (recommended.isEmpty()) recommended.add("orden_palabras_prominencia")
        return recommended.toList()
    }
}
