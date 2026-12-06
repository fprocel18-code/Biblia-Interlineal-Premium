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
    val simpleSummary: String = "",
    val detailedExplanation: String = "",
    val concreteExamples: List<GrammarExample> = emptyList(),
    val bibleRefs: List<GrammarBibleRef> = emptyList()
)
