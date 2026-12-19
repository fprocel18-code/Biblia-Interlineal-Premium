package com.example.utils

import com.example.data.WordData
import java.text.Normalizer

data class HebrewMorphParsed(
    val posLabel: String,
    val binyan: String? = null,
    val conjugation: String? = null,
    val personGenderNumber: String? = null,
    val state: String? = null,
    val suffixPronoun: String? = null,
    val prefixNote: String? = null,
    val summaryEs: String
)

object HebrewMorphParser {

    private val DIACRITIC_HEB_REGEX = Regex("[\\u0591-\\u05C7]")
    private val HEB_NOUN_MORPH_REGEX = Regex("^N-[mfc][spd][cd]?(?:\\s*\\|.*)?$")
    private val HEB_ADJ_MORPH_REGEX = Regex("^Adj-[mfc][spd][cd]?(?:\\s*\\|.*)?$")
    private val HEB_PGN_SUFFIX_REGEX = Regex("^([123])?([mfc])([spd])(.*)$")

    fun stripHebrewMarks(input: String): String {
        if (input.isEmpty()) return ""
        var hasMarks = false
        for (i in input.indices) {
            val ch = input[i]
            if (ch in '\u0591'..'\u05C7') {
                hasMarks = true
                break
            }
        }
        if (!hasMarks) return input.trim()
        return DIACRITIC_HEB_REGEX.replace(Normalizer.normalize(input, Normalizer.Form.NFC), "").trim()
    }

    fun isHebrewMorphCode(morphRaw: String): Boolean {
        val m = morphRaw.trim()
        if (m.isEmpty()) return false
        return m.startsWith("DirObjM") ||
            m.startsWith("Prep-") ||
            m.startsWith("Cj-w") ||
            m == "Art" ||
            m.startsWith("Number-") ||
            m.startsWith("Pro-") ||
            (m.startsWith("V-") && (
                m.contains("-Qal") || m.contains("-Niphal") || m.contains("-Piel") ||
                    m.contains("-Pual") || m.contains("-Hiphil") || m.contains("-Hophal") ||
                    m.contains("-Hithpael") || m.contains("-Nithpael") || m.contains("-Tiphil")
                )) ||
            (m.startsWith("N-") && (
                m.startsWith("N-proper") ||
                    HEB_NOUN_MORPH_REGEX.matches(m)
                )) ||
            HEB_ADJ_MORPH_REGEX.matches(m) ||
            (m.contains("|") && !m.contains("M/P"))
    }

