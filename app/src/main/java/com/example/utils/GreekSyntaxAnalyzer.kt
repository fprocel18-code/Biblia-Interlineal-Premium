package com.example.utils

import com.example.data.GrammarBibleRef
import com.example.data.MaculaWordAnnotation
import com.example.data.TegmcCodeEntry
import com.example.data.WordData

data class WordMorphDetail(
    val posLabel: String,
    val sourceLabel: String,
    val morphCode: String,
    val fields: List<Pair<String, String>>,
    val tegmcSummaryEs: String? = null,
    val tegmcDescriptionEn: String? = null,
    val tegmcDescriptionEs: String? = null,
    val tegmcExampleEn: String? = null
)

data class WordSyntaxDetail(
    val confirmedSourceRole: String?,
    val confirmedSourceName: String?,
    val contextualRole: String,
    val contextualExplanation: String,
    val alternativeReadings: List<String>,
    val louwNidaCode: String? = null,
    val semanticFrame: String? = null,
    val isContextualInferenceOnly: Boolean
)

data class SyntaxParallelRef(
    val label: String,
    val bookId: String,
    val chapterKey: String,
    val verseKey: String
)

data class SyntaxExplanationItem(
    val title: String,
    val description: String,
    val greekSnippet: String,
    val isConfirmedSource: Boolean = false,
    val ruleId: String? = null,
    val parallelRefs: List<SyntaxParallelRef> = emptyList()
)

data class VerseSyntaxReport(
    val hasMaculaData: Boolean,
    val clauseSummary: String,
    val items: List<SyntaxExplanationItem>,
    val wordRoleTags: Map<String, String>
)

object GreekSyntaxAnalyzer {

