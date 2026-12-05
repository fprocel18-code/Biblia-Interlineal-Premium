package com.example.ui.screens

data class AlphabetLetter(
    val upper: String,
    val lower: String,
    val finalForm: String? = null,
    val name: String,
    val sound: String,
    val translit: String,
    val beta: String,
    val exampleGreek: String,
    val exampleGloss: String,
    val exampleRef: String
)

data class DiacriticExample(
    val word: String,
    val translit: String,
    val marks: List<String>
)

data class MorphemePiece(
    val part: String,
    val role: String,
    val detail: String
)

data class MorphemeWord(
    val word: String,
    val gloss: String,
    val refLabel: String,
    val target: String,
    val summary: String,
    val pieces: List<MorphemePiece>
)

data class CaseItem(
    val name: String,
    val code: String,
    val functionEs: String,
    val articleExample: String,
    val corpusExample: String
)

data class CodePart(
    val tok: String,
    val desc: String
)

data class CodeBreakdown(
    val code: String,
    val system: String,
    val word: String,
    val parts: List<CodePart>
)

data class PracticeQuestion(
    val id: String,
    val prompt: String,
    val greekPrompt: String? = null,
    val options: List<String>,
    val correctIdx: Int,
    val explanation: String
)

object LearnGreekData {
    val ALPHABET = listOf(
        AlphabetLetter("Α", "α", null, "Alfa", "a abierta (como en «casa»)", "a", "A", "ἀρχῇ", "principio (Gn 1:1)", "lxx_gen:1:1"),
        AlphabetLetter("Β", "β", null, "Beta", "b / v suave", "b", "B", "βίβλος", "libro/rollo (Mt 1:1)", "nt_mat:1:1"),
        AlphabetLetter("Γ", "γ", null, "Gamma", "g suave («gato»); antes de γ/κ/ξ/χ suena n", "g (ng/nk)", "G", "γῆ", "tierra (Gn 1:1)", "lxx_gen:1:1"),
        AlphabetLetter("Δ", "δ", null, "Delta", "d («dedo»)", "d", "D", "δὲ", "pero / y (Gn 1:2)", "lxx_gen:1:2"),
        AlphabetLetter("Ε", "ε", null, "Épsilon", "e breve («peso»)", "e", "E", "ἐν", "en (Gn 1:1)", "lxx_gen:1:1"),
        AlphabetLetter("Ζ", "ζ", null, "Dseta", "ds / z sonora", "z", "Z", "ζωή", "vida (Jn 1:4)", "nt_jhn:1:4"),
        AlphabetLetter("Η", "η", null, "Eta", "e larga abierta", "ē", "H", "ἡμέρα", "día (Gn 1:5)", "lxx_gen:1:5"),
        AlphabetLetter("Θ", "θ", null, "Theta", "z española / th inglesa («thin»)", "th", "Q", "θεός", "Dios (Gn 1:1)", "lxx_gen:1:1"),
        AlphabetLetter("Ι", "ι", null, "Iota", "i («vino»)", "i", "I", "ἰδού", "he aquí (Gn 1:29)", "lxx_gen:1:29"),
        AlphabetLetter("Κ", "κ", null, "Kappa", "k («casa»)", "k", "K", "καλόν", "bueno (Gn 1:4)", "lxx_gen:1:4"),
        AlphabetLetter("Λ", "λ", null, "Lambda", "l («luna»)", "l", "L", "λόγος", "palabra (Jn 1:1)", "nt_jhn:1:1"),
        AlphabetLetter("Μ", "μ", null, "Mi (Mu)", "m («mano»)", "m", "M", "μία", "uno/una (Gn 1:5)", "lxx_gen:1:5"),
        AlphabetLetter("Ν", "ν", null, "Ni (Nu)", "n («noche»)", "n", "N", "νύκτα", "noche (Gn 1:5)", "lxx_gen:1:5"),
        AlphabetLetter("Ξ", "ξ", null, "Xi", "ks / x («éxito»)", "x", "C", "δόξα", "gloria/esplendor (Jn 1:14)", "nt_jhn:1:14"),
        AlphabetLetter("Ο", "ο", null, "Ómicron", "o breve («sol»)", "o", "O", "ὁ", "el (Gn 1:1)", "lxx_gen:1:1"),
        AlphabetLetter("Π", "π", null, "Pi", "p («pan»)", "p", "P", "πνεῦμα", "soplo / viento (Gn 1:2)", "lxx_gen:1:2"),
        AlphabetLetter("Ρ", "ρ", null, "Rho", "r vibrante (con espíritu áspero ῥ = rh)", "r / rh", "R", "οὐρανόν", "cielo (Gn 1:1)", "lxx_gen:1:1"),
        AlphabetLetter("Σ", "σ", "ς", "Sigma", "s («sal»); «σ» en medio, «ς» al final de palabra", "s", "S", "σκότος", "tiniebla (Gn 1:2)", "lxx_gen:1:2"),
        AlphabetLetter("Τ", "τ", null, "Tau", "t («taza»)", "t", "T", "τὸ", "lo/la (Gn 1:4)", "lxx_gen:1:4"),
        AlphabetLetter("Υ", "υ", null, "Ípsilon", "u francesa / ü alemana (en diptongo αυ/ευ/ου = u)", "u / y", "U", "ὕδατος", "agua (Gn 1:2)", "lxx_gen:1:2"),
        AlphabetLetter("Φ", "φ", null, "Fi", "f («faro»)", "ph", "F", "φῶς", "luz (Gn 1:3)", "lxx_gen:1:3"),
        AlphabetLetter("Χ", "χ", null, "Ji", "j española suave («ojo»)", "ch", "X", "διεχώρισεν", "separó (Gn 1:4)", "lxx_gen:1:4"),
        AlphabetLetter("Ψ", "ψ", null, "Psi", "ps («psicología»)", "ps", "Y", "ψυχή", "vida/aliento (Gn 1:20)", "lxx_gen:1:20"),
        AlphabetLetter("Ω", "ω", null, "Omega", "o larga («oro»)", "ō", "W", "ἐπάνω", "encima de (Gn 1:2)", "lxx_gen:1:2")
    )

