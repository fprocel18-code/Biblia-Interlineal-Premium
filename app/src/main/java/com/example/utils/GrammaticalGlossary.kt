package com.example.utils

data class GlossaryTerm(
    val englishTerm: String,
    val spanishTerm: String,
    val category: String,
    val note: String
)

data class ProtectedTextResult(
    val maskedText: String,
    val placeholders: Map<String, String>
)

object GrammaticalGlossary {

    val TERMINOLOGY_ENTRIES: List<GlossaryTerm> = listOf(
        GlossaryTerm("Nominative", "Nominativo", "Casos", "Caso del sujeto y predicado nominal"),
        GlossaryTerm("Genitive", "Genitivo", "Casos", "Caso de relación, procedencia, posesión o parte"),
        GlossaryTerm("Dative", "Dativo", "Casos", "Caso de destinatario, instrumento o ubicación"),
        GlossaryTerm("Accusative", "Acusativo", "Casos", "Caso del objeto directo y extensión"),
        GlossaryTerm("Vocative", "Vocativo", "Casos", "Caso de apelación o llamada directa"),
        GlossaryTerm("Anarthrous", "Anartro (sin artículo)", "Sintaxis nominal", "Sustantivo sin artículo; su valor depende del contexto"),
        GlossaryTerm("Predicate Nominative", "Predicado nominal", "Sintaxis nominal", "Atributo unido al sujeto por verbo copulativo"),
        GlossaryTerm("Genitive Absolute", "Genitivo absoluto", "Construcciones", "Participio y sustantivo en genitivo desligados sintácticamente"),
        GlossaryTerm("Present", "Presente", "Tiempos", "Forma morfológica de aspecto imperfectivo"),
        GlossaryTerm("Imperfect", "Imperfecto", "Tiempos", "Pasado de aspecto imperfectivo o descriptivo"),
        GlossaryTerm("Future", "Futuro", "Tiempos", "Proyección o expectativa temporal posterior"),
        GlossaryTerm("Aorist", "Aoristo", "Tiempos", "Aspecto perfectivo/global (no implica duración nula)"),
        GlossaryTerm("2nd Aorist", "Aoristo 2.º", "Tiempos", "Aoristo con cambio de tema verbal, mismo valor aspectual"),
        GlossaryTerm("Perfect", "Perfecto", "Tiempos", "Aspecto estativo: estado resultante vigente"),
        GlossaryTerm("Pluperfect", "Pluscuamperfecto", "Tiempos", "Estado resultante en el pasado"),
        GlossaryTerm("Active", "Voz activa", "Voces", "El sujeto realiza la acción"),
        GlossaryTerm("Middle", "Voz media", "Voces", "El sujeto participa especialmente o se ve implicado"),
        GlossaryTerm("Passive", "Voz pasiva", "Voces", "El sujeto recibe o experimenta la acción"),
        GlossaryTerm("Middle/Passive", "Voz media o pasiva", "Voces", "Misma morfología en presente/imperfecto/perfecto"),
        GlossaryTerm("Deponent", "Verbo deponente (medio/pasivo en forma)", "Voces", "Forma media/pasiva con sentido activo en el léxico"),
        GlossaryTerm("Indicative", "Modo indicativo", "Modos", "Modo de afirmación o pregunta factual"),
        GlossaryTerm("Subjunctive", "Modo subjuntivo", "Modos", "Modo de contingencia, propósito o exhortación"),
        GlossaryTerm("Imperative", "Modo imperativo", "Modos", "Modo de mandato, ruego o prohibición"),
        GlossaryTerm("Optative", "Modo optativo", "Modos", "Modo de deseo realizable o posibilidad remota"),
        GlossaryTerm("Infinitive", "Infinitivo", "Formas no personales", "Sustantivo verbal invariable"),
        GlossaryTerm("Participle", "Participio", "Formas no personales", "Adjetivo verbal con tiempo/voz y caso/número/género"),
        GlossaryTerm("Definite Article", "Artículo determinado", "Categorías", "ὁ, ἡ, τό; concuerda en caso, número y género"),
        GlossaryTerm("Relative Pronoun", "Pronombre relativo", "Categorías", "ὅς, ἥ, ὅ; introduce proposición subordinada"),
        GlossaryTerm("Demonstrative", "Pronombre demostrativo", "Categorías", "οὗτος, ἐκεῖνος; señala distancia o foco"),
        GlossaryTerm("Postpositive", "Pospositivo", "Discurso", "Conector que no ocupa la primera posición (δέ, γάρ, οὖν)"),
        GlossaryTerm("Periphrastic", "Construcción perifrástica", "Construcciones", "εἰμί + participio expresando aspecto continuo o estativo")
    )