    fun parse(morphRaw: String): HebrewMorphParsed {
        val trimmed = morphRaw.trim()
        if (trimmed.isEmpty()) {
            return HebrewMorphParsed(posLabel = "Elemento hebreo", summaryEs = "sin dato")
        }
        val mainAndSuffix = trimmed.split("|")
        val main = mainAndSuffix[0].trim()
        val suffixRaw = mainAndSuffix.getOrNull(1)?.trim()
        val suffixEs = suffixRaw?.let { decodePgnOrSuffix(it) }

        val parts = main.split("-")
        val head = parts[0]

        val parsed = when (head) {
            "Art" -> HebrewMorphParsed(
                posLabel = "Artículo determinado (הַ)",
                prefixNote = "Prefijo הַ («el / la / los / las»)",
                suffixPronoun = suffixEs,
                summaryEs = "Artículo determinado (הַ)"
            )

            "DirObjM" -> HebrewMorphParsed(
                posLabel = "Marcador de objeto directo (אֵת)",
                suffixPronoun = suffixEs,
                summaryEs = buildSummary("Marcador de objeto directo definido (אֵת)", suffixEs)
            )

            "Cj" -> {
                val pref = if (parts.getOrNull(1) == "w") "Prefijo וְ («y / pero»)" else null
                val pos = if (pref != null) "Conjunción copulativa (וְ)" else "Conjunción"
                HebrewMorphParsed(
                    posLabel = pos,
                    prefixNote = pref,
                    suffixPronoun = suffixEs,
                    summaryEs = buildSummary(pos, suffixEs)
                )
            }

            "Prep" -> {
                val pref = when (parts.getOrNull(1)) {
                    "b" -> "Preposición inseparable בְּ («en / con / por»)"
                    "l" -> "Preposición inseparable לְ («a / para»)"
                    "k" -> "Preposición inseparable כְּ («como / según»)"
                    "m" -> "Preposición מִן abreviada («de / desde»)"
                    else -> null
                }
                val pos = if (pref != null) "Preposición inseparable" else "Preposición"
                HebrewMorphParsed(
                    posLabel = pos,
                    prefixNote = pref,
                    suffixPronoun = suffixEs,
                    summaryEs = buildSummary(pref ?: pos, suffixEs)
                )
            }

            "IntPrtcl" -> HebrewMorphParsed(
                posLabel = "Partícula interrogativa (הֲ)",
                prefixNote = "Introduce una pregunta directa",
                suffixPronoun = suffixEs,
                summaryEs = buildSummary("Partícula interrogativa (הֲ)", suffixEs)
            )

            "Int" -> HebrewMorphParsed(
                posLabel = "Interrogativo",
                suffixPronoun = suffixEs,
                summaryEs = buildSummary("Pronombre / adverbio interrogativo", suffixEs)
            )

            "Interj" -> HebrewMorphParsed(
                posLabel = "Interjección",
                suffixPronoun = suffixEs,
                summaryEs = buildSummary("Interjección", suffixEs)
            )

            "Adv" -> {
                val neg = if (parts.getOrNull(1) == "NegPrt") " (partícula negativa)" else ""
                HebrewMorphParsed(
                    posLabel = "Adverbio$neg",
                    suffixPronoun = suffixEs,
                    summaryEs = buildSummary("Adverbio$neg", suffixEs)
                )
            }

            "N" -> {
                val isProper = parts.getOrNull(1) == "proper"
                val pgnToken = if (isProper) parts.getOrNull(2) else parts.getOrNull(1)
                val (pgnEs, stateEs) = decodeNominalPgnAndState(pgnToken)
                val pos = if (isProper) "Sustantivo propio" else "Sustantivo"
                val core = listOfNotNull(pos, pgnEs, stateEs).joinToString(", ")
                HebrewMorphParsed(
                    posLabel = pos,
                    personGenderNumber = pgnEs,
                    state = stateEs,
                    suffixPronoun = suffixEs,
                    summaryEs = buildSummary(core, suffixEs)
                )
            }

            "Adj" -> {
                val (pgnEs, stateEs) = decodeNominalPgnAndState(parts.getOrNull(1))
                val core = listOfNotNull("Adjetivo", pgnEs, stateEs).joinToString(", ")
                HebrewMorphParsed(
                    posLabel = "Adjetivo",
                    personGenderNumber = pgnEs,
                    state = stateEs,
                    suffixPronoun = suffixEs,
                    summaryEs = buildSummary(core, suffixEs)
                )
            }

            "Number" -> {
                val rawTag = parts.getOrNull(1).orEmpty()
                val ordinal = rawTag.startsWith("o")
                val cleanTag = rawTag.removePrefix("o")
                val (pgnEs, stateEs) = decodeNominalPgnAndState(cleanTag)
                val base = if (ordinal) "Numeral ordinal" else "Numeral"
                val core = listOfNotNull(base, pgnEs, stateEs).joinToString(", ")
                HebrewMorphParsed(
                    posLabel = base,
                    personGenderNumber = pgnEs,
                    state = stateEs,
                    suffixPronoun = suffixEs,
                    summaryEs = buildSummary(core, suffixEs)
                )
            }

            "Pro" -> {
                val tag = parts.getOrNull(1).orEmpty()
                val detail = if (tag == "r") "pronombre relativo (אֲשֶׁר, «que/quien»)" else decodePgnOrSuffix(tag)
                val core = "Pronombre, $detail"
                HebrewMorphParsed(
                    posLabel = "Pronombre",
                    personGenderNumber = detail,
                    suffixPronoun = suffixEs,
                    summaryEs = buildSummary(core, suffixEs)
                )
            }

            "V" -> {
                val binyanRaw = parts.getOrNull(1).orEmpty()
                val conjRaw = parts.getOrNull(2).orEmpty()
                val pgnRaw = parts.getOrNull(3).orEmpty()
                val binyan = decodeBinyan(binyanRaw)
                val conj = decodeConjugation(conjRaw)
                val pgnEs = pgnRaw.takeIf { it.isNotEmpty() }?.let { decodePgnOrSuffix(it) }
                val core = listOfNotNull("Verbo $binyan", conj, pgnEs).joinToString(", ")
                HebrewMorphParsed(
                    posLabel = "Verbo hebreo ($binyanRaw)",
                    binyan = binyan,
                    conjugation = conj,
                    personGenderNumber = pgnEs,
                    suffixPronoun = suffixEs,
                    summaryEs = buildSummary(core, suffixEs)
                )
            }

            else -> HebrewMorphParsed(
                posLabel = trimmed,
                suffixPronoun = suffixEs,
                summaryEs = buildSummary(trimmed, suffixEs)
            )
        }
        return parsed
    }