    val DIACRITIC_EXAMPLES = listOf(
        DiacriticExample(
            word = "ἀρχῇ",
            translit = "archēi",
            marks = listOf(
                "ἀ = espíritu suave (᾿): no añade sonido «h», solo indica inicio vocálico.",
                "ῇ = acento circunflejo (῀) sobre vocal larga + iota suscrita (ͅ) debajo de η, marca típica del dativo singular femenino."
            )
        ),
        DiacriticExample(
            word = "ὕδατος",
            translit = "hudatos",
            marks = listOf(
                "ὕ = espíritu áspero (῾) + acento agudo (´): añade aspiración inicial «h-» (hudatos).",
                "Toda palabra griega que empieza por vocal o por ρ lleva obligatoriamente espíritu suave o áspero."
            )
        ),
        DiacriticExample(
            word = "θεὸς",
            translit = "theos",
            marks = listOf(
                "ὸ = acento grave (ˋ): sustituye al agudo en sílaba final cuando otra palabra sigue inmediatamente sin pausa.",
                "ς = sigma final: la letra σ cambia su trazo a ς al final de palabra."
            )
        ),
        DiacriticExample(
            word = "πρωί / πρωΐ",
            translit = "prōi",
            marks = listOf(
                "ΐ = diéresis (¨): indica que ω e ι se pronuncian en dos sílabas separadas («pro-í») y no forman diptongo."
            )
        ),
        DiacriticExample(
            word = "καθʼ",
            translit = "kath'",
            marks = listOf(
                "ʼ = apóstrofo de elisión: la preposición κατά pierde su α final ante una palabra con espíritu áspero (κατά + ἡμέραν → καθʼ ἡμέραν, τ cambia a θ por aspiración)."
            )
        )
    )

