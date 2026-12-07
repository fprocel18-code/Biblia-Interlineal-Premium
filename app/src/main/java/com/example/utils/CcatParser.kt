package com.example.utils

import com.example.data.BookCorpus
import com.example.data.CompactVerse
import com.example.data.CompactWord
import com.example.data.LexiconTbesg
import com.example.data.LexiconTflsj
import com.example.data.NtGlossMap
import com.example.data.OtherLxxUse
import com.example.data.OtherLxxUses
import com.example.data.TbesgAll
import com.example.data.TbesgAllEntry
import com.example.data.VariantBlock
import com.example.data.VariantReading
import com.example.data.WordData
import java.text.Normalizer

data class BookLemmaOccurrence(
    val total: Int,
    val sampleRefs: List<OtherLxxUse>
)

enum class PosCategory(val label: String, val shortLabel: String) {
    VERB("Verbo", "Verbo"),
    NOUN_OR_ARTICLE("Sustantivo / Artículo", "Sust·Art"),
    ADJ_OR_PRON("Adjetivo / Pronombre", "Adj·Pron"),
    CONNECTOR("Conector / Invariable", "Conector")
}

data class PedagogicalGuide(
    val posCategory: PosCategory,
    val roleExplanation: String,
    val structureTip: String,
    val recommendedModule: Int
)

data class ParsedMlxxWordPreview(
    val form: String,
    val beta: String,
    val morph: String,
    val lemma: String,
    val hasPrefix: Boolean
)

data class ParsedMlxxVersePreview(
    val ref: String,
    val greekText: String,
    val words: List<ParsedMlxxWordPreview>
)

object CcatParser {

    private val POS_MAP = mapOf(
        "N" to "Sustantivo",
        "A" to "Adjetivo",
        "RA" to "Artículo determinado",
        "RD" to "Pronombre demostrativo",
        "RI" to "Pronombre interrogativo/indefinido",
        "RP" to "Pronombre personal/posesivo",
        "RR" to "Pronombre relativo",
        "RX" to "Pronombre relativo indefinido (ὅστις)",
        "C" to "Conjunción",
        "X" to "Partícula",
        "I" to "Interjección",
        "M" to "Numeral indeclinable",
        "P" to "Preposición",
        "D" to "Adverbio",
        "V" to "Verbo",
        // STEPBible TAGNT codes
        "CONJ" to "Conjunción",
        "PREP" to "Preposición",
        "ADV" to "Adverbio",
        "PRT" to "Partícula",
        "INJ" to "Interjección",
        "HEB" to "Palabra hebrea/aramea transliterada",
        "ARAM" to "Palabra aramea transliterada",
        "COND" to "Partícula condicional"
    )

    private val CASE_MAP = mapOf(
        'N' to "nominativo",
        'G' to "genitivo",
        'D' to "dativo",
        'A' to "acusativo",
        'V' to "vocativo"
    )

    private val NUM_MAP = mapOf(
        'S' to "singular",
        'D' to "dual",
        'P' to "plural"
    )

    private val GEN_MAP = mapOf(
        'M' to "masculino",
        'F' to "femenino",
        'N' to "neutro"
    )

    private val TENSE_MAP = mapOf(
        'P' to "presente",
        'I' to "imperfecto",
        'F' to "futuro",
        'A' to "aoristo",
        'X' to "perfecto",
        'Y' to "pluscuamperfecto",
        'R' to "perfecto",
        'L' to "pluscuamperfecto"
    )

    private val VOICE_MAP = mapOf(
        'A' to "voz activa",
        'M' to "voz media (o media/pasiva en formas ambiguas)",
        'P' to "voz pasiva",
        'D' to "voz deponente (media/pasiva en forma, activa en sentido)",
        'E' to "voz media o pasiva (forma idéntica)",
        'O' to "deponente pasivo",
        'N' to "deponente medio/pasivo"
    )

    private val MOOD_MAP = mapOf(
        'I' to "indicativo",
        'D' to "imperativo",
        'M' to "imperativo",
        'S' to "subjuntivo",
        'O' to "optativo",
        'N' to "infinitivo",
        'P' to "participio"
    )

    private val VERB_STEM_NOTES = mapOf(
        "V2" to "verbo contracto en -έω",
        "V3" to "verbo contracto en -άω",
        "V4" to "verbo contracto en -όω",
        "VB" to "aoristo 2.º",
        "VZ" to "aoristo 2.º irregular",
        "V9" to "verbo εἰμί / εἶμι",
        "V5" to "verbo en -μι",
        "V6" to "verbo en -μι (tema en -α)",
        "V7" to "verbo en -μι (tema en -ε)",
        "V8" to "verbo en -μι (tema en -ο)"
    )

