package com.example.data

import com.google.gson.annotations.SerializedName

data class VariantReading(
    val readingGreek: String = "",
    val readingBeta: String = "",
    val witnesses: String = "",
    val classification: String = "",
    val variantType: String = "",
    val effectOnMeaning: String = ""
)

data class VariantBlock(
    val baseReading: String = "",
    val baseWitnesses: String = "",
    val readings: List<VariantReading> = emptyList()
)

data class OtherLxxUse(
    val ref: String = "",
    val form: String = "",
    val context: String = ""
)

data class LexiconTbesg(
    val entry: String = "",
    val briefEnglishGloss: String = ""
)

data class LexiconTflsj(
    val entry: String = ""
)

data class OtherLxxUses(
    val totalInGenesis: Int = 0,
    val sampleRefs: List<OtherLxxUse> = emptyList(),
    val corpusNote: String = ""
)

data class WordData(
    val id: String = "",
    val position: Int = 0,
    val greekForm: String = "",
    val betaCode: String = "",
    val transliteration: String = "",
    val lemma: String = "",
    val ccatRoot: String = "",
    val ccatPrefix: String? = null,
    val prefixReconstructed: Boolean = false,
    val morphCode: String = "",
    val morphAnalysisEs: String = "",
    val decomposition: String = "",
    val glossEs: String = "",
    val glossNeedsTranslation: Boolean = false,
    val isLoadedTerm: Boolean = false,
    val loadedTermNote: String? = null,
    val strongsId: String = "",
    val lexiconTBESG: LexiconTbesg = LexiconTbesg(),
    val lexiconTFLSJ: LexiconTflsj = LexiconTflsj(),
    val otherLxxUses: OtherLxxUses = OtherLxxUses(),
    val variants: List<VariantBlock>? = null,
    val variantStatus: String = "",
    val corpusSource: String? = null,
    val editionTag: String? = null
)

data class HebrewComparison(
    val parallelSource: String = "",
    val hebrewSegment: String = "",
    val hebrewTranslit: String = "",
    val notes: String = ""
)

data class VerseData(
    val book: String = "",
    val bookGreek: String = "",
    val chapter: Int = 0,
    val verseGreek: Int = 0,
    val verseSpanish: Int = 0,
    val refDisplay: String = "",
    val tvtmsNote: String = "",
    val greekText: String = "",
    val continuousTranslationEs: String = "",
    val syntaxNotes: List<String> = emptyList(),
    val lxxFeatures: List<String> = emptyList(),
    val hebrewComparison: HebrewComparison = HebrewComparison(),
    val textualCriticismSummary: String = "",
    val words: List<WordData> = emptyList()
)

data class DiscrepancyItem(
    val id: String = "",
    val ref: String = "",
    val form: String = "",
    val ccatCode: String = "",
    val philologicalAnalysis: String = "",
    val explanation: String = ""
)

data class BatchData(
    val batchId: String = "",
    val title: String = "",
    val status: String = "",
    val sources: List<String> = emptyList(),
    val totalWords: Int = 0,
    val verses: List<VerseData> = emptyList(),
    val ccatDiscrepancies: List<DiscrepancyItem> = emptyList()
)

data class BibleBookMeta(
    val id: String = "",
    val testament: String = "LXX",
    val group: String = "",
    val nameEs: String = "",
    val nameGreek: String = "",
    val source: String = "",
    val chaptersCount: Int = 0,
    val versesCount: Int = 0,
    val wordsCount: Int = 0
)

data class CompactWord(
    val f: String = "",
    val t: String = "",
    val l: String = "",
    val m: String = "",
    val b: String? = null,
    val r: String? = null,
    val p: String? = null,
    val s: String? = null,
    val g: String? = null,
    val ed: String? = null,
    val wit: String? = null,
    @SerializedName("var") val variant: String? = null
)

data class CompactVerse(
    val v: String = "",
    val gr: String = "",
    val sp: String = "",
    val tv: String = "",
    val w: List<CompactWord> = emptyList()
)

data class CompactChapter(
    val c: String = "",
    val vs: List<CompactVerse> = emptyList()
)

data class BookCorpus(
    val id: String = "",
    val testament: String = "LXX",
    val nameEs: String = "",
    val nameGreek: String = "",
    val source: String = "",
    val chapters: List<CompactChapter> = emptyList()
)

data class TbesgAllEntry(
    val g: String = "",
    val gl: String = "",
    val d: String = ""
)

data class TbesgAll(
    val byStrongs: Map<String, TbesgAllEntry> = emptyMap(),
    val lemmaToStrongs: Map<String, String> = emptyMap(),
    val looseToStrongs: Map<String, String> = emptyMap()
)

data class NtGlossMap(
    val fl: Map<String, String> = emptyMap(),
    val l: Map<String, String> = emptyMap()
)

data class TflsjEntry(
    val g: String = "",
    val gl: String = "",
    val d: String = ""
)

data class LemmaConcordanceEntry(
    val l: String = "",
    val s: String = "",
    val lxx: Int = 0,
    val nt: Int = 0,
    val books: List<String> = emptyList()
)

data class HebrewConcordanceEntry(
    val s: String = "",
    val f: String = "",
    val c: String = "",
    val t: String = "",
    val g: String = "",
    val cnt: Int = 0,
    val books: List<String> = emptyList()
)

data class ConcordanceVerseRef(
    val bookId: String,
    val bookNameEs: String,
    val testament: String, // "LXX", "NT", or "HEB"
    val chapterKey: String,
    val verseKey: String,
    val refDisplay: String
)

data class WordConcordanceReport(
    val wordId: String,
    val queryLabel: String,
    val isHebrew: Boolean,
    val otVerseCount: Int,
    val ntVerseCount: Int,
    val bookCounts: List<Pair<BibleBookMeta, Int>>,
    val references: List<ConcordanceVerseRef>
)

data class RawCcatWord(
    val form: String = "",
    val beta: String = "",
    val translit: String = "",
    val lemma: String = "",
    val ccatRoot: String = "",
    val ccatPrefix: String = "",
    val prefixReconstructed: Boolean = false,
    val morph: String = ""
)

data class RandomVerseSample(
    val refGreek: String = "",
    val refSpanish: String = "",
    val tvtmsNote: String = "",
    val greekText: String = "",
    val wordCount: Int = 0,
    val words: List<RawCcatWord> = emptyList()
)

enum class AppTab(val route: String) {
    HOME("home"),
    INTERLINEAR("interlinear"),
    SEARCH("search"),
    NOTES("notes")
}

enum class OtTextEdition(val label: String) {
    LXX("Septuaginta LXX (Griego)"),
    HEBREW("Hebreo Masorético (Interlineal)")
}

enum class NtTextFilterMode(val label: String) {
    NA28("Texto Crítico NA28"),
    TR("Textus Receptus (TR)"),
    TAGNT("TAGNT Completo"),
    HGIB("Interlineal Español (HGIB)")
}

