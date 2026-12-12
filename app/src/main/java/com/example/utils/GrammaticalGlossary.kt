package com.example.utils

data class GlossaryTerm(
    val englishTerm: String,
    val spanishTerm: String,
    val category: String,
    val note: String,
    val plainExplanation: String = ""
)

data class ProtectedTextResult(
    val maskedText: String,
    val placeholders: Map<String, String>
)

object GrammaticalGlossary {

    val TERMINOLOGY_ENTRIES: List<GlossaryTerm> = listOf(
        // 1. Casos griegos y sintaxis nominal (10 términos)
        GlossaryTerm(
            "Nominative", "Nominativo", "Casos griegos y sintaxis nominal",
            "Caso morfológico del sujeto de un verbo finito y de su atributo o predicado nominal.",
            "Es la etiqueta de «quién realiza la acción» o «de quién se habla». Aunque cambie de orden en la frase, su terminación delata al protagonista."
        ),
        GlossaryTerm(
            "Genitive", "Genitivo", "Casos griegos y sintaxis nominal",
            "Caso de relación, procedencia, posesión, partición o delimitación («de / desde»).",
            "Funciona como poner «de» delante: indica dueño («la casa de Pedro»), origen («venido de Galilea») o parte («uno de ellos»)."
        ),
        GlossaryTerm(
            "Dative", "Dativo", "Casos griegos y sintaxis nominal",
            "Caso del objeto indirecto, interés, instrumento/medio o ubicación estática («a / para / con / en»).",
            "Señala «para quién» se hace algo, «con qué herramienta» se ejecuta o «en dónde» ocurre sin movimiento."
        ),
        GlossaryTerm(
            "Accusative", "Acusativo", "Casos griegos y sintaxis nominal",
            "Caso del complemento directo, dirección/meta, extensión espacial o temporal y sujeto lógico del infinitivo.",
            "Es la etiqueta del «blanco» que recibe la acción del verbo (ejemplo: «Dios creó los cielos» → «los cielos» va en acusativo)."
        ),
        GlossaryTerm(
            "Vocative", "Vocativo", "Casos griegos y sintaxis nominal",
            "Caso de apelación o invocación directa al interlocutor.",
            "Sirve únicamente para llamar la atención de alguien por su nombre o título, como decir «¡Señor!» o «¡Maestro!»."
        ),
        GlossaryTerm(
            "Oblique Cases", "Casos oblicuos", "Casos griegos y sintaxis nominal",
            "Conjunto formado por genitivo, dativo y acusativo (todos los casos distintos del nominativo y vocativo).",
            "Son los «casos de complemento»: cualquier forma de una palabra cuando NO es el sujeto ni el llamado directo."
        ),
        GlossaryTerm(
            "Predicate Nominative", "Predicado nominal", "Casos griegos y sintaxis nominal",
            "Sustantivo o adjetivo en nominativo que describe o identifica al sujeto mediante un verbo copulativo (εἰμί, γίνομαι).",
            "Es lo que va después de «es / era / llegó a ser». En «el Verbo era Dios», «Dios» describe qué es el sujeto."
        ),
        GlossaryTerm(
            "Apposition", "Aposición", "Casos griegos y sintaxis nominal",
            "Yuxtaposición de dos nominales en el mismo caso donde el segundo explica, aclara o titula al primero.",
            "Es como poner un alias o aclaración pegada al nombre con el mismo caso: «Pablo, siervo de Cristo»."
        ),
        GlossaryTerm(
            "Subjective / Objective Genitive", "Genitivo subjetivo y objetivo", "Casos griegos y sintaxis nominal",
            "Uso del genitivo junto a un sustantivo verbal donde el término en genitivo actúa como agente (subjetivo) o receptor (objetivo) de la idea verbal.",
            "En «el amor de Dios», ¿es el amor que Dios siente (subjetivo) o el amor hacia Dios (objetivo)? El contexto decide quién ama a quién."
        ),
        GlossaryTerm(
            "Indirect Object / Instrumental Dative", "Dativo de interés e instrumental", "Casos griegos y sintaxis nominal",
            "Subusos principales del dativo sin preposición: destinatario/provecho («para») frente a medio físico o agente («con / mediante»).",
            "Si das un regalo «a Juan», es dativo de destinatario; si cortas pan «con un cuchillo», es dativo de herramienta."
        ),

        // 2. Artículo y definitud (7 términos)
        GlossaryTerm(
            "Definite Article", "Artículo determinado (ὁ, ἡ, τό)", "Artículo y definitud",
            "Determinante flexivo en caso, número y género que identifica, concreta o sustantiva un elemento en griego.",
            "Equivale a «el / la / los / las», pero en griego es aún más poderoso: puede convertir casi cualquier palabra o frase en un nombre."
        ),
        GlossaryTerm(
            "Anarthrous", "Anartro (sin artículo)", "Artículo y definitud",
            "Sustantivo o expresión que aparece sin artículo determinado; su valor puede ser cualitativo, definido por contexto o indefinido.",
            "Que una palabra no lleve artículo en griego NO significa automáticamente «un/una» como en español; muchas veces resalta su cualidad o naturaleza."
        ),
        GlossaryTerm(
            "Articular", "Articular (con artículo)", "Artículo y definitud",
            "Expresión encabezada por el artículo determinado, sea sustantivo, adjetivo, participio, infinitivo o sintagma.",
            "Significa «lleva artículo delante» para señalar algo concreto, conocido en el texto o ya mencionado."
        ),
        GlossaryTerm(
            "Substantivized", "Sustantivado", "Artículo y definitud",
            "Adjetivo, participio, adverbio o frase preposicional precedido de artículo que funciona gramaticalmente como sustantivo.",
            "Ponerle artículo a «bueno» para decir «lo bueno» o «el que hace» usando «el + participio»."
        ),
        GlossaryTerm(
            "Colwell's Rule / Construction", "Patrón de Colwell (predicado anartro preverbal)", "Artículo y definitud",
            "Tendencia de los predicados nominales definidos colocados antes del verbo copulativo a aparecer sin artículo (como en Jn 1:1).",
            "Cuando el griego adelanta el predicado antes de «es/era» y le quita el artículo, suele enfocar la esencia o cualidad del sujeto sin negarle definitud."
        ),
        GlossaryTerm(
            "Granville Sharp Rule", "Patrón de Granville Sharp (TSKS)", "Artículo y definitud",
            "Construcción «Artículo + Sustantivo₁ + καί + Sustantivo₂» (sin repetir artículo) en singular no propio, refiriendo dos títulos a una misma persona.",
            "Como decir en español «el Dios y Salvador» con un solo «el»: ambos títulos señalan a la misma persona, no a dos distintas."
        ),
        GlossaryTerm(
            "Abstract / Monadic Anarthrous Noun", "Sustantivo abstracto o único sin artículo", "Artículo y definitud",
            "Nombres intrínsecamente únicos (θεός, κύριος, πνεῦμα) o abstractos (ἀγάπη, πίστις) que omiten el artículo sin volverse indefinidos.",
            "Palabras como «Dios», «fe» o «amor» ya se entienden por sí mismas sin necesitar «el» delante cada vez."
        ),

        // 3. Declinaciones y morfología nominal (8 términos)
        GlossaryTerm(
            "First Declension", "1.ª declinación (temas en -α/-η)", "Declinaciones y morfología nominal",
            "Paradigma nominal mayoritariamente femenino (ἡμέρα, καρδία, δόξα) con algunos masculinos como προφήτης o μαθητής.",
            "Es la «familia» de palabras que terminan normalmente en -α o -η; casi todas son femeninas, con algunas excepciones de oficios masculinos."
        ),
        GlossaryTerm(
            "Second Declension", "2.ª declinación (temas en -ο)", "Declinaciones y morfología nominal",
            "Paradigma nominal caracterizado por vocal temática -ο: masculinos y femeninos en -ος (λόγος) y neutros en -ον (ἔργον).",
            "Es la familia más regular del griego: terminaciones en -ος (como λόγος) y neutros en -ον (como τέκνον)."
        ),
        GlossaryTerm(
            "Third Declension", "3.ª declinación (temas consonánticos)", "Declinaciones y morfología nominal",
            "Paradigma nominal cuya raíz termina en consonante o vocal cerrada (σάρξ, πνεῦμα, βασιλεύς, πόλις) y cambia en los casos oblicuos.",
            "Son las palabras «camaleónicas»: su forma corta del nominativo cambia al añadir terminaciones (por ejemplo, σάρξ pasa a σαρκός)."
        ),
        GlossaryTerm(
            "Indeclinable Noun", "Sustantivo indeclinable", "Declinaciones y morfología nominal",
            "Nombre propio o préstamo semítico (Δαυίδ, Ἀβραάμ, Ἰερουσαλήμ, ἀμήν) que conserva una única forma invariable en todos los casos.",
            "Nombres hebreos importados al griego que no cambian de terminación; el artículo o la preposición te dicen qué función cumplen."
        ),
        GlossaryTerm(
            "Grammatical Gender", "Género gramatical (masculino, femenino, neutro)", "Declinaciones y morfología nominal",
            "Rasgo léxico-gramatical de los nominales que determina la concordancia de artículos, adjetivos y pronombres.",
            "Clasificación gramatical de cada palabra para saber con qué artículo hace pareja (ὁ, ἡ o τό), sin que signifique necesariamente sexo biológico."
        ),
        GlossaryTerm(
            "Grammatical Number", "Número gramatical (singular, plural, dual)", "Declinaciones y morfología nominal",
            "Categoría flexiva que distingue unidad (singular) frente a multiplicidad (plural); el dual es residual en koiné.",
            "Indica si hablamos de uno (singular) o de varios (plural). Dato curioso: en griego un sujeto neutro plural suele usar verbo en singular."
        ),
        GlossaryTerm(
            "Stem / Root", "Tema y raíz léxica", "Declinaciones y morfología nominal",
            "Parte nuclear portadora de significado a la que se unen prefijos (preverbios) o desinencias flexivas.",
            "Es el tronco de la palabra antes de ponerle prefijos delante o terminaciones detrás."
        ),
        GlossaryTerm(
            "Concordance / Agreement", "Concordancia gramatical", "Declinaciones y morfología nominal",
            "Correspondencia obligatoria en caso, número y género entre sustantivo, artículo, adjetivo y participio.",
            "Es el «código de color» del griego: si un adjetivo y un sustantivo tienen el mismo caso, número y género, van juntos aunque estén separados."
        ),

        // 4. Adjetivos y pronombres (10 términos)
        GlossaryTerm(
            "Attributive Position", "Posición atributiva del adjetivo", "Adjetivos y pronombres",
            "Colocación de un adjetivo bajo el alcance directo del artículo (ὁ ἀγαθὸς λόγος o ὁ λόγος ὁ ἀγαθός) formando una sola unidad nominal.",
            "Cuando el adjetivo lleva su propio artículo o va entre el artículo y el nombre («el buen pastor»), funciona como calificativo directo."
        ),
        GlossaryTerm(
            "Predicative Position", "Posición predicativa del adjetivo", "Adjetivos y pronombres",
            "Adjetivo anartro que acompaña a un sustantivo articulado (ἀγαθὸς ὁ λόγος) para afirmar algo sobre él con verbo «ser» implícito o explícito.",
            "Cuando el sustantivo tiene artículo pero el adjetivo NO («bueno [es] el Señor»), está afirmando una característica sobre ese sustantivo."
        ),
        GlossaryTerm(
            "Comparative / Superlative", "Grado comparativo y superlativo", "Adjetivos y pronombres",
            "Formas adjetivales o adverbiales que indican superioridad (-τερος / μείζων) o grado extremo (-τατος / μέγιστος); en koiné el comparativo absorbe a veces al superlativo.",
            "Sirven para decir «más grande que» o «el más grande de todos» (muchas veces usando genitivo de comparación en lugar de «que»)."
        ),
        GlossaryTerm(
            "Personal Pronoun", "Pronombre personal (ἐγώ, σύ, αὐτός)", "Adjetivos y pronombres",
            "Pronombre que sustituye a las personas gramaticales; en nominativo suele añadir énfasis o contraste («yo mismo», «tú»).",
            "Como el verbo griego ya incluye «yo/tú/él» en su terminación, si el griego escribe además ἐγώ o σύ es para subrayarlo («¡YO os digo!»)."
        ),
        GlossaryTerm(
            "Intensive vs Identical αὐτός", "Usos de αὐτός (intensivo, idéntico, personal)", "Adjetivos y pronombres",
            "Valor triple de αὐτός según posición y caso: «él/ella/ello» (oblicuos), «mismo» (predicativo) u «el mismo» (atributivo).",
            "La palabra αὐτός cambia de significado según dónde esté: «él» si sustituye a alguien, «el Señor mismo» si va suelto, o «el mismo día» tras el artículo."
        ),
        GlossaryTerm(
            "Reflexive / Reciprocal Pronoun", "Pronombre reflexivo y recíproco", "Adjetivos y pronombres",
            "Formas que devuelven la acción sobre el propio sujeto (ἑαυτοῦ, «a sí mismo») o indican acción mutua entre varios (ἀλλήλων, «unos a otros»).",
            "Reflexivo = hacia uno mismo («áma-te a ti mismo»); recíproco = de ida y vuelta entre dos o más («amaos unos a otros»)."
        ),
        GlossaryTerm(
            "Demonstrative Pronoun", "Pronombre demostrativo (οὗτος, ἐκεῖνος)", "Adjetivos y pronombres",
            "Deíctico de cercanía («este/esto») o lejanía («aquel/aquello»); como adjetivo se coloca en posición predicativa respecto al sustantivo articulado.",
            "Son las palabras para señalar con el dedo: «este» (cerca o recién mencionado) y «aquel» (lejos o anterior)."
        ),
        GlossaryTerm(
            "Relative Pronoun", "Pronombre relativo (ὅς, ἥ, ὅ)", "Adjetivos y pronombres",
            "Pronombre que enlaza una oración subordinada tomando género y número de su antecedente pero su caso de su función propia (salvo atracción de caso).",
            "Equivale a «el cual / quien / que» y abre una explicación sobre algo mencionado justo antes."
        ),
        GlossaryTerm(
            "Interrogative vs Indefinite Pronoun", "Pronombre interrogativo (τίς) e indefinido (τις)", "Adjetivos y pronombres",
            "Contraste acentual clave: τίς con tilde aguda fija pregunta «¿quién / qué?» mientras el enclítico τις sin tilde significa «alguien / cierto».",
            "Una sola tilde lo cambia todo: τίς pregunta «¿quién?»; τις sin tilde dice «cierto hombre / alguien»."
        ),
        GlossaryTerm(
            "Two-Termination Adjective", "Adjetivo de dos terminaciones", "Adjetivos y pronombres",
            "Adjetivo (como αἰώνιος, ἀκάθαρτος) que usa la misma terminación -ος tanto para masculino como para femenino.",
            "Adjetivos que comparten la misma forma para «el» y «la», aunque califiquen a un sustantivo femenino."
        ),

        // 5. Sistema verbal griego, tiempos, voces y modos (24 términos)
        GlossaryTerm(
            "Verbal Aspect", "Aspecto verbal", "Sistema verbal griego",
            "Perspectiva interna o externa con que el hablante presenta la acción (imperfectivo, perfectivo/global o estativo), más fundamental que el tiempo cronológico.",
            "Es la «cámara» con que el griego graba la acción: de cerca en pleno desarrollo (presente/imperfecto), en plano completo (aoristo) o como foto del resultado (perfecto)."
        ),
        GlossaryTerm(
            "Present", "Presente", "Sistema verbal griego",
            "Forma verbal de aspecto imperfectivo que describe acción en curso, habitual, gnómica o presente histórico en el relato.",
            "Muestra la acción «en directo» mientras ocurre o se repite habitualmente; fuera del indicativo solo marca proceso continuo, no tiempo actual."
        ),
        GlossaryTerm(
            "Imperfect", "Imperfecto", "Sistema verbal griego",
            "Tiempo pasado exclusivo del modo indicativo con aspecto imperfectivo (acción en progreso, repetida o descriptiva de trasfondo).",
            "Equivale a «estaba haciendo / solía hacer»: pinta el paisaje de fondo o una escena en marcha en el pasado."
        ),
        GlossaryTerm(
            "Future", "Futuro", "Sistema verbal griego",
            "Forma verbal que proyecta la realización esperada, predictiva o imperativa de la acción hacia adelante.",
            "Anuncia lo que va a suceder más adelante o expresa una promesa o mandato firme («no matarás»)."
        ),
        GlossaryTerm(
            "Aorist", "Aoristo", "Sistema verbal griego",
            "Forma verbal de aspecto perfectivo o global que presenta la acción en bloque sin detallar su duración interna (no significa acción instantánea).",
            "Presenta el hecho completo de principio a fin como un paquete cerrado («hizo», «dijo»). Error común: NO significa que durara solo un segundo."
        ),
        GlossaryTerm(
            "Second Aorist", "Aoristo 2.º (temático)", "Sistema verbal griego",
            "Aoristo construido sobre un tema verbal distinto sin sigma (ἔλαβον de λαμβάνω, εἶδον de ὁράω); comparte exactamente el mismo valor aspectual que el aoristo 1.º.",
            "Es un aoristo «irregular» en su forma, como «fui» respecto a «ir» en español: cambia la raíz, pero significa exactamente lo mismo gramaticalmente."
        ),
        GlossaryTerm(
            "Perfect", "Perfecto griego", "Sistema verbal griego",
            "Tiempo-aspecto estativo que combina un evento pasado con su estado resultante vigente en el presente («ha quedado escrito»).",
            "Significa «ocurrió y sus efectos siguen activos hoy»: por ejemplo, γέγραπται = «fue escrito y sigue vigente»."
        ),
        GlossaryTerm(
            "Pluperfect", "Pluscuamperfecto", "Sistema verbal griego",
            "Aspecto estativo situado en el pasado: estado resultante ya vigente en un momento anterior del relato («había quedado hecho»).",
            "Es el equivalente del perfecto pero contado hacia atrás en el pasado: «ya había sucedido y así permanecía entonces»."
        ),
        GlossaryTerm(
            "Augment / Reduplication", "Aumento y reduplicación", "Sistema verbal griego",
            "Marcas prefijadas en la raíz verbal: el aumento (ἐ-) señala pasado en indicativo; la reduplicación inicial (γε-, λε-) identifica el tema de perfecto.",
            "Son las «señales al principio del verbo»: una ἐ- al inicio te avisa de pasado en indicativo; repetir la primera consonante (λε-λυκα) delata el perfecto."
        ),
        GlossaryTerm(
            "Contract Verbs", "Verbos contractos (-άω, -έω, -όω)", "Sistema verbal griego",
            "Verbos cuya raíz acaba en α, ε u ο y se fusiona fonéticamente con la vocal temática produciendo diptongos o vocales largas (ἀγαπάω → ἀγαπῶ).",
            "Verbos donde dos vocales chocan al final de la raíz y se funden en una sola, igual que en español «de + el» se vuelve «del»."
        ),
        GlossaryTerm(
            "Mi-Verbs (Athematic)", "Verbos en -μι (atemáticos)", "Sistema verbal griego",
            "Clase verbal antigua (εἰμί, δίδωμι, τίθημι, ἵστημι, ἀφίημι) que une las desinencias directamente al tema en presente/aoristo sin vocal temática.",
            "Un puñado de verbos muy frecuentes e irregulares que terminan en -μι en el diccionario y cambian de forma más que los verbos normales."
        ),
        GlossaryTerm(
            "Active Voice", "Voz activa", "Sistema verbal griego",
            "Presenta al sujeto gramatical como el agente que realiza o origina la acción.",
            "El sujeto es quien hace la acción («el sembrador salió a sembrar»)."
        ),
        GlossaryTerm(
            "Middle Voice", "Voz media", "Sistema verbal griego",
            "Indica implicación especial, interés personal, reflexividad o participación directa del sujeto en la acción verbal.",
            "El sujeto realiza la acción involucrándose personalmente o para su propio beneficio («lavarse», «escogerse para sí»)."
        ),
        GlossaryTerm(
            "Passive Voice", "Voz pasiva", "Sistema verbal griego",
            "Presenta al sujeto gramatical como el receptor que experimenta o sufre la acción realizada por otro agente (frecuentemente marcado con ὑπό + gen.).",
            "El sujeto no hace la acción, sino que la recibe («fue bautizado por Juan»)."
        ),
        GlossaryTerm(
            "Middle/Passive", "Voz media o pasiva (forma compartida)", "Sistema verbal griego",
            "Sincretismo morfológico en presente, imperfecto, perfecto y pluscuamperfecto donde las voces media y pasiva comparten idénticas desinencias.",
            "En esos tiempos la forma escrita es exactamente igual para voz media y pasiva; solo el sentido de la frase decide cuál es."
        ),
        GlossaryTerm(
            "Deponent", "Verbo deponente", "Sistema verbal griego",
            "Verbo (como ἔρχομαι, γίνομαι, ἀποκρίνομαι) que carece de voz activa léxica y expresa significado activo usando desinencias medias o pasivas.",
            "Verbos que llevan «ropaje» de voz media o pasiva pero en el diccionario significan una acción normal («ir», «responder»)."
        ),
        GlossaryTerm(
            "Indicative Mood", "Modo indicativo", "Sistema verbal griego",
            "Modo de la afirmación o pregunta presentada como real o factual; único modo donde la forma verbal marca tiempo cronológico absoluto.",
            "Es el modo de los hechos: afirma o pregunta algo presentado como realidad («Dios amó», «¿ves esto?»)."
        ),
        GlossaryTerm(
            "Subjunctive Mood", "Modo subjuntivo", "Sistema verbal griego",
            "Modo de la contingencia, propósito (ἵνα), exhortación («¡vayamos!»), duda deliberativa o prohibición con μή + aoristo.",
            "Expresa posibilidad, intención o deseo («para que creáis», «no entremos»); aquí los tiempos solo indican aspecto, no fecha."
        ),
        GlossaryTerm(
            "Imperative Mood", "Modo imperativo", "Sistema verbal griego",
            "Modo de mandato, súplica, permiso o prohibición; en presente enfoca hábito o continuidad y en aoristo acción global o puntual.",
            "Sirve para dar órdenes, consejos o ruegos («¡ven!», «¡ora!», «¡id!»)."
        ),
        GlossaryTerm(
            "Optative Mood", "Modo optativo", "Sistema verbal griego",
            "Modo de deseo realizable o posibilidad remota, poco frecuente en el NT salvo fórmulas célebres como μὴ γένοιτο («¡de ningún modo!»).",
            "Expresa un «ojalá» o una hipótesis lejana; en la Biblia aparece casi siempre en frases hechas como «¡nunca tal acontezca!»."
        ),
        GlossaryTerm(
            "Gnomic / Historical Present", "Presente gnómico e histórico", "Sistema verbal griego",
            "Usos estilísticos del indicativo presente para expresar verdades atemporales («el árbol bueno da buen fruto») o narrar eventos pasados con viveza.",
            "Aunque esté en presente, en las narraciones de los Evangelios se usa mucho para contar algo pasado como si estuviera pasando ante tus ojos («y le dice…»)."
        ),
        GlossaryTerm(
            "Ingressive / Constative Aorist", "Aoristo ingresivo y constativo", "Sistema verbal griego",
            "Matices contextuales del aoristo: puede resumir un período entero (constativo) o enfatizar el comienzo de un estado o acción (ingresivo).",
            "A veces el aoristo resume 40 años en una palabra («reinó»), y otras marca el arranque («llegó a ser rico / comenzó a llorar»)."
        ),
        GlossaryTerm(
            "Prohibition (Present vs Aorist)", "Prohibición (μή + imperativo presente vs subjuntivo aoristo)", "Sistema verbal griego",
            "Construcciones negativas: μή + imperativo presente suele prohibir algo habitual o en curso («deja de…»); μή + subjuntivo aoristo prohíbe emprender la acción («no vayas a…»).",
            "Regla práctica: con presente suele pedir «deja de seguir haciendo eso»; con subjuntivo aoristo advierte «¡no empieces ni lo hagas!»."
        ),
        GlossaryTerm(
            "Compound Verb / Preverb", "Verbo compuesto (preverbio + raíz)", "Sistema verbal griego",
            "Verbo formado por preposición prefijada y raíz simple (ἐκ-βάλλω, κατα-βαίνω); el aumento y la reduplicación se insertan entre ambos elementos.",
            "Verbos con un prefijo pegado al frente que matiza la dirección o fuerza de la acción («echar fuera», «bajar»)."
        ),

        // 6. Formas no personales y construcciones griegas (8 términos)
        GlossaryTerm(
            "Infinitive", "Infinitivo", "Formas no personales y construcciones",
            "Sustantivo verbal invariable que expresa la acción sin persona ni número, usado para completar verbos, expresar finalidad o estilo indirecto.",
            "Es el verbo «en crudo» sin persona («amar», «decir»). En griego puede llevar un artículo neutro delante y usarse como sustantivo."
        ),
        GlossaryTerm(
            "Articular Infinitive", "Infinitivo articular (con preposición)", "Formas no personales y construcciones",
            "Infinitivo precedido por el artículo neutro en distintos casos (ἐν τῷ, εἰς τό, διὰ τό, πρὸ τοῦ) para expresar tiempo, propósito o causa.",
            "Poner «en el + infinitivo» significa «mientras…»; «por el + infinitivo» significa «porque…»; «para el + infinitivo» indica propósito."
        ),
        GlossaryTerm(
            "Participle", "Participio", "Formas no personales y construcciones",
            "Adjetivo verbal que combina rasgos verbales (tiempo/aspecto y voz) con flexión nominal completa (caso, número y género).",
            "Un «híbrido» de verbo y adjetivo: como lleva terminaciones de caso, puede describir a un sustantivo o indicar «mientras/después/porque»."
        ),
        GlossaryTerm(
            "Adverbial / Circumstantial Participle", "Participio adverbial o circunstancial", "Formas no personales y construcciones",
            "Participio generalmente sin artículo que modifica al verbo principal indicando tiempo, causa, medio, condición o concesión.",
            "No lleva artículo y funciona como una pequeña escena secundaria explicando cuándo, cómo o por qué ocurre el verbo principal."
        ),
        GlossaryTerm(
            "Attributive / Substantival Participle", "Participio atributivo y sustantivado", "Formas no personales y construcciones",
            "Participio precedido por artículo determinado que identifica a un referente («el que cree», «los que oyen») o califica a un sustantivo.",
            "Cuando ves «artículo + participio» (ὁ πιστεύων), casi siempre puedes traducirlo por «el que + verbo» («el que cree»)."
        ),
        GlossaryTerm(
            "Genitive Absolute", "Genitivo absoluto", "Formas no personales y construcciones",
            "Construcción autónoma formada por un sustantivo o pronombre y un participio en genitivo sin vínculo gramatical con los argumentos del verbo principal.",
            "Es una «escena aparte» puesta entre comas en caso genitivo para situar el contexto temporal: «estando ellos allí…» o «mientras él pensaba esto…»."
        ),
        GlossaryTerm(
            "Periphrastic Construction", "Construcción perifrástica", "Formas no personales y construcciones",
            "Combinación del verbo copulativo εἰμί con un participio para enfatizar una acción en curso o un estado permanente.",
            "Usar dos verbos en lugar de uno —«estaba enseñando» en vez de «enseñaba»— para destacar que la escena duraba o continuaba."
        ),
        GlossaryTerm(
            "Accusative Subject of Infinitive", "Acusativo sujeto del infinitivo", "Formas no personales y construcciones",
            "Regla sintáctica griega según la cual el agente o sujeto lógico de un infinitivo aparece en caso acusativo, no en nominativo.",
            "En griego el sujeto de un infinitivo va en acusativo; así se distingue quién hace la acción secundaria dentro de la cláusula."
        ),

        // 7. Conectores, discurso y fonética (12 términos)
        GlossaryTerm(
            "Prepositional Phrase", "Sintagma preposicional", "Conectores, discurso y fonética",
            "Unidad sintáctica de preposición + término nominal cuyo caso (genitivo, dativo o acusativo) determina el matiz espacial o lógico.",
            "La preposición dirige al sustantivo siguiente: por ejemplo, διά con genitivo es «por medio de», pero con acusativo es «a causa de»."
        ),
        GlossaryTerm(
            "Postpositive Particle", "Partícula pospositiva (δέ, γάρ, οὖν, μέν)", "Conectores, discurso y fonética",
            "Conector discursivo que por regla prosódica no puede ocupar el primer lugar de su cláusula, apareciendo en segunda posición.",
            "Conectores como «pero» o «porque» que en español van al principio, pero en griego siempre se meten detrás de la primera palabra."
        ),
        GlossaryTerm(
            "Greek Negations (οὐ, μή, οὐ μή)", "Negaciones griegas (οὐ, μή, οὐ μή)", "Conectores, discurso y fonética",
            "Distinción básica: οὐ niega hechos objetivos en indicativo; μή niega modos no indicativos o preguntas que esperan «no»; οὐ μή es negación enfática.",
            "οὐ = «no» de hecho; μή = «no» en órdenes, deseos o condiciones; y juntar las dos (οὐ μή) significa «¡de ninguna manera jamás!»."
        ),
        GlossaryTerm(
            "Final / Result Clause", "Cláusula final y consecutiva (ἵνα, ὅπως, ὥστε)", "Conectores, discurso y fonética",
            "Proposición subordinada que expresa propósito/contenido («para que», ἵνα + subjuntivo) o resultado efectivo («de modo que», ὥστε).",
            "ἵνα abre la meta o finalidad («con el fin de que…»); ὥστε muestra la consecuencia práctica («así que / hasta el punto de que…»)."
        ),
        GlossaryTerm(
            "Conditional Sentence", "Oración condicional (εἰ / ἐάν)", "Conectores, discurso y fonética",
            "Estructura de prótasis («si…») y apódosis («entonces…»): εἰ + indicativo (1.ª clase: supuesto real), ἐάν + subjuntivo (3.ª clase: eventualidad), εἰ + pasado + ἄν (2.ª clase: irreal).",
            "Las frases con «si…»: con εἰ se asume como dato («siendo así que…»); con ἐάν se plantea como posibilidad abierta («si llegara a suceder…»)."
        ),
        GlossaryTerm(
            "Prominence / Fronting", "Prominencia y adelantamiento (Fronting)", "Conectores, discurso y fonética",
            "Desplazamiento intencional de un elemento al inicio de la cláusula griega para resaltarlo como tema o foco informativo.",
            "Como los casos ya dicen quién es sujeto y objeto, el griego pone al principio de la frase la palabra a la que quiere darle reflector."
        ),
        GlossaryTerm(
            "Constructio ad Sensum", "Concordancia ad sensum (según el sentido)", "Conectores, discurso y fonética",
            "Concordancia basada en el significado colectivo o natural del referente en lugar de su rasgo gramatical estricto (ej. ὄχλος o τέκνα).",
            "A veces el griego concuerda según lo que las palabras significan en la vida real (por ejemplo, tratar a «la multitud» como «ellos» en plural)."
        ),
        GlossaryTerm(
            "Crasis & Elision", "Crasis y elisión", "Conectores, discurso y fonética",
            "Fenómenos fonéticos entre palabras: la elisión suprime una vocal breve final ante vocal (ἀπʼ αὐτοῦ); la crasis fusiona dos palabras en una (καὶ ἐγώ → κἀγώ).",
            "Son «atajos de pronunciación»: cortar una vocal final (como «del») o juntar dos palabras cortas en una sola para hablar fluido."
        ),
        GlossaryTerm(
            "Movable Nu", "Nu movible (-ν final)", "Conectores, discurso y fonética",
            "Consonante ν opcional al final de formas verbales en -σι/-ε y dativos plurales en -σι (ἐστίν / εἶπεν), frecuente ante vocal o pausa.",
            "Una letra -ν extra al final de ciertas palabras para que no suenen cortadas al leerlas antes de vocal o punto."
        ),
        GlossaryTerm(
            "LXX Hebraism", "Hebraísmo en la Septuaginta", "Conectores, discurso y fonética",
            "Calco sintáctico o léxico del hebreo en el griego de la LXX (ej. infinitivo absoluto traducido por participio + verbo de misma raíz o καὶ ἐγένετο).",
            "Expresiones escritas con palabras griegas pero con «acento y molde» de la gramática hebrea original."
        ),
        GlossaryTerm(
            "Rhetorical Questions (οὐ vs μή)", "Preguntas retóricas (οὐ vs μή)", "Conectores, discurso y fonética",
            "Partículas interrogativas orientadas: οὐ / οὐχί anticipan respuesta afirmativa («¿acaso no…?»); μή / μήτι anticipan respuesta negativa («¿acaso sí…?»).",
            "En griego la pregunta ya te da una pista de la respuesta esperada: οὐ espera un «¡sí, claro!»; μή espera un «¡no, claro que no!»."
        ),
        GlossaryTerm(
            "Conjunctions & Subordination", "Conjunciones coordinantes y subordinantes", "Conectores, discurso y fonética",
            "Enlaces que unen elementos de igual rango (καί, ἀλλά, ἤ) o subordinan cláusulas de causa, tiempo, condición o contenido (ὅτι, γάρ, ὅτε).",
            "Las «bisagras» del texto que conectan oraciones: suman ideas («y»), oponen («pero»), explican («porque») o introducen citas («que»)."
        ),

        // 8. Hebreo bíblico (21 términos)
        GlossaryTerm(
            "Niqqud (Vowel Pointing)", "Niqqud (sistema vocálico masorético)", "Hebreo bíblico",
            "Sistema de puntos y trazos vocálicos y cantilación (te'amim) añadidos bajo/sobre las consonantes hebreas por los masoretas para fijar pronunciación y pausas.",
            "Los puntitos y rayitas alrededor de las letras hebreas grandes que te dicen qué vocal pronunciar (como a, e, i, o, u)."
        ),
        GlossaryTerm(
            "Right-to-Left (RTL) Reading", "Lectura de derecha a izquierda (RTL)", "Hebreo bíblico",
            "Dirección de escritura y lectura del alfabeto hebreo (y de sus prefijos prefijados a la derecha y sufijos a la izquierda).",
            "En hebreo empiezas a leer por la derecha hacia la izquierda; en los bloques interlineales también avanzas desde el borde derecho."
        ),
        GlossaryTerm(
            "VSO Word Order", "Orden verbal VSO (Verbo–Sujeto–Objeto)", "Hebreo bíblico",
            "Secuencia sintáctica no marcada en la narrativa hebrea clásica: primero aparece el verbo, luego el sujeto y después los complementos.",
            "Mientras el español dice «Dios creó los cielos», la narrativa hebrea ordena normalmente: «Creó Dios los cielos»."
        ),
        GlossaryTerm(
            "Nominal / Verbless Clause", "Cláusula nominal (sin verbo «ser/estar»)", "Hebreo bíblico",
            "Oración hebrea compuesta por sujeto y predicado sin cópula explícita en presente («YHWH [es] mi pastor»).",
            "El hebreo normalmente omite las palabras «es / está / son»; cuando ves dos nombres juntos formando frase, debes añadir el «es»."
        ),
        GlossaryTerm(
            "Construct & Absolute State", "Estado constructo y estado absoluto", "Hebreo bíblico",
            "Relación genitiva formada yuxtaponiendo un sustantivo ligado (constructo, con frecuente reducción vocálica) seguido del sustantivo poseedor o calificador (absoluto).",
            "El hebreo no tiene palabra suelta para «de»; pega un sustantivo al siguiente para decir «la palabra DE Dios» o «el Espíritu DE Dios»."
        ),
        GlossaryTerm(
            "Direct Object Marker אֵת", "Marcador de objeto directo definido (אֵת / אֶת־)", "Hebreo bíblico",
            "Partícula gramatical sin equivalente léxico traducible que precede exclusivamente a objetos directos definidos (por artículo, nombre propio, constructo o sufijo).",
            "Una señal vial de gramática que NO se traduce: simplemente avisa que la palabra definida que viene después es quien recibe la acción."
        ),
        GlossaryTerm(
            "Inseparable Prefixes", "Prefijos inseparables (וְ, הַ, בְּ, לְ, כְּ, מִ)", "Hebreo bíblico",
            "Preposiciones y partículas monoconsonánticas que se fusionan gráficamente al inicio de la palabra siguiente («y», «el», «en», «a/para», «como», «de/desde»).",
            "Palabras cortas como «y», «el», «en», «para» o «como» que en hebreo no van sueltas con espacio, sino pegadas al inicio del nombre."
        ),
        GlossaryTerm(
            "Pronominal Suffixes", "Sufijos pronominales", "Hebreo bíblico",
            "Terminaciones pronominales unidas al final de sustantivos (posesivos: «mi/tu/su»), preposiciones («en él») o verbos (objeto directo: «lo creó»).",
            "En vez de escribir «mi casa» o «lo amó» en dos palabras, el hebreo pega al final del nombre o del verbo un pequeño trozo que dice «mi / tu / su / lo»."
        ),
        GlossaryTerm(
            "Binyan (Derived Verb Stem)", "Binyan (patrón o tema verbal hebreo)", "Hebreo bíblico",
            "Uno de los siete moldes morfológicos (Qal, Niphal, Piel, Pual, Hiphil, Hophal, Hithpael) que modulan la voz y el matiz causativo, intensivo o reflexivo de la raíz.",
            "Es como el «filtro» aplicado a una raíz de tres letras: con las mismas tres consonantes cambias de «ver» a «mostrarse», «hacer ver» o «mirarse»."
        ),
        GlossaryTerm(
            "Qal", "Binyan Qal (simple / básico)", "Hebreo bíblico",
            "Patrón verbal básico y no marcado (su nombre significa «ligero/simple»), generalmente activo o estativo.",
            "El verbo en su forma normal de fábrica, sin matices intensivos ni causativos (ejemplo: «escribió», «creó», «guardó»)."
        ),
        GlossaryTerm(
            "Niphal", "Binyan Niphal (pasivo / reflexivo)", "Hebreo bíblico",
            "Patrón caracterizado por prefijo נִ- (o geminación compensatoria) que expresa voz pasiva del Qal, sentido reflexivo o acción ingresiva.",
            "Convierte la acción simple en pasiva o reflexiva: en lugar de «guardar», significa «fue guardado» o «se guardó»."
        ),
        GlossaryTerm(
            "Piel & Pual", "Binyanim Piel (activo) y Pual (pasivo)", "Hebreo bíblico",
            "Par intensivo/factitivo marcado por daguesh forte en la segunda consonante radical; Piel es activo y Pual su correspondiente pasivo.",
            "Duplica la consonante del medio para expresar una acción intensa, repetida o factitiva («santificar / ser santificado»)."
        ),
        GlossaryTerm(
            "Hiphil & Hophal", "Binyanim Hiphil (causativo activo) y Hophal (pasivo)", "Hebreo bíblico",
            "Par causativo con prefijos características הִ-/מַ- (Hiphil) o הָ-/מָ- (Hophal) que introduce a un agente que provoca la acción en otro.",
            "Añade la idea de «hacer que otro haga»: si Qal es «reinar», Hiphil es «hacer reinar (poner por rey)» y Hophal «ser hecho rey»."
        ),
        GlossaryTerm(
            "Hithpael", "Binyan Hithpael (reflexivo / recíproco)", "Hebreo bíblico",
            "Patrón derivado caracterizado por el prefijo הִתְ- que indica acción realizada sobre uno mismo, recíproca o reiterada.",
            "Equivale a ponerse un «se» reflexivo o de costumbre: «se santificó», «anduvo paseándose», «se hablaron entre sí»."
        ),
        GlossaryTerm(
            "Wayyiqtol (Vav Consecutive Imperfect)", "Wayyiqtol (imperfecto consecutivo)", "Hebreo bíblico",
            "Conjugación narrativa principal (prefijo וַיּ-/וַתּ- + forma prefijada) que encadena eventos sucesivos en pasado («y dijo», «y creó»).",
            "Es el motor de las historias del Antiguo Testamento: cada vez que ves וַיֹּאמֶר («y dijo») o וַיַּעַשׂ («e hizo»), la historia avanza un paso."
        ),
        GlossaryTerm(
            "Qatal (Perfect)", "Qatal (conjugación sufijada / perfecto)", "Hebreo bíblico",
            "Conjugación con afijos de persona al final que presenta la acción como completa, constatada, anterior o estativa.",
            "Se identifica porque la marca de persona («yo/tú/él») va al final de la palabra; suele contar un hecho completo o anterior al relato principal."
        ),
        GlossaryTerm(
            "Yiqtol (Imperfect)", "Yiqtol (conjugación prefijada / imperfecto)", "Hebreo bíblico",
            "Conjugación con prefijos personales (א-, ת-, י-, נ-) usada para acciones incompletas, futuras, habituales o modales.",
            "Se reconoce porque lleva una letra prefijada al principio; suele expresar futuro, costumbre o posibilidad («hará», «suele hacer»)."
        ),
        GlossaryTerm(
            "Weqatal (Vav + Perfect)", "Weqatal (perfecto consecutivo)", "Hebreo bíblico",
            "Secuencia de conjunción וְ + Qatal empleada en discursos legales, proféticos e instrucciones para proyectar acciones futuras o habituales.",
            "Muy típico de las leyes y profecías: toma la forma perfecta y le pega una «y» delante para continuar órdenes o promesas futuras («y guardarás»)."
        ),
        GlossaryTerm(
            "Jussive & Cohortative", "Yusivo y cohortativo", "Hebreo bíblico",
            "Formas volitivas del Yiqtol: el yusivo (3.ª pers., a menudo abreviado o con אַל) expresa mandato o deseo («¡sea la luz!»); el cohortativo (1.ª pers. -ָה) exhortación («¡hagamos!»).",
            "Son las formas del hebreo para expresar voluntad: «¡hágase!» en 3.ª persona (yusivo) y «¡hagamos / déjame hacer!» en 1.ª persona (cohortativo)."
        ),
        GlossaryTerm(
            "Maqaf & Sof Pasuq", "Maqaf (־) y Sof Pasuq (׃)", "Hebreo bíblico",
            "Signos masoréticos estructurales: el maqaf une dos palabras bajo un solo acento prosódico (אֶת־הַשָּׁמַיִם); el sof pasuq marca el cierre exacto del versículo.",
            "El maqaf es un guion alto que «pega» palabras cortas en una sola respiración; los dos puntos largos al final (׃) equivalen al punto final del versículo."
        ),
        GlossaryTerm(
            "Triliteral Root (Shoresh)", "Raíz trilítera hebrea (shoresh)", "Hebreo bíblico",
            "Núcleo consonántico típico de tres letras (p. ej. ב-ר-א, כ-ת-ב, ד-ב-ר) sobre el que se derivan sustantivos, adjetivos y los 7 binyanim verbales.",
            "Casi todas las palabras hebreas nacen de una semilla de 3 consonantes: si reconoces las 3 letras base, entiendes familias enteras de palabras."
        )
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