    val DISSECTED_WORDS = listOf(
        MorphemeWord(
            word = "ἐποίησεν",
            gloss = "hizo",
            refLabel = "Gn 1:1",
            target = "lxx_gen:1:1",
            summary = "Verbo contracto en -έω (ποιέω) en 1.er aoristo activo indicativo, 3.ª sg.",
            pieces = listOf(
                MorphemePiece("ἐ-", "Aumento", "Marca tiempo pasado en modo indicativo."),
                MorphemePiece("ποι-η-", "Raíz alargada", "La vocal ε del tema ποιε- se alarga a η ante σ."),
                MorphemePiece("-σ-", "Sufijo de aoristo", "Señala 1.er aoristo (acción global/puntual)."),
                MorphemePiece("-ε(ν)", "Desinencia", "3.ª persona singular + ν efelcística.")
            )
        ),
        MorphemeWord(
            word = "ἐπεφέρετο",
            gloss = "se movía / era llevado sobre",
            refLabel = "Gn 1:2",
            target = "lxx_gen:1:2",
            summary = "Verbo compuesto cuyo preverbio ἐπί aparece separado en CCAT (ἐπί + φέρω).",
            pieces = listOf(
                MorphemePiece("ἐπ-", "Prefijo (ἐπί)", "Pierde la ι (elisión) al entrar delante del aumento ἐ-."),
                MorphemePiece("-ε-", "Aumento", "Siempre va entre el prefijo y la raíz verbal."),
                MorphemePiece("-φερ-", "Raíz léxica", "Significa «llevar, conducir, mover» (φέρω)."),
                MorphemePiece("-ετο", "Desinencia ambigua", "3.ª sg. imperfecto media o pasiva (forma idéntica).")
            )
        ),
        MorphemeWord(
            word = "διεχώρισεν",
            gloss = "separó",
            refLabel = "Gn 1:4",
            target = "lxx_gen:1:4",
            summary = "Verbo compuesto en CCAT (διά + χωρίζω) en 1.er aoristo activo.",
            pieces = listOf(
                MorphemePiece("δι-", "Prefijo (διά)", "Pierde la α ante el aumento ἐ-; aporta idea de separación/a través."),
                MorphemePiece("-ε-", "Aumento", "Marca de tiempo pasado en indicativo."),
                MorphemePiece("-χωρι-", "Raíz (χωρίζω)", "La ζ del presente desaparece ante la σ del aoristo."),
                MorphemePiece("-σ-εν", "Aoristo + desinencia", "Sufijo sigmático -σ- + 3.ª persona singular -εν.")
            )
        ),
        MorphemeWord(
            word = "ἀκατασκεύαστος",
            gloss = "sin orden / sin preparar",
            refLabel = "Gn 1:2",
            target = "lxx_gen:1:2",
            summary = "Adjetivo verbal compuesto de 4 piezas (dos terminaciones: -ος, -ον).",
            pieces = listOf(
                MorphemePiece("ἀ-", "Alfa privativa", "Equivale al prefijo español «in- / sin-»."),
                MorphemePiece("-κατα-", "Preverbio", "Intensivo o direccional unido a la raíz."),
                MorphemePiece("-σκευασ-", "Raíz (σκευάζω)", "Preparar, disponer, equipar."),
                MorphemePiece("-τος", "Sufijo adjetival", "Forma adjetivos verbales de dos terminaciones (sirve para masc. y fem.).")
            )
        ),
        MorphemeWord(
            word = "γενηθήτω",
            gloss = "llegue a ser",
            refLabel = "Gn 1:3",
            target = "lxx_gen:1:3",
            summary = "Imperativo de 3.ª persona (yusivo), aoristo pasivo deponente de γίγνομαι.",
            pieces = listOf(
                MorphemePiece("γενη-", "Tema verbal", "Tema en grado e/alargado de γίγνομαι/γίνομαι (no lleva aumento porque es imperativo)."),
                MorphemePiece("-θή-", "Sufijo pasivo", "Marca de 1.er aoristo pasivo (usado aquí con sentido deponente)."),
                MorphemePiece("-τω", "Desinencia imperativa", "Imperativo de 3.ª persona singular («que llegue a ser»).")
            )
        ),
        MorphemeWord(
            word = "ἐποιησάμην",
            gloss = "compuse / hice para mí",
            refLabel = "Hch 1:1",
            target = "nt_act:1:1",
            summary = "Ejemplo del NT (Hechos 1:1): aoristo en voz media (implicación del sujeto).",
            pieces = listOf(
                MorphemePiece("ἐ-", "Aumento", "Marca de tiempo pasado."),
                MorphemePiece("ποιη-", "Raíz (ποιέω)", "Hacer, componer, elaborar."),
                MorphemePiece("-σα-", "Sufijo aoristo", "Aoristo sigmático."),
                MorphemePiece("-μην", "Desinencia media 1.ª sg.", "Voz media: el sujeto produce la obra como autor propio («yo redacté»).")
            )
        )
    )