    private val TAGNT_POS = mapOf(
        "N" to "Sustantivo",
        "A" to "Adjetivo",
        "T" to "Artículo determinado",
        "P" to "Pronombre personal",
        "R" to "Pronombre relativo",
        "D" to "Pronombre demostrativo",
        "C" to "Pronombre recíproco",
        "K" to "Pronombre correlativo",
        "I" to "Pronombre interrogativo",
        "X" to "Pronombre indefinido",
        "Q" to "Pronombre/adverbio correlativo",
        "F" to "Pronombre reflexivo",
        "S" to "Pronombre posesivo",
        "V" to "Verbo",
        // HGIB Greek NT POS prefixes
        "Art" to "Artículo determinado",
        "PPro" to "Pronombre personal",
        "DPro" to "Pronombre demostrativo",
        "RelPro" to "Pronombre relativo",
        "IPro" to "Pronombre interrogativo/indefinido",
        "RefPro" to "Pronombre reflexivo",
        "RecPro" to "Pronombre recíproco",
        "Prtcl" to "Partícula",
        "IntPrtcl" to "Partícula interrogativa",
        "Cj" to "Conjunción",
        "Prep" to "Preposición",
        "Adv" to "Adverbio",
        "Heb" to "Palabra hebrea/aramea transliterada",
        "Interj" to "Interjección"
    )

    private val LOADED_LEMMAS = setOf(
        "ἐκκλησία",
        "πίστις",
        "βαπτίζω",
        "δικαιοσύνη",
        "λόγος",
        "πνεῦμα",
        "χριστός",
        "μεσσίας",
        "διαθήκη",
        "κύριος"
    )

    private fun decodeHgibVerb(rest: String, extra: String): String? {
        if (rest.isEmpty()) return null
        val tCh = rest[0]
        val t = TENSE_MAP[tCh] ?: return null
        val tail = rest.substring(1)
        val (mCh, voiceRaw) = if (tail.endsWith("M/P") && tail.length >= 4) {
            tail[0] to "M/P"
        } else if (tail.length >= 2) {
            tail[0] to tail.substring(1)
        } else {
            return null
        }
        val m = MOOD_MAP[mCh] ?: return null
        val v = when (voiceRaw) {
            "M/P" -> "voz media o pasiva"
            "A", "M", "P", "D", "E", "O", "N" -> VOICE_MAP[voiceRaw[0]] ?: voiceRaw
            else -> return null
        }
        if (mCh == 'P' && extra.length >= 3) {
            val c = CASE_MAP[extra[0]] ?: extra[0].toString()
            val second = extra[1]
            val third = extra[2]
            val (n, g) = if (second in listOf('M', 'F', 'N') && third in listOf('S', 'P', 'D')) {
                (NUM_MAP[third] ?: third.toString()) to (GEN_MAP[second] ?: second.toString())
            } else {
                (NUM_MAP[second] ?: second.toString()) to (GEN_MAP[third] ?: third.toString())
            }
            return "Verbo, participio $t, $v, $c $n $g"
        }
        if (mCh == 'N') {
            return "Verbo, infinitivo $t, $v"
        }
        if (extra.length >= 2) {
            val p = extra[0]
            val n = NUM_MAP[extra[1]] ?: extra[1].toString()
            return "Verbo, $t, $v, $m, $p.ª persona $n"
        }
        return "Verbo, $t, $v, $m"
    }

    private fun isLikelyHgibVerb(rest: String): Boolean {
        if (rest.contains("M/P")) return true
        if (rest.length == 2 && rest[1] == 'N') return false
        if (rest.length >= 3) {
            val second = rest[1]
            val third = rest[2]
            if (second in listOf('I', 'S', 'O')) return true
            if (second == 'P' && third in listOf('A', 'M')) return true
            if (second == 'N' && third in listOf('A', 'M', 'P')) return true
        }
        return false
    }

