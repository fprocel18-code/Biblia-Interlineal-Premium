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

    fun stripHebrewMarks(input: String): String {
        if (input.isEmpty()) return ""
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
                    Regex("^N-[mfc][spd][cd]?(?:\\s*\\|.*)?$").matches(m)
                )) ||
            Regex("^Adj-[mfc][spd][cd]?(?:\\s*\\|.*)?$").matches(m) ||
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
        val m = Regex("^([123])?([mfc])([spd])(.*)$").find(clean) ?: return clean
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
                PedagogicalGuide(PosCategory.VERB, conjTip, binyanTip, 4)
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
                PedagogicalGuide(PosCategory.NOUN_OR_ARTICLE, role, tip, 3)
            }
            m.startsWith("Adj-") || m.startsWith("Pro-") || m.startsWith("Number-") -> {
                PedagogicalGuide(
                    PosCategory.ADJ_OR_PRON,
                    "Concuerda en género y número con el sustantivo al que califica o sustituye.",
                    "Si el adjetivo lleva artículo igual que el sustantivo es atributivo; sin artículo suele ser predicado («Dios es bueno»).",
                    3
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
                    "Recuerda leer el hebreo de derecha a izquierda: los prefijos (וְ, הַ, בְּ, לְ, מִ) aparecen a la derecha y los sufijos pronominales a la izquierda.",
                    5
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
        if (parsed.state?.contains("constructo") == true) {
            val next = verseWords.firstOrNull { it.position == word.position + 1 }
            if (next != null) {
                alternatives.add("Cadena constructa junto a «${next.greekForm}» (${next.glossEs}): léase «${word.glossEs} de ${next.glossEs}».")
            }
        }
        if (word.morphCode.startsWith("DirObjM")) {
            val next = verseWords.firstOrNull { it.position == word.position + 1 }
            if (next != null) {
                alternatives.add("Introduce como objeto directo definido a «${next.greekForm}» (${next.glossEs}).")
            }
        }
        return WordSyntaxDetail(
            confirmedSourceRole = null,
            confirmedSourceName = null,
            contextualRole = parsed.summaryEs,
            contextualExplanation = "${guide.roleExplanation} ${guide.structureTip}",
            alternativeReadings = alternatives,
            isContextualInferenceOnly = false
        )
    }

    fun analyzeVerseSyntax(words: List<WordData>): VerseSyntaxReport {
        if (words.isEmpty()) {
            return VerseSyntaxReport(
                hasMaculaData = false,
                clauseSummary = "Sin palabras cargadas en este versículo.",
                items = emptyList(),
                wordRoleTags = emptyMap()
            )
        }
        val roleTags = LinkedHashMap<String, String>(words.size)
        val verbs = words.filter { it.morphCode.startsWith("V-") }
        val wayyiqtols = verbs.filter { "-CsI-" in it.morphCode }
        val constructs = words.filter { parse(it.morphCode).state?.contains("constructo") == true }
        val dirObjMarkers = words.filter { it.morphCode.startsWith("DirObjM") }
        val insepPreps = words.filter { it.morphCode.startsWith("Prep-") }

        for (w in words) {
            roleTags[w.id] = parse(w.morphCode).posLabel.take(30)
        }

        val summary = buildString {
            append("${words.size} unidades morfológicas (lectura RTL → izquierda): ")
            append("${verbs.size} verbo(s)")
            if (wayyiqtols.isNotEmpty()) append(" (${wayyiqtols.size} wayyiqtol)")
            if (constructs.isNotEmpty()) append(", ${constructs.size} en estado constructo")
            if (dirObjMarkers.isNotEmpty()) append(", ${dirObjMarkers.size} marcador(es) אֵת")
            append(".")
        }

        val items = mutableListOf<SyntaxExplanationItem>()

        if (wayyiqtols.isNotEmpty()) {
            val v = wayyiqtols.first()
            items.add(
                SyntaxExplanationItem(
                    title = "Cadena narrativa Wayyiqtol («y + acción»)",
                    description = "«${v.greekForm}» (${v.transliteration} · «${v.glossEs}») es un ${parse(v.morphCode).summaryEs}. En hebreo narrativo el orden habitual coloca primero este verbo y después el sujeto.",
                    greekSnippet = v.greekForm,
                    isConfirmedSource = true
                )
            )
        } else if (verbs.isNotEmpty()) {
            val v = verbs.first()
            items.add(
                SyntaxExplanationItem(
                    title = "Verbo núcleo hebreo",
                    description = "«${v.greekForm}» (${v.transliteration} · «${v.glossEs}»): ${parse(v.morphCode).summaryEs}.",
                    greekSnippet = v.greekForm,
                    isConfirmedSource = true
                )
            )
        } else {
            items.add(
                SyntaxExplanationItem(
                    title = "Cláusula nominal hebrea (verbo copulativo tácito)",
                    description = "No hay verbo finito explícito en este segmento; en hebreo el verbo «ser/estar» en presente suele sobreentenderse uniendo sujeto y predicado.",
                    greekSnippet = words.take(3).joinToString(" ") { it.greekForm },
                    isConfirmedSource = false
                )
            )
        }

        if (constructs.isNotEmpty()) {
            val c = constructs.first()
            val next = words.firstOrNull { it.position == c.position + 1 }
            val snippet = if (next != null) "${c.greekForm} ${next.greekForm}" else c.greekForm
            items.add(
                SyntaxExplanationItem(
                    title = "Cadena de estado constructo (genitivo hebreo)",
                    description = "«${c.greekForm}» (${c.glossEs}) está en estado constructo: se apoya en el término siguiente${if (next != null) " «${next.greekForm}» (${next.glossEs})" else ""} formando una unidad posesiva o descriptiva («… de …»).",
                    greekSnippet = snippet,
                    isConfirmedSource = true
                )
            )
        }

        if (dirObjMarkers.isNotEmpty()) {
            val dom = dirObjMarkers.first()
            val next = words.firstOrNull { it.position == dom.position + 1 }
            items.add(
                SyntaxExplanationItem(
                    title = "Marcador de objeto directo אֵת (${dom.greekForm})",
                    description = "La partícula אֵת no se traduce literalmente al español; señala que la expresión definida siguiente${if (next != null) " («${next.greekForm}» · ${next.glossEs})" else ""} recibe la acción del verbo transitivo.",
                    greekSnippet = if (next != null) "${dom.greekForm} ${next.greekForm}" else dom.greekForm,
                    isConfirmedSource = true
                )
            )
        }

        if (insepPreps.isNotEmpty()) {
            val pr = insepPreps.first()
            items.add(
                SyntaxExplanationItem(
                    title = "Prefijos y preposiciones inseparables",
                    description = "«${pr.greekForm}» (${pr.transliteration} · «${pr.glossEs}») aparece segmentado como prefijo inseparable (${parse(pr.morphCode).prefixNote ?: pr.morphCode}). En hebreo las preposiciones בְּ, לְ, כְּ y la conjunción וְ se unen directamente al sustantivo.",
                    greekSnippet = pr.greekForm,
                    isConfirmedSource = true
                )
            )
        }

        return VerseSyntaxReport(
            hasMaculaData = false,
            clauseSummary = summary,
            items = items,
            wordRoleTags = roleTags
        )
    }
}
