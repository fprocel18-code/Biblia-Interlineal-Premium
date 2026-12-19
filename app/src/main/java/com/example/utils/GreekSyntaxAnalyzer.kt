package com.example.utils

import com.example.data.MaculaWordAnnotation
import com.example.data.TegmcCodeEntry
import com.example.data.WordData
import kotlin.math.abs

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
    val isContextualInferenceOnly: Boolean,
    val plainHereExplanation: String = ""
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
    val parallelRefs: List<SyntaxParallelRef> = emptyList(),
    val categoryTag: String = "",
    val plainTip: String = ""
)

data class VerseWordRoleItem(
    val wordId: String,
    val form: String,
    val gloss: String,
    val roleTag: String,
    val isHebrew: Boolean = false
)

data class VerseSyntaxReport(
    val isHebrew: Boolean = false,
    val hasMaculaData: Boolean = false,
    val clauseSummary: String = "",
    val sentenceSkeleton: String = "",
    val plainOverview: String = "",
    val items: List<SyntaxExplanationItem> = emptyList(),
    val wordRoleTags: Map<String, String> = emptyMap(),
    val wordMap: List<VerseWordRoleItem> = emptyList(),
    val detectedRuleIds: List<String> = emptyList()
)

object GreekSyntaxAnalyzer {

    private val COPULATIVE_LEMMAS = setOf("ειμι", "γιγνομαι", "γινομαι")
    private val PROHIB_NEG_LEMMAS = setOf("μη", "μηδε", "μητε")
    private val POSTPOSITIVE_FULL = setOf("δε", "γαρ", "ουν", "μεν", "τε")
    private val POSTPOSITIVE_SHORT = setOf("δε", "γαρ", "ουν", "μεν")
    private val PURPOSE_CONJ_LEMMAS = setOf("ινα", "οπως", "ωστε")
    private val NEG_OR_RHET_LEMMAS = setOf("ου", "ουκ", "ουχ", "ουχι", "μη", "μητι")
    private val OU_LEMMAS = setOf("ου", "ουκ", "ουχ")
    private val OU_ALL_LEMMAS = setOf("ου", "ουκ", "ουχ", "ουχι")
    private val ME_RHET_LEMMAS = setOf("μη", "μητι")
    private val COND_LEMMAS = setOf("ει", "εαν")
    private val RET_Q_LEMMAS = setOf("ουχι", "μητι")
    private val NU_MOVABLE_FORMS = setOf("εστιν", "ειπεν")