    private fun decodeTagntMorph(raw: String, preferHgibOrder: Boolean = false): String {
        val clean = raw.trim()
        POS_MAP[clean]?.let { return it }
        TAGNT_POS[clean]?.let { return it }

        val segments = clean.split("-")
        val pos = segments.getOrElse(0) { "" }
        val rest = segments.getOrElse(1) { "" }
        val extra = segments.getOrElse(2) { "" }

        if (pos == "Adv") {
            return when (rest) {
                "NegPrt" -> "Adverbio / partícula negativa"
                "C" -> "Adverbio comparativo"
                "S" -> "Adverbio superlativo"
                else -> "Adverbio"
            }
        }

        if (pos == "V" && rest.isNotEmpty()) {
            if (preferHgibOrder || isLikelyHgibVerb(rest)) {
                decodeHgibVerb(rest, extra)?.let { return it }
            }
            var idx = 0
            var secondNote = ""
            if (rest[0] == '2') {
                secondNote = " (2.º)"
                idx = 1
            }
            val tCh = rest.getOrNull(idx)
            val vCh = rest.getOrNull(idx + 1)
            val mCh = rest.getOrNull(idx + 2)
            val t = tCh?.let { TENSE_MAP[it] ?: it.toString() } ?: ""
            val v = vCh?.let { VOICE_MAP[it] ?: it.toString() } ?: ""
            val m = mCh?.let { MOOD_MAP[it] ?: it.toString() } ?: ""

            if (mCh == 'P' && extra.length >= 3) {
                val c = CASE_MAP[extra[0]] ?: extra[0].toString()
                val n = NUM_MAP[extra[1]] ?: extra[1].toString()
                val g = GEN_MAP[extra[2]] ?: extra[2].toString()
                return "Verbo, participio $t$secondNote, $v, $c $n $g"
            }
            if (mCh == 'N') {
                return "Verbo, infinitivo $t$secondNote, $v"
            }
            if (extra.length >= 2) {
                val p = extra[0]
                val n = NUM_MAP[extra[1]] ?: extra[1].toString()
                return "Verbo, $t$secondNote, $v, $m, $p.ª persona $n"
            }
            return "Verbo, $t$secondNote, $v, $m"
        }

        val label = TAGNT_POS[pos]
        if (label != null && rest.length >= 3) {
            // Handle HGIB personal/reflexive pronoun layout e.g. PPro-GM3S, RefPro-AM3S
            if ((pos == "PPro" || pos == "RefPro") && rest.length >= 4 && rest[2] in listOf('1', '2', '3')) {
                val c = CASE_MAP[rest[0]] ?: rest[0].toString()
                val g = GEN_MAP[rest[1]] ?: rest[1].toString()
                val pers = rest[2]
                val n = NUM_MAP[rest[3]] ?: rest[3].toString()
                return "$label, $pers.ª persona, $c $n $g"
            }
            if ((pos == "P" || pos == "PPro") && rest[0] in listOf('1', '2', '3')) {
                val pers = rest[0]
                val c = CASE_MAP[rest[1]] ?: rest[1].toString()
                val n = NUM_MAP[rest[2]] ?: rest[2].toString()
                return "$label, $pers.ª persona, $c $n"
            }
            // Note: HGIB uses Case-Gender-Number (e.g. N-NMS, Art-AFS) while TAGNT also uses Case-Number-Gender (N-NSM)
            val c = CASE_MAP[rest[0]] ?: rest[0].toString()
            val second = rest[1]
            val third = rest[2]
            val (n, g) = if (second in listOf('M', 'F', 'N') && third in listOf('S', 'P', 'D')) {
                (NUM_MAP[third] ?: third.toString()) to (GEN_MAP[second] ?: second.toString())
            } else {
                (NUM_MAP[second] ?: second.toString()) to (GEN_MAP[third] ?: third.toString())
            }
            val extraNote = when (extra) {
                "P" -> " (nombre propio)"
                "T" -> " (título)"
                "L" -> " (lugar)"
                "C" -> " (comparativo)"
                "S" -> " (superlativo)"
                else -> ""
            }
            return "$label, $c $n $g$extraNote"
        }

        return clean
    }

    fun decodeCcatMorphToSpanish(morphRaw: String, preferHgibOrder: Boolean = false): String {
        if (morphRaw.isBlank()) return "sin dato"
        val trimmed = morphRaw.trim()
        if (HebrewMorphParser.isHebrewMorphCode(trimmed)) {
            return HebrewMorphParser.decodeToSpanish(trimmed)
        }
        if ("-" in trimmed || POS_MAP.containsKey(trimmed) || TAGNT_POS.containsKey(trimmed)) {
            return decodeTagntMorph(trimmed, preferHgibOrder = preferHgibOrder)
        }

        val parts = trimmed.split(Regex("\\s+"))
        val type = parts.getOrElse(0) { "" }
        val parse = parts.getOrElse(1) { "" }

        if (type.startsWith("R") && POS_MAP.containsKey(type)) {
            val base = POS_MAP.getValue(type)
            if (parse.length >= 3) {
                val c = CASE_MAP[parse[0]] ?: parse[0].toString()
                val n = NUM_MAP[parse[1]] ?: parse[1].toString()
                val g = GEN_MAP[parse[2]] ?: parse[2].toString()
                return "$base, $c $n $g"
            }
            return base
        }

        POS_MAP[type]?.let { return it }

        if (type.startsWith("N")) {
            if (type == "N") return "Sustantivo propio indeclinable (transliterado)"
            val decl = when {
                type.startsWith("N1") -> "1.ª decl."
                type.startsWith("N2") -> "2.ª decl."
                type.startsWith("N3") -> "3.ª decl."
                else -> ""
            }
            val declPart = if (decl.isNotEmpty()) " ($decl)" else ""
            if (parse.length >= 3) {
                val c = CASE_MAP[parse[0]] ?: parse[0].toString()
                val n = NUM_MAP[parse[1]] ?: parse[1].toString()
                val g = GEN_MAP[parse[2]] ?: parse[2].toString()
                return "Sustantivo$declPart, $c $n $g"
            }
            return "Sustantivo$declPart"
        }

        if (type.startsWith("A")) {
            val twoTerm = if (type == "A1B") " (de 2 terminaciones)" else ""
            if (parse.length >= 3) {
                val c = CASE_MAP[parse[0]] ?: parse[0].toString()
                val n = NUM_MAP[parse[1]] ?: parse[1].toString()
                val g = GEN_MAP[parse[2]] ?: parse[2].toString()
                val deg = when (parse.getOrNull(3)) {
                    'C' -> ", comparativo"
                    'S' -> ", superlativo"
                    else -> ""
                }
                return "Adjetivo$twoTerm, $c $n $g$deg"
            }
            return "Adjetivo$twoTerm"
        }

        if (type.startsWith("V")) {
            val stemKey = type.take(2)
            val stemNote = VERB_STEM_NOTES[stemKey]?.let { " ($it)" } ?: ""
            if (parse.length >= 3) {
                val t = TENSE_MAP[parse[0]] ?: parse[0].toString()
                val v = VOICE_MAP[parse[1]] ?: parse[1].toString()
                val m = MOOD_MAP[parse[2]] ?: parse[2].toString()
                if (parse[2] == 'P' && parse.length >= 6) {
                    val c = CASE_MAP[parse[3]] ?: parse[3].toString()
                    val n = NUM_MAP[parse[4]] ?: parse[4].toString()
                    val g = GEN_MAP[parse[5]] ?: parse[5].toString()
                    return "Verbo$stemNote, participio $t, $v, $c $n $g"
                }
                if (parse[2] == 'N') {
                    return "Verbo$stemNote, infinitivo $t, $v"
                }
                if (parse.length >= 5) {
                    val p = parse[3]
                    val n = NUM_MAP[parse[4]] ?: parse[4].toString()
                    return "Verbo$stemNote, $t, $v, $m, $p.ª persona $n"
                }
                return "Verbo$stemNote, $t, $v, $m"
            }
            return "Verbo$stemNote"
        }

        return trimmed
    }