    private val TEGMC_PHRASE_MAP = linkedMapOf(
        "Verb" to "Verbo",
        "Noun" to "Sustantivo",
        "Adjective" to "Adjetivo",
        "Definite article" to "Artículo determinado",
        "Personal Pronoun" to "Pronombre personal",
        "Relative Pronoun" to "Pronombre relativo",
        "Demonstrative Pronoun" to "Pronombre demostrativo",
        "Interrogative Pronoun" to "Pronombre interrogativo",
        "Indefinite Pronoun" to "Pronombre indefinido",
        "Reflexive Pronoun" to "Pronombre reflexivo",
        "Possessive Pronoun" to "Pronombre posesivo",
        "Reciprocal Pronoun" to "Pronombre recíproco",
        "Preposition" to "Preposición",
        "Conjunction" to "Conjunción",
        "Adverb" to "Adverbio",
        "Particle" to "Partícula",
        "Interjection" to "Interjección",
        "Present" to "presente",
        "Imperfect" to "imperfecto",
        "Future" to "futuro",
        "2nd Aorist" to "aoristo 2.º",
        "Aorist" to "aoristo",
        "Pluperfect" to "pluscuamperfecto",
        "Perfect" to "perfecto",
        "Active" to "voz activa",
        "Middle/Passive" to "voz media o pasiva",
        "Middle" to "voz media",
        "Passive" to "voz pasiva",
        "NoVoice" to "sin marca de voz",
        "Indicative" to "indicativo",
        "Subjunctive" to "subjuntivo",
        "Imperative" to "imperativo",
        "Optative" to "optativo",
        "Infinitive" to "infinitivo",
        "Participle" to "participio",
        "Nominative" to "nominativo",
        "Genitive" to "genitivo",
        "Dative" to "dativo",
        "Accusative" to "acusativo",
        "Vocative" to "vocativo",
        "1st" to "1.ª persona",
        "2nd" to "2.ª persona",
        "3rd" to "3.ª persona",
        "Singular" to "singular",
        "Plural" to "plural",
        "Dual" to "dual",
        "Masculine" to "masculino",
        "Feminine" to "femenino",
        "Neuter" to "neutro",
        "Comparative" to "comparativo",
        "Superlative" to "superlativo",
        "Indeclinable" to "indeclinable",
        "Proper" to "nombre propio",
        "Person" to "persona",
        "Location" to "lugar",
        "Title" to "título"
    )

    // Matches Greek script, Strong IDs (G3056, H430), morph codes (V-AAI-3S, N3T), or Bible refs (Jn 1:1)
    private val PROTECTED_TOKEN_REGEX = Regex(
        "([\\u0370-\\u03FF\\u1F00-\\u1FFF]+(?:[ʼ'\\-][\\u0370-\\u03FF\\u1F00-\\u1FFF]+)*)|" +
            "(\\b[GH]\\d{1,5}[A-Za-z]?\\b)|" +
            "(\\b[A-Z][A-Z0-9]{0,2}-[A-Z0-9-]+\\b)|" +
            "(\\b(?:[1-3]\\s+)?[A-Za-zÁÉÍÓÚáéíóúñÑ]{2,12}\\s+\\d+:\\d+[a-z]?\\b)"
    )

    fun protectTechnicalTokens(text: String): ProtectedTextResult {
        if (text.isBlank()) return ProtectedTextResult(text, emptyMap())
        val map = LinkedHashMap<String, String>()
        var idx = 0
        val masked = PROTECTED_TOKEN_REGEX.replace(text) { match ->
            val token = match.value
            val key = "__TOK_${idx}__"
            idx++
            map[key] = token
            key
        }
        return ProtectedTextResult(masked, map)
    }