    fun buildWordMorphDetail(
        word: WordData,
        tegmc: TegmcCodeEntry? = null
    ): WordMorphDetail {
        if (word.corpusSource == "HEB" || HebrewMorphParser.isHebrewMorphCode(word.morphCode)) {
            return HebrewMorphParser.buildWordMorphDetail(word)
        }
        val code = word.morphCode.trim()
        val analysis = word.morphAnalysisEs
        val lower = analysis.lowercase()
        val sourceLabel = if (word.corpusSource == "NT") {
            "STEPBible TAGNT"
        } else {
            "CCAT/CATSS lxxmorph"
        }

        val fields = mutableListOf<Pair<String, String>>()
        val posLabel = when {
            "participio" in lower -> "Participio verbal"
            "infinitivo" in lower -> "Infinitivo verbal"
            "verbo" in lower -> "Verbo"
            "sustantivo" in lower -> "Sustantivo"
            "artículo" in lower -> "Artículo determinado"
            "adjetivo" in lower -> "Adjetivo"
            "pronombre" in lower -> "Pronombre"
            "preposición" in lower -> "Preposición"
            "conjunción" in lower -> "Conjunción"
            "partícula" in lower -> "Partícula"
            "adverbio" in lower -> "Adverbio"
            else -> analysis.substringBefore(',').trim().ifEmpty { "Elemento gramatical" }
        }

        when {
            "participio" in lower -> {
                extractTenseLabel(lower)?.let { t ->
                    fields.add("Tiempo morfológico" to t)
                    fields.add("Aspecto verbal" to aspectFromTense(t))
                }
                extractVoiceLabel(lower)?.let { fields.add("Voz" to it) }
                extractCaseLabel(lower)?.let { fields.add("Caso" to it) }
                extractNumberLabel(lower)?.let { fields.add("Número" to it) }
                extractGenderLabel(lower)?.let { fields.add("Género" to it) }
                fields.add("Función" to "Adjetivo verbal (concuerda con un referente o va sustantivado)")
            }
            "infinitivo" in lower -> {
                fields.add("Lema" to word.lemma)
                extractTenseLabel(lower)?.let { t ->
                    fields.add("Tiempo morfológico" to t)
                    fields.add("Aspecto verbal" to aspectFromTense(t))
                }
                extractVoiceLabel(lower)?.let { fields.add("Voz" to it) }
                fields.add("Forma" to "No personal e invariable (sustantivo verbal)")
            }
            "verbo" in lower -> {
                fields.add("Lema" to word.lemma)
                extractPersonLabel(lower)?.let { fields.add("Persona" to it) }
                extractNumberLabel(lower)?.let { fields.add("Número" to it) }
                extractTenseLabel(lower)?.let { t ->
                    fields.add("Tiempo morfológico" to t)
                    fields.add("Aspecto verbal" to aspectFromTense(t))
                }
                extractVoiceLabel(lower)?.let { fields.add("Voz" to it) }
                extractMoodLabel(lower)?.let { fields.add("Modo" to it) }
                extractVerbStemLabel(code, word)?.let { fields.add("Tema / Morfología" to it) }
            }
            "sustantivo" in lower || "artículo" in lower -> {
                extractCaseLabel(lower)?.let { fields.add("Caso" to it) }
                extractNumberLabel(lower)?.let { fields.add("Número" to it) }
                extractGenderLabel(lower)?.let { fields.add("Género" to it) }
                extractDeclensionLabel(code)?.let { fields.add("Declinación" to it) }
            }
            "adjetivo" in lower -> {
                extractCaseLabel(lower)?.let { fields.add("Caso" to it) }
                extractNumberLabel(lower)?.let { fields.add("Número" to it) }
                extractGenderLabel(lower)?.let { fields.add("Género" to it) }
                val degree = when {
                    "comparativo" in lower -> "Comparativo"
                    "superlativo" in lower -> "Superlativo"
                    else -> "Positivo"
                }
                fields.add("Grado" to degree)
            }
            "pronombre" in lower -> {
                fields.add("Subclase" to posLabel)
                extractPersonLabel(lower)?.let { fields.add("Persona" to it) }
                extractCaseLabel(lower)?.let { fields.add("Caso" to it) }
                extractNumberLabel(lower)?.let { fields.add("Número" to it) }
                extractGenderLabel(lower)?.let { fields.add("Género" to it) }
            }
            else -> {
                fields.add("Categoría" to posLabel)
                fields.add("Flexión" to "Palabra invariable")
            }
        }

        val tegmcSummaryEs = tegmc?.s?.takeIf { it.isNotBlank() }?.let {
            GrammaticalGlossary.translateTegmcSummaryToSpanish(it)
        }
        val tegmcDescEs = tegmc?.d?.takeIf { it.isNotBlank() }?.let {
            GrammaticalGlossary.translateTegmcDescriptionRuleBased(it)
        }

        return WordMorphDetail(
            posLabel = posLabel,
            sourceLabel = sourceLabel,
            morphCode = code,
            fields = fields,
            tegmcSummaryEs = tegmcSummaryEs,
            tegmcDescriptionEn = tegmc?.d?.takeIf { it.isNotBlank() },
            tegmcDescriptionEs = tegmcDescEs,
            tegmcExampleEn = tegmc?.e?.takeIf { it.isNotBlank() }
        )
    }