    private val DIACRITIC_REGEX = Regex("[\\u0300-\\u036f]")

    fun stripGreekDiacritics(input: String): String {
        if (input.isEmpty()) return ""
        var asciiOnly = true
        for (i in input.indices) {
            if (input[i].code >= 128) {
                asciiOnly = false
                break
            }
        }
        if (asciiOnly) return input.lowercase()
        return Normalizer.normalize(input, Normalizer.Form.NFD)
            .replace(DIACRITIC_REGEX, "")
            .lowercase()
    }

    fun buildPedagogicalGuide(word: WordData): PedagogicalGuide {
        if (word.corpusSource == "HEB" || HebrewMorphParser.isHebrewMorphCode(word.morphCode)) {
            return HebrewMorphParser.buildPedagogicalGuide(word)
        }
        val analysis = word.morphAnalysisEs.lowercase()
        val code = word.morphCode.uppercase()

        var roleExplanation =
            "Palabra invariable o conector que enlaza ideas o precisa circunstancias dentro de la cláusula."
        var structureTip =
            "No cambia de terminación según caso o número; observa qué palabras van inmediatamente después."
        var posCategory = PosCategory.CONNECTOR
        var recommendedModule = 5

        when {
            "verbo" in analysis -> {
                posCategory = PosCategory.VERB
                recommendedModule = 4
                roleExplanation = when {
                    "aoristo" in analysis ->
                        "Acción presentada de forma global o puntual (aoristo). En griego, el aoristo indica el evento completo sin detallar su duración interna."
                    "imperfecto" in analysis ->
                        "Acción pasada en curso, repetida o descriptiva (imperfecto). Pinta el trasfondo continuo de la escena."
                    "presente" in analysis ->
                        "Acción en desarrollo o habitual (aspecto imperfectivo). En participios o infinitivos expresa simultaneidad o proceso."
                    "perfecto" in analysis ->
                        "Acción pasada cuyo resultado permanece vigente en el presente (aspecto estativo)."
                    "futuro" in analysis ->
                        "Acción proyectada hacia adelante o expectativa en el tiempo."
                    else -> roleExplanation
                }

                structureTip = when {
                    "participio" in analysis ->
                        "Un participio funciona como puente entre verbo y adjetivo: tiene tiempo/voz y a la vez caso/número/género para concordar con un sustantivo."
                    "infinitivo" in analysis ->
                        "El infinitivo expresa la acción verbal sin persona; si va precedido del artículo neutro (τὸ / ἐν τῷ), actúa como sustantivo verbal."
                    word.prefixReconstructed && !word.ccatPrefix.isNullOrEmpty() ->
                        "Verbo compuesto: une el preverbio «${word.ccatPrefix}» con la raíz «${word.ccatRoot}». Al conjugarse en pasado, el aumento (ἐ-) se coloca entre el prefijo y la raíz."
                    else ->
                        "Observa el final del verbo para reconocer persona y número, y el inicio para detectar aumento (ἐ-/η-) o reduplicación."
                }
            }

            "sustantivo" in analysis || "artículo" in analysis -> {
                posCategory = PosCategory.NOUN_OR_ARTICLE
                recommendedModule = 3
                roleExplanation = when {
                    "nominativo" in analysis ->
                        "Caso nominativo: señala normalmente al sujeto que realiza la acción o al atributo tras verbos como «ser/estar» (εἰμί, γίγνομαι)."
                    "genitivo" in analysis ->
                        "Caso genitivo: indica pertenencia, origen, relación («de...») o va regido por ciertas preposiciones de separación/lugar."
                    "dativo" in analysis ->
                        "Caso dativo: indica destinatario («a/para»), instrumento («con») o ubicación estática («en», p. ej. con ἐν)."
                    "acusativo" in analysis ->
                        "Caso acusativo: señala el objeto directo que recibe la acción del verbo o dirección hacia un destino."
                    "vocativo" in analysis ->
                        "Caso vocativo: sirve para llamar o dirigirse directamente a alguien."
                    else -> roleExplanation
                }
                structureTip =
                    "En griego la terminación (no el orden en la frase) te dice quién hace la acción y quién la recibe. El artículo (ὁ, ἡ, τό) siempre concuerda en caso, número y género."
            }

            "adjetivo" in analysis || "pronombre" in analysis -> {
                posCategory = PosCategory.ADJ_OR_PRON
                recommendedModule = 3
                roleExplanation =
                    "Modifica o sustituye a un sustantivo concordando con él en caso, número y género."
                structureTip =
                    "Si empieza por ἀ- (alfa privativa, p. ej. ἀόρατος), suele significar negación («sin / no-»)."
            }

            code.startsWith("P") || code == "PREP" -> {
                roleExplanation =
                    "Preposición: establece una relación espacial, temporal o lógica, y exige un caso específico (genitivo, dativo o acusativo) en la palabra que rige."
                structureTip =
                    "El mismo término preposicional puede cambiar de matiz según el caso que lleve detrás."
            }

            code == "X" || code == "PRT" || word.lemma == "δέ" -> {
                roleExplanation =
                    "Partícula o conector discursivo que organiza el hilo del relato (contraste, transición o énfasis)."
                structureTip =
                    "Las partículas pospositivas como δέ o γάρ nunca aparecen como primera palabra de la frase, sino en segunda posición."
            }
        }

        return PedagogicalGuide(
            posCategory = posCategory,
            roleExplanation = roleExplanation,
            structureTip = structureTip,
            recommendedModule = recommendedModule
        )
    }