    fun restoreTechnicalTokens(translatedText: String, placeholders: Map<String, String>): String {
        var out = translatedText
        for ((key, original) in placeholders) {
            out = out.replace(key, original)
        }
        return out
    }

    fun applyGlossaryNormalization(spanishText: String): String {
        var out = spanishText
        // Fix common literal MT artifacts on grammatical terms while leaving protected tokens intact
        val fixes = listOf(
            Regex("\\b(en )?caso de nombre\\b", RegexOption.IGNORE_CASE) to "caso nominativo",
            Regex("\\baorist\\b", RegexOption.IGNORE_CASE) to "aoristo",
            Regex("\\baccusative\\b", RegexOption.IGNORE_CASE) to "acusativo",
            Regex("\\bnominative\\b", RegexOption.IGNORE_CASE) to "nominativo",
            Regex("\\bgenitive\\b", RegexOption.IGNORE_CASE) to "genitivo",
            Regex("\\bdative\\b", RegexOption.IGNORE_CASE) to "dativo",
            Regex("\\bvocative\\b", RegexOption.IGNORE_CASE) to "vocativo",
            Regex("\\bparticiple\\b", RegexOption.IGNORE_CASE) to "participio",
            Regex("\\binfinitive\\b", RegexOption.IGNORE_CASE) to "infinitivo",
            Regex("\\bsubjunctive\\b", RegexOption.IGNORE_CASE) to "subjuntivo",
            Regex("\\bimperative\\b", RegexOption.IGNORE_CASE) to "imperativo",
            Regex("\\boptative\\b", RegexOption.IGNORE_CASE) to "optativo"
        )
        for ((rx, replacement) in fixes) {
            out = out.replace(rx, replacement)
        }
        return out.trim()
    }

    fun translateTegmcSummaryToSpanish(summaryEn: String): String {
        if (summaryEn.isBlank()) return ""
        var out = summaryEn.trim()
        for ((en, es) in TEGMC_PHRASE_MAP) {
            out = out.replace(Regex("\\b${Regex.escape(en)}\\b"), es)
        }
        return out.replace(Regex("\\s+"), " ").trim()
    }

    fun translateTegmcDescriptionRuleBased(descEn: String): String {
        if (descEn.isBlank()) return ""
        val protected = protectTechnicalTokens(descEn)
        var out = protected.maskedText
            .replace("PERSON OR THING", "persona o cosa", ignoreCase = true)
            .replace("people or things", "personas o cosas", ignoreCase = true)
            .replace("female person or thing", "persona o cosa de género femenino", ignoreCase = true)
            .replace("male person or thing", "persona o cosa de género masculino", ignoreCase = true)
            .replace("neuter thing", "realidad o concepto de género neutro", ignoreCase = true)
            .replace("DESCRIBING", "Describe a", ignoreCase = false)
            .replace("that is doing something", "que actúa como sujeto o referente principal", ignoreCase = true)
            .replace("that is having something done to them", "que recibe directamente la acción verbal (objeto/extensión)", ignoreCase = true)
            .replace("related to (e.g. 'of' / 'from')", "en relación de origen, posesión o pertenencia («de / desde»)", ignoreCase = true)
            .replace("an ACTION that was happening", "una acción que estaba desarrollándose en el pasado", ignoreCase = true)
            .replace("an ACTION that happened", "una acción presentada de manera global (aoristo)", ignoreCase = true)
            .replace("an ACTION happening", "una acción en curso o habitual", ignoreCase = true)
            .replace("done by a person or thing being discussed", "realizada por una 3.ª persona (él/ella/ello)", ignoreCase = true)
        out = applyGlossaryNormalization(out)
        return restoreTechnicalTokens(out, protected.placeholders)
    }

    fun formatProtectedForDisplay(text: String): String {
        return text.trim().replace(Regex("\\s{2,}"), " ")
    }
}
