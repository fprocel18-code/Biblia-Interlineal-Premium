package com.example.data

data class GrammarExample(
    val greek: String = "",
    val literal: String = "",
    val explanation: String = ""
)

data class GrammarBibleRef(
    val bookId: String = "",
    val chapterKey: String = "",
    val verseKey: String = "",
    val label: String = "",
    val greekSnippet: String = "",
    val whyItFits: String = ""
)

data class GrammarRuleEntry(
    val id: String = "",
    val title: String = "",
    val category: String = "",
    val subCategory: String = "",
    val simpleSummary: String = "",
    val detailedExplanation: String = "",
    val rigorNote: String = "",
    val sourceProvenance: String = "Explicación didáctica elaborada",
    val sourceVersion: String = "2.0",
    val concreteExamples: List<GrammarExample> = emptyList(),
    val bibleRefs: List<GrammarBibleRef> = emptyList()
)

data class CourseTableRow(
    val col1: String = "",
    val col2: String = "",
    val col3: String = "",
    val col4: String = ""
)

data class CourseExercise(
    val id: String = "",
    val prompt: String = "",
    val greekPrompt: String = "",
    val options: List<String> = emptyList(),
    val correctIndex: Int = 0,
    val reasonedFeedback: String = "",
    val relatedRuleId: String = ""
)

data class CourseLesson(
    val id: String = "",
    val title: String = "",
    val objective: String = "",
    val clearExplanation: String = "",
    val grammarRule: String = "",
    val tableTitle: String = "",
    val tableHeaders: List<String> = emptyList(),
    val tableRows: List<CourseTableRow> = emptyList(),
    val bibleRef: GrammarBibleRef? = null,
    val wordAnalysisNote: String = "",
    val relatedRuleId: String = "",
    val exercise: CourseExercise? = null
)

data class CourseModule(
    val moduleNumber: Int = 1,
    val title: String = "",
    val subtitle: String = "",
    val level: String = "Inicial",
    val summary: String = "",
    val lessons: List<CourseLesson> = emptyList()
)

data class TegmcCodeEntry(
    val s: String = "",
    val d: String = "",
    val e: String = ""
)

data class MaculaWordAnnotation(
    val normalizedWord: String = "",
    val role: String = "",
    val frame: String = "",
    val louwNida: String = "",
    val subjRef: String = ""
) {
    val roleSpanish: String
        get() = when (role) {
            "s" -> "Sujeto (MACULA)"
            "v" -> "Verbo principal/núcleo (MACULA)"
            "vc" -> "Verbo copulativo (MACULA)"
            "p" -> "Predicado nominal / atributo (MACULA)"
            "o" -> "Objeto directo (MACULA)"
            "o2" -> "Segundo objeto / complemento (MACULA)"
            "io" -> "Objeto indirecto (MACULA)"
            "adv" -> "Modificador adverbial (MACULA)"
            "aux" -> "Auxiliar verbal (MACULA)"
            else -> ""
        }
}