    fun buildBookOccurrenceIndex(book: BookCorpus): Map<String, BookLemmaOccurrence> {
        val counts = HashMap<String, Int>(2048)
        val samples = HashMap<String, MutableList<OtherLxxUse>>(2048)

        for (ch in book.chapters) {
            for (vs in ch.vs) {
                var cachedVerseText: String? = null
                val seenInVerse = HashSet<String>(vs.w.size * 2)
                for (item in vs.w) {
                    val lemma = item.l
                    counts[lemma] = (counts[lemma] ?: 0) + 1
                    if (seenInVerse.add(lemma)) {
                        val list = samples.getOrPut(lemma) { ArrayList(5) }
                        if (list.size < 5) {
                            val verseText = cachedVerseText ?: vs.w.joinToString(" ") { it.f }.also {
                                cachedVerseText = it
                            }
                            list.add(
                                OtherLxxUse(
                                    ref = "${book.nameEs} ${vs.gr} (${vs.sp})",
                                    form = item.f,
                                    context = verseText
                                )
                            )
                        }
                    }
                }
            }
        }

        val result = HashMap<String, BookLemmaOccurrence>(counts.size)
        for ((lemma, total) in counts) {
            result[lemma] = BookLemmaOccurrence(
                total = total,
                sampleRefs = samples[lemma] ?: emptyList()
            )
        }
        return result
    }

    private val ALL_CAPS_TAG_REGEX = Regex("\\s*\\([A-Z\\s]+\\)")
    private val LEMMA_ALIASES = mapOf(
        "ειπον" to "λεγω",
        "γιγνομαι" to "γινομαι",
        "γιγνωσκω" to "γινωσκω",
        "ουτωσ" to "ουτω",
        "οιδα" to "ειδω",
        "δαυιδ" to "δαυειδ"
    )

    private fun normalizeGreekKey(raw: String): String {
        return stripGreekDiacritics(raw)
            .replace('ς', 'σ')
            .trim('·', '.', ',', ';', '¶', '[', ']', '(', ')', 'ʼ', '\'', '"', ' ')
    }

    fun cleanNtGlossText(raw: String): String {
        return raw.trim()
            .replace("[[", "")
            .replace("]]", "")
            .removePrefix("--")
            .removeSuffix("--")
            .trim()
    }