    val CASES_DATA = listOf(
        CaseItem(
            name = "Nominativo",
            code = "N",
            functionEs = "Sujeto de la oración o atributo tras verbo copulativo (ser/llegar a ser)",
            articleExample = "ὁ θεός (el Dios) · ἡ γῆ (la tierra)",
            corpusExample = "ἐποίησεν ὁ θεός — «hizo Dios» (ὁ θεός lleva el artículo nom. sg. masc., por eso sabemos que es el sujeto aunque vaya detrás del verbo)."
        ),
        CaseItem(
            name = "Genitivo",
            code = "G",
            functionEs = "Pertenencia, origen, relación («de…») y régimen de varias preposiciones",
            articleExample = "τῆς ἀβύσσου (del abismo) · τοῦ ὕδατος (del agua)",
            corpusExample = "πνεῦμα θεοῦ — «soplo de Dios» (θεοῦ en genitivo expresa pertenencia/procedencia sin necesidad de escribir la palabra «de»)."
        ),
        CaseItem(
            name = "Dativo",
            code = "D",
            functionEs = "Destinatario («a/para»), instrumento («con») o ubicación estática («en»)",
            articleExample = "τῷ φωτί (a/para la luz) · ἐν ἀρχῇ (en principio)",
            corpusExample = "ἐν ἀρχῇ — «en principio» (la preposición ἐν exige siempre dativo; aquí se nota por la iota suscrita -ῇ)."
        ),
        CaseItem(
            name = "Acusativo",
            code = "A",
            functionEs = "Objeto directo del verbo, dirección («hacia») o extensión temporal",
            articleExample = "τὸν οὐρανόν (el cielo) · τὴν γῆν (la tierra)",
            corpusExample = "ἐποίησεν ... τὸν οὐρανὸν καὶ τὴν γῆν — las terminaciones -ον / -ην indican qué es lo creado (objeto directo)."
        ),
        CaseItem(
            name = "Vocativo",
            code = "V",
            functionEs = "Llamado o interpelación directa a una persona",
            articleExample = "(sin artículo; suele llevar ὦ) · ὦ Θεόφιλε",
            corpusExample = "ὦ Θεόφιλε (Hch 1:1) — «oh Teófilo» (la terminación -ε del vocativo de 2.ª declinación indica que se dirige directamente al lector)."
        )
    )

    val CODE_BREAKDOWNS = listOf(
        CodeBreakdown(
            code = "N1 DSF",
            system = "CCAT (LXX)",
            word = "ἀρχῇ",
            parts = listOf(
                CodePart("N1", "Sustantivo de 1.ª declinación"),
                CodePart("D", "Caso Dativo"),
                CodePart("S", "Número Singular"),
                CodePart("F", "Género Femenino")
            )
        ),
        CodeBreakdown(
            code = "VAI AAI3S",
            system = "CCAT (LXX)",
            word = "ἐποίησεν",
            parts = listOf(
                CodePart("VAI", "Verbo, 1.er aoristo (VA) con aumento (I)"),
                CodePart("A", "Aspecto/Tiempo Aoristo"),
                CodePart("A", "Voz Activa"),
                CodePart("I", "Modo Indicativo"),
                CodePart("3S", "3.ª persona Singular")
            )
        ),
        CodeBreakdown(
            code = "V1I IMI3S",
            system = "CCAT (LXX)",
            word = "ἐπεφέρετο",
            parts = listOf(
                CodePart("V1I", "Verbo tema regular (V1) con aumento (I)"),
                CodePart("I", "Tiempo Imperfecto (durativo)"),
                CodePart("M", "Voz Media (formalmente ambigua M/P)"),
                CodePart("I", "Modo Indicativo"),
                CodePart("3S", "3.ª persona Singular")
            )
        ),
        CodeBreakdown(
            code = "V-AMI-1S",
            system = "TAGNT (NT)",
            word = "ἐποιησάμην",
            parts = listOf(
                CodePart("V", "Verbo"),
                CodePart("A", "Tiempo Aoristo"),
                CodePart("M", "Voz Media"),
                CodePart("I", "Modo Indicativo"),
                CodePart("1S", "1.ª persona Singular")
            )
        ),
        CodeBreakdown(
            code = "N-GSM-P",
            system = "TAGNT (NT)",
            word = "Ἰησοῦ",
            parts = listOf(
                CodePart("N", "Sustantivo"),
                CodePart("G", "Caso Genitivo"),
                CodePart("S", "Número Singular"),
                CodePart("M", "Género Masculino"),
                CodePart("P", "Nombre Propio (Person)")
            )
        )
    )