    fun buildWordSyntaxDetail(
        word: WordData,
        verseWords: List<WordData>,
        macula: MaculaWordAnnotation?
    ): WordSyntaxDetail {
        if (word.corpusSource == "HEB" || HebrewMorphParser.isHebrewMorphCode(word.morphCode)) {
            return HebrewMorphParser.buildWordSyntaxDetail(word, verseWords)
        }
        val analysis = word.morphAnalysisEs.lowercase()
        val maculaRoleLabel = macula?.roleSpanish?.takeIf { it.isNotBlank() }
        val confirmedName = if (maculaRoleLabel != null) "MACULA Greek (SBLGNT · CC BY 4.0)" else null

        val nearbyArticle = verseWords.firstOrNull {
            it.position < word.position &&
                word.position - it.position <= 3 &&
                it.morphAnalysisEs.contains("artículo", ignoreCase = true)
        }
        val nearbyPrep = verseWords.lastOrNull {
            it.position < word.position &&
                word.position - it.position <= 3 &&
                it.morphAnalysisEs.contains("preposición", ignoreCase = true)
        }
        val hasCopulative = verseWords.any {
            it.lemma in setOf("εἰμί", "ειμι", "γίγνομαι", "γίνομαι") ||
                it.greekForm in setOf("ἦν", "ἐστίν", "ἐστί", "εἰσίν", "ἔσται")
        }
        val verbInClause = verseWords.firstOrNull {
            it.morphAnalysisEs.contains("verbo", ignoreCase = true) &&
                !it.morphAnalysisEs.contains("participio", ignoreCase = true) &&
                !it.morphAnalysisEs.contains("infinitivo", ignoreCase = true)
        }

        var role = "Elemento sintáctico contextual"
        val explanation = StringBuilder()
        val alternatives = mutableListOf<String>()

        when {
            "participio" in analysis -> {
                if (nearbyArticle != null) {
                    role = "Participio articulado (sustantivado o atributivo)"
                    explanation.append("Va acompañado por el artículo «${nearbyArticle.greekForm}», por lo que suele funcionar como sustantivo verbal («el que…») o calificar directamente a un nombre.")
                } else {
                    role = "Participio sin artículo (probablemente adverbial/circunstancial o perifrástico)"
                    explanation.append("Sin artículo delante, suele modificar al verbo principal indicando circunstancia (tiempo, causa, medio o modo) o unirse a εἰμί en perífrasis.")
                    alternatives.add("Puede expresar acción anterior, simultánea o concomitante según el aspecto y el verbo principal.")
                }
            }
            "infinitivo" in analysis -> {
                role = if (nearbyArticle != null && nearbyArticle.greekForm in setOf("τό", "τὸ", "τοῦ", "τῷ")) {
                    "Infinitivo sustantivado con artículo neutro"
                } else {
                    "Infinitivo complementario o de finalidad/resultado"
                }
                explanation.append("Completa la idea de otro verbo, expresa finalidad/resultado o introduce una cláusula de estilo indirecto. Si lleva un acusativo delante, ese acusativo suele ser su sujeto lógico.")
            }
            "verbo" in analysis -> {
                role = if (word.lemma in setOf("εἰμί", "ειμι", "γίγνομαι", "γίνομαι")) {
                    "Verbo copulativo / existencial (núcleo de predicación)"
                } else {
                    "Verbo finito (núcleo predicativo)"
                }
                explanation.append("Organiza la cláusula e indica persona y número del sujeto. ")
                if ("aoristo" in analysis) {
                    explanation.append("Su tema de aoristo presenta la acción globalmente sin detallar duración interna (no implica por sí mismo duración de un instante).")
                } else if ("imperfecto" in analysis) {
                    explanation.append("El imperfecto sitúa una acción en curso o de trasfondo dentro del relato pasado.")
                } else if ("presente" in analysis) {
                    explanation.append("El presente codifica aspecto imperfectivo (acción en desarrollo, habitual, gnómica o presente histórico según el contexto).")
                } else if ("perfecto" in analysis) {
                    explanation.append("El perfecto enfoca el estado resultante que permanece vigente.")
                }
            }
            "sustantivo" in analysis -> {
                when {
                    nearbyPrep != null && ("dativo" in analysis || "genitivo" in analysis || "acusativo" in analysis) -> {
                        role = "Término regido por la preposición «${nearbyPrep.greekForm}»"
                        explanation.append("Forma un sintagma preposicional junto a «${nearbyPrep.greekForm}», precisando lugar, tiempo, medio, causa o relación.")
                        if (nearbyArticle == null) {
                            explanation.append(" Carece de artículo (común tras preposiciones; no lo vuelve automáticamente indefinido).")
                        }
                    }
                    "nominativo" in analysis -> {
                        if (hasCopulative && nearbyArticle == null && verbInClause != null && word.position < verbInClause.position) {
                            role = "Probable predicado nominal anartro preverbal"
                            explanation.append("Sustantivo nominativo sin artículo colocado antes del verbo copulativo «${verbInClause.greekForm}». En griego suele expresar cualidad, naturaleza o categoría del sujeto.")
                            alternatives.add("Cualitativo (énfasis en la esencia o carácter).")
                            alternatives.add("Definido por contexto o indefinido si el discurso lo exigiera.")
                        } else if (nearbyArticle != null) {
                            role = "Sujeto o nominal identificado con artículo («${nearbyArticle.greekForm}»)"
                            explanation.append("Su caso nominativo y artículo lo señalan típicamente como el sujeto o tema del que trata la cláusula.")
                            alternatives.add("En cláusulas copulativas, el término articulado tiende a ser el sujeto.")
                        } else {
                            role = "Nominativo anartro (sujeto, predicado nominal o aposición)"
                            explanation.append("Su terminación nominativa indica sujeto o predicado; la falta de artículo no implica automáticamente «un/una».")
                        }
                    }
                    "acusativo" in analysis -> {
                        role = "Complemento directo o extensión adverbial"
                        explanation.append("Recibe la acción de un verbo transitivo, expresa extensión o actúa como sujeto lógico de un infinitivo.")
                    }
                    "genitivo" in analysis -> {
                        role = "Modificador nominal / complemento en genitivo"
                        explanation.append("Limita o relaciona a otro término («de/desde»). Puede ser posesivo, de origen, partitivo, subjetivo o de objeto según el contexto.")
                        alternatives.add("Genitivo subjetivo vs genitivo objetivo cuando modifica a sustantivos de acción o sentimiento.")
                    }
                    "dativo" in analysis -> {
                        role = "Complemento indirecto, instrumental o locativo"
                        explanation.append("Puede señalar destinatario («a/para»), medio/instrumento («con/por») o esfera/ubicación («en»).")
                        alternatives.add("Dativo de interés/destinatario frente a dativo instrumental o causal.")
                    }
                    "vocativo" in analysis -> {
                        role = "Vocativo (apelación directa)"
                        explanation.append("Sirve para llamar o interpelar directamente al destinatario dentro del discurso.")
                    }
                }
            }
            "artículo" in analysis -> {
                role = "Determinante / sustantivador"
                explanation.append("Concuerda en caso, número y género con el sustantivo siguiente o sustantiva un participio, adjetivo, infinitivo o frase preposicional.")
            }
            "preposición" in analysis -> {
                role = "Cabeza de sintagma preposicional"
                explanation.append("Rige el caso del término que le sigue; el matiz concreto depende de la combinación preposición + caso.")
            }
            "partícula" in analysis || word.lemma in setOf("δέ", "γάρ", "οὖν", "μέν") -> {
                role = "Marcador discursivo / conector pospositivo"
                explanation.append("Enlaza esta cláusula con la anterior expresando transición, explicación o contraste; por regla pospositiva no abre la oración.")
            }
            else -> {
                explanation.append("Su interpretación sintáctica depende de los términos con los que concuerda o a los que modifica en esta cláusula.")
            }
        }

        if (maculaRoleLabel != null) {
            role = maculaRoleLabel
        }

        return WordSyntaxDetail(
            confirmedSourceRole = maculaRoleLabel,
            confirmedSourceName = confirmedName,
            contextualRole = role,
            contextualExplanation = explanation.toString().trim(),
            alternativeReadings = alternatives,
            louwNidaCode = macula?.louwNida?.takeIf { it.isNotBlank() },
            semanticFrame = macula?.frame?.takeIf { it.isNotBlank() },
            isContextualInferenceOnly = maculaRoleLabel == null
        )
    }