    fun cleanPrimaryTbesgGloss(rawGl: String): String {
        var s = rawGl.trim()
        if (s.isEmpty() || s.equals("sin dato", ignoreCase = true)) return s
        s = s.replace(ALL_CAPS_TAG_REGEX, "")
        s = s.substringBefore(':').substringBefore(';').trim('/')
        if ('/' in s) {
            s = s.split('/').firstOrNull { it.isNotBlank() }.orEmpty()
        }
        return s.trim().ifEmpty { rawGl.trim() }
    }

    fun resolveWordGloss(
        w: CompactWord,
        tbesgEntry: TbesgAllEntry?,
        ntGlossMap: NtGlossMap?,
        strongsId: String = "",
        greekStrongGlosses: Map<String, String>? = null
    ): Pair<String, Boolean> {
        val rawNt = w.g?.let { cleanNtGlossText(it) }
        if (!rawNt.isNullOrEmpty()) {
            return rawNt to false
        }
        if (ntGlossMap != null) {
            val nf = normalizeGreekKey(w.f)
            val nl = normalizeGreekKey(w.l).let { LEMMA_ALIASES[it] ?: it }
            if (nf.isNotEmpty() && nl.isNotEmpty()) {
                ntGlossMap.fl["$nf|$nl"]?.let { return it to false }
            }
            if (!w.m.startsWith("V") && nl.isNotEmpty()) {
                ntGlossMap.l[nl]?.let { return it to false }
            }
        }
        if (greekStrongGlosses != null && strongsId.isNotBlank() && strongsId != "sin dato") {
            val normStrong = com.example.data.OpenStrongsRepository.normalizeCode(strongsId)
            val strongEs = greekStrongGlosses[strongsId]
                ?: normStrong?.let { greekStrongGlosses[it] }
            if (!strongEs.isNullOrBlank()) {
                return strongEs to false
            }
        }
        if (tbesgEntry != null) {
            val primaryEn = cleanPrimaryTbesgGloss(tbesgEntry.gl)
            if (primaryEn.isNotBlank()) {
                return primaryEn to true
            }
        }
        return "sin dato" to false
    }

    fun buildVerseWordDataList(
        book: BookCorpus,
        chapterKey: String,
        verse: CompactVerse,
        tbesgAll: TbesgAll?,
        occurrenceIndex: Map<String, BookLemmaOccurrence>?,
        ntGlossMap: NtGlossMap? = null,
        greekStrongGlosses: Map<String, String>? = null,
        greekLemmaToStrongs: Map<String, String>? = null
    ): List<WordData> {
        return verse.w.mapIndexed { idx, w ->
            compactWordToWordData(
                w = w,
                book = book,
                chapterKey = chapterKey,
                verseKey = verse.v,
                index = idx,
                tbesgAll = tbesgAll,
                occurrenceIndex = occurrenceIndex,
                ntGlossMap = ntGlossMap,
                greekStrongGlosses = greekStrongGlosses,
                greekLemmaToStrongs = greekLemmaToStrongs
            )
        }
    }