    fun decodeToSpanish(morphRaw: String): String = parse(morphRaw).summaryEs

    private fun buildSummary(core: String, suffixEs: String?): String {
        return if (suffixEs.isNullOrBlank()) core else "$core + sufijo pronominal ($suffixEs)"
    }

    private fun decodeBinyan(raw: String): String = when (raw) {
        "Qal" -> "Qal (básico activo)"
        "QalPass", "QalPassPrtcpl" -> "Qal pasivo"
        "Niphal" -> "Niphal (pasivo / reflexivo)"
        "Piel" -> "Piel (intensivo / factitivo activo)"
        "Pual" -> "Pual (intensivo pasivo)"
        "Hiphil" -> "Hiphil (causativo activo)"
        "Hophal" -> "Hophal (causativo pasivo)"
        "Hithpael" -> "Hithpael (reflexivo / recíproco)"
        "Nithpael" -> "Nithpael (reflexivo pasivo)"
        "Tiphil" -> "Tiphil"
        else -> raw
    }

    private fun decodeConjugation(raw: String): String {
        val parts = raw.split(".")
        val base = when (parts[0]) {
            "CsI" -> "imperfecto consecutivo (Wayyiqtol)"
            "CjP" -> "perfecto consecutivo (Weqatal)"
            "CjI" -> "imperfecto conjuntivo"
            "P" -> "perfecto (Qatal · acción completa)"
            "I" -> "imperfecto (Yiqtol · acción incompleta)"
            "Imp" -> "imperativo"
            "Inf" -> "infinitivo constructo"
            "InfAbs" -> "infinitivo absoluto"
            "Prtcpl" -> "participio"
            "QalPassPrtcpl" -> "participio pasivo"
            else -> parts[0]
        }
        val mod = when (parts.getOrNull(1)) {
            "Cohort" -> ", cohortativo"
            "Jus" -> ", yusivo"
            "h" -> " (con he paragógica)"
            else -> ""
        }
        return base + mod
    }

    private fun decodeNominalPgnAndState(raw: String?): Pair<String?, String?> {
        if (raw.isNullOrBlank()) return null to null
        var s = raw.trim()
        val state = when {
            s.endsWith("c") && s.length >= 3 -> {
                s = s.dropLast(1)
                "estado constructo («de…»)"
            }
            s.endsWith("d") && s.length >= 3 -> {
                s = s.dropLast(1)
                "forma determinada / direccional"
            }
            else -> "estado absoluto"
        }
        val pgn = decodePgnOrSuffix(s)
        return pgn to state
    }

    private fun decodePgnOrSuffix(raw: String): String {
        val clean = raw.replace(", Pn", " (nun enérgica)").trim()
        val m = HEB_PGN_SUFFIX_REGEX.find(clean) ?: return clean
        val person = when (m.groupValues[1]) {
            "1" -> "1.ª persona "
            "2" -> "2.ª persona "
            "3" -> "3.ª persona "
            else -> ""
        }
        val gender = when (m.groupValues[2]) {
            "m" -> "masculino"
            "f" -> "femenino"
            "c" -> "común"
            else -> m.groupValues[2]
        }
        val number = when (m.groupValues[3]) {
            "s" -> "singular"
            "p" -> "plural"
            "d" -> "dual"
            else -> m.groupValues[3]
        }
        val tail = m.groupValues[4]
        return "$person$gender $number$tail".trim()
    }