    fun analyzeVerseSyntax(
        words: List<WordData>,
        maculaMap: Map<String, MaculaWordAnnotation> = emptyMap()
    ): VerseSyntaxReport {
        if (words.isNotEmpty() && (words.first().corpusSource == "HEB" || HebrewMorphParser.isHebrewMorphCode(words.first().morphCode))) {
            return HebrewMorphParser.analyzeVerseSyntax(words)
        }
        val items = mutableListOf<SyntaxExplanationItem>()
        val roleTags = LinkedHashMap<String, String>(words.size)

        if (words.isEmpty()) {
            return VerseSyntaxReport(
                hasMaculaData = false,
                clauseSummary = "Sin palabras cargadas en este versículo.",
                items = emptyList(),
                wordRoleTags = emptyMap()
            )
        }

        var hasMacula = false
        for (w in words) {
            val m = maculaMap[w.id]
            if (m != null && m.roleSpanish.isNotBlank()) {
                hasMacula = true
                roleTags[w.id] = m.roleSpanish.substringBefore(" (MACULA)")
            } else {
                val det = buildWordSyntaxDetail(w, words, null)
                roleTags[w.id] = det.contextualRole.substringBefore(" (").take(32)
            }
        }

        val verbs = words.filter {
            it.morphAnalysisEs.contains("verbo", ignoreCase = true) &&
                !it.morphAnalysisEs.contains("participio", ignoreCase = true) &&
                !it.morphAnalysisEs.contains("infinitivo", ignoreCase = true)
        }
        val participles = words.filter { it.morphAnalysisEs.contains("participio", ignoreCase = true) }
        val infinitives = words.filter { it.morphAnalysisEs.contains("infinitivo", ignoreCase = true) }
        val preps = words.filter { it.morphAnalysisEs.contains("preposición", ignoreCase = true) || it.morphCode == "PREP" }
        val postpositives = words.filter { it.lemma in setOf("δέ", "γάρ", "οὖν", "μέν") }

        val clauseSummary = buildString {
            append("${words.size} palabras: ")
            append("${verbs.size} verbo(s) finito(s)")
            if (participles.isNotEmpty()) append(", ${participles.size} participio(s)")
            if (infinitives.isNotEmpty()) append(", ${infinitives.size} infinitivo(s)")
            if (preps.isNotEmpty()) append(", ${preps.size} preposición(es)")
            append(".")
            if (hasMacula) {
                append(" Incluye anotaciones sintácticas verificadas de MACULA Greek (SBLGNT).")
            } else {
                append(" Relaciones marcadas por inferencia morfológica contextual.")
            }
        }

        // 1. Copulative + Anarthrous Noun
        val hasCopulative = words.any {
            it.lemma in setOf("εἰμί", "ειμι", "γίγνομαι", "γίνομαι") ||
                it.greekForm in setOf("ἦν", "ἐστίν", "ἐστί", "εἰσίν", "ἔσται")
        }
        val anarthrousNouns = words.filter { w ->
            val isNoun = w.morphAnalysisEs.contains("sustantivo", ignoreCase = true)
            val hasArticleBefore = words.any { prev ->
                prev.position < w.position &&
                    w.position - prev.position <= 3 &&
                    prev.morphAnalysisEs.contains("artículo", ignoreCase = true)
            }
            isNoun && !hasArticleBefore
        }

        if (hasCopulative && anarthrousNouns.isNotEmpty()) {
            val noun = anarthrousNouns.first()
            val maculaRole = maculaMap[noun.id]?.roleSpanish
            items.add(
                SyntaxExplanationItem(
                    title = "Sustantivo anartro con verbo copulativo",
                    description = buildString {
                        append("Aparece «${noun.greekForm}» (${noun.lemma}) sin artículo junto a un verbo copulativo. ")
                        if (!maculaRole.isNullOrBlank()) {
                            append("Dato MACULA: $maculaRole. ")
                        }
                        append("En griego, la ausencia de artículo no equivale automáticamente a «un/una»: con frecuencia enfoca la cualidad o naturaleza (predicado cualitativo), aunque el contexto puede admitir lectura definida o indefinida.")
                    },
                    greekSnippet = noun.greekForm,
                    isConfirmedSource = !maculaRole.isNullOrBlank(),
                    ruleId = "sustantivo_anartro",
                    parallelRefs = listOf(
                        SyntaxParallelRef("Juan 1:1", "nt_jhn", "1", "1"),
                        SyntaxParallelRef("1 Juan 4:8", "nt_1jn", "4", "8"),
                        SyntaxParallelRef("Juan 4:24", "nt_jhn", "4", "24")
                    )
                )
            )
        }

        // 2. Nominative + Accusative relation
        val nominatives = words.filter {
            it.morphAnalysisEs.contains("nominativo", ignoreCase = true) &&
                !it.morphAnalysisEs.contains("artículo", ignoreCase = true)
        }
        val accusatives = words.filter {
            it.morphAnalysisEs.contains("acusativo", ignoreCase = true) &&
                !it.morphAnalysisEs.contains("artículo", ignoreCase = true)
        }
        if (nominatives.isNotEmpty() && accusatives.isNotEmpty()) {
            val subj = nominatives.first()
            val obj = accusatives.first()
            items.add(
                SyntaxExplanationItem(
                    title = "Identificación por casos: nominativo y acusativo",
                    description = "Inferencia contextual: «${subj.greekForm}» está en nominativo (candidato a sujeto/predicado) y «${obj.greekForm}» en acusativo (candidato a objeto directo o término preposicional). El caso morfológico —no el orden— marca la función.",
                    greekSnippet = "${subj.greekForm} … ${obj.greekForm}",
                    isConfirmedSource = maculaMap[subj.id]?.role?.isNotBlank() == true || maculaMap[obj.id]?.role?.isNotBlank() == true,
                    ruleId = "caso_nominativo",
                    parallelRefs = listOf(
                        SyntaxParallelRef("Génesis 1:1", "lxx_gen", "1", "1"),
                        SyntaxParallelRef("Juan 3:16", "nt_jhn", "3", "16")
                    )
                )
            )
        }

        // 3. Finite Verb Aspect
        if (verbs.isNotEmpty()) {
            val v = verbs.first()
            val vLower = v.morphAnalysisEs.lowercase()
            val aspectDesc = when {
                "aoristo" in vLower ->
                    "El verbo «${v.greekForm}» presenta aspecto perfectivo/global (aoristo): muestra la acción como un evento completo sin detallar su duración interna (no implica por sí mismo instante breve)."
                "imperfecto" in vLower ->
                    "El verbo «${v.greekForm}» está en imperfecto (aspecto imperfectivo pasado): describe un proceso en curso, habitual o escenario de fondo."
                "presente" in vLower ->
                    "El verbo «${v.greekForm}» usa tema de presente (aspecto imperfectivo): el contexto decide si es acción en desarrollo, verdad habitual o presente histórico."
                "perfecto" in vLower ->
                    "El verbo «${v.greekForm}» está en perfecto (aspecto estativo): resalta el estado resultante vigente."
                else ->
                    "El verbo «${v.greekForm}» (${v.morphAnalysisEs}) actúa como núcleo predicativo de la cláusula."
            }
            items.add(
                SyntaxExplanationItem(
                    title = "Verbo núcleo y aspecto verbal",
                    description = aspectDesc,
                    greekSnippet = v.greekForm,
                    isConfirmedSource = true,
                    ruleId = "aspecto_verbal_intro",
                    parallelRefs = listOf(
                        SyntaxParallelRef("Génesis 1:3", "lxx_gen", "1", "3"),
                        SyntaxParallelRef("Génesis 1:2", "lxx_gen", "1", "2")
                    )
                )
            )
        }

        // 4. Participles or Infinitives
        if (participles.isNotEmpty()) {
            val p = participles.first()
            items.add(
                SyntaxExplanationItem(
                    title = "Participio en la cláusula",
                    description = "«${p.greekForm}» (${p.lemma}) es un participio: combina tiempo/voz con caso, número y género. Si lleva artículo suele sustantivarse («el que…»); sin artículo modifica circunstancialmente al verbo.",
                    greekSnippet = p.greekForm,
                    isConfirmedSource = true,
                    ruleId = "participio_usos",
                    parallelRefs = listOf(
                        SyntaxParallelRef("Mateo 28:19", "nt_mat", "28", "19"),
                        SyntaxParallelRef("Romanos 5:1", "nt_rom", "5", "1")
                    )
                )
            )
        } else if (infinitives.isNotEmpty()) {
            val inf = infinitives.first()
            items.add(
                SyntaxExplanationItem(
                    title = "Construcción con infinitivo",
                    description = "«${inf.greekForm}» (${inf.lemma}) es un infinitivo invariable (sustantivo verbal). Puede completar un verbo principal, ir sustantivado con τό o expresar finalidad.",
                    greekSnippet = inf.greekForm,
                    isConfirmedSource = true,
                    ruleId = "infinitivo_usos",
                    parallelRefs = listOf(
                        SyntaxParallelRef("Filipenses 2:6", "nt_php", "2", "6")
                    )
                )
            )
        }

        // 5. Postpositives & Prepositions
        if (postpositives.isNotEmpty()) {
            val pp = postpositives.first()
            items.add(
                SyntaxExplanationItem(
                    title = "Partícula pospositiva («${pp.greekForm}»)",
                    description = "«${pp.greekForm}» aparece en segunda posición dentro de su cláusula porque es una partícula pospositiva, aunque en español se traduzca al principio del enunciado.",
                    greekSnippet = pp.greekForm,
                    isConfirmedSource = true,
                    ruleId = "particulas_pospositivas",
                    parallelRefs = listOf(
                        SyntaxParallelRef("Efesios 2:8", "nt_eph", "2", "8")
                    )
                )
            )
        } else if (preps.isNotEmpty()) {
            val pr = preps.first()
            items.add(
                SyntaxExplanationItem(
                    title = "Sintagma preposicional («${pr.greekForm}»)",
                    description = "La preposición «${pr.greekForm}» rige un caso concreto en el término siguiente; su matiz espacial, temporal o causal depende de la combinación preposición + caso.",
                    greekSnippet = pr.greekForm,
                    isConfirmedSource = true,
                    ruleId = "preposiciones_regimen",
                    parallelRefs = listOf(
                        SyntaxParallelRef("Efesios 2:8", "nt_eph", "2", "8")
                    )
                )
            )
        }

        return VerseSyntaxReport(
            hasMaculaData = hasMacula,
            clauseSummary = clauseSummary,
            items = items,
            wordRoleTags = roleTags
        )
    }