    fun compactWordToWordData(
        w: CompactWord,
        book: BookCorpus,
        chapterKey: String,
        verseKey: String,
        index: Int,
        tbesgAll: TbesgAll?,
        occurrenceIndex: Map<String, BookLemmaOccurrence>? = null,
        ntGlossMap: NtGlossMap? = null,
        greekStrongGlosses: Map<String, String>? = null,
        greekLemmaToStrongs: Map<String, String>? = null
    ): WordData {
        val isHebrew = book.testament == "HEB"
        val isHgib = book.source.contains("hgib", ignoreCase = true)
        val morphAnalysisEs = if (isHebrew) {
            HebrewMorphParser.decodeToSpanish(w.m)
        } else {
            decodeCcatMorphToSpanish(w.m, preferHgibOrder = isHgib)
        }
        val strongsId = w.s?.takeIf { it.isNotEmpty() }
            ?: if (!isHebrew) {
                tbesgAll?.lemmaToStrongs?.get(w.l)
                    ?: tbesgAll?.looseToStrongs?.get(stripGreekDiacritics(w.l))
                    ?: greekLemmaToStrongs?.get(w.l)
            } else {
                null
            }
            ?: "sin dato"

        val cleanStrongs = strongsId.replace(Regex("[A-Za-z]+$"), "")
        val tbesgEntry = if (!isHebrew) {
            tbesgAll?.byStrongs?.get(strongsId)
                ?: tbesgAll?.byStrongs?.get(cleanStrongs)
                ?: tbesgAll?.lemmaToStrongs?.get(w.l)?.let { tbesgAll.byStrongs[it] }
        } else null

        val occ = occurrenceIndex?.get(w.l)
        val totalInBook: Int
        val sampleRefs: List<OtherLxxUse>
        if (occ != null) {
            totalInBook = occ.total
            sampleRefs = occ.sampleRefs
        } else {
            var count = 0
            val refs = mutableListOf<OtherLxxUse>()
            for (ch in book.chapters) {
                for (vs in ch.vs) {
                    var matched = false
                    for (item in vs.w) {
                        if (item.l == w.l) {
                            count += 1
                            if (!matched && refs.size < 5) {
                                matched = true
                                refs.add(
                                    OtherLxxUse(
                                        ref = "${book.nameEs} ${vs.gr} (${vs.sp})",
                                        form = item.f,
                                        context = vs.w.joinToString(" ") { it.f }
                                    )
                                )
                            }
                        }
                    }
                }
            }
            totalInBook = count
            sampleRefs = refs
        }

        val variants: List<VariantBlock>? =
            if (book.testament == "NT" && !isHgib && (!w.variant.isNullOrEmpty() || (!w.ed.isNullOrEmpty() && w.ed != "NKO"))) {
                listOf(
                    VariantBlock(
                        baseReading = "${w.f} (${w.wit?.takeIf { it.isNotEmpty() } ?: "ediciones principales"})",
                        baseWitnesses = "Testimonio TAGNT: ${w.ed ?: "NKO"} · ${w.wit ?: "sin dato"}",
                        readings = listOf(
                            VariantReading(
                                readingGreek = w.variant ?: "Diferencia editorial (${w.ed})",
                                readingBeta = w.ed ?: "TAGNT",
                                witnesses = if (!w.variant.isNullOrEmpty()) {
                                    "Aparato de ediciones STEPBible TAGNT (NA28 / TR / Byz / WH)"
                                } else {
                                    w.wit ?: "TAGNT"
                                },
                                classification = "Ediciones críticas NT (NA28 / TR / Bizantino)",
                                variantType = if (!w.variant.isNullOrEmpty()) "variante registrada en TAGNT" else "diferencia entre ediciones",
                                effectOnMeaning = if (!w.variant.isNullOrEmpty()) {
                                    "Registro literal de TAGNT: ${w.variant}"
                                } else {
                                    "Solo presente en un subconjunto de ediciones críticas del NT."
                                }
                            )
                        )
                    )
                )
            } else {
                null
            }

        val isLoaded = !isHebrew && (w.l.lowercase() in LOADED_LEMMAS || stripGreekDiacritics(w.l) in LOADED_LEMMAS)
        val (glossEs, needsTranslation) = resolveWordGloss(
            w = w,
            tbesgEntry = tbesgEntry,
            ntGlossMap = ntGlossMap,
            strongsId = strongsId,
            greekStrongGlosses = greekStrongGlosses
        )

        return WordData(
            id = "${book.id}:$chapterKey:$verseKey:${index + 1}",
            position = index + 1,
            greekForm = w.f,
            betaCode = when {
                isHebrew -> "Texto hebreo Unicode"
                else -> w.b ?: "N/A (fuente Unicode TAGNT)"
            },
            transliteration = w.t,
            lemma = w.l,
            ccatRoot = w.r ?: w.l,
            ccatPrefix = w.p,
            prefixReconstructed = !w.p.isNullOrEmpty(),
            morphCode = w.m,
            morphAnalysisEs = morphAnalysisEs,
            decomposition = when {
                isHebrew -> "Forma: ${w.f} · análisis: $morphAnalysisEs"
                !w.p.isNullOrEmpty() -> "${w.p} (prefijo separado en CCAT) + ${w.r ?: w.l} (raíz)"
                else -> "Lema base: ${w.l} · análisis: $morphAnalysisEs"
            },
            glossEs = glossEs,
            glossNeedsTranslation = needsTranslation,
            isLoadedTerm = isLoaded,
            loadedTermNote = if (isLoaded) {
                "Término marcado para control de neutralidad léxica: revisa la definición completa en el Diccionario Strong antes de fijar una lectura confesional."
            } else null,
            strongsId = strongsId,
            lexiconTBESG = LexiconTbesg(entry = "sin dato", briefEnglishGloss = glossEs),
            lexiconTFLSJ = LexiconTflsj(
                entry = if (isHebrew) {
                    "Diccionario Strong Hebreo integrado (español)."
                } else {
                    "Diccionario Strong Griego integrado (español)."
                }
            ),
            otherLxxUses = OtherLxxUses(
                totalInGenesis = totalInBook,
                sampleRefs = sampleRefs,
                corpusNote = "Ocurrencias verificadas dentro de ${book.nameEs} (${book.source})."
            ),
            variants = variants,
            variantStatus = when {
                isHebrew -> "Texto Masorético hebreo (interlineal español)"
                isHgib -> "Interlineal griego NT en español (hgib)"
                book.testament == "NT" -> "sin variante textual significativa registrada en TAGNT para esta palabra"
                else -> "variante no verificada en esta vista rápida (aparato Wevers detallado cargado en Tanda 1: Gn 1:1–5)"
            },
            corpusSource = book.testament,
            editionTag = w.ed
        )
    }