    fun buildPedagogicalGuide(word: WordData): PedagogicalGuide {
        val parsed = parse(word.morphCode)
        val m = word.morphCode
        return when {
            m.startsWith("V-") -> {
                val conjTip = when {
                    "-CsI-" in m -> "Wayyiqtol (vav consecutiva + imperfecto): forma narrativa principal del hebreo bíblico para encadenar acciones pasadas («y hizo / y dijo»)."
                    "-CjP-" in m -> "Weqatal (vav + perfecto): expresa secuencia futura, habitual o consecuencia tras otro verbo."
                    "-P-" in m -> "Conjugación Qatal (perfecto): presenta la acción como un hecho completo, terminado o constatado."
                    "-I-" in m -> "Conjugación Yiqtol (imperfecto): expresa acción incompleta, futura, habitual o modal."
                    "Prtcpl" in m -> "Participio hebreo: funciona como adjetivo verbal o sustantivado («el que…») e indica acción continua o característica."
                    "InfAbs" in m -> "Infinitivo absoluto: a menudo refuerza enfáticamente a otro verbo de la misma raíz («ciertamente…»)."
                    "Inf" in m -> "Infinitivo constructo: suele combinarse con preposiciones inseparables como בְּ («cuando») o לְ («para»)."
                    else -> "Verbo hebreo en binyan ${parsed.binyan ?: "verbal"}."
                }
                val binyanTip = "En hebreo, el patrón (binyan) modifica la voz y el sentido de la raíz trilítera (Qal = simple, Piel = intensivo, Hiphil = causativo, Niphal = pasivo/reflexivo)."
                PedagogicalGuide(PosCategory.VERB, conjTip, binyanTip)
            }
            m.startsWith("N-") || m == "Art" -> {
                val role = if (parsed.state?.contains("constructo") == true) {
                    "Sustantivo en estado constructo: forma una cadena posesiva o genitiva con el sustantivo que le sigue («X de Y»)."
                } else if (m == "Art") {
                    "Artículo determinado הַ prefijado directamente al sustantivo («el / la / los»)."
                } else {
                    "Sustantivo hebreo; su relación en la cláusula se reconoce por el orden verbal (VSO), preposiciones y el marcador אֵת."
                }
                val tip = if (parsed.suffixPronoun != null) {
                    "Lleva sufijo pronominal (${parsed.suffixPronoun}) que indica posesión («su / mi / tu…»)."
                } else {
                    "El hebreo no declina por casos como el griego; usa estado absoluto/constructo, preposiciones y אֵת."
                }
                PedagogicalGuide(PosCategory.NOUN_OR_ARTICLE, role, tip)
            }
            m.startsWith("Adj-") || m.startsWith("Pro-") || m.startsWith("Number-") -> {
                PedagogicalGuide(
                    PosCategory.ADJ_OR_PRON,
                    "Concuerda en género y número con el sustantivo al que califica o sustituye.",
                    "Si el adjetivo lleva artículo igual que el sustantivo es atributivo; sin artículo suele ser predicado («Dios es bueno»)."
                )
            }
            else -> {
                val role = when {
                    m.startsWith("DirObjM") -> "Marcador אֵת (sin traducción propia): señala que la palabra siguiente es el objeto directo definido del verbo."
                    m.startsWith("Prep-") -> parsed.prefixNote ?: "Preposición inseparable unida directamente al inicio de la palabra."
                    m.startsWith("Cj-w") -> "Conjunción וְ («y / pero / entonces») unida como prefijo al término siguiente."
                    else -> "Conector o partícula hebrea que estructura la relación lógica o sintáctica en la oración."
                }
                PedagogicalGuide(
                    PosCategory.CONNECTOR,
                    role,
                    "Recuerda leer el hebreo de derecha a izquierda: los prefijos (וְ, הַ, בְּ, לְ, מִ) aparecen a la derecha y los sufijos pronominales a la izquierda."
                )
            }
        }
    }

    fun buildWordMorphDetail(word: WordData): WordMorphDetail {
        val parsed = parse(word.morphCode)
        val fields = mutableListOf<Pair<String, String>>()
        fields.add("Categoría" to parsed.posLabel)
        parsed.binyan?.let { fields.add("Binyan (tema verbal)" to it) }
        parsed.conjugation?.let { fields.add("Conjugación / aspecto" to it) }
        parsed.personGenderNumber?.let { fields.add("Persona / Género / Número" to it) }
        parsed.state?.let { fields.add("Estado" to it) }
        parsed.prefixNote?.let { fields.add("Prefijo inseparable" to it) }
        parsed.suffixPronoun?.let { fields.add("Sufijo pronominal" to it) }

        return WordMorphDetail(
            posLabel = parsed.posLabel,
            sourceLabel = "Morfología Hebrea AT (hgib)",
            morphCode = word.morphCode,
            fields = fields
        )
    }