    private fun stripG(raw: String): String =
        CcatParser.stripGreekDiacritics(raw)
            .replace('ς', 'σ')
            .trim('·', '.', ',', ';', '¶', '[', ']', '(', ')', 'ʼ', '\'', '"', ' ')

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
        val sourceLabel = when {
            word.corpusSource == "NT" -> "Morfología NT (griego koiné)"
            else -> "CCAT/CATSS lxxmorph"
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
        val cleanLemma = stripG(word.lemma)
        val prevWord = verseWords.lastOrNull { it.position < word.position }
        val nextWord = verseWords.firstOrNull { it.position > word.position }

        val nearbyArticle = verseWords.firstOrNull {
            it.position < word.position &&
                word.position - it.position <= 3 &&
                it.morphAnalysisEs.contains("artículo", ignoreCase = true)
        }
        val nearbyPrep = verseWords.lastOrNull {
            it.position < word.position &&
                word.position - it.position <= 3 &&
                (it.morphAnalysisEs.contains("preposición", ignoreCase = true) || it.morphCode == "PREP")
        }
        val hasCopulative = verseWords.any {
            stripG(it.lemma) in COPULATIVE_LEMMAS
        }
        val verbInClause = verseWords.firstOrNull {
            it.morphAnalysisEs.contains("verbo", ignoreCase = true) &&
                !it.morphAnalysisEs.contains("participio", ignoreCase = true) &&
                !it.morphAnalysisEs.contains("infinitivo", ignoreCase = true)
        }

        var role = "Elemento sintáctico contextual"
        val explanation = StringBuilder()
        val plainHere = StringBuilder()
        val alternatives = mutableListOf<String>()

        when {
            "participio" in analysis -> {
                val isGenAbs = "genitivo" in analysis && verseWords.any {
                    it.id != word.id &&
                        abs(it.position - word.position) <= 3 &&
                        it.morphAnalysisEs.contains("genitivo", ignoreCase = true) &&
                        (it.morphAnalysisEs.contains("sustantivo", ignoreCase = true) ||
                            it.morphAnalysisEs.contains("pronombre", ignoreCase = true))
                }
                val isPeriphrastic = verseWords.any {
                    abs(it.position - word.position) <= 3 && stripG(it.lemma) == "ειμι"
                }
                when {
                    isGenAbs -> {
                        role = "Participio en genitivo absoluto"
                        explanation.append("Forma junto a un sustantivo o pronombre en genitivo una cláusula circunstancial autónoma desligada de los argumentos del verbo principal.")
                        plainHere.append("Aquí «${word.greekForm}» (${word.glossEs}) funciona como un telón de fondo independiente (genitivo absoluto): sitúalo como «mientras… / cuando…» antes o después de la acción principal.")
                    }
                    isPeriphrastic -> {
                        role = "Participio en construcción perifrástica (con εἰμί)"
                        explanation.append("Se combina con una forma del verbo εἰμί («ser/estar») para subrayar duración continua o estado vigente.")
                        plainHere.append("Aquí se une a εἰμί para decir «estaba + gerundio» (acción prolongada o escena viva) en lugar de un verbo simple.")
                    }
                    nearbyArticle != null -> {
                        role = "Participio articulado (sustantivado o atributivo)"
                        explanation.append("Va acompañado por el artículo «${nearbyArticle.greekForm}», por lo que funciona como sustantivo verbal («el que…») o califica directamente a un nombre.")
                        plainHere.append("Como lleva el artículo «${nearbyArticle.greekForm}» delante, léelo prácticamente como «el que / quien + ${word.glossEs}».")
                    }
                    else -> {
                        role = "Participio sin artículo (circunstancial / adverbial)"
                        explanation.append("Sin artículo delante, modifica al verbo principal indicando circunstancia (tiempo, causa, medio o modo).")
                        alternatives.add("Puede expresar acción anterior (aoristo), simultánea (presente) o concomitante según el contexto.")
                        plainHere.append("Es un «verbo-adjetivo» suelto que acompaña al verbo principal: explica cómo, cuándo o por qué sucede lo demás («yendo…», «habiendo dicho…» o «porque…»).")
                    }
                }
            }
            "infinitivo" in analysis -> {
                val hasNeutralArt = prevWord != null &&
                    prevWord.morphAnalysisEs.contains("artículo", ignoreCase = true) &&
                    prevWord.morphAnalysisEs.contains("neutro", ignoreCase = true)
                val prepForArtInf = if (hasNeutralArt) {
                    verseWords.lastOrNull {
                        it.position < prevWord!!.position &&
                            prevWord.position - it.position <= 2 &&
                            (it.morphAnalysisEs.contains("preposición", ignoreCase = true) || it.morphCode == "PREP")
                    }
                } else null

                if (hasNeutralArt && prepForArtInf != null) {
                    role = "Infinitivo articular con preposición (${prepForArtInf.greekForm} ${prevWord?.greekForm})"
                    explanation.append("La preposición + artículo neutro sustantiva toda la acción del infinitivo indicando tiempo, propósito o causa.")
                    val clue = when (stripG(prepForArtInf.lemma)) {
                        "εν" -> "«mientras / cuando…»"
                        "εισ", "προσ" -> "«para / con el fin de…»"
                        "δια" -> "«porque / por causa de…»"
                        "προ" -> "«antes de que…»"
                        "μετα" -> "«después de que…»"
                        else -> "relación circunstancial con la preposición «${prepForArtInf.greekForm}»"
                    }
                    plainHere.append("Aquí «${prepForArtInf.greekForm} ${prevWord?.greekForm} + ${word.greekForm}» forma un bloque muy útil que en español equivale a $clue.")
                } else if (hasNeutralArt) {
                    role = "Infinitivo sustantivado con artículo neutro (${prevWord?.greekForm})"
                    explanation.append("El artículo neutro «${prevWord?.greekForm}» trata toda la acción verbal como un sustantivo («el hacer…»).")
                    plainHere.append("Al llevar «${prevWord?.greekForm}» delante, este verbo en crudo actúa como un nombre: «el ${word.glossEs}».")
                } else {
                    role = "Infinitivo complementario o de finalidad/resultado"
                    explanation.append("Completa la idea de otro verbo, expresa finalidad/resultado o introduce estilo indirecto. Si lleva un acusativo cercano, ese acusativo suele ser su sujeto lógico.")
                    plainHere.append("Es la acción sin persona («${word.glossEs}») que completa la idea de otro verbo cercano (como «quiso salir» o «vino a salvar»).")
                }
            }
            "verbo" in analysis -> {
                val meBefore = verseWords.lastOrNull {
                    it.position < word.position &&
                        word.position - it.position <= 3 &&
                        stripG(it.lemma) in PROHIB_NEG_LEMMAS
                }
                role = if (cleanLemma in COPULATIVE_LEMMAS) {
                    "Verbo copulativo / existencial (núcleo de predicación)"
                } else {
                    "Verbo finito (núcleo predicativo)"
                }
                explanation.append("Organiza la cláusula e indica persona y número del sujeto. ")
                when {
                    "aoristo" in analysis -> explanation.append("Su tema de aoristo presenta la acción globalmente sin detallar duración interna (no implica duración instantánea).")
                    "imperfecto" in analysis -> explanation.append("El imperfecto sitúa una acción en curso o de trasfondo dentro del relato pasado.")
                    "presente" in analysis -> explanation.append("El presente codifica aspecto imperfectivo (acción en desarrollo, habitual, gnómica o presente histórico).")
                    "perfecto" in analysis -> explanation.append("El perfecto enfoca el estado resultante que permanece vigente.")
                    "futuro" in analysis -> explanation.append("El futuro proyecta expectativa o cumplimiento posterior.")
                }

                val personClue = extractPersonLabel(analysis)?.lowercase() ?: "su sujeto"
                val aspectPlain = when {
                    meBefore != null && "imperativo" in analysis ->
                        "Va con «${meBefore.greekForm}» en imperativo presente: suele prohibir algo que ya se está haciendo («¡deja de ${word.glossEs}!»)."
                    meBefore != null && "subjuntivo" in analysis && "aoristo" in analysis ->
                        "Va con «${meBefore.greekForm}» en subjuntivo aoristo: prohíbe emprender la acción («¡no vayas a ${word.glossEs}!»)."
                    "aoristo" in analysis ->
                        "Está en aoristo: cuenta la acción completa de principio a fin («sucedió / hizo»)."
                    "imperfecto" in analysis ->
                        "Está en imperfecto: pinta una escena pasada en pleno desarrollo («estaba haciendo / solía hacer»)."
                    "presente" in analysis && "indicativo" in analysis ->
                        "Está en presente: presenta la acción en desarrollo, como costumbre habitual o con viveza narrativa."
                    "perfecto" in analysis ->
                        "Está en perfecto: algo que ocurrió y cuyo resultado sigue vigente («ha quedado hecho»)."
                    "futuro" in analysis ->
                        "Está en futuro: anuncia algo que va a suceder o una promesa/mandato firme."
                    else -> "Marca el motor principal de esta frase."
                }
                val voicePlain = when {
                    "pasiva" in analysis && "deponente" !in analysis -> " En voz pasiva: el sujeto NO hace la acción, la recibe."
                    "media" in analysis && "deponente" !in analysis -> " En voz media: el sujeto se involucra personalmente o actúa para su propio interés."
                    "deponente" in analysis -> " Aunque su terminación parece media/pasiva, su significado aquí es activo normal."
                    else -> ""
                }
                plainHere.append("Es el verbo principal ($personClue). $aspectPlain$voicePlain")
            }
            "sustantivo" in analysis -> {
                when {
                    nearbyPrep != null && ("dativo" in analysis || "genitivo" in analysis || "acusativo" in analysis) -> {
                        role = "Término regido por la preposición «${nearbyPrep.greekForm}»"
                        explanation.append("Forma un sintagma preposicional junto a «${nearbyPrep.greekForm}», precisando lugar, tiempo, medio, causa o relación.")
                        if (nearbyArticle == null) {
                            explanation.append(" Carece de artículo (común tras preposiciones; no lo vuelve automáticamente indefinido).")
                        }
                        plainHere.append("Aquí «${word.greekForm}» (${word.glossEs}) va de la mano con la preposición «${nearbyPrep.greekForm}» (${nearbyPrep.glossEs}). Su terminación se adapta exactamente al caso que pide esa preposición.")
                    }
                    "nominativo" in analysis -> {
                        if (hasCopulative && nearbyArticle == null && verbInClause != null && word.position < verbInClause.position) {
                            role = "Probable predicado nominal anartro preverbal"
                            explanation.append("Sustantivo nominativo sin artículo colocado antes del verbo copulativo «${verbInClause.greekForm}». En griego suele expresar cualidad, naturaleza o categoría del sujeto.")
                            alternatives.add("Cualitativo (énfasis en la esencia o carácter).")
                            alternatives.add("Definido por contexto o indefinido si el discurso lo exigiera.")
                            plainHere.append("¡Ojo con el truco de orden aquí! «${word.greekForm}» (${word.glossEs}) va SIN artículo y ANTES del verbo «${verbInClause.greekForm}»: no es que falte «un», sino que el texto destaca qué cualidad o naturaleza tiene el sujeto.")
                        } else if (nearbyArticle != null) {
                            role = "Sujeto o nominal identificado con artículo («${nearbyArticle.greekForm}»)"
                            explanation.append("Su caso nominativo y artículo lo señalan típicamente como el sujeto o tema del que trata la cláusula.")
                            alternatives.add("En cláusulas copulativas, el término articulado tiende a ser el sujeto.")
                            plainHere.append("Lleva terminación de nominativo y su artículo «${nearbyArticle.greekForm}» delante: en esta frase «${word.greekForm}» (${word.glossEs}) es el protagonista o sujeto de quien se habla.")
                        } else {
                            role = "Nominativo anartro (sujeto, predicado nominal o aposición)"
                            explanation.append("Su terminación nominativa indica sujeto o predicado; la falta de artículo no implica automáticamente «un/una».")
                            plainHere.append("Por su caso nominativo actúa como sujeto o describe al sujeto; aunque no lleve artículo delante, no pongas automáticamente «un/una» sin mirar el contexto.")
                        }
                    }
                    "acusativo" in analysis -> {
                        role = "Complemento directo o extensión adverbial"
                        explanation.append("Recibe la acción de un verbo transitivo, expresa extensión o actúa como sujeto lógico de un infinitivo.")
                        plainHere.append("Por estar en caso acusativo, «${word.greekForm}» (${word.glossEs}) funciona aquí como el blanco directo que recibe la acción del verbo (o el sujeto de un infinitivo cercano).")
                    }
                    "genitivo" in analysis -> {
                        role = "Modificador nominal / complemento en genitivo"
                        explanation.append("Limita o relaciona a otro término («de/desde»). Puede ser posesivo, de origen, partitivo, subjetivo o de objeto según el contexto.")
                        alternatives.add("Genitivo subjetivo vs genitivo objetivo cuando modifica a sustantivos de acción o sentimiento.")
                        plainHere.append("Su terminación de genitivo añade un «de / desde» delante de «${word.glossEs}» para indicar dueño, origen, parte o relación con otra palabra vecina.")
                    }
                    "dativo" in analysis -> {
                        role = "Complemento indirecto, instrumental o locativo"
                        explanation.append("Puede señalar destinatario («a/para»), medio/instrumento («con/por») o esfera/ubicación («en»).")
                        alternatives.add("Dativo de interés/destinatario frente a dativo instrumental o causal.")
                        plainHere.append("Por estar en caso dativo, «${word.greekForm}» (${word.glossEs}) responde aquí a «¿a quién / para quién?» o «¿con qué / en qué?» dentro de la acción.")
                    }
                    "vocativo" in analysis -> {
                        role = "Vocativo (apelación directa)"
                        explanation.append("Sirve para llamar o interpelar directamente al destinatario dentro del discurso.")
                        plainHere.append("Aquí el hablante llama directamente a la persona por este título o nombre: «¡${word.glossEs}!». No es el sujeto que ejecuta nada, solo a quien se le habla.")
                    }
                }
            }
            "artículo" in analysis -> {
                role = "Determinante / sustantivador"
                explanation.append("Concuerda en caso, número y género con el sustantivo siguiente o sustantiva un participio, adjetivo, infinitivo o frase preposicional.")
                val targetDesc = nextWord?.let { "«${it.greekForm}» (${it.glossEs})" } ?: "el término siguiente"
                plainHere.append("Funciona como la «etiqueta de identificación» de $targetDesc: ambos comparten caso, número y género para mostrar que forman un mismo bloque.")
            }
            "preposición" in analysis || word.morphCode == "PREP" -> {
                role = "Cabeza de sintagma preposicional"
                explanation.append("Rige el caso del término que le sigue; el matiz concreto depende de la combinación preposición + caso.")
                val nextTarget = nextWord?.let { "«${it.greekForm}» (${it.glossEs})" } ?: "la palabra siguiente"
                plainHere.append("Dirige a $nextTarget como un «señalizador de relación» («en», «hacia», «por medio de», «de»), según el caso que lleve detrás.")
            }
            "partícula" in analysis || cleanLemma in POSTPOSITIVE_FULL -> {
                role = "Marcador discursivo / conector pospositivo"
                explanation.append("Enlaza esta cláusula con la anterior expresando transición, explicación o contraste; por regla pospositiva no abre la oración.")
                plainHere.append("Es un conector que en español traducimos al principio de la frase («pero», «porque», «por tanto»), aunque en griego siempre se mete después de la primera palabra.")
            }
            "conjunción" in analysis || word.morphCode == "CONJ" -> {
                role = if (cleanLemma in PURPOSE_CONJ_LEMMAS) {
                    "Conjunción final / consecutiva"
                } else {
                    "Conjunción coordinante o subordinante"
                }
                explanation.append("Conecta cláusulas o términos marcando coordinación, propósito («para que»), resultado («de modo que»), causa o condición.")
                plainHere.append(
                    when (cleanLemma) {
                        "ινα", "οπως" -> "Abre la meta o propósito de la oración anterior: léelo como «para que / a fin de que…»."
                        "ωστε" -> "Introduce el resultado o consecuencia práctica: «de modo que / así que…»."
                        "οτι" -> "Funciona como «que / porque»: introduce lo que alguien dice o da la razón de lo anterior."
                        "ει", "εαν" -> "Abre una condición («si…») antes de presentar su conclusión."
                        else -> "Sirve de bisagra entre ideas («${word.glossEs}») para enlazar la frase sin perder el hilo."
                    }
                )
            }
            "adverbio" in analysis || word.morphCode == "ADV" -> {
                role = if (cleanLemma in NEG_OR_RHET_LEMMAS) "Partícula de negación o pregunta orientada" else "Modificador adverbial"
                explanation.append("Matiza la acción verbal o el alcance de toda la cláusula.")
                plainHere.append(
                    when {
                        cleanLemma in OU_ALL_LEMMAS -> "Niega un hecho concreto («no»); en preguntas espera que la respuesta sea «sí»."
                        cleanLemma in ME_RHET_LEMMAS -> "Niega órdenes, deseos o posibilidades («no»); en preguntas espera que la respuesta sea «no»."
                        else -> "Ajusta cómo, cuándo o dónde ocurre la acción (${word.glossEs}) sin cambiar nunca de terminación."
                    }
                )
            }
            else -> {
                explanation.append("Su interpretación sintáctica depende de los términos con los que concuerda o a los que modifica en esta cláusula.")
                plainHere.append("Aporta el matiz «${word.glossEs}» y concuerda en forma o sentido con los términos vecinos de esta cláusula.")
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
            isContextualInferenceOnly = maculaRoleLabel == null,
            plainHereExplanation = plainHere.toString().trim()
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
                isHebrew = false,
                hasMaculaData = false,
                clauseSummary = "Sin palabras cargadas en este versículo."
            )
        }

        val strippedLemmas = Array(words.size) { idx -> stripG(words[idx].lemma) }
        val lowerAnalyses = Array(words.size) { idx -> words[idx].morphAnalysisEs.lowercase() }
        val strippedById = HashMap<String, String>(words.size * 2)
        for (i in words.indices) strippedById[words[i].id] = strippedLemmas[i]

        var hasMacula = false
        val wordMap = ArrayList<VerseWordRoleItem>(words.size)
        val verbs = ArrayList<WordData>()
        val participles = ArrayList<WordData>()
        val infinitives = ArrayList<WordData>()
        val preps = ArrayList<WordData>()
        val postpositives = ArrayList<WordData>()
        val nominatives = ArrayList<WordData>()
        val accusatives = ArrayList<WordData>()

        for (i in words.indices) {
            val w = words[i]
            val a = lowerAnalyses[i]
            val sl = strippedLemmas[i]
            val m = maculaMap[w.id]
            val conciseTag = if (m != null && m.roleSpanish.isNotBlank()) {
                hasMacula = true
                m.roleSpanish.substringBefore(" (MACULA)")
            } else {
                conciseGreekRoleTag(w, a, sl, words)
            }
            roleTags[w.id] = conciseTag
            wordMap.add(
                VerseWordRoleItem(
                    wordId = w.id,
                    form = w.greekForm,
                    gloss = w.glossEs.takeIf { it.isNotBlank() && it != "sin dato" } ?: w.transliteration,
                    roleTag = conciseTag,
                    isHebrew = false
                )
            )
            val isPart = "participio" in a
            val isInf = "infinitivo" in a
            val isArt = "artículo" in a
            if ("verbo" in a && !isPart && !isInf) verbs.add(w)
            if (isPart) participles.add(w)
            if (isInf) infinitives.add(w)
            if ("preposición" in a || w.morphCode == "PREP") preps.add(w)
            if (sl in POSTPOSITIVE_SHORT) postpositives.add(w)
            if ("nominativo" in a && !isArt && !isPart) nominatives.add(w)
            if ("acusativo" in a && !isArt && !isPart) accusatives.add(w)
        }

        // a) Esqueleto de la oración
        val sentenceSkeleton = buildString {
            val subjectText = nominatives.firstOrNull()?.let { "${it.greekForm} (${it.glossEs})" }
                ?: "sujeto implícito en la terminación verbal"
            val verbText = verbs.firstOrNull()?.let { "${it.greekForm} (${it.glossEs})" }
                ?: if (participles.isNotEmpty()) "predicación con participio (${participles.first().greekForm})" else "cláusula nominal (sin verbo finito)"
            val objText = accusatives.firstOrNull()?.let { "${it.greekForm} (${it.glossEs})" }

            append("Sujeto / Tema: $subjectText")
            append(" → Acción nuclear: $verbText")
            if (objText != null) append(" → Complemento / Meta: $objText")
            val extras = mutableListOf<String>()
            if (participles.isNotEmpty()) extras.add("${participles.size} participio(s)")
            if (infinitives.isNotEmpty()) extras.add("${infinitives.size} infinitivo(s)")
            if (preps.isNotEmpty()) extras.add("${preps.size} frase(s) preposicional(es)")
            if (extras.isNotEmpty()) append(" · Apoyos: ${extras.joinToString(", ")}")
        }

        val clauseSummary = buildString {
            append("${words.size} palabras: ${verbs.size} verbo(s) finito(s)")
            if (participles.isNotEmpty()) append(", ${participles.size} participio(s)")
            if (infinitives.isNotEmpty()) append(", ${infinitives.size} infinitivo(s)")
            if (preps.isNotEmpty()) append(", ${preps.size} preposición(es)")
            append(".")
            append(
                if (hasMacula) " Con etiquetas sintácticas verificadas de MACULA Greek."
                else " Análisis por reglas deterministas de morfología y contexto."
            )
        }

        // b) Explicación general «con peras y manzanas»
        val plainOverview = buildString {
            append("Este versículo se arma alrededor de ")
            if (verbs.isNotEmpty()) {
                val mainV = verbs.first()
                append("la acción central «${mainV.greekForm}» (${mainV.glossEs}). ")
            } else {
                append("una afirmación nominal directa sin verbo finito explícito. ")
            }
            if (nominatives.isNotEmpty() && accusatives.isNotEmpty()) {
                append("Aunque el griego mueva las palabras para dar énfasis, las terminaciones te avisan quién hace qué: «${nominatives.first().greekForm}» (${nominatives.first().glossEs}) va en nominativo (protagonista/atributo) y «${accusatives.first().greekForm}» (${accusatives.first().glossEs}) va en acusativo (quien recibe la acción). ")
            }
            if (postpositives.isNotEmpty()) {
                append("Fíjate en «${postpositives.first().greekForm}» (${postpositives.first().glossEs}): aunque aparece en segunda posición, al leer en español colócalo al inicio para enlazar la idea. ")
            }
            if (participles.isNotEmpty()) {
                append("Los participios (${participles.joinToString(", ") { it.greekForm }}) añaden escenas secundarias o describen personas («el que… / mientras…»).")
            }
        }.trim()

        // c) Construcciones detectadas (deterministas)
        // 1. Predicado anartro preverbal / patrón de Colwell
        val copulativeVerb = words.firstOrNull {
            strippedById[it.id] in COPULATIVE_LEMMAS
        }
        val anarthrousPreverbalNom = if (copulativeVerb != null) {
            words.firstOrNull { w ->
                w.position < copulativeVerb.position &&
                    w.morphAnalysisEs.contains("sustantivo", ignoreCase = true) &&
                    w.morphAnalysisEs.contains("nominativo", ignoreCase = true) &&
                    !hasArticleBefore(w, words)
            }
        } else null

        if (anarthrousPreverbalNom != null && copulativeVerb != null) {
            items.add(
                SyntaxExplanationItem(
                    title = "Predicado anartro preverbal (patrón de Colwell)",
                    categoryTag = "Artículo y definitud",
                    description = "El sustantivo nominativo «${anarthrousPreverbalNom.greekForm}» (${anarthrousPreverbalNom.lemma}) aparece sin artículo antes del verbo copulativo «${copulativeVerb.greekForm}».",
                    plainTip = "Poner el atributo sin artículo ANTES de «es/era» enfatiza la cualidad o naturaleza del sujeto (no significa automáticamente «un/una»).",
                    greekSnippet = "${anarthrousPreverbalNom.greekForm} ${copulativeVerb.greekForm}",
                    isConfirmedSource = !maculaMap[anarthrousPreverbalNom.id]?.role.isNullOrBlank(),
                    ruleId = "regla_colwell_predicado",
                    parallelRefs = listOf(
                        SyntaxParallelRef("Juan 1:1", "nt_jhn", "1", "1"),
                        SyntaxParallelRef("1 Juan 4:8", "nt_1jn", "4", "8")
                    )
                )
            )
        } else {
            val anarthrousNouns = words.filter {
                it.morphAnalysisEs.contains("sustantivo", ignoreCase = true) && !hasArticleBefore(it, words)
            }
            if (copulativeVerb != null && anarthrousNouns.isNotEmpty()) {
                val noun = anarthrousNouns.first()
                items.add(
                    SyntaxExplanationItem(
                        title = "Sustantivo anartro con verbo copulativo",
                        categoryTag = "Artículo y definitud",
                        description = "Aparece «${noun.greekForm}» (${noun.lemma}) sin artículo junto a «${copulativeVerb.greekForm}».",
                        plainTip = "En griego que falte el artículo no vuelve indefinida a la palabra; muchas veces subraya su carácter o esencia.",
                        greekSnippet = noun.greekForm,
                        isConfirmedSource = !maculaMap[noun.id]?.role.isNullOrBlank(),
                        ruleId = "sustantivo_anartro",
                        parallelRefs = listOf(SyntaxParallelRef("Juan 1:1", "nt_jhn", "1", "1"))
                    )
                )
            }
        }

        // 2. Patrón de Granville Sharp (Artículo + Sust₁ + καί + Sust₂ sin 2.º artículo, ambos singulares)
        for (i in 0 until words.size - 3) {
            val w0 = words[i]
            val w1 = words[i + 1]
            val w2 = words[i + 2]
            val w3 = words[i + 3]
            if (w0.morphAnalysisEs.contains("artículo", ignoreCase = true) &&
                w0.morphAnalysisEs.contains("singular", ignoreCase = true) &&
                w1.morphAnalysisEs.contains("singular", ignoreCase = true) &&
                !w1.morphAnalysisEs.contains("propio", ignoreCase = true) &&
                strippedLemmas[i + 2] == "και" &&
                w3.morphAnalysisEs.contains("singular", ignoreCase = true) &&
                !w3.morphAnalysisEs.contains("artículo", ignoreCase = true) &&
                !w3.morphAnalysisEs.contains("propio", ignoreCase = true) &&
                (w1.morphAnalysisEs.contains("sustantivo", ignoreCase = true) || w1.morphAnalysisEs.contains("adjetivo", ignoreCase = true) || w1.morphAnalysisEs.contains("participio", ignoreCase = true)) &&
                (w3.morphAnalysisEs.contains("sustantivo", ignoreCase = true) || w3.morphAnalysisEs.contains("adjetivo", ignoreCase = true) || w3.morphAnalysisEs.contains("participio", ignoreCase = true))
            ) {
                items.add(
                    SyntaxExplanationItem(
                        title = "Patrón de Granville Sharp (un artículo para dos títulos)",
                        categoryTag = "Artículo y definitud",
                        description = "Un solo artículo singular «${w0.greekForm}» agrupa dos términos unidos por «καί» («${w1.greekForm} καί ${w3.greekForm}») sin repetir el artículo.",
                        plainTip = "Al compartir un único «el» en singular, ambos títulos describen normalmente a una misma persona, igual que «el Dios y Salvador».",
                        greekSnippet = "${w0.greekForm} ${w1.greekForm} ${w2.greekForm} ${w3.greekForm}",
                        isConfirmedSource = true,
                        ruleId = "granville_sharp",
                        parallelRefs = listOf(
                            SyntaxParallelRef("Tito 2:13", "nt_tit", "2", "13"),
                            SyntaxParallelRef("2 Pedro 1:1", "nt_2pe", "1", "1")
                        )
                    )
                )
                break
            }
        }

        // 3. Genitivo absoluto
        val genAbsPart = participles.firstOrNull { p ->
            p.morphAnalysisEs.contains("genitivo", ignoreCase = true) &&
                words.any { other ->
                    other.id != p.id &&
                        abs(other.position - p.position) <= 3 &&
                        other.morphAnalysisEs.contains("genitivo", ignoreCase = true) &&
                        (other.morphAnalysisEs.contains("sustantivo", ignoreCase = true) ||
                            other.morphAnalysisEs.contains("pronombre", ignoreCase = true))
                }
        }
        if (genAbsPart != null) {
            val companion = words.first {
                it.id != genAbsPart.id &&
                    abs(it.position - genAbsPart.position) <= 3 &&
                    it.morphAnalysisEs.contains("genitivo", ignoreCase = true) &&
                    (it.morphAnalysisEs.contains("sustantivo", ignoreCase = true) ||
                        it.morphAnalysisEs.contains("pronombre", ignoreCase = true))
            }
            val snippet = listOf(companion, genAbsPart).sortedBy { it.position }.joinToString(" ") { it.greekForm }
            items.add(
                SyntaxExplanationItem(
                    title = "Genitivo absoluto (escenario circunstancial)",
                    categoryTag = "Construcciones griegas",
                    description = "Participio en genitivo «${genAbsPart.greekForm}» ligado a «${companion.greekForm}» como cláusula temporal o circunstancial independiente.",
                    plainTip = "Es una escena de fondo puesta aparte en caso genitivo: léelo como «mientras / cuando / estando…» antes de pasar a la acción principal.",
                    greekSnippet = snippet,
                    isConfirmedSource = true,
                    ruleId = "genitivo_absoluto",
                    parallelRefs = listOf(SyntaxParallelRef("Mateo 1:20", "nt_mat", "1", "20"))
                )
            )
        }

        // 4. Construcción perifrástica (εἰμί + participio)
        val periphrasticPart = participles.firstOrNull { p ->
            words.any { v -> abs(v.position - p.position) <= 3 && strippedById[v.id] == "ειμι" }
        }
        if (periphrasticPart != null) {
            val eimiW = words.first { v -> abs(v.position - periphrasticPart.position) <= 3 && strippedById[v.id] == "ειμι" }
            val snippet = listOf(eimiW, periphrasticPart).sortedBy { it.position }.joinToString(" ") { it.greekForm }
            items.add(
                SyntaxExplanationItem(
                    title = "Construcción perifrástica (εἰμί + participio)",
                    categoryTag = "Construcciones griegas",
                    description = "El verbo «${eimiW.greekForm}» y el participio «${periphrasticPart.greekForm}» forman una unidad verbal compuesta.",
                    plainTip = "En vez de un verbo suelto, el texto dice «estaba + gerundio» (o «había quedado») para recalcar duración o estado continuo.",
                    greekSnippet = snippet,
                    isConfirmedSource = true,
                    ruleId = "construccion_perifrastica",
                    parallelRefs = listOf(SyntaxParallelRef("Lucas 1:10", "nt_luk", "1", "10"))
                )
            )
        }

        // 5. Prohibiciones (μή + imperativo presente o subjuntivo aoristo)
        val prohibVerb = verbs.firstOrNull { v ->
            val vLower = v.morphAnalysisEs.lowercase()
            ("imperativo" in vLower || ("subjuntivo" in vLower && "aoristo" in vLower)) &&
                words.any { n -> n.position < v.position && v.position - n.position <= 3 && strippedById[n.id] in PROHIB_NEG_LEMMAS }
        }
        if (prohibVerb != null) {
            val negW = words.last { n -> n.position < prohibVerb.position && prohibVerb.position - n.position <= 3 && strippedById[n.id] in PROHIB_NEG_LEMMAS }
            val isImpPres = "imperativo" in prohibVerb.morphAnalysisEs.lowercase() && "presente" in prohibVerb.morphAnalysisEs.lowercase()
            items.add(
                SyntaxExplanationItem(
                    title = if (isImpPres) "Prohibición en curso (μή + imperativo presente)" else "Prohibición preventiva (μή + subjuntivo aoristo)",
                    categoryTag = "Sistema verbal",
                    description = "Construcción prohibitiva «${negW.greekForm} ${prohibVerb.greekForm}».",
                    plainTip = if (isImpPres) {
                        "Con presente pide detener algo que ya está ocurriendo o evitar un hábito («¡deja de hacer…!»)."
                    } else {
                        "Con subjuntivo aoristo advierte de raíz no entrar en esa acción («¡no vayas a hacer…!»)."
                    },
                    greekSnippet = "${negW.greekForm} ${prohibVerb.greekForm}",
                    isConfirmedSource = true,
                    ruleId = "prohibiciones_griegas",
                    parallelRefs = listOf(
                        SyntaxParallelRef("Juan 20:17", "nt_jhn", "20", "17"),
                        SyntaxParallelRef("Mateo 6:13", "nt_mat", "6", "13")
                    )
                )
            )
        }

        // 6. Cláusulas de propósito y resultado (ἵνα, ὅπως, ὥστε)
        val purposeConj = words.firstOrNull { strippedById[it.id] in PURPOSE_CONJ_LEMMAS }
        if (purposeConj != null) {
            val nextSlice = words.filter { it.position >= purposeConj.position && it.position <= purposeConj.position + 3 }
                .joinToString(" ") { it.greekForm }
            val isResult = strippedById[purposeConj.id] == "ωστε"
            items.add(
                SyntaxExplanationItem(
                    title = if (isResult) "Cláusula de resultado (ὥστε)" else "Cláusula de propósito / contenido (${purposeConj.greekForm})",
                    categoryTag = "Conectores y discurso",
                    description = "La conjunción «${purposeConj.greekForm}» introduce una subordinada que expresa ${if (isResult) "consecuencia o resultado" else "finalidad («para que») o contenido"}.",
                    plainTip = if (isResult) {
                        "Léelo como «de tal manera que…»: muestra el efecto o resultado práctico de lo anterior."
                    } else {
                        "Léelo como «para que / con el fin de que…»: señala el objetivo o meta de la acción anterior."
                    },
                    greekSnippet = nextSlice,
                    isConfirmedSource = true,
                    ruleId = "clausulas_proposito_resultado",
                    parallelRefs = listOf(SyntaxParallelRef("Juan 3:16", "nt_jhn", "3", "16"))
                )
            )
        }

        // 7. Infinitivo con artículo y preposición
        val artInf = infinitives.firstOrNull { inf ->
            val p1 = words.lastOrNull { it.position == inf.position - 1 }
            p1 != null && p1.morphAnalysisEs.contains("artículo", ignoreCase = true) && p1.morphAnalysisEs.contains("neutro", ignoreCase = true)
        }
        if (artInf != null) {
            val artW = words.first { it.position == artInf.position - 1 }
            val prepW = words.lastOrNull { it.position < artW.position && artW.position - it.position <= 2 && (it.morphAnalysisEs.contains("preposición", ignoreCase = true) || it.morphCode == "PREP") }
            val snippet = listOfNotNull(prepW, artW, artInf).joinToString(" ") { it.greekForm }
            items.add(
                SyntaxExplanationItem(
                    title = "Infinitivo articular${if (prepW != null) " con preposición (${prepW.greekForm} ${artW.greekForm})" else ""}",
                    categoryTag = "Formas no personales",
                    description = "El artículo neutro «${artW.greekForm}» sustantiva al infinitivo «${artInf.greekForm}» para expresar tiempo, causa o propósito.",
                    plainTip = "Juntar «preposición + artículo neutro + infinitivo» equivale en español a «mientras…» (ἐν τῷ), «porque…» (διὰ τό) o «para…» (εἰς τό).",
                    greekSnippet = snippet,
                    isConfirmedSource = true,
                    ruleId = "infinitivo_articular_preposicion",
                    parallelRefs = listOf(SyntaxParallelRef("Lucas 1:8", "nt_luk", "1", "8"))
                )
            )
        }

        // 8. Oraciones condicionales (εἰ / ἐάν)
        val condWord = words.firstOrNull { strippedById[it.id] in COND_LEMMAS }
        if (condWord != null) {
            val isEan = strippedById[condWord.id] == "εαν"
            val snippet = words.filter { it.position in condWord.position..(condWord.position + 2) }.joinToString(" ") { it.greekForm }
            items.add(
                SyntaxExplanationItem(
                    title = "Oración condicional (${condWord.greekForm})",
                    categoryTag = "Conectores y discurso",
                    description = "Introduce una condición («si…») mediante «${condWord.greekForm}» (${if (isEan) "eventualidad / subjuntivo" else "supuesto real o hipotético"}).",
                    plainTip = if (isEan) "Con ἐάν se abre una posibilidad abierta o eventual («si llegara a ocurrir que…»)." else "Con εἰ se plantea una premisa como dato para razonar («siendo cierto que / si es verdad que…»).",
                    greekSnippet = snippet,
                    isConfirmedSource = true,
                    ruleId = "conjunciones_subordinacion",
                    parallelRefs = listOf(SyntaxParallelRef("Mateo 4:3", "nt_mat", "4", "3"))
                )
            )
        }

        // 9. Negaciones οὐ / μή / οὐ μή y preguntas retóricas
        val hasOuMe = words.windowed(2).any { pair ->
            strippedById[pair[0].id] in OU_LEMMAS && strippedById[pair[1].id] == "μη"
        }
        val retQuestionWord = words.firstOrNull { strippedById[it.id] in RET_Q_LEMMAS }
        if (hasOuMe) {
            items.add(
                SyntaxExplanationItem(
                    title = "Doble negación enfática (οὐ μή)",
                    categoryTag = "Negaciones",
                    description = "Combinación de las dos negaciones griegas οὐ + μή para reforzar la imposibilidad absoluta.",
                    plainTip = "En griego dos negaciones juntas no se anulan como en matemáticas: se multiplican para decir «¡de ninguna manera jamás!».",
                    greekSnippet = "οὐ μή",
                    isConfirmedSource = true,
                    ruleId = "adverbios_negaciones",
                    parallelRefs = listOf(SyntaxParallelRef("Mateo 5:18", "nt_mat", "5", "18"))
                )
            )
        } else if (retQuestionWord != null) {
            val expectsYes = strippedById[retQuestionWord.id] == "ουχι"
            items.add(
                SyntaxExplanationItem(
                    title = "Pregunta retórica orientada (${retQuestionWord.greekForm})",
                    categoryTag = "Preguntas y partículas",
                    description = "Partícula interrogativa que anticipa respuesta ${if (expectsYes) "afirmativa («sí»)" else "negativa («no»)"}.",
                    plainTip = if (expectsYes) "Aquí el autor pregunta esperando un «¡sí, claro!» del lector." else "Aquí el autor pregunta esperando un «¡no, claro que no!».",
                    greekSnippet = retQuestionWord.greekForm,
                    isConfirmedSource = true,
                    ruleId = "preguntas_retoricas",
                    parallelRefs = listOf(SyntaxParallelRef("1 Corintios 9:1", "nt_1co", "9", "1"))
                )
            )
        }

        // 10. Casos nominativo y acusativo
        if (nominatives.isNotEmpty() && accusatives.isNotEmpty()) {
            val subj = nominatives.first()
            val obj = accusatives.first()
            items.add(
                SyntaxExplanationItem(
                    title = "Casos clave: nominativo y acusativo",
                    categoryTag = "Casos griegos",
                    description = "«${subj.greekForm}» está en nominativo (sujeto/atributo) y «${obj.greekForm}» en acusativo (objeto directo o meta).",
                    plainTip = "El caso final de cada palabra decide quién actúa y quién recibe la acción, sin importar quién vaya primero en la línea.",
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

        // 11. Verbo núcleo y aspecto
        if (verbs.isNotEmpty()) {
            val v = verbs.first()
            val vLower = v.morphAnalysisEs.lowercase()
            val (aspectDesc, aspectPlain, vRule) = when {
                "aoristo" in vLower -> Triple(
                    "El verbo «${v.greekForm}» presenta aspecto perfectivo/global (aoristo): muestra la acción completa sin detallar su duración interna.",
                    "Léelo como un hecho completo visto desde afuera («hizo / dijo»), sin asumir que duró apenas un instante.",
                    "tiempo_aoristo"
                )
                "imperfecto" in vLower -> Triple(
                    "El verbo «${v.greekForm}» está en imperfecto: describe un proceso en curso o escena habitual en el pasado.",
                    "Imagina una cámara grabando la acción en movimiento en el pasado («estaba haciendo / solía decir»).",
                    "tiempo_imperfecto"
                )
                "presente" in vLower -> Triple(
                    "El verbo «${v.greekForm}» usa tema de presente (aspecto imperfectivo): acción en desarrollo, habitual o presente histórico.",
                    "Muestra la acción en desarrollo o repetida; en relatos bíblicos a veces narra algo pasado como si ocurriera ante nuestros ojos.",
                    "tiempo_presente"
                )
                "perfecto" in vLower -> Triple(
                    "El verbo «${v.greekForm}» está en perfecto (aspecto estativo): hecho pasado con efecto permanente.",
                    "Algo que sucedió y cuyo resultado sigue vigente («ha quedado escrito»).",
                    "tiempo_perfecto_pluscuam"
                )
                else -> Triple(
                    "El verbo «${v.greekForm}» (${v.morphAnalysisEs}) actúa como núcleo predicativo de la cláusula.",
                    "Es el motor que articula la acción principal del versículo.",
                    "aspecto_verbal_intro"
                )
            }
            items.add(
                SyntaxExplanationItem(
                    title = "Verbo núcleo y aspecto verbal",
                    categoryTag = "Sistema verbal",
                    description = aspectDesc,
                    plainTip = aspectPlain,
                    greekSnippet = v.greekForm,
                    isConfirmedSource = true,
                    ruleId = vRule,
                    parallelRefs = listOf(SyntaxParallelRef("Génesis 1:3", "lxx_gen", "1", "3"))
                )
            )
        }

        // 12. Posición atributiva vs predicativa en adjetivos
        val adj = words.firstOrNull { it.morphAnalysisEs.contains("adjetivo", ignoreCase = true) }
        if (adj != null) {
            val prev = words.lastOrNull { it.position == adj.position - 1 }
            val isAttributive = prev != null && prev.morphAnalysisEs.contains("artículo", ignoreCase = true)
            items.add(
                SyntaxExplanationItem(
                    title = if (isAttributive) "Adjetivo en posición atributiva" else "Adjetivo calificativo / predicativo",
                    categoryTag = "Adjetivos",
                    description = "El adjetivo «${adj.greekForm}» (${adj.glossEs}) concuerda en caso, número y género con su referente.",
                    plainTip = if (isAttributive) "Al llevar el artículo justo delante, califica directamente como un solo bloque («el buen…»)." else "Sin artículo directo delante, puede estar haciendo una afirmación sobre el sustantivo («bueno [es]…»).",
                    greekSnippet = if (prev != null && isAttributive) "${prev.greekForm} ${adj.greekForm}" else adj.greekForm,
                    isConfirmedSource = true,
                    ruleId = "adjetivos_funciones"
                )
            )
        }

        // 13. Partículas pospositivas y preposiciones
        if (postpositives.isNotEmpty()) {
            val pp = postpositives.first()
            items.add(
                SyntaxExplanationItem(
                    title = "Partícula pospositiva («${pp.greekForm}»)",
                    categoryTag = "Discurso y orden",
                    description = "«${pp.greekForm}» va en segunda posición dentro de su cláusula aunque enlaza toda la oración.",
                    plainTip = "En griego estas palabras nunca abren frase, pero al traducir al español súbelas al principio («pero…», «porque…»).",
                    greekSnippet = pp.greekForm,
                    isConfirmedSource = true,
                    ruleId = "particulas_pospositivas"
                )
            )
        } else if (preps.isNotEmpty()) {
            val pr = preps.first()
            items.add(
                SyntaxExplanationItem(
                    title = "Sintagma preposicional («${pr.greekForm}»)",
                    categoryTag = "Preposiciones",
                    description = "La preposición «${pr.greekForm}» rige el caso del término siguiente para marcar lugar, medio, dirección o causa.",
                    plainTip = "Fíjate en qué caso viene justo después de «${pr.greekForm}»: el mismo «enlace» cambia de sentido según si rige genitivo, dativo o acusativo.",
                    greekSnippet = pr.greekForm,
                    isConfirmedSource = true,
                    ruleId = "preposiciones_regimen"
                )
            )
        }

        // 14. Elisión, crasis o nu movible
        val phoneticWord = words.firstOrNull { w ->
            val cf = stripG(w.greekForm)
            'ʼ' in w.greekForm || '\'' in w.greekForm || cf.startsWith("καγω") || cf in NU_MOVABLE_FORMS
        }
        if (phoneticWord != null) {
            items.add(
                SyntaxExplanationItem(
                    title = "Ajuste fonético (elisión / crasis / nu movible)",
                    categoryTag = "Fonética griega",
                    description = "La forma «${phoneticWord.greekForm}» muestra recorte vocálico, fusión de palabras o -ν eufónica de lectura.",
                    plainTip = "Es solo un ajuste de pronunciación para evitar choques de vocales al hablar fluido; no cambia el significado del diccionario.",
                    greekSnippet = phoneticWord.greekForm,
                    isConfirmedSource = true,
                    ruleId = "elision_crasis_nu_movible"
                )
            )
        }

        val detectedRuleIds = items.mapNotNull { it.ruleId }.distinct()

        return VerseSyntaxReport(
            isHebrew = false,
            hasMaculaData = hasMacula,
            clauseSummary = clauseSummary,
            sentenceSkeleton = sentenceSkeleton,
            plainOverview = plainOverview,
            items = items,
            wordRoleTags = roleTags,
            wordMap = wordMap,
            detectedRuleIds = detectedRuleIds
        )
    }

    private fun hasArticleBefore(word: WordData, words: List<WordData>): Boolean {
        return words.any { prev ->
            prev.position < word.position &&
                word.position - prev.position <= 3 &&
                prev.morphAnalysisEs.contains("artículo", ignoreCase = true)
        }
    }

    private fun conciseGreekRoleTag(
        word: WordData,
        a: String,
        strippedLemma: String,
        words: List<WordData>
    ): String {
        val hasArt = hasArticleBefore(word, words)
        return when {
            "artículo" in a -> "Artículo"
            "participio" in a -> if (hasArt) "Participio (el que…)" else "Participio circ."
            "infinitivo" in a -> "Infinitivo"
            "verbo" in a -> if (strippedLemma in COPULATIVE_LEMMAS) "Verbo copulativo" else "Verbo núcleo"
            "preposición" in a || word.morphCode == "PREP" -> "Preposición"
            "conjunción" in a || word.morphCode == "CONJ" -> "Conector"
            "partícula" in a || strippedLemma in POSTPOSITIVE_SHORT -> "Partícula"
            "adverbio" in a || word.morphCode == "ADV" -> "Adverbio / neg."
            "nominativo" in a -> if (hasArt) "Sujeto (nom.)" else "Nom. anartro"
            "acusativo" in a -> "Obj. directo (acus.)"
            "genitivo" in a -> "Relación «de» (gen.)"
            "dativo" in a -> "Dest. / medio (dat.)"
            "vocativo" in a -> "Llamado (voc.)"
            else -> word.morphAnalysisEs.substringBefore(',').take(18)
        }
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