    private fun extractCaseLabel(lower: String): String? = when {
        "nominativo" in lower -> "Nominativo"
        "genitivo" in lower -> "Genitivo"
        "dativo" in lower -> "Dativo"
        "acusativo" in lower -> "Acusativo"
        "vocativo" in lower -> "Vocativo"
        else -> null
    }

    private fun extractNumberLabel(lower: String): String? = when {
        "singular" in lower -> "Singular"
        "plural" in lower -> "Plural"
        "dual" in lower -> "Dual"
        else -> null
    }

    private fun extractGenderLabel(lower: String): String? = when {
        "masculino" in lower -> "Masculino"
        "femenino" in lower -> "Femenino"
        "neutro" in lower -> "Neutro"
        else -> null
    }

    private fun extractPersonLabel(lower: String): String? = when {
        "1.ª persona" in lower -> "1.ª persona"
        "2.ª persona" in lower -> "2.ª persona"
        "3.ª persona" in lower -> "3.ª persona"
        else -> null
    }

    private fun extractTenseLabel(lower: String): String? = when {
        "pluscuamperfecto" in lower -> "Pluscuamperfecto"
        "imperfecto" in lower -> "Imperfecto"
        "presente" in lower -> "Presente"
        "futuro" in lower -> "Futuro"
        "aoristo 2.º" in lower || "aoristo (2.º)" in lower -> "Aoristo 2.º"
        "aoristo" in lower -> "Aoristo"
        "perfecto" in lower -> "Perfecto"
        else -> null
    }