    fun buildWordSyntaxDetail(word: WordData, verseWords: List<WordData>): WordSyntaxDetail {
        val parsed = parse(word.morphCode)
        val guide = buildPedagogicalGuide(word)
        val alternatives = mutableListOf<String>()
        val prev = verseWords.lastOrNull { it.position < word.position }
        val next = verseWords.firstOrNull { it.position > word.position }
        val m = word.morphCode

        if (parsed.state?.contains("constructo") == true && next != null) {
            alternatives.add("Cadena constructa junto a «${next.greekForm}» (${next.glossEs}): léase «${word.glossEs} de ${next.glossEs}».")
        }
        if (m.startsWith("DirObjM") && next != null) {
            alternatives.add("Introduce como objeto directo definido a «${next.greekForm}» (${next.glossEs}).")
        }

        val plainHere = buildString {
            when {
                m.startsWith("DirObjM") -> {
                    val target = next?.let { "«${it.greekForm}» (${it.glossEs})" } ?: "la palabra siguiente"
                    append("¡No busques traducir esta palabra al español! אֵת funciona como una flecha gramatical que señala que $target recibe directamente la acción del verbo")
                    if (!parsed.suffixPronoun.isNullOrBlank()) {
                        append(" (y aquí lleva pegado el sufijo pronominal «${parsed.suffixPronoun}»).")
                    } else {
                        append(".")
                    }
                }
                m.startsWith("V-") -> {
                    val conjClue = when {
                        "-CsI-" in m -> "Es un Wayyiqtol (vav + imperfecto): el motor que hace avanzar la historia en pasado («y + verbo»)."
                        "-CjP-" in m -> "Es un Weqatal (vav + perfecto): continúa mandatos o promesas hacia el futuro («y harás…»)."
                        "-P-" in m -> "Está en Qatal (perfecto): presenta la acción como un hecho completo y terminado."
                        "-I-" in m -> "Está en Yiqtol (imperfecto): expresa acción futura, habitual o deseo/mandato."
                        "Prtcpl" in m -> "Es un participio: describe una acción continua o a «el que hace» algo."
                        "InfAbs" in m -> "Es un infinitivo absoluto: muchas veces repite la misma raíz del verbo para darle énfasis («¡ciertamente…!»)."
                        "Inf" in m -> "Es un infinitivo constructo: suele pegarse a prefijos como בְּ («cuando…») o לְ («para…»)."
                        else -> "Es el verbo que organiza esta cláusula."
                    }
                    append(conjClue)
                    parsed.binyan?.let { b ->
                        append(" Su molde o binyan es $b.")
                    }
                    if (!parsed.suffixPronoun.isNullOrBlank()) {
                        append(" Además lleva un sufijo al final (${parsed.suffixPronoun}) que indica quién recibe directamente la acción.")
                    }
                }
                parsed.state?.contains("constructo") == true -> {
                    val partner = next?.let { "«${it.greekForm}» (${it.glossEs})" } ?: "el siguiente sustantivo"
                    append("Está en estado constructo: funciona como si llevara la palabra «de» pegada al final para unirse a $partner («${word.glossEs} de…»).")
                }
                prev != null && prev.morphCode.startsWith("DirObjM") -> {
                    append("Como va justo después del marcador אֵת, esta palabra («${word.glossEs}») es el objeto directo definido que recibe la acción del verbo.")
                }
                m.startsWith("Prep-") -> {
                    append("Es una preposición inseparable (${parsed.prefixNote ?: m}) pegada sin espacio al inicio del término siguiente")
                    if (!parsed.suffixPronoun.isNullOrBlank()) {
                        append(", unida al sufijo pronominal (${parsed.suffixPronoun}).")
                    } else {
                        append(".")
                    }
                }
                m.startsWith("Cj-w") -> {
                    append("Es la conjunción «וְ» («y / pero / entonces») pegada al inicio de la palabra siguiente; recuerda leer siempre desde la derecha.")
                }
                m == "Art" -> {
                    val target = next?.let { "«${it.greekForm}» (${it.glossEs})" } ?: "la palabra siguiente"
                    append("Es el artículo determinado «הַ» («el / la / los») unido sin espacio antes de $target.")
                }
                else -> {
                    append("Aporta el significado «${word.glossEs}» dentro de la lectura hebrea de derecha a izquierda.")
                    if (!parsed.suffixPronoun.isNullOrBlank()) {
                        append(" Lleva pegado al final el sufijo posesivo/pronominal (${parsed.suffixPronoun}).")
                    }
                }
            }
        }

        return WordSyntaxDetail(
            confirmedSourceRole = null,
            confirmedSourceName = null,
            contextualRole = parsed.summaryEs,
            contextualExplanation = "${guide.roleExplanation} ${guide.structureTip}",
            alternativeReadings = alternatives,
            isContextualInferenceOnly = false,
            plainHereExplanation = plainHere
        )
    }