    private val BETA_MAP = mapOf(
        'A' to 'α', 'B' to 'β', 'G' to 'γ', 'D' to 'δ', 'E' to 'ε',
        'Z' to 'ζ', 'H' to 'η', 'Q' to 'θ', 'I' to 'ι', 'K' to 'κ',
        'L' to 'λ', 'M' to 'μ', 'N' to 'ν', 'C' to 'ξ', 'O' to 'ο',
        'P' to 'π', 'R' to 'ρ', 'S' to 'σ', 'T' to 'τ', 'U' to 'υ',
        'F' to 'φ', 'X' to 'χ', 'Y' to 'ψ', 'W' to 'ω'
    )

    private val COMBINING = mapOf(
        ')' to '\u0313',
        '(' to '\u0314',
        '/' to '\u0301',
        '\\' to '\u0300',
        '=' to '\u0342',
        '+' to '\u0308',
        '|' to '\u0345'
    )

    private val FINAL_SIGMA_REGEX = Regex("σ(?=$|[\\s.,;·])")

    fun betaCodeToPolytonicUnicode(beta: String): String {
        if (beta.isEmpty()) return ""
        val out = StringBuilder()
        var i = 0
        while (i < beta.length) {
            val ch = beta[i]
            if (ch == '*') {
                i += 1
                val before = StringBuilder()
                while (i < beta.length && COMBINING.containsKey(beta[i])) {
                    before.append(COMBINING.getValue(beta[i]))
                    i += 1
                }
                val baseChar = beta.getOrNull(i)?.let { BETA_MAP[it] }
                if (baseChar != null) {
                    val upper = baseChar.uppercaseChar()
                    i += 1
                    val after = StringBuilder()
                    while (i < beta.length && COMBINING.containsKey(beta[i])) {
                        after.append(COMBINING.getValue(beta[i]))
                        i += 1
                    }
                    out.append(upper).append(before).append(after)
                } else {
                    out.append(before)
                }
            } else if (BETA_MAP.containsKey(ch)) {
                val base = BETA_MAP.getValue(ch)
                i += 1
                val diacs = StringBuilder()
                while (i < beta.length && COMBINING.containsKey(beta[i])) {
                    diacs.append(COMBINING.getValue(beta[i]))
                    i += 1
                }
                out.append(base).append(diacs)
            } else if (ch == '\'') {
                out.append('ʼ')
                i += 1
            } else if (COMBINING.containsKey(ch)) {
                out.append(COMBINING.getValue(ch))
                i += 1
            } else {
                out.append(ch)
                i += 1
            }
        }
        val replaced = out.toString().replace(FINAL_SIGMA_REGEX, "ς")
        return Normalizer.normalize(replaced, Normalizer.Form.NFC)
    }

    private val REF_REGEX_1 = Regex("^[A-Za-z0-9/]+\\s+\\d+:\\d+")
    private val REF_REGEX_2 = Regex("^[A-Za-z0-9]")

    fun parseUploadedMlxxPreview(text: String, maxVerses: Int = 25): List<ParsedMlxxVersePreview> {
        val lines = text.split(Regex("\\r?\\n"))
        val verses = mutableListOf<ParsedMlxxVersePreview>()
        var currentRef: String? = null
        val currentWords = mutableListOf<ParsedMlxxWordPreview>()

        for (raw in lines) {
            if (raw.isBlank()) continue
            if (REF_REGEX_1.containsMatchIn(raw) || (raw.length < 25 && REF_REGEX_2.containsMatchIn(raw))) {
                if (currentRef != null) {
                    verses.add(
                        ParsedMlxxVersePreview(
                            ref = currentRef,
                            greekText = currentWords.joinToString(" ") { it.form },
                            words = currentWords.toList()
                        )
                    )
                    currentWords.clear()
                }
                if (verses.size >= maxVerses) {
                    currentRef = null
                    break
                }
                currentRef = raw.trim()
            } else if (currentRef != null) {
                val formBeta = raw.take(25).trim()
                val morph = if (raw.length > 25) raw.substring(25, minOf(36, raw.length)).trim() else ""
                val rest = if (raw.length > 36) raw.substring(36).trim().split(Regex("\\s+")) else emptyList()
                val rootBeta = rest.getOrElse(0) { "" }
                val prefBeta = rest.drop(1).joinToString(" ")
                val formUni = betaCodeToPolytonicUnicode(formBeta)
                val rootUni = betaCodeToPolytonicUnicode(rootBeta.replace("+", ""))
                val prefUni = if (prefBeta.isNotEmpty()) betaCodeToPolytonicUnicode(prefBeta).lowercase() else ""
                currentWords.add(
                    ParsedMlxxWordPreview(
                        form = formUni,
                        beta = formBeta,
                        morph = morph,
                        lemma = if (prefUni.isNotEmpty()) "$prefUni + $rootUni" else rootUni,
                        hasPrefix = prefUni.isNotEmpty()
                    )
                )
            }
        }
        if (currentRef != null && verses.size < maxVerses) {
            verses.add(
                ParsedMlxxVersePreview(
                    ref = currentRef,
                    greekText = currentWords.joinToString(" ") { it.form },
                    words = currentWords.toList()
                )
            )
        }
        return verses
    }
}