    val PRACTICE_QUESTIONS = listOf(
        PracticeQuestion(
            id = "q1",
            prompt = "¿Qué sonido inicial añade el espíritu áspero (῾) en la palabra ὕδατος (Gn 1:2)?",
            greekPrompt = "ὕδατος",
            options = listOf("Ninguno (es mudo)", "Una aspiración «h-» (hudatos)", "Una «s» inicial"),
            correctIdx = 1,
            explanation = "El espíritu áspero (῾) siempre produce aspiración inicial (transliterada «h-»), mientras que el espíritu suave (᾿) es mudo."
        ),
        PracticeQuestion(
            id = "q2",
            prompt = "¿Por qué el código de CCAT separa la palabra ἐπεφέρετο en FE/RW + E)PI?",
            greekPrompt = "ἐπεφέρετο",
            options = listOf(
                "Porque el archivo CCAT separa los preverbios (ἐπί) de la raíz verbal (φέρω)",
                "Porque son dos palabras independientes",
                "Porque es un error de transcripción del manuscrito"
            ),
            correctIdx = 0,
            explanation = "CCAT lxxmorph coloca la raíz simple (φέρω) en la columna del lema y el preverbio (ἐπί) aparte; al reconstruir el lema obtenemos ἐπιφέρω."
        ),
        PracticeQuestion(
            id = "q3",
            prompt = "En τῆς ἀβύσσου (Gn 1:2), ¿qué nos indica el artículo τῆς?",
            greekPrompt = "τῆς ἀβύσσου",
            options = listOf(
                "Nominativo plural masculino",
                "Genitivo singular femenino",
                "Acusativo singular femenino"
            ),
            correctIdx = 1,
            explanation = "Aunque ἀβύσσου termina en -ου (que parece masculina de 2.ª decl.), el artículo τῆς revela de inmediato que es genitivo singular femenino."
        ),
        PracticeQuestion(
            id = "q4",
            prompt = "¿Cuál es la diferencia fundamental entre el imperfecto (ἦν, ἐπεφέρετο) y el aoristo (ἐποίησεν, εἶπεν)?",
            options = listOf(
                "El imperfecto pinta acción en curso o trasfondo continuo; el aoristo presenta la acción de forma global o puntual",
                "El imperfecto es futuro y el aoristo es presente",
                "No hay diferencia de aspecto en griego"
            ),
            correctIdx = 0,
            explanation = "El griego organiza el verbo ante todo por aspecto: imperfectivo (proceso en desarrollo) frente a aoristo (evento visto como un todo)."
        ),
        PracticeQuestion(
            id = "q5",
            prompt = "En Gn 1:2 leemos ἡ δὲ γῆ («y/pero la tierra»). ¿Por qué δὲ va después de ἡ?",
            greekPrompt = "ἡ δὲ γῆ",
            options = listOf(
                "Porque es una errata del copista",
                "Porque δέ es una partícula pospositiva que ocupa la segunda posición de la cláusula",
                "Porque γῆ es el objeto directo"
            ),
            correctIdx = 1,
            explanation = "Las partículas pospositivas (δέ, γάρ, οὖν) nunca van al principio de la oración; siempre se colocan tras la primera palabra."
        ),
        PracticeQuestion(
            id = "q6",
            prompt = "¿Qué indica la letra α- al comienzo de ἀόρατος («invisible») y ἀκατασκεύαστος («sin orden»)?",
            greekPrompt = "ἀόρατος · ἀκατασκεύαστος",
            options = listOf(
                "Aumento de tiempo pasado",
                "Alfa privativa (negación: «sin / no-»)",
                "Marca de caso vocativo"
            ),
            correctIdx = 1,
            explanation = "Ante adjetivos o sustantivos, el prefijo ἀ- (ἀν- ante vocal) funciona como negación («in- / sin-»)."
        ),
        PracticeQuestion(
            id = "q7",
            prompt = "En el código CCAT «N3T GSN» para ὕδατος, ¿qué significa la secuencia GSN?",
            greekPrompt = "ὕδατος [N3T GSN]",
            options = listOf(
                "Genitivo Singular Neutro",
                "Dativo Plural Masculino",
                "Genitivo Plural Femenino"
            ),
            correctIdx = 0,
            explanation = "En CCAT los sustantivos codifican Caso (G = Genitivo), Número (S = Singular) y Género (N = Neutro)."
        ),
        PracticeQuestion(
            id = "q8",
            prompt = "¿Por qué la LXX escribe ἡμέρα μία («día uno») en Gn 1:5 en lugar del ordinal πρώτη («día primero»)?",
            greekPrompt = "ἡμέρα μία",
            options = listOf(
                "Es un calco sintáctico del hebreo יוֹם אֶחָד (cardinal usado en el primer día de la serie)",
                "Porque en griego no existe la palabra «primero»",
                "Porque μία es un adverbio de tiempo"
            ),
            correctIdx = 0,
            explanation = "La LXX reproduce literalmente el uso hebreo del numeral cardinal «uno» (אֶחָד → μία) al inicio de la cuenta de los días."
        )
    )
}