    fun analyzeVerseSyntax(words: List<WordData>): VerseSyntaxReport {
        if (words.isEmpty()) {
            return VerseSyntaxReport(
                isHebrew = true,
                hasMaculaData = false,
                clauseSummary = "Sin palabras cargadas en este versículo."
            )
        }
        val roleTags = LinkedHashMap<String, String>(words.size)
        val parsedByWordId = HashMap<String, HebrewMorphParsed>(words.size * 2)
        val verbs = ArrayList<WordData>()
        val wayyiqtols = ArrayList<WordData>()
        val qatals = ArrayList<WordData>()
        val yiqtols = ArrayList<WordData>()
        val weqatals = ArrayList<WordData>()
        val constructs = ArrayList<WordData>()
        val dirObjMarkers = ArrayList<WordData>()
        val insepPreps = ArrayList<WordData>()
        val suffixWords = ArrayList<WordData>()
        val wordMap = ArrayList<VerseWordRoleItem>(words.size)

        var prevWord: WordData? = null
        var firstAbsoluteNoun: WordData? = null
        for (w in words) {
            val m = w.morphCode
            val parsed = parse(m)
            parsedByWordId[w.id] = parsed

            if (m.startsWith("V-")) {
                verbs.add(w)
                if ("-CsI-" in m) wayyiqtols.add(w)
                if ("-P-" in m) qatals.add(w)
                if ("-I-" in m) yiqtols.add(w)
                if ("-CjP-" in m) weqatals.add(w)
            }
            if (parsed.state?.contains("constructo") == true) {
                constructs.add(w)
            } else if (firstAbsoluteNoun == null && m.startsWith("N-")) {
                firstAbsoluteNoun = w
            }
            if (m.startsWith("DirObjM")) dirObjMarkers.add(w)
            if (m.startsWith("Prep-") || m.startsWith("Cj-w") || m == "Art") insepPreps.add(w)
            if (!parsed.suffixPronoun.isNullOrBlank()) suffixWords.add(w)

            val tag = conciseHebrewRoleTag(w, parsed, prevWord)
            roleTags[w.id] = tag
            wordMap.add(
                VerseWordRoleItem(
                    wordId = w.id,
                    form = w.greekForm,
                    gloss = w.glossEs.takeIf { it.isNotBlank() && it != "sin dato" } ?: w.transliteration,
                    roleTag = tag,
                    isHebrew = true
                )
            )
            prevWord = w
        }

        val sentenceSkeleton = buildString {
            val firstVerb = verbs.firstOrNull()
            val firstNoun = firstAbsoluteNoun
            if (firstVerb != null) {
                val pattern = if (firstVerb.position <= 3) "Orden VSO (Verbo primero)" else "Elemento adelantado + Verbo"
                append("$pattern → Verbo núcleo: ${firstVerb.greekForm} (${firstVerb.glossEs})")
                if (firstNoun != null) append(" · Participante: ${firstNoun.greekForm} (${firstNoun.glossEs})")
            } else {
                append("Cláusula nominal (sin verbo «ser/estar» explícito)")
            }
            if (dirObjMarkers.isNotEmpty()) append(" · ${dirObjMarkers.size} obj. directo(s) con אֵת")
            if (constructs.isNotEmpty()) append(" · ${constructs.size} cadena(s) «X de Y»")
        }

        val summary = buildString {
            append("${words.size} unidades morfológicas (lectura RTL ← derecha a izquierda): ")
            append("${verbs.size} verbo(s)")
            if (wayyiqtols.isNotEmpty()) append(" (${wayyiqtols.size} wayyiqtol)")
            if (constructs.isNotEmpty()) append(", ${constructs.size} en estado constructo")
            if (dirObjMarkers.isNotEmpty()) append(", ${dirObjMarkers.size} marcador(es) אֵת")
            append(".")
        }

        val plainOverview = buildString {
            append("En hebreo empiezas leyendo por el bloque de la derecha. ")
            when {
                wayyiqtols.isNotEmpty() -> {
                    val v = wayyiqtols.first()
                    append("El relato arranca con acción encadenada («${v.greekForm}» · ${v.glossEs}) usando orden Verbo–Sujeto–Objeto. ")
                }
                verbs.isNotEmpty() -> {
                    val v = verbs.first()
                    append("La cláusula gira en torno al verbo «${v.greekForm}» (${v.glossEs}). ")
                }
                else -> {
                    append("No hay verbo «ser/estar» escrito: al traducir al español lo añades mentalmente («… es …»). ")
                }
            }
            if (constructs.isNotEmpty()) {
                append("Cuando veas un sustantivo en estado constructo pegado al siguiente, pon un «de» entre ambos. ")
            }
            if (dirObjMarkers.isNotEmpty()) {
                append("La partícula אֵת no se traduce: solo señala al objeto directo definido que recibe la acción.")
            }
        }.trim()

        val items = mutableListOf<SyntaxExplanationItem>()

        // 1. Orden verbal / conjugación principal
        when {
            wayyiqtols.isNotEmpty() -> {
                val v = wayyiqtols.first()
                items.add(
                    SyntaxExplanationItem(
                        title = "Narrativa Wayyiqtol (VSO: Verbo primero)",
                        categoryTag = "Conjugaciones hebreas",
                        description = "«${v.greekForm}» (${v.transliteration} · «${v.glossEs}») es un ${(parsedByWordId[v.id] ?: parse(v.morphCode)).summaryEs}. En narrativa hebrea va antes del sujeto.",
                        plainTip = "Es la forma clásica para contar historias paso a paso: «y dijo…», «y creó…», poniendo primero la acción y luego quién la hace.",
                        greekSnippet = v.greekForm,
                        isConfirmedSource = true,
                        ruleId = "hebreo_conjugaciones_qatal_yiqtol"
                    )
                )
            }
            verbs.isNotEmpty() -> {
                val v = verbs.first()
                val p = parsedByWordId[v.id] ?: parse(v.morphCode)
                val tip = when {
                    qatals.isNotEmpty() -> "La conjugación Qatal coloca marcas de persona al final y presenta el hecho como completo o ya sucedido."
                    yiqtols.isNotEmpty() -> "La conjugación Yiqtol lleva prefijo delante y expresa acción futura, habitual o modal."
                    weqatals.isNotEmpty() -> "Weqatal une וְ + Qatal para proyectar secuencias futuras o instrucciones."
                    else -> "El verbo hebreo organiza la frase colocando normalmente la acción al frente (VSO)."
                }
                items.add(
                    SyntaxExplanationItem(
                        title = "Verbo núcleo y binyan (${p.binyan ?: "hebreo"})",
                        categoryTag = "Verbo y binyanim",
                        description = "«${v.greekForm}» (${v.transliteration} · «${v.glossEs}»): ${p.summaryEs}.",
                        plainTip = tip,
                        greekSnippet = v.greekForm,
                        isConfirmedSource = true,
                        ruleId = "hebreo_sistema_binyanim"
                    )
                )
            }
            else -> {
                items.add(
                    SyntaxExplanationItem(
                        title = "Cláusula nominal hebrea (sin verbo «ser/estar»)",
                        categoryTag = "Sintaxis hebrea",
                        description = "No hay verbo finito explícito en este segmento; el hebreo omite la cópula en presente uniendo sujeto y predicado.",
                        plainTip = "Añade «es / está / son» en español para unir las ideas, igual que «El Señor [es] mi pastor».",
                        greekSnippet = words.take(3).joinToString(" ") { it.greekForm },
                        isConfirmedSource = true,
                        ruleId = "hebreo_orden_vso_clausula_nominal"
                    )
                )
            }
        }

        // 2. Estado constructo («X de Y»)
        if (constructs.isNotEmpty()) {
            val c = constructs.first()
            val next = words.firstOrNull { it.position == c.position + 1 }
            val snippet = if (next != null) "${c.greekForm} ${next.greekForm}" else c.greekForm
            items.add(
                SyntaxExplanationItem(
                    title = "Cadena de estado constructo («X de Y»)",
                    categoryTag = "Sintaxis nominal",
                    description = "«${c.greekForm}» (${c.glossEs}) está en estado constructo apoyado en «${next?.greekForm ?: "el término siguiente"}» (${next?.glossEs ?: ""}).",
                    plainTip = "Como en hebreo no existe la palabra suelta «de», se pegan dos sustantivos y el primero pasa a leerse «… de …».",
                    greekSnippet = snippet,
                    isConfirmedSource = true,
                    ruleId = "hebreo_estado_constructo"
                )
            )
        }

        // 3. Marcador אֵת
        if (dirObjMarkers.isNotEmpty()) {
            val dom = dirObjMarkers.first()
            val next = words.firstOrNull { it.position == dom.position + 1 }
            items.add(
                SyntaxExplanationItem(
                    title = "Marcador de objeto directo אֵת (${dom.greekForm})",
                    categoryTag = "Marcadores hebreos",
                    description = "La partícula אֵת señala que «${next?.greekForm ?: "el término siguiente"}» (${next?.glossEs ?: ""}) es el objeto directo definido del verbo.",
                    plainTip = "No intentes traducir אֵת al español: es solo un cartel indicador que apunta hacia quién recibe la acción.",
                    greekSnippet = if (next != null) "${dom.greekForm} ${next.greekForm}" else dom.greekForm,
                    isConfirmedSource = true,
                    ruleId = "hebreo_marcador_et"
                )
            )
        }

        // 4. Prefijos inseparables y sufijos pronominales
        if (insepPreps.isNotEmpty()) {
            val pr = insepPreps.first()
            items.add(
                SyntaxExplanationItem(
                    title = "Prefijos inseparables (וְ, הַ, בְּ, לְ, כְּ, מִ)",
                    categoryTag = "Morfología hebrea",
                    description = "«${pr.greekForm}» (${pr.transliteration} · «${pr.glossEs}») corresponde a ${(parsedByWordId[pr.id] ?: parse(pr.morphCode)).posLabel}.",
                    plainTip = "En hebreo palabras cortas como «y», «el», «en», «para» o «como» se pegan a la derecha del sustantivo sin dejar espacio.",
                    greekSnippet = pr.greekForm,
                    isConfirmedSource = true,
                    ruleId = "hebreo_prefijos_inseparables"
                )
            )
        }

        if (suffixWords.isNotEmpty()) {
            val sw = suffixWords.first()
            val suf = (parsedByWordId[sw.id] ?: parse(sw.morphCode)).suffixPronoun ?: ""
            items.add(
                SyntaxExplanationItem(
                    title = "Sufijos pronominales posesivos / de objeto",
                    categoryTag = "Morfología hebrea",
                    description = "«${sw.greekForm}» (${sw.glossEs}) incluye el sufijo pronominal: $suf.",
                    plainTip = "Al final (lado izquierdo) de sustantivos o verbos el hebreo pega pronombres cortos («mi / tu / su / lo»).",
                    greekSnippet = sw.greekForm,
                    isConfirmedSource = true,
                    ruleId = "hebreo_sufijos_pronominales"
                )
            )
        }

        val detectedRuleIds = (items.mapNotNull { it.ruleId } + "hebreo_lectura_rtl_niqqud").distinct()

        return VerseSyntaxReport(
            isHebrew = true,
            hasMaculaData = false,
            clauseSummary = summary,
            sentenceSkeleton = sentenceSkeleton,
            plainOverview = plainOverview,
            items = items,
            wordRoleTags = roleTags,
            wordMap = wordMap,
            detectedRuleIds = detectedRuleIds
        )
    }

    private fun conciseHebrewRoleTag(word: WordData, parsed: HebrewMorphParsed, prev: WordData?): String {
        val m = word.morphCode
        return when {
            m.startsWith("DirObjM") -> "Señal obj. dir. (אֵת)"
            m.startsWith("Prep-") -> "Prefijo prep."
            m.startsWith("Cj-w") -> "Prefijo «y» (וְ)"
            m == "Art" -> "Artículo (הַ)"
            m.startsWith("V-") && "-CsI-" in m -> "Verbo Wayyiqtol"
            m.startsWith("V-") -> "Verbo (${parsed.binyan?.substringBefore(' ') ?: "heb."})"
            parsed.state?.contains("constructo") == true -> "Constructo («… de»)"
            prev != null && prev.morphCode.startsWith("DirObjM") -> "Obj. directo"
            m.startsWith("N-") -> "Sustantivo"
            m.startsWith("Adj-") -> "Adjetivo"
            else -> parsed.posLabel.take(20)
        }
    }
}