    private fun aspectFromTense(tense: String): String = when {
        tense.startsWith("Presente") || tense.startsWith("Imperfecto") -> "Imperfectivo (proceso o hábito)"
        tense.startsWith("Aoristo") -> "Perfectivo / global (evento completo)"
        tense.startsWith("Perfecto") || tense.startsWith("Pluscuamperfecto") -> "Estativo (estado resultante)"
        tense.startsWith("Futuro") -> "Proyectivo / expectativa temporal"
        else -> "Según contexto"
    }

    private fun extractVoiceLabel(lower: String): String? = when {
        "deponente medio/pasivo" in lower -> "Deponente medio/pasivo"
        "deponente pasivo" in lower -> "Deponente pasivo"
        "deponente" in lower -> "Deponente (forma media/pasiva, sentido activo)"
        "media o pasiva" in lower -> "Media o pasiva (forma compartida)"
        "activa" in lower -> "Activa"
        "media" in lower -> "Media"
        "pasiva" in lower -> "Pasiva"
        else -> null
    }

    private fun extractMoodLabel(lower: String): String? = when {
        "indicativo" in lower -> "Indicativo"
        "subjuntivo" in lower -> "Subjuntivo"
        "imperativo" in lower -> "Imperativo"
        "optativo" in lower -> "Optativo"
        else -> null
    }

    private fun extractDeclensionLabel(code: String): String? = when {
        code.startsWith("N1") -> "1.ª declinación"
        code.startsWith("N2") -> "2.ª declinación"
        code.startsWith("N3") -> "3.ª declinación"
        code == "N" || code.endsWith("-PRI") -> "Indeclinable"
        else -> null
    }

    private fun extractVerbStemLabel(code: String, word: WordData): String? = when {
        code.startsWith("V2") -> "Contracto en -έω"
        code.startsWith("V3") -> "Contracto en -άω"
        code.startsWith("V4") -> "Contracto en -όω"
        code.startsWith("V5") || code.startsWith("V6") || code.startsWith("V7") || code.startsWith("V8") -> "Verbo atemático en -μι"
        code.startsWith("V9") -> "Verbo εἰμί / εἶμι"
        code.startsWith("VB") || code.startsWith("VZ") || "-2A" in code -> "Tema de aoristo 2.º"
        word.prefixReconstructed && !word.ccatPrefix.isNullOrEmpty() -> "Compuesto (${word.ccatPrefix} + ${word.ccatRoot})"
        else -> null
    }
}
